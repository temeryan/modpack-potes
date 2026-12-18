package fr.survie.potes.runes.sanctuaire;

import fr.survie.potes.SurviePotes;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Réseau du Sanctuaire céleste, comme le Briseur de navires d'Aquamirae : la zone n'est PAS une entité. Le serveur annonce
 * « zone ajoutée / retirée » à tous les joueurs de la dimension ; chaque client garde la liste ({@link #CLIENT}) et dessine
 * lui-même le cercle (client/RenduSanctuaire), donc aucune limite de distance de suivi des entités.
 */
public final class SanctuaireData {
    /** Zones connues du client (ce jeu) : id → zone. Rempli par les paquets, lu par le rendu. */
    public static final Map<Integer, Zone> CLIENT = new ConcurrentHashMap<>();

    public record Zone(int id, double x, double y, double z, float rayon, float hauteur, int couleur) {}

    public record Ajout(Zone zone) implements CustomPacketPayload {
        public static final Type<Ajout> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SurviePotes.MODID, "sanctuaire_ajout"));
        public static final StreamCodec<FriendlyByteBuf, Ajout> CODEC = StreamCodec.of(
                (buf, p) -> {
                    Zone z = p.zone();
                    buf.writeVarInt(z.id()); buf.writeDouble(z.x()); buf.writeDouble(z.y()); buf.writeDouble(z.z());
                    buf.writeFloat(z.rayon()); buf.writeFloat(z.hauteur()); buf.writeInt(z.couleur());
                },
                buf -> new Ajout(new Zone(buf.readVarInt(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat(), buf.readFloat(), buf.readInt())));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** id = -1 : tout effacer (changement de dimension, connexion). */
    public record Retrait(int id) implements CustomPacketPayload {
        public static final Type<Retrait> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SurviePotes.MODID, "sanctuaire_retrait"));
        public static final StreamCodec<FriendlyByteBuf, Retrait> CODEC = StreamCodec.of((buf, p) -> buf.writeVarInt(p.id()), buf -> new Retrait(buf.readVarInt()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public static void enregistrer(RegisterPayloadHandlersEvent e) {
        var r = e.registrar("1");
        r.playToClient(Ajout.TYPE, Ajout.CODEC, (p, ctx) -> ctx.enqueueWork(() -> CLIENT.put(p.zone().id(), p.zone())));
        r.playToClient(Retrait.TYPE, Retrait.CODEC, (p, ctx) -> ctx.enqueueWork(() -> { if (p.id() < 0) CLIENT.clear(); else CLIENT.remove(p.id()); }));
    }

    private SanctuaireData() {}
}
