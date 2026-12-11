package fr.survie.potes.quetes.ftb;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.architectury.event.EventResult;
import dev.ftb.mods.ftbquests.events.ObjectCompletedEvent;
import dev.ftb.mods.ftbquests.quest.Quest;
import dev.ftb.mods.ftbquests.quest.QuestObjectBase;
import dev.ftb.mods.ftbquests.quest.ServerQuestFile;
import dev.ftb.mods.ftbquests.quest.TeamData;
import dev.ftb.mods.ftbquests.util.ProgressChange;
import fr.survie.potes.Reglages;
import fr.survie.potes.SurviePotes;
import fr.survie.potes.quetes.QuiAValide;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.Util;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * « Qui a validé cette quête ? » — partie SERVEUR branchée sur FTB Quests.
 * Classe chargée SEULEMENT si FTB Quests est installé (ModList.isLoaded("ftbquests") dans SurviePotes).
 * Table « id de quête → noms des joueurs (équipes FTB) qui l'ont validée », toutes les équipes du serveur.
 * Recalculée dès qu'une quête est validée (événement FTB Quests) et toutes les 5 s (pour les remises à zéro,
 * qui n'ont pas d'événement) ; renvoyée en entier à tous les joueurs seulement si elle a changé, et à chaque connexion.
 */
public final class QuetesFtb {
    private QuetesFtb() {}

    private static final int PERIODE_TICKS = 100;
    private static volatile boolean aRecalculer = true;
    private static int compteur = 0;
    private static QuiAValide.Paquet dernier = null;

