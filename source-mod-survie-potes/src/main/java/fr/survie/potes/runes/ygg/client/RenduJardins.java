package fr.survie.potes.runes.ygg.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import fr.survie.potes.SurviePotes;
import fr.survie.potes.runes.Runes;
import fr.survie.potes.runes.ygg.Jardins;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;

/**
 * CLIENT : le cercle du Jardin d'Ygg (Astrolabe B + cœur « Fleur de vie »), 5 couches qui tournent chacune à sa vitesse et
 * dans son sens, or et vert, suspendu dans le ciel. Toujours visible de loin : au-delà de la distance d'affichage, il est
 * dessiné plus près et plus petit dans la même proportion (comme le soleil) → même taille à l'écran, jamais coupé.
 * Sous le cercle, des symboles de runes verts apparaissent de temps en temps autour du joueur.
 */
public final class RenduJardins {
    private static final ResourceLocation[] COUCHES = new ResourceLocation[5];
    static { for (int i = 0; i < 5; i++) COUCHES[i] = ResourceLocation.fromNamespaceAndPath(SurviePotes.MODID, "textures/misc/ygg_" + (i + 1) + ".png"); }
    private static final int[][] COULEURS = {{240, 214, 130}, {150, 240, 130}, {240, 214, 130}, {150, 240, 130}, {225, 255, 200}};
    private static final float[] VITESSES = {0.03F, -0.05F, 0.07F, -0.10F, 0.02F};   // degrés par tick
    private static final int TUILES = 8;
    private static final RenderType[] TYPES = new RenderType[5];
    static { for (int i = 0; i < 5; i++) TYPES[i] = Types.emissifProfond(COUCHES[i]); }

    /**
     * Comme entityTranslucentEmissive, mais qui ÉCRIT LA PROFONDEUR : sans elle, les nuages des shaders (Complementary, dessinés
     * après coup selon la profondeur) passaient par-dessus le cercle (créateur 2026-12-20).
     */
    private static final class Types extends RenderType {
        private Types() { super("", null, null, 0, false, false, null, null); }

        static RenderType emissifProfond(ResourceLocation tex) {
            return create(SurviePotes.MODID + "_ygg_emissif", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, true, true,
                    CompositeState.builder()
                            .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_EMISSIVE_SHADER)
                            .setTextureState(new TextureStateShard(tex, false, false))
                            .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                            .setCullState(NO_CULL)
                            .setWriteMaskState(COLOR_DEPTH_WRITE)
                            .setOverlayState(OVERLAY)
                            .createCompositeState(false));
        }
    }

    public static void brancher() {
        NeoForge.EVENT_BUS.addListener(RenduJardins::rendu);
        NeoForge.EVENT_BUS.addListener(RenduJardins::particules);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut e) -> Jardins.CLIENT.clear());
    }

    private static void rendu(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || Jardins.CLIENT.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Vec3 cam = e.getCamera().getPosition();
        Frustum fr = e.getFrustum();
        PoseStack ps = e.getPoseStack();
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        float t = mc.level.getGameTime() + e.getPartialTick().getGameTimeDeltaPartialTick(false);
        float souffle = 0.82F + 0.18F * Mth.sin(t * (float) (2 * Math.PI) / 120F);
        double maxD = mc.options.getEffectiveRenderDistance() * 16 * 0.8;
        for (Jardins.Zone z : Jardins.CLIENT.values()) {
            Vec3 c = new Vec3(z.x(), z.hCercle(), z.z());
            double dist = c.distanceTo(cam), k = dist > maxD ? maxD / dist : 1.0;
            // toujours SOUS les nuages : s'il est plus haut qu'eux, on le dessine plus près et plus petit (même taille à l'écran)
            double sousNuages = mc.level.effects().getCloudHeight() - 12;
            if (!Double.isNaN(sousNuages) && cam.y < sousNuages && cam.y + (c.y - cam.y) * k > sousNuages)
                k = (sousNuages - cam.y) / (c.y - cam.y);
            Vec3 cv = cam.add(c.subtract(cam).scale(k));                  // centre (rapproché si trop loin)
            float R = (float) (z.rayon() * k);
            ps.pushPose();
            ps.translate(cv.x - cam.x, cv.y - cam.y, cv.z - cam.z);
            Matrix4f m = ps.last().pose();
            for (int l = 0; l < 5; l++) {
                VertexConsumer vc = buf.getBuffer(TYPES[l]);
                float ang = (float) Math.toRadians(t * VITESSES[l]), co = Mth.cos(ang), si = Mth.sin(ang);
                int[] col = COULEURS[l]; int a = (int) (215 * souffle);
                float h = -0.02F * l;
                for (int i = 0; i < TUILES; i++) for (int j = 0; j < TUILES; j++) {
                    float u0 = i / (float) TUILES, u1 = (i + 1) / (float) TUILES, v0 = j / (float) TUILES, v1 = (j + 1) / (float) TUILES;
                    float cu = (u0 + u1) - 1, cvv = (v0 + v1) - 1;
                    double wx = cv.x + (cu * co - cvv * si) * R, wz = cv.z + (cu * si + cvv * co) * R, demi = R / TUILES * 1.5;
                    if (!fr.isVisible(new AABB(wx - demi, cv.y - 1, wz - demi, wx + demi, cv.y + 1, wz + demi))) continue;
                    float[][] q = {{u0, v0}, {u0, v1}, {u1, v1}, {u1, v0}};
                    for (int s = 0; s < 4; s++) sommet(vc, m, ps, q[s], R, co, si, h, col, a);
                    for (int s = 3; s >= 0; s--) sommet(vc, m, ps, q[s], R, co, si, h, col, a);
                }
            }
            ps.popPose();
        }
        for (RenderType rt : TYPES) buf.endBatch(rt);
    }

    private static void sommet(VertexConsumer vc, Matrix4f m, PoseStack ps, float[] uv, float R, float co, float si, float h, int[] c, int a) {
        float lx = (uv[0] * 2 - 1) * R, lz = (uv[1] * 2 - 1) * R;
        vc.addVertex(m, lx * co - lz * si, h, lx * si + lz * co).setColor(c[0], c[1], c[2], a).setUv(uv[0], uv[1])
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(ps.last(), 0, -1, 0);
    }

    /** Symboles de runes verts qui apparaissent de temps en temps autour du joueur, sous un cercle. */
    private static void particules(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.isPaused() || Jardins.CLIENT.isEmpty()) return;
        var r = mc.level.random;
        for (Jardins.Zone z : Jardins.CLIENT.values()) {
            double dx = mc.player.getX() - z.x(), dz = mc.player.getZ() - z.z();
            if (dx * dx + dz * dz > z.rayon() * z.rayon() || r.nextFloat() > 0.2F) continue;
            mc.level.addParticle(Runes.PARTICULE_RUNE.get(), mc.player.getX() + (r.nextDouble() - 0.5) * 16, mc.player.getY() + 1 + r.nextDouble() * 6,
                    mc.player.getZ() + (r.nextDouble() - 0.5) * 16, 150 / 255.0, 240 / 255.0, 130 / 255.0);
            break;
        }
    }

    private RenduJardins() {}
}
