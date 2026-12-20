package fr.survie.potes.runes.ygg;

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
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Jardin d'Ygg (créateur 2026-12-20) : immense cercle suspendu au-dessus de la base. P = puissance de nature (1,0 sans bonus) :
 * rayon 32 × P (sans plafond), cercle à 40 + rayon blocs au-dessus du point de lancement (≤ Y 318), pousse des plantes ×(1,5 + 0,5 P),
 * entretien 4 × (rayon / 32)² mana/s payé par le lanceur seul, tant qu'il est connecté, où qu'il soit.
 * Sous le cercle (toute la hauteur) : aucun monstre hostile n'apparaît naturellement (cages à monstres intactes), pousse accélérée,
 * régénération légère (½ cœur / 10 s, 1 saturation / 20 s), aucun dégât de chute, laine qui repousse plus vite et animaux
 * plus fertiles (délai entre deux reproductions plus court) : ×(1 + 0,25 P). Un cercle par joueur, effets non cumulés.
 */
public final class Jardins {
    public static final int COULEUR = 0x96F082;
    public record Zone(int id, double x, double y, double z, float rayon, double hCercle) {}

    private static final class J { final Zone z; final UUID lanceur; final ResourceKey<Level> dim; final float pousse, elevage;
        J(Zone z, UUID l, ResourceKey<Level> d, float pousse, float elevage) { this.z = z; lanceur = l; dim = d; this.pousse = pousse; this.elevage = elevage; } }

    private static final Map<UUID, J> JARDINS = new HashMap<>();
    public static final Map<Integer, Zone> CLIENT = new ConcurrentHashMap<>();
    private static int prochainId = 1;

