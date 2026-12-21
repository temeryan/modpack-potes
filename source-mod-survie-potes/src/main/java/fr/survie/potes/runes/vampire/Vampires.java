package fr.survie.potes.runes.vampire;

import fr.survie.potes.SurviePotes;
import fr.survie.potes.magie.MagieIrons;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import io.redspace.ironsspellbooks.network.SyncManaPacket;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.joml.Vector3f;

/**
 * Aspect vampirique (sort runique de SANG, créateur 2026-12-21). P = puissance de sang (1,0 sans bonus) — seule elle compte.
 * Tant que l'aspect est actif : vitesse +15 % × P, vol de vie 8 % × P de TOUS les dégâts infligés (corps à corps, sorts,
 * projectiles), sens du sang (toutes les créatures surlignées en rouge à travers les murs, rayon 16 × P, côté client),
 * vision nocturne, immunité à l'Obscurité et à la Cécité. Coût : 16 mana/s × P (16 à 100 %, 24 à 150 %, 32 à 200 %).
 * Relancer le sort l'éteint ; plus de mana : il s'éteint ; recharge 10 s après l'arrêt. Visuel (client) : cercle « Croissant
 * et crocs » dans le dos, iris rouges.
 */
public final class Vampires {
    private static final ResourceLocation VITESSE = ResourceLocation.fromNamespaceAndPath(SurviePotes.MODID, "aspect_vampirique_vitesse");
    private static final UUID TOUS = new UUID(0, 0);
    /** serveur : joueurs actifs → dernier rayon envoyé */
    private static final Map<UUID, Float> ACTIFS = new HashMap<>();
    /** client : joueurs dont l'aspect est actif → rayon du sens du sang (utile seulement pour le joueur local) */
    public static final Map<UUID, Float> CLIENT = new ConcurrentHashMap<>();

