package fr.survie.potes.runes.teleportation;

import fr.survie.potes.SurviePotes;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.network.SyncManaPacket;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Téléportation runique (créateur 2026-12-19), côté serveur. Pendant la charge (touche maintenue) :
 * distance = 16 + 12 blocs par seconde × puissance de l'Ender (la puissance de sort générale ne compte pas) ;
 * mana = 20/s au départ, +4/s chaque seconde (la régénération continue, mais le coût finit toujours par la dépasser) ;
 * la ligne de visée est vérifiée AU FUR ET À MESURE (chunks chargés petit à petit) et s'arrête au premier obstacle
 * (blocs, lave ; pas l'eau ni les créatures). Relâcher (ou plus de mana, ou 60 s) = téléportation juste devant l'obstacle ou au
 * bout de la distance. S'accroupir annule ; un coup reçu après 1 s de charge annule (mana perdu). Pas de repère d'arrivée.
 */
public final class Charges {
    public static final int COULEUR_ENDER = 0xBE6EFF;

    static final class Charge {
        final long debut; Vec3 depart, dir; double verifie = 0, obstacle = Double.MAX_VALUE, distance = 16; boolean annulee;
        Charge(long debut, Vec3 depart, Vec3 dir) { this.debut = debut; this.depart = depart; this.dir = dir; }
    }

    private static final Map<UUID, Charge> CHARGES = new HashMap<>();
    /** Client : id d'entité du lanceur → instant (temps du monde) du début de sa charge. */
    public static final Map<Integer, Long> CLIENT = new ConcurrentHashMap<>();

    public record Paquet(int entite, long debut) implements CustomPacketPayload {
        public static final Type<Paquet> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SurviePotes.MODID, "charge_teleportation"));
        public static final StreamCodec<FriendlyByteBuf, Paquet> CODEC = StreamCodec.of((b, p) -> { b.writeVarInt(p.entite()); b.writeLong(p.debut()); },
                b -> new Paquet(b.readVarInt(), b.readLong()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Client → serveur : la touche de lancement a été relâchée (Iron's ne le signale pas pour ses touches de lancement rapide). */
    public record Relache() implements CustomPacketPayload {
        public static final Type<Relache> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SurviePotes.MODID, "relache_teleportation"));
        public static final StreamCodec<FriendlyByteBuf, Relache> CODEC = StreamCodec.unit(new Relache());
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public static void enregistrer(RegisterPayloadHandlersEvent e) {
        e.registrar("1").playToServer(Relache.TYPE, Relache.CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp && CHARGES.containsKey(sp.getUUID())) Utils.serverSideCancelCast(sp);   // → fin() : téléportation
        }));
        e.registrar("1").playToClient(Paquet.TYPE, Paquet.CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (p.debut() < 0) CLIENT.remove(p.entite()); else CLIENT.put(p.entite(), p.debut());
        }));
    }

    public static void brancher() {
        NeoForge.EVENT_BUS.addListener(Charges::coup);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) arreter(p); });
    }

    static double secondes(ServerPlayer p, Charge c) { return (p.serverLevel().getGameTime() - c.debut) / 20.0; }

    static void commencer(ServerPlayer p) {
        Charge c = new Charge(p.serverLevel().getGameTime(), p.getEyePosition(), p.getLookAngle());
        CHARGES.put(p.getUUID(), c);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, new Paquet(p.getId(), c.debut));
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.PORTAL_TRIGGER, SoundSource.PLAYERS, 0.35F, 1.6F);
    }

    /** Chaque tick de la charge : mana, distance, vérification progressive de la ligne de visée, annulations. */
    static void tick(ServerPlayer p) {
        Charge c = CHARGES.get(p.getUUID());
        if (c == null) { commencer(p); c = CHARGES.get(p.getUUID()); }
        if (p.isShiftKeyDown()) { c.annulee = true; Utils.serverSideCancelCast(p); return; }
        c.depart = p.getEyePosition(); c.dir = p.getLookAngle();         // la visée suit le regard jusqu'au relâchement
        double t = secondes(p, c);
        if (!p.isCreative()) {
            MagicData md = MagicData.getPlayerMagicData(p);
            float cout = (float) ((20 + 4 * t) / 20.0);
            if (md.getMana() < cout) { Utils.serverSideCancelCast(p); return; }   // plus de mana : on part avec la distance atteinte
            md.setMana(md.getMana() - cout);
            if (p.tickCount % 5 == 0) PacketDistributor.sendToPlayer(p, new SyncManaPacket(md));
        }
        c.distance = 16 + 12 * t * p.getAttributeValue(AttributeRegistry.ENDER_SPELL_POWER);
        // la ligne de visée change avec le regard : on la revérifie depuis le début, mais par petits morceaux (≤ 24 blocs par tick)
        if (p.tickCount % 10 == 0) { c.verifie = 0; c.obstacle = Double.MAX_VALUE; }
        double jusqua = Math.min(c.distance, c.verifie + 24);
        if (c.obstacle == Double.MAX_VALUE && jusqua > c.verifie) {
            double o = obstacle(p, c.depart, c.dir, c.verifie, jusqua);
            if (o >= 0) c.obstacle = o; else c.verifie = jusqua;
        }
    }

    /** Distance du premier obstacle entre a et b le long du regard (blocs solides ou lave), ou -1. */
    private static double obstacle(ServerPlayer p, Vec3 depart, Vec3 dir, double a, double b) {
        Vec3 de = depart.add(dir.scale(a)), vers = depart.add(dir.scale(b));
        BlockHitResult hr = p.level().clip(new ClipContext(de, vers, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        double fin = hr.getType() == HitResult.Type.BLOCK ? a + hr.getLocation().distanceTo(de) : b;
        for (double s = a; s < fin; s += 0.5) {
            if (p.level().getFluidState(BlockPos.containing(depart.add(dir.scale(s)))).is(FluidTags.LAVA)) return s;
        }
        return hr.getType() == HitResult.Type.BLOCK ? fin : -1;
    }

    /** Fin de la charge (relâchée, plus de mana, durée max, ou annulée). */
    static void fin(ServerPlayer p) {
        Charge c = CHARGES.remove(p.getUUID());
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, new Paquet(p.getId(), -1));
        if (c == null) return;
        if (c.annulee) {
            p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.5F, 1.4F);
            return;
        }
        // au relâchement : vérification COMPLÈTE dans la direction finale (le regard a pu bouger pendant la charge)
        c.depart = p.getEyePosition(); c.dir = p.getLookAngle();
        double o = obstacle(p, c.depart, c.dir, 0, c.distance);
        double d = (o >= 0 ? o : c.distance) - 0.7;
        if (d < 1) return;
        // place pour le corps : au point visé, on essaie d'abord d'y mettre les yeux, puis on remonte le corps (jusqu'à poser les
        // pieds sur le sol devant le mur) ; si rien ne va, on recule le long du regard. Jamais dans un mur ni dans le sol.
        Vec3 pieds = null;
        for (double recul = 0; recul <= 8 && pieds == null; recul += 0.5) {
            Vec3 point = c.depart.add(c.dir.scale(Math.max(0.5, d - recul)));
            for (double dy = -p.getEyeHeight(); dy <= 1.01 && pieds == null; dy += 0.25) {
                Vec3 essai = point.add(0, dy, 0);
                if (libre(p, essai)) pieds = essai;
            }
        }
        if (pieds == null) return;
        ServerLevel sl = p.serverLevel();
        Vec3 avant = p.position();
        p.stopRiding();
        sl.sendParticles(ParticleTypes.PORTAL, avant.x, avant.y + 1, avant.z, 60, 0.4, 0.8, 0.4, 0.3);
        sl.playSound(null, avant.x, avant.y, avant.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
        p.teleportTo(pieds.x, pieds.y, pieds.z);
        p.resetFallDistance();
        sl.sendParticles(ParticleTypes.REVERSE_PORTAL, pieds.x, pieds.y + 1, pieds.z, 60, 0.4, 0.8, 0.4, 0.1);
        sl.playSound(null, pieds.x, pieds.y, pieds.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.2F);
    }

    private static boolean libre(ServerPlayer p, Vec3 pieds) {
        AABB boite = p.getDimensions(p.getPose()).makeBoundingBox(pieds);
        return p.level().noCollision(p, boite) && !lave(p, boite);
    }

    private static boolean lave(ServerPlayer p, AABB b) {
        return BlockPos.betweenClosedStream(b).anyMatch(bp -> p.level().getFluidState(bp).is(FluidTags.LAVA));
    }

    /** Un coup reçu après 1 s de charge coupe la charge (mana perdu, pas de téléportation). */
    private static void coup(LivingIncomingDamageEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        Charge c = CHARGES.get(p.getUUID());
        if (c == null || secondes(p, c) < 1.0) return;
        c.annulee = true;
        Utils.serverSideCancelCast(p);
    }

    private static void arreter(ServerPlayer p) {
        if (CHARGES.remove(p.getUUID()) != null) PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, new Paquet(p.getId(), -1));
    }

    private Charges() {}
}