    public static void brancher() {
        ObjectCompletedEvent.QUEST.register(e -> { aRecalculer = true; return EventResult.pass(); });
        NeoForge.EVENT_BUS.addListener(QuetesFtb::tick);
        NeoForge.EVENT_BUS.addListener(QuetesFtb::connexion);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> { dernier = null; aRecalculer = true; });
        SurviePotes.LOG.info("Survie entre potes : « qui a validé » branché sur FTB Quests (événement de quête validée + relecture toutes les 5 s)");
    }

    private static void tick(ServerTickEvent.Post e) {
        if (!aRecalculer && ++compteur < PERIODE_TICKS) return;
        compteur = 0;
        aRecalculer = false;
        try {
            QuiAValide.Paquet p = calculer(e.getServer());
            if (p == null || p.equals(dernier)) return;
            dernier = p;
            for (ServerPlayer j : e.getServer().getPlayerList().getPlayers()) QuiAValide.envoyer(j, p);
        } catch (Throwable t) {
            SurviePotes.LOG.error("Survie entre potes : calcul de « qui a validé » impossible", t);
        }
    }

    private static void connexion(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer j)) return;
        try {
            QuiAValide.Paquet p = dernier != null ? dernier : calculer(j.server);
            if (p != null) QuiAValide.envoyer(j, p);
        } catch (Throwable t) {
            SurviePotes.LOG.error("Survie entre potes : « qui a validé » non envoyé à la connexion", t);
        }
    }

    /** null si FTB Quests n'a pas encore chargé son fichier de quêtes. */
    static QuiAValide.Paquet calculer(MinecraftServer serveur) {
        ServerQuestFile fichier = ServerQuestFile.INSTANCE;
        if (fichier == null) return null;
        if (!Reglages.QUETES_QUI_A_VALIDE.get()) return new QuiAValide.Paquet(false, Map.of());
        Map<Long, List<String>> m = new HashMap<>();
        List<TeamData> equipes = new ArrayList<>(fichier.getAllTeamData());
        fichier.forAllQuests(q -> {
            List<String> noms = new ArrayList<>();
            for (TeamData td : equipes) if (td.isCompleted(q)) noms.add(nom(serveur, td));
            if (!noms.isEmpty()) {
                noms.sort(String.CASE_INSENSITIVE_ORDER);
                m.put(q.id, List.copyOf(noms));
            }
        });
        return new QuiAValide.Paquet(true, m);
    }

    /** Nom de l'équipe FTB (équipe solo = nom du joueur) ; sinon nom du joueur dont l'UUID = celui de l'équipe solo. */
    private static String nom(MinecraftServer serveur, TeamData td) {
        String n = td.getName();
        if (n != null && !n.isBlank()) return n;
        try {
            if (serveur.getProfileCache() != null) {
                var p = serveur.getProfileCache().get(td.getTeamId());
                if (p.isPresent()) return p.map(GameProfile::getName).get();
            }
        } catch (Throwable ignore) {}
        return td.getTeamId().toString().substring(0, 8);
    }

    // ---- commandes de vérification (op niveau 2, sous /survie_potes)
    public static LiteralArgumentBuilder<CommandSourceStack> commande() {
        return Commands.literal("quetes")
                .then(Commands.literal("qui").executes(c -> qui(c.getSource())))
                .then(Commands.literal("essai")
                        .then(Commands.argument("equipe", StringArgumentType.string())
                                .then(Commands.argument("quete", StringArgumentType.word())
                                        .then(Commands.literal("valider").executes(c -> essai(c.getSource(),
                                                StringArgumentType.getString(c, "equipe"), StringArgumentType.getString(c, "quete"), false)))
                                        .then(Commands.literal("annuler").executes(c -> essai(c.getSource(),
                                                StringArgumentType.getString(c, "equipe"), StringArgumentType.getString(c, "quete"), true))))));
    }

    /** Écrit la table dans le log (quêtes triées par id). */
    private static int qui(CommandSourceStack src) {
        QuiAValide.Paquet p = calculer(src.getServer());
        if (p == null) {
            src.sendFailure(Component.literal("FTB Quests pas encore chargé"));
            return 0;
        }
        StringBuilder sb = new StringBuilder();
        new TreeMap<>(p.noms()).forEach((id, noms) ->
                sb.append('\n').append(QuestObjectBase.getCodeString(id)).append(" : ").append(String.join(", ", noms)));
        int nb = ServerQuestFile.INSTANCE.getAllTeamData().size();
        String envoi = dernier == null ? "rien encore" : p.equals(dernier) ? "à jour" : "PAS à jour (au plus 5 s)";
        SurviePotes.LOG.info("[quetes qui] actif={} ; {} équipe(s) ; table envoyée aux joueurs : {} ; {} quête(s) validée(s) par au moins un joueur :{}",
                p.actif(), nb, envoi, p.noms().size(), sb);
        int n = p.noms().size();
        src.sendSuccess(() -> Component.literal(n + " quête(s) validée(s) par au moins un joueur (détail dans le log du serveur)"), false);
        return n;
    }

    /** Valide / annule une quête pour une équipe (par son nom), même hors ligne — comme /ftbquests change_progress. */
    private static int essai(CommandSourceStack src, String equipe, String idQuete, boolean annuler) {
        ServerQuestFile f = ServerQuestFile.INSTANCE;
        if (f == null) return 0;
        Quest q = QuestObjectBase.parseHexId(idQuete).map(f::getQuest).orElse(null);
        if (q == null) {
            src.sendFailure(Component.literal("Quête inconnue : " + idQuete));
            return 0;
        }
        for (TeamData td : f.getAllTeamData()) {
            if (equipe.equalsIgnoreCase(td.getName())) {
                q.forceProgress(td, new ProgressChange(q, Util.NIL_UUID).setReset(annuler));
                aRecalculer = true;
                SurviePotes.LOG.info("[quetes essai] {} : quête {} {}", td.getName(), q.getCodeString(), annuler ? "annulée" : "validée");
                src.sendSuccess(() -> Component.literal("Quête " + q.getCodeString() + (annuler ? " annulée" : " validée") + " pour " + td.getName()), true);
                return 1;
            }
        }
        src.sendFailure(Component.literal("Équipe inconnue : " + equipe));
        return 0;
    }
}
