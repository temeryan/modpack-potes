package fr.survie.potes.quetes;

import fr.survie.potes.SurviePotes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * « Qui a validé cette quête ? » — partie COMMUNE (aucune classe de FTB Quests ici, chargée même sans FTB Quests).
 * Le serveur (quetes/ftb/QuetesFtb) envoie à chaque joueur la table « id de quête → noms des joueurs qui l'ont validée » ;
 * le client la garde ici, et le mixin de l'infobulle du livre de quêtes (mixin/QuestButtonMixin) lit {@link #lignes(long)}.
 * La progression reste personnelle : on ne fait qu'AFFICHER.
 */
public final class QuiAValide {
    private QuiAValide() {}

    /** Paquet serveur → client : actif = réglage du serveur ; noms = id de quête → noms (triés). */
    public record Paquet(boolean actif, Map<Long, List<String>> noms) implements CustomPacketPayload {
        public static final Type<Paquet> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SurviePotes.MODID, "qui_a_valide"));
        public static final StreamCodec<FriendlyByteBuf, Paquet> CODEC = StreamCodec.of(Paquet::ecrire, Paquet::lire);

        private static void ecrire(FriendlyByteBuf buf, Paquet p) {
            buf.writeBoolean(p.actif);
            buf.writeVarInt(p.noms.size());
            p.noms.forEach((id, liste) -> {
                buf.writeLong(id);
                buf.writeVarInt(liste.size());
                for (String n : liste) buf.writeUtf(n, 64);
            });
        }

        private static Paquet lire(FriendlyByteBuf buf) {
            boolean actif = buf.readBoolean();
            int n = Math.min(buf.readVarInt(), 100_000);
            Map<Long, List<String>> m = new HashMap<>();
            for (int i = 0; i < n; i++) {
                long id = buf.readLong();
                int k = Math.min(buf.readVarInt(), 10_000);
                List<String> liste = new ArrayList<>(k);
                for (int j = 0; j < k; j++) liste.add(buf.readUtf(64));
                m.put(id, List.copyOf(liste));
            }
            return new Paquet(actif, m);
        }

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    // ---- côté client : dernière table reçue (null = rien reçu : serveur sans ce mod ou sans FTB Quests → on n'affiche rien)
    private static volatile Paquet recu = null;

    /** Bus du MOD. Facultatif des deux côtés : un client ou un serveur sans notre mod ne casse rien. */
    public static void enregistrer(RegisterPayloadHandlersEvent e) {
        e.registrar("1").optional().playToClient(Paquet.TYPE, Paquet.CODEC, (p, ctx) -> recevoir(p));
    }

    /** Envoie la table à un joueur, s'il a notre mod (canal connu). */
    public static void envoyer(ServerPlayer joueur, Paquet p) {
        try {
            if (joueur.connection != null && joueur.connection.hasChannel(Paquet.TYPE)) PacketDistributor.sendToPlayer(joueur, p);
        } catch (Throwable t) {
            SurviePotes.LOG.error("Survie entre potes : envoi de « qui a validé » impossible à {}", joueur.getGameProfile().getName(), t);
        }
    }

    static void recevoir(Paquet p) { recu = p; }

    /** À la déconnexion du client : oublier la table du serveur précédent. */
    public static void oublier() { recu = null; }

    /** Lignes à ajouter sous l'infobulle d'une quête (vide = rien à afficher). Noms par paquets de 4 par ligne. */
    public static List<Component> lignes(long idQuete) {
        Paquet p = recu;
        if (p == null || !p.actif) return List.of();
        List<String> noms = p.noms.get(idQuete);
        if (noms == null || noms.isEmpty()) {
            return List.of(Component.translatable("survie_potes.quetes.personne").withStyle(ChatFormatting.DARK_GRAY));
        }
        List<Component> lignes = new ArrayList<>();
        List<String> morceaux = Noms.parLignes(noms);
        for (int i = 0; i < morceaux.size(); i++) {
            lignes.add(i == 0
                    ? Component.translatable("survie_potes.quetes.validee_par", morceaux.get(i)).withStyle(ChatFormatting.GRAY)
                    : Component.literal("  " + morceaux.get(i)).withStyle(ChatFormatting.GRAY));
        }
        return lignes;
    }
}