    public record Ajout(Zone zone) implements CustomPacketPayload {
        public static final Type<Ajout> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SurviePotes.MODID, "ygg_ajout"));
        public static final StreamCodec<FriendlyByteBuf, Ajout> CODEC = StreamCodec.of((b, p) -> { Zone z = p.zone();
                b.writeVarInt(z.id()); b.writeDouble(z.x()); b.writeDouble(z.y()); b.writeDouble(z.z()); b.writeFloat(z.rayon()); b.writeDouble(z.hCercle()); },
                b -> new Ajout(new Zone(b.readVarInt(), b.readDouble(), b.readDouble(), b.readDouble(), b.readFloat(), b.readDouble())));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
    public record Retrait(int id) implements CustomPacketPayload {
        public static final Type<Retrait> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SurviePotes.MODID, "ygg_retrait"));
        public static final StreamCodec<FriendlyByteBuf, Retrait> CODEC = StreamCodec.of((b, p) -> b.writeVarInt(p.id()), b -> new Retrait(b.readVarInt()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public static void enregistrer(RegisterPayloadHandlersEvent e) {
        var r = e.registrar("1");
        r.playToClient(Ajout.TYPE, Ajout.CODEC, (p, ctx) -> ctx.enqueueWork(() -> CLIENT.put(p.zone().id(), p.zone())));
        r.playToClient(Retrait.TYPE, Retrait.CODEC, (p, ctx) -> ctx.enqueueWork(() -> { if (p.id() < 0) CLIENT.clear(); else CLIENT.remove(p.id()); }));
    }

    public static void brancher() {
        NeoForge.EVENT_BUS.addListener(Jardins::tick);
        NeoForge.EVENT_BUS.addListener(Jardins::apparition);
        NeoForge.EVENT_BUS.addListener(Jardins::chute);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) envoyer(p); });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) envoyer(p); });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) fermer(p, false); });
        NeoForge.EVENT_BUS.addListener((ServerStoppingEvent e) -> JARDINS.clear());
    }

    public static double puissance(ServerPlayer p) { return p.getAttributeValue(AttributeRegistry.NATURE_SPELL_POWER); }
    public static float rayon(double pnat) { return (float) (32 * pnat); }
    public static float pousse(double pnat) { return (float) (1.5 + 0.5 * pnat); }
    /** laine et fertilité : +0,25 par tranche de 100 % de puissance de nature (créateur 2026-12-20) */
    public static float elevage(double pnat) { return (float) (1 + 0.25 * pnat); }
    public static float entretien(float rayon) { return 4f * (rayon / 32f) * (rayon / 32f); }
    public static boolean actif(ServerPlayer p) { return JARDINS.containsKey(p.getUUID()); }

    public static void ouvrir(ServerPlayer p) {
        fermer(p, false);
        double pn = puissance(p); float r = rayon(pn);
        double h = Math.min(p.level().getMaxBuildHeight() - 2, p.getY() + 40 + r);
        Zone z = new Zone(prochainId++, p.getX(), p.getY(), p.getZ(), r, h);
        JARDINS.put(p.getUUID(), new J(z, p.getUUID(), p.level().dimension(), pousse(pn), elevage(pn)));
        PacketDistributor.sendToPlayersInDimension(p.serverLevel(), new Ajout(z));
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.2F, 0.7F);
    }

    public static void fermer(ServerPlayer p, boolean recharge) {
        J j = JARDINS.remove(p.getUUID());
        if (j == null) return;
        MinecraftServer srv = p.getServer();
        if (srv != null && srv.getLevel(j.dim) != null) PacketDistributor.sendToPlayersInDimension(srv.getLevel(j.dim), new Retrait(j.z.id()));
        if (recharge && MagieIrons.SORT_YGG != null) {
            MagicData md = MagicData.getPlayerMagicData(p);
            md.getPlayerCooldowns().addCooldown(MagieIrons.SORT_YGG.get(), 10 * 20);
            md.getPlayerCooldowns().syncToPlayer(p);
        }
    }

    private static void envoyer(ServerPlayer p) {
        PacketDistributor.sendToPlayer(p, new Retrait(-1));
        for (J j : JARDINS.values()) if (j.dim == p.level().dimension()) PacketDistributor.sendToPlayer(p, new Ajout(j.z));
    }

    /** Le jardin (le plus généreux) qui couvre ce point, ou null. */
    private static J sous(Level lvl, double x, double z) {
        J meilleur = null;
        for (J j : JARDINS.values()) {
            if (j.dim != lvl.dimension()) continue;
            double dx = x - j.z.x(), dz = z - j.z.z();
            if (dx * dx + dz * dz <= j.z.rayon() * j.z.rayon() && (meilleur == null || j.pousse > meilleur.pousse)) meilleur = j;
        }
        return meilleur;
    }

    private static void apparition(FinalizeSpawnEvent e) {
        if (!(e.getEntity() instanceof Enemy) || JARDINS.isEmpty()) return;
        MobSpawnType t = e.getSpawnType();
        if (t == MobSpawnType.SPAWNER || t == MobSpawnType.TRIAL_SPAWNER || t == MobSpawnType.SPAWN_EGG || t == MobSpawnType.COMMAND
                || t == MobSpawnType.MOB_SUMMONED || t == MobSpawnType.BUCKET || t == MobSpawnType.CONVERSION || t == MobSpawnType.BREEDING) return;
        if (sous(e.getEntity().level(), e.getX(), e.getZ()) != null) e.setSpawnCancelled(true);
    }

    private static void chute(LivingFallEvent e) {
        if (!JARDINS.isEmpty() && sous(e.getEntity().level(), e.getEntity().getX(), e.getEntity().getZ()) != null) e.setDamageMultiplier(0);
    }

    private static boolean plante(BlockState s) {
        var b = s.getBlock();
        return s.isRandomlyTicking() && (b instanceof BonemealableBlock || b instanceof SugarCaneBlock || b instanceof CactusBlock
                || b instanceof BambooStalkBlock || b instanceof NetherWartBlock || b instanceof CocoaBlock);
    }

    private static void tick(ServerTickEvent.Post e) {
        if (JARDINS.isEmpty()) return;
        MinecraftServer srv = e.getServer();
        int t = srv.getTickCount();
        java.util.List<ServerPlayer> aFermer = new java.util.ArrayList<>();
        Iterator<J> it = JARDINS.values().iterator();
        while (it.hasNext()) {
            J j = it.next();
            ServerPlayer p = srv.getPlayerList().getPlayer(j.lanceur);
            if (p == null) { it.remove(); continue; }
            if (t % 20 == 0 && !p.isCreative()) {
                MagicData md = MagicData.getPlayerMagicData(p);
                float cout = entretien(j.z.rayon());
                if (md.getMana() < cout) {
                    p.displayClientMessage(Component.translatable("survie_potes.ygg.plus_de_mana").withStyle(ChatFormatting.GREEN), true);
                    aFermer.add(p); continue;
                }
                md.setMana(md.getMana() - cout);
                PacketDistributor.sendToPlayer(p, new SyncManaPacket(md));
            }
            ServerLevel lvl = srv.getLevel(j.dim);
            if (lvl != null) { pousser(lvl, j); if (t % 20 == 0) elever(lvl, j); }
        }
        for (ServerPlayer p : aFermer) fermer(p, true);
        // régénération légère des joueurs sous un cercle
        if (t % 200 == 0 || t % 400 == 0) {
            for (ServerPlayer j : srv.getPlayerList().getPlayers()) {
                if (j.isSpectator() || sous(j.level(), j.getX(), j.getZ()) == null) continue;
                if (t % 200 == 0 && j.getHealth() < j.getMaxHealth()) j.heal(1.0F);
                if (t % 400 == 0) j.getFoodData().setSaturation(Math.min(j.getFoodData().getFoodLevel(), j.getFoodData().getSaturationLevel() + 1.0F));
            }
        }
    }

    /** Pousse accélérée : en plus des ticks aléatoires normaux, (pousse − 1) × randomTickSpeed ticks par section, plantes seulement. */
    private static void pousser(ServerLevel lvl, J j) {
        int vitesse = lvl.getGameRules().getInt(net.minecraft.world.level.GameRules.RULE_RANDOMTICKING);
        double extra = (j.pousse - 1) * vitesse;
        if (extra <= 0) return;
        RandomSource rnd = lvl.random;
        int r = (int) Math.ceil(j.z.rayon());
        int cx0 = ((int) Math.floor(j.z.x()) - r) >> 4, cx1 = ((int) Math.floor(j.z.x()) + r) >> 4;
        int cz0 = ((int) Math.floor(j.z.z()) - r) >> 4, cz1 = ((int) Math.floor(j.z.z()) + r) >> 4;
        for (int cx = cx0; cx <= cx1; cx++) {
            for (int cz = cz0; cz <= cz1; cz++) {
                LevelChunk ch = lvl.getChunkSource().getChunkNow(cx, cz);
                if (ch == null) continue;
                LevelChunkSection[] sections = ch.getSections();
                for (int si = 0; si < sections.length; si++) {
                    LevelChunkSection sec = sections[si];
                    if (sec.hasOnlyAir() || !sec.isRandomlyTicking()) continue;
                    int n = (int) extra + (rnd.nextDouble() < extra - (int) extra ? 1 : 0);
                    int baseY = lvl.getSectionYFromSectionIndex(si) << 4;
                    for (int k = 0; k < n; k++) {
                        int x = rnd.nextInt(16), y = rnd.nextInt(16), z = rnd.nextInt(16);
                        BlockState s = sec.getBlockState(x, y, z);
                        if (!plante(s)) continue;
                        BlockPos pos = new BlockPos((cx << 4) + x, baseY + y, (cz << 4) + z);
                        double dx = pos.getX() + 0.5 - j.z.x(), dz = pos.getZ() + 0.5 - j.z.z();
                        if (dx * dx + dz * dz > j.z.rayon() * j.z.rayon()) continue;
                        s.randomTick(lvl, pos, rnd);
                    }
                }
            }
        }
    }

    /**
     * Toutes les secondes : un mouton tondu sous le cercle a une chance en plus de retrouver sa laine (il « broute » plus souvent :
     * vanilla ≈ 1 chance sur 1000 par tick pour un adulte) ; le délai d'un animal entre deux reproductions descend plus vite.
     */
    private static void elever(ServerLevel lvl, J j) {
        double r = j.z.rayon(), bonus = j.elevage - 1;
        if (bonus <= 0) return;
        var boite = new net.minecraft.world.phys.AABB(j.z.x() - r, lvl.getMinBuildHeight(), j.z.z() - r, j.z.x() + r, lvl.getMaxBuildHeight(), j.z.z() + r);
        for (var a : lvl.getEntitiesOfClass(net.minecraft.world.entity.animal.Animal.class, boite)) {
            double dx = a.getX() - j.z.x(), dz = a.getZ() - j.z.z();
            if (dx * dx + dz * dz > r * r) continue;
            if (a instanceof net.minecraft.world.entity.animal.Sheep m && m.isSheared() && !m.isBaby() && lvl.random.nextDouble() < bonus * 20 / 1000.0) m.ate();
            if (a.getAge() > 0) a.setAge(Math.max(0, a.getAge() - (int) Math.round(bonus * 20)));
        }
    }

    private Jardins() {}
}