    public record Etat(UUID joueur, boolean actif, float rayon) implements CustomPacketPayload {
        public static final Type<Etat> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SurviePotes.MODID, "vampire_etat"));
        public static final StreamCodec<FriendlyByteBuf, Etat> CODEC = StreamCodec.of(
                (b, p) -> { b.writeUUID(p.joueur()); b.writeBoolean(p.actif()); b.writeFloat(p.rayon()); },
                b -> new Etat(b.readUUID(), b.readBoolean(), b.readFloat()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public static void enregistrer(RegisterPayloadHandlersEvent e) {
        e.registrar("1").playToClient(Etat.TYPE, Etat.CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (p.joueur().equals(TOUS)) CLIENT.clear();
            else if (p.actif()) CLIENT.put(p.joueur(), p.rayon());
            else CLIENT.remove(p.joueur());
        }));
    }

    public static void brancher() {
        NeoForge.EVENT_BUS.addListener(Vampires::tick);
        NeoForge.EVENT_BUS.addListener(Vampires::soigner);
        NeoForge.EVENT_BUS.addListener(Vampires::immunite);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) envoyerTout(p); });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) desactiver(p, false); });
        NeoForge.EVENT_BUS.addListener((LivingDeathEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) desactiver(p, false); });
        NeoForge.EVENT_BUS.addListener((ServerStoppingEvent e) -> ACTIFS.clear());
    }

    public static double puissance(LivingEntity p) { return p.getAttributeValue(AttributeRegistry.BLOOD_SPELL_POWER); }
    public static float cout(double ps) { return (float) (16 * ps); }
    public static float vitesse(double ps) { return (float) (0.15 * ps); }
    public static float volDeVie(double ps) { return (float) (0.08 * ps); }
    public static float rayon(double ps) { return (float) (16 * ps); }
    public static boolean actif(ServerPlayer p) { return ACTIFS.containsKey(p.getUUID()); }

    public static void activer(ServerPlayer p) {
        double ps = puissance(p);
        ACTIFS.put(p.getUUID(), rayon(ps));
        p.removeEffect(MobEffects.DARKNESS);
        p.removeEffect(MobEffects.BLINDNESS);
        appliquer(p, ps);
        PacketDistributor.sendToAllPlayers(new Etat(p.getUUID(), true, rayon(ps)));
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.4F, 0.9F);
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS, 0.8F, 0.7F);
    }

    public static void desactiver(ServerPlayer p, boolean recharge) {
        if (ACTIFS.remove(p.getUUID()) == null) return;
        var a = p.getAttribute(Attributes.MOVEMENT_SPEED);
        if (a != null) a.removeModifier(VITESSE);
        MobEffectInstance nv = p.getEffect(MobEffects.NIGHT_VISION);
        if (nv != null && nv.isAmbient() && !nv.isVisible()) p.removeEffect(MobEffects.NIGHT_VISION);   // la nôtre seulement
        PacketDistributor.sendToAllPlayers(new Etat(p.getUUID(), false, 0));
        if (recharge && MagieIrons.SORT_VAMPIRE != null) {
            MagicData md = MagicData.getPlayerMagicData(p);
            md.getPlayerCooldowns().addCooldown(MagieIrons.SORT_VAMPIRE.get(), 10 * 20);
            md.getPlayerCooldowns().syncToPlayer(p);
        }
    }

    private static void appliquer(ServerPlayer p, double ps) {
        var a = p.getAttribute(Attributes.MOVEMENT_SPEED);
        if (a != null) a.addOrUpdateTransientModifier(new AttributeModifier(VITESSE, vitesse(ps), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        MobEffectInstance nv = p.getEffect(MobEffects.NIGHT_VISION);
        if (nv == null || (nv.isAmbient() && !nv.isVisible() && nv.getDuration() < 300))
            p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 420, 0, true, false, false));
    }

    private static void envoyerTout(ServerPlayer p) {
        PacketDistributor.sendToPlayer(p, new Etat(TOUS, false, 0));
        MinecraftServer srv = p.getServer();
        if (srv == null) return;
        for (var e : ACTIFS.entrySet()) PacketDistributor.sendToPlayer(p, new Etat(e.getKey(), true, e.getValue()));
    }

    private static void tick(ServerTickEvent.Post e) {
        if (ACTIFS.isEmpty() || e.getServer().getTickCount() % 20 != 0) return;
        MinecraftServer srv = e.getServer();
        java.util.List<ServerPlayer> aFermer = new java.util.ArrayList<>();
        for (Iterator<Map.Entry<UUID, Float>> it = ACTIFS.entrySet().iterator(); it.hasNext(); ) {
            var en = it.next();
            ServerPlayer p = srv.getPlayerList().getPlayer(en.getKey());
            if (p == null) { it.remove(); continue; }
            double ps = puissance(p);
            if (!p.isCreative()) {
                MagicData md = MagicData.getPlayerMagicData(p);
                float c = cout(ps);
                if (md.getMana() < c) {
                    p.displayClientMessage(Component.translatable("survie_potes.vampire.plus_de_mana").withStyle(ChatFormatting.DARK_RED), true);
                    aFermer.add(p); continue;
                }
                md.setMana(md.getMana() - c);
                PacketDistributor.sendToPlayer(p, new SyncManaPacket(md));
            }
            appliquer(p, ps);
            float r = rayon(ps);
            if (Math.abs(r - en.getValue()) > 0.01F) { en.setValue(r); PacketDistributor.sendToAllPlayers(new Etat(p.getUUID(), true, r)); }
        }
        for (ServerPlayer p : aFermer) desactiver(p, true);
    }

    /** Vol de vie : tous les dégâts que le vampire inflige (corps à corps, sorts, projectiles). */
    private static void soigner(LivingDamageEvent.Post e) {
        if (ACTIFS.isEmpty() || !(e.getSource().getEntity() instanceof ServerPlayer p) || e.getEntity() == p || !ACTIFS.containsKey(p.getUUID())) return;
        float soin = e.getNewDamage() * volDeVie(puissance(p));
        if (soin <= 0 || p.getHealth() >= p.getMaxHealth()) return;
        p.heal(soin);
        if (p.level() instanceof ServerLevel sl) {
            LivingEntity c = e.getEntity();
            sl.sendParticles(new DustParticleOptions(new Vector3f(0.75F, 0.05F, 0.1F), 1.0F), c.getX(), c.getY() + c.getBbHeight() * 0.6, c.getZ(), 6, 0.25, 0.3, 0.25, 0.02);
        }
    }

    /** Immunité à l'Obscurité (Warden, sculk) et à la Cécité. */
    private static void immunite(MobEffectEvent.Applicable e) {
        if (ACTIFS.isEmpty() || !(e.getEntity() instanceof ServerPlayer p) || !ACTIFS.containsKey(p.getUUID())) return;
        var eff = e.getEffectInstance().getEffect();
        if (eff.equals(MobEffects.DARKNESS) || eff.equals(MobEffects.BLINDNESS)) e.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
    }

    private Vampires() {}
}
