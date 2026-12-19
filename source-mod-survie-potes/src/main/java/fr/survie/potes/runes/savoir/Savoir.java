package fr.survie.potes.runes.savoir;

import fr.survie.potes.SurviePotes;
import fr.survie.potes.runes.RecettesRunes;
import fr.survie.potes.runes.RecettesRunes.Recette;
import java.util.ArrayList;
import java.util.List;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Savoir runique d'un joueur (créateur 2026-12-20) : pour chaque sort runique, on connaît ou non son titre (+ sort de base)
 * et certaines de ses runes (par alvéole). Les Notes de savoir runique en débloquent un morceau au hasard : la 1re note sur un
 * sort donne son titre, son sort de base ET une rune ; chaque note suivante, une rune. Réussir la recette sur la table l'inscrit
 * en entier. Gardé dans les données du joueur, envoyé à son client pour le grand livre.
 * Format : { cle : { titre: 1b, runes: [alvéoles connues] } }.
 */
public final class Savoir {
    private static final String CLE = "survie_potes_savoir", ANCIEN_CARNET = "survie_potes_recettes_runiques";
    /** Client : savoir du joueur local (mis à jour par le serveur). */
    public static CompoundTag CLIENT = new CompoundTag();

    public record Paquet(CompoundTag donnees) implements CustomPacketPayload {
        public static final Type<Paquet> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SurviePotes.MODID, "savoir_runique"));
        public static final StreamCodec<FriendlyByteBuf, Paquet> CODEC = StreamCodec.of((b, p) -> b.writeNbt(p.donnees()), b -> new Paquet(b.readNbt()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public static void enregistrer(RegisterPayloadHandlersEvent e) {
        e.registrar("1").playToClient(Paquet.TYPE, Paquet.CODEC, (p, ctx) -> ctx.enqueueWork(() -> CLIENT = p.donnees() == null ? new CompoundTag() : p.donnees()));
    }

    public static void brancher() {
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (!(e.getEntity() instanceof ServerPlayer p)) return;
            migrer(p);
            for (Recette r : RecettesRunes.TOUTES) if (titreConnu(donnees(p), r.cle())) apprendre(p, r.cle());
            envoyer(p);
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) envoyer(p); });
    }

    static CompoundTag donnees(ServerPlayer p) { return p.getPersistentData().getCompound(CLE); }

    public static List<Integer> runesConnues(CompoundTag tout, String cle) {
        List<Integer> l = new ArrayList<>();
        for (int i : tout.getCompound(cle).getIntArray("runes")) l.add(i);
        return l;
    }

    public static boolean titreConnu(CompoundTag tout, String cle) { return tout.getCompound(cle).getBoolean("titre"); }

    public static boolean complete(CompoundTag tout, Recette r) {
        return titreConnu(tout, r.cle()) && runesConnues(tout, r.cle()).containsAll(r.positions().keySet());
    }

    private static void ecrire(ServerPlayer p, String cle, boolean titre, List<Integer> runes) {
        CompoundTag tout = donnees(p), e = new CompoundTag();
        e.putBoolean("titre", titre);
        e.putIntArray("runes", runes);
        tout.put(cle, e);
        p.getPersistentData().put(CLE, tout);
        if (titre) apprendre(p, cle);
        envoyer(p);
    }

    /** Première page connue = le sort devient « appris » pour Iron's (on peut le lancer, il n'est plus brouillé). */
    private static void apprendre(ServerPlayer p, String cle) {
        Recette r = RecettesRunes.parCle(cle);
        if (r == null) return;
        var data = MagicData.getPlayerMagicData(p).getSyncedData();
        if (!data.isSpellLearned(r.resultat().get())) data.learnSpell(r.resultat().get());
    }

    public static void envoyer(ServerPlayer p) { PacketDistributor.sendToPlayer(p, new Paquet(donnees(p).copy())); }

    public static void completer(ServerPlayer p, Recette r) { ecrire(p, r.cle(), true, new ArrayList<>(r.positions().keySet())); }

    /**
     * Sort fabriqué sur la table (recette devinée ou donnée par un ami) : valide TOUT le savoir du sort, mais seulement si le
     * joueur a déjà sa première page ; sinon le parchemin est fait mais reste incompréhensible pour lui. Renvoie vrai si validé.
     */
    public static boolean fabrique(ServerPlayer p, Recette r) {
        if (!titreConnu(donnees(p), r.cle())) return false;
        completer(p, r);
        return true;
    }

    /** Une note lue : un morceau au hasard. Renvoie le message, ou null s'il n'y a plus rien à apprendre. */
    public static Component debloquer(ServerPlayer p) {
        CompoundTag tout = donnees(p);
        List<Recette> ouvertes = new ArrayList<>();
        for (Recette r : RecettesRunes.TOUTES) if (!complete(tout, r)) ouvertes.add(r);
        if (ouvertes.isEmpty()) return null;
        RandomSource rnd = p.getRandom();
        Recette r = ouvertes.get(rnd.nextInt(ouvertes.size()));
        List<Integer> connues = runesConnues(tout, r.cle());
        List<Integer> manquantes = new ArrayList<>(r.positions().keySet());
        manquantes.removeAll(connues);
        boolean nouveauSort = !titreConnu(tout, r.cle());
        int alveole = manquantes.get(rnd.nextInt(manquantes.size()));
        connues.add(alveole);
        ecrire(p, r.cle(), true, connues);
        Component sort = Component.translatable("spell.survie_potes." + r.cle());
        Component rune = Component.translatable("item.survie_potes.rune_" + r.positions().get(alveole));
        Component place = Component.translatable("survie_potes.savoir.alveole." + alveole);
        return nouveauSort
                ? Component.translatable("survie_potes.savoir.nouveau_sort", sort, rune, place).withStyle(ChatFormatting.LIGHT_PURPLE)
                : Component.translatable("survie_potes.savoir.nouvelle_rune", sort, rune, place).withStyle(ChatFormatting.LIGHT_PURPLE);
    }

    /** Recettes déjà réussies avant le grand livre (ancien carnet) : inscrites en entier, une seule fois. */
    private static void migrer(ServerPlayer p) {
        ListTag l = p.getPersistentData().getList(ANCIEN_CARNET, Tag.TAG_STRING);
        if (l.isEmpty()) return;
        for (Tag t : l) { Recette r = RecettesRunes.parCle(t.getAsString()); if (r != null) completer(p, r); }
        p.getPersistentData().remove(ANCIEN_CARNET);
    }

    private Savoir() {}
}
