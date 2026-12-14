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
import dev.ftb.mods.ftbquests.quest.task.KillTask;
import dev.ftb.mods.ftbquests.quest.task.Task;
import dev.ftb.mods.ftbquests.util.ProgressChange;
import fr.survie.potes.Reglages;
import fr.survie.potes.SurviePotes;
import fr.survie.potes.quetes.QuiAValide;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.UUID;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.Util;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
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
 * + Validation RÉTROACTIVE des quêtes de boss (créateur, 2026-12-14) : à chaque connexion (2 s après, quand FTB Teams/Quests
 * ont préparé l'équipe), chaque tâche « tuer » du chapitre gros_boss que le joueur a DÉJÀ faite d'après ses statistiques
 * vanilla (minecraft:killed:<entité> ≥ valeur de la tâche) est validée pour son équipe, par le même chemin que
 * /ftbquests change_progress … complete (Task.forceProgress → TeamData.setProgress : synchronisé, événements, récompenses).
 */
public final class QuetesFtb {
    private QuetesFtb() {}

    private static final int PERIODE_TICKS = 100;
    private static volatile boolean aRecalculer = true;
    private static int compteur = 0;
    private static QuiAValide.Paquet dernier = null;
    /** Joueurs à vérifier (validation rétroactive) → tick du serveur où le faire. */
    private static final Map<UUID, Long> A_VERIFIER = new LinkedHashMap<>();
    private static final int DELAI_VERIF_TICKS = 40;
    static final String CHAPITRE_BOSS = "gros_boss";

    public static void brancher() {
        ObjectCompletedEvent.QUEST.register(e -> { aRecalculer = true; return EventResult.pass(); });
        NeoForge.EVENT_BUS.addListener(QuetesFtb::tick);
        NeoForge.EVENT_BUS.addListener(QuetesFtb::connexion);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> { dernier = null; aRecalculer = true; });
        SurviePotes.LOG.info("Survie entre potes : « qui a validé » branché sur FTB Quests (événement de quête validée + relecture toutes les 5 s)");
        fr.survie.potes.annonces.Annonces.PALIER_BOSS = QuetesFtb::palierBoss;
    }

    // ---- annonces : boss du chapitre gros_boss → palier (lu dans le sous-titre fr_fr « Palier N · … »), relu au plus toutes les 30 s
    private static volatile Map<EntityType<?>, Integer> bossPaliers = Map.of();
    private static volatile long bossLuA = Long.MIN_VALUE;
    private static volatile Object bossFichier = null;
    private static final java.util.regex.Pattern PALIER = java.util.regex.Pattern.compile("(?:Palier|Tier) (\\d)");

    static Integer palierBoss(EntityType<?> type) {
        ServerQuestFile f = ServerQuestFile.INSTANCE;
        if (f == null) return null;
        long maintenant = System.currentTimeMillis();
        if (f != bossFichier || maintenant - bossLuA > 30_000L) {
            bossPaliers = lireBoss(f);
            bossFichier = f;
            bossLuA = maintenant;
        }
        return bossPaliers.get(type);
    }

    /** Tâches « tuer » (entité précise) du chapitre gros_boss → palier de leur quête. */
    public static Map<EntityType<?>, Integer> lireBoss(ServerQuestFile f) {
        Map<EntityType<?>, Integer> m = new HashMap<>();
        var registres = f.server.registryAccess();
        for (var chapitre : f.getAllChapters()) {
            CompoundTag c = new CompoundTag();
            chapitre.writeData(c, registres);
            if (!CHAPITRE_BOSS.equals(c.getString("filename"))) continue;
            for (Quest q : chapitre.getQuests()) {
                String st = f.getTranslationManager().getStringTranslation(q, "fr_fr", dev.ftb.mods.ftbquests.quest.translation.TranslationKey.QUEST_SUBTITLE)
                        .or(() -> f.getTranslationManager().getStringTranslation(q, "en_us", dev.ftb.mods.ftbquests.quest.translation.TranslationKey.QUEST_SUBTITLE))
                        .orElse("");
                var mm = PALIER.matcher(st);
                int palier = mm.find() ? Integer.parseInt(mm.group(1)) : 0;
                for (Task tache : q.getTasks()) {
                    if (!(tache instanceof KillTask k)) continue;
                    CompoundTag d = new CompoundTag();
                    k.writeData(d, registres);
                    ResourceLocation id = ResourceLocation.tryParse(d.getString("entity"));
                    if (id == null || d.contains("entityTypeTag")) continue;
                    BuiltInRegistries.ENTITY_TYPE.getOptional(id).ifPresent(type -> m.put(type, palier));
                }
            }
        }
        return Map.copyOf(m);
    }

    private static void tick(ServerTickEvent.Post e) {
        if (!A_VERIFIER.isEmpty()) verifierConnectes(e.getServer());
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
        if (Reglages.QUETES_BOSS_DEJA_TUES.get())
            A_VERIFIER.put(j.getUUID(), j.server.getTickCount() + (long) DELAI_VERIF_TICKS);
        try {
            QuiAValide.Paquet p = dernier != null ? dernier : calculer(j.server);
            if (p != null) QuiAValide.envoyer(j, p);
        } catch (Throwable t) {
            SurviePotes.LOG.error("Survie entre potes : « qui a validé » non envoyé à la connexion", t);
        }
    }

    private static void verifierConnectes(MinecraftServer serveur) {
        long maintenant = serveur.getTickCount();
        Iterator<Map.Entry<UUID, Long>> it = A_VERIFIER.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Long> en = it.next();
            if (en.getValue() > maintenant) continue;
            it.remove();
            ServerPlayer j = serveur.getPlayerList().getPlayer(en.getKey());
            ServerQuestFile f = ServerQuestFile.INSTANCE;
            if (j == null || f == null || !Reglages.QUETES_BOSS_DEJA_TUES.get()) continue;
            try {
                TeamData td = f.getTeamData(j).orElse(null);
                if (td == null) {
                    SurviePotes.LOG.warn("[quêtes] {} : pas d'équipe FTB Quests, boss déjà tués non vérifiés", j.getGameProfile().getName());
                    continue;
                }
                validerBossDejaTues(j, td);
            } catch (Throwable t) {
                SurviePotes.LOG.error("Survie entre potes : validation des boss déjà tués impossible pour " + j.getGameProfile().getName(), t);
            }
        }
    }

    /**
     * Valide, pour l'équipe td, chaque tâche « tuer » (entité précise, sans tag / nom / filtre NBT) du chapitre gros_boss
     * pas encore faite alors que la statistique vanilla du joueur dit qu'il a déjà tué assez de ces boss. Idempotent.
     * @return nombre de tâches validées
     */
    static int validerBossDejaTues(ServerPlayer j, TeamData td) {
        ServerQuestFile f = ServerQuestFile.INSTANCE;
        if (f == null) return 0;
        var registres = j.server.registryAccess();
        int n = 0;
        for (var chapitre : f.getAllChapters()) {
            CompoundTag c = new CompoundTag();
            chapitre.writeData(c, registres);
            if (!CHAPITRE_BOSS.equals(c.getString("filename"))) continue;
            for (Quest q : chapitre.getQuests()) {
                for (Task tache : q.getTasks()) {
                    if (!(tache instanceof KillTask k) || td.isCompleted(tache)) continue;
                    CompoundTag d = new CompoundTag();
                    k.writeData(d, registres);
                    if (d.contains("entityTypeTag") || d.contains("custom_name") || d.contains("nbt_filter")) continue;
                    ResourceLocation id = ResourceLocation.tryParse(d.getString("entity"));
                    if (id == null) continue;
                    EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
                    if (type == null) continue;
                    int tues = j.getStats().getValue(Stats.ENTITY_KILLED.get(type));
                    long voulu = Math.max(1L, d.getLong("value"));
                    if (tues < voulu) continue;
                    tache.forceProgress(td, new ProgressChange(tache, j.getUUID()).setReset(false));
                    n++;
                    SurviePotes.LOG.info("[quêtes] {} : {} validé (déjà tué {} fois)", j.getGameProfile().getName(), q.getTitle().getString(), tues);
                }
            }
        }
        if (n > 0) aRecalculer = true;
        return n;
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
                .then(Commands.literal("deja_tues")
                        .then(Commands.argument("equipe", StringArgumentType.string())
                                .then(Commands.argument("entite", StringArgumentType.string())
                                        .then(Commands.argument("nombre", com.mojang.brigadier.arguments.IntegerArgumentType.integer(0))
                                                .executes(c -> essaiDejaTues(c.getSource(), StringArgumentType.getString(c, "equipe"),
                                                        StringArgumentType.getString(c, "entite"),
                                                        com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "nombre")))))))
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

    /**
     * Essai sans vrai joueur : joueur factice (UUID = id de l'équipe solo « equipe », créée si besoin, nom = equipe),
     * statistique minecraft:killed:<entite> mise à <nombre>, puis la même validation qu'à la connexion.
     */
    private static int essaiDejaTues(CommandSourceStack src, String equipe, String entite, int nombre) {
        ServerQuestFile f = ServerQuestFile.INSTANCE;
        ResourceLocation id = ResourceLocation.tryParse(entite);
        EntityType<?> type = id == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
        if (f == null || type == null) {
            src.sendFailure(Component.literal(type == null ? "Entité inconnue : " + entite : "FTB Quests pas encore chargé"));
            return 0;
        }
        UUID uuid = UUID.nameUUIDFromBytes(("OfflinePlayer:" + equipe).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        TeamData td = null;
        for (TeamData x : f.getAllTeamData()) if (equipe.equalsIgnoreCase(x.getName())) td = x;
        if (td == null) td = f.getNullableTeamData(uuid);
        if (td == null) {   // getOrCreateTeamData(UUID) par réflexion : ses surcharges citent FTB Teams, absent à la compilation
            try {
                td = (TeamData) ServerQuestFile.class.getMethod("getOrCreateTeamData", UUID.class).invoke(f, uuid);
            } catch (ReflectiveOperationException ex) {
                src.sendFailure(Component.literal("Équipe impossible à créer : " + ex));
                return 0;
            }
        }
        ServerLevel niveau = src.getServer().overworld();
        ServerPlayer fp = FakePlayerFactory.get(niveau, new GameProfile(td.getTeamId(), equipe));
        fp.getStats().setValue(fp, Stats.ENTITY_KILLED.get(type), nombre);
        int n = validerBossDejaTues(fp, td);
        SurviePotes.LOG.info("[quetes deja_tues] {} ({}) : {} = {} → {} tâche(s) validée(s)", equipe, td.getTeamId(), entite, nombre, n);
        src.sendSuccess(() -> Component.literal(n + " tâche(s) validée(s) pour " + equipe), true);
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
