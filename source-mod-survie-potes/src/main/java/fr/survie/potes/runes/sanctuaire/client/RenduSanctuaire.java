package fr.survie.potes.runes.sanctuaire.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import fr.survie.potes.SurviePotes;
import fr.survie.potes.runes.Runes;
import fr.survie.potes.runes.sanctuaire.SanctuaireData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;

/**
 * CLIENT : dessine le cercle du Sanctuaire céleste (modèle C4 « Constellation », 3 couches qui tournent en sens opposés et
 * respirent) à plat sur le sol, comme Aquamirae dessine le Briseur de navires : rendu direct dans le monde, cercle découpé en
 * tuiles dont seules celles dans le champ de vision sont tracées → visible de loin quelle que soit sa taille.
 * + de temps en temps, des symboles de runes (particules couleur de l'école) apparaissent et disparaissent en respirant dans la zone.
 */
public final class RenduSanctuaire {
    private static final ResourceLocation[] COUCHES = {tex("exterieur"), tex("milieu"), tex("centre")};
    private static final float[] VITESSES = {0.05F, -0.10F, 0.15F};    // degrés par tick (sens opposés), lent
    private static final int TUILES = 8;

    private static ResourceLocation tex(String n) { return ResourceLocation.fromNamespaceAndPath(SurviePotes.MODID, "textures/misc/sanctuaire_" + n + ".png"); }

    public static void brancher() {
        NeoForge.EVENT_BUS.addListener(RenduSanctuaire::rendu);
        NeoForge.EVENT_BUS.addListener(RenduSanctuaire::particules);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut e) -> SanctuaireData.CLIENT.clear());
    }

    private static void rendu(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || SanctuaireData.CLIENT.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Vec3 cam = e.getCamera().getPosition();
        Frustum fr = e.getFrustum();
        PoseStack ps = e.getPoseStack();
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        float t = mc.level.getGameTime() + e.getPartialTick().getGameTimeDeltaPartialTick(false);
        float souffle = 0.78F + 0.22F * Mth.sin(t * (float) (2 * Math.PI) / 64F);
        for (SanctuaireData.Zone z : SanctuaireData.CLIENT.values()) {
            int r = (z.couleur() >> 16) & 255, g = (z.couleur() >> 8) & 255, b = z.couleur() & 255;
            int a = (int) (255 * souffle);
            ps.pushPose();
            ps.translate(z.x() - cam.x, z.y() - cam.y, z.z() - cam.z);
            for (int c = 0; c < 3; c++) {
                VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucentEmissive(COUCHES[c]));
                float ang = (float) Math.toRadians(t * VITESSES[c]);
                float cos = Mth.cos(ang), sin = Mth.sin(ang), R = z.rayon(), h = 0.03F + 0.01F * c;
                Matrix4f m = ps.last().pose();
                for (int i = 0; i < TUILES; i++) {
                    for (int j = 0; j < TUILES; j++) {
                        float u0 = i / (float) TUILES, u1 = (i + 1) / (float) TUILES, v0 = j / (float) TUILES, v1 = (j + 1) / (float) TUILES;
                        // centre de la tuile dans le monde : on ne trace que les tuiles visibles
                        float cu = (u0 + u1) - 1, cv = (v0 + v1) - 1;
                        double wx = z.x() + (cu * cos - cv * sin) * R, wz = z.z() + (cu * sin + cv * cos) * R, demi = R / TUILES * 1.5;
                        if (!fr.isVisible(new AABB(wx - demi, z.y() - 0.5, wz - demi, wx + demi, z.y() + 0.5, wz + demi))) continue;
                        float[][] coins = {{u0, v0}, {u0, v1}, {u1, v1}, {u1, v0}};
                        for (int k = 0; k < 4; k++) sommet(vc, m, ps, coins[k], R, cos, sin, h, r, g, b, a);
                        for (int k = 3; k >= 0; k--) sommet(vc, m, ps, coins[k], R, cos, sin, h, r, g, b, a);
                    }
                }
            }
            ps.popPose();
        }
        for (ResourceLocation c : COUCHES) buf.endBatch(RenderType.entityTranslucentEmissive(c));
    }

    private static void sommet(VertexConsumer vc, Matrix4f m, PoseStack ps, float[] uv, float R, float cos, float sin, float h, int r, int g, int b, int a) {
        float lx = (uv[0] * 2 - 1) * R, lz = (uv[1] * 2 - 1) * R;
        vc.addVertex(m, lx * cos - lz * sin, h, lx * sin + lz * cos).setColor(r, g, b, a).setUv(uv[0], uv[1])
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(ps.last(), 0, 1, 0);
    }

    /** Symboles de runes qui apparaissent et disparaissent dans la zone (environ 1 par seconde pour 5 blocs de rayon). */
    private static void particules(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.isPaused() || SanctuaireData.CLIENT.isEmpty()) return;
        RandomSource rnd = mc.level.random;
        for (SanctuaireData.Zone z : SanctuaireData.CLIENT.values()) {
            if (mc.player.distanceToSqr(z.x(), mc.player.getY(), z.z()) > (z.rayon() + 64) * (z.rayon() + 64)) continue;
            float n = z.rayon() / 100F;
            while (n > 0) {
                if (rnd.nextFloat() < n) {
                    double a = rnd.nextDouble() * Math.PI * 2, d = Math.sqrt(rnd.nextDouble()) * z.rayon();
                    double y = z.y() + 0.6 + rnd.nextDouble() * Math.min(z.hauteur() * 0.5, 12);
                    mc.level.addParticle(Runes.PARTICULE_RUNE.get(), z.x() + Math.cos(a) * d, y, z.z() + Math.sin(a) * d,
                            ((z.couleur() >> 16) & 255) / 255.0, ((z.couleur() >> 8) & 255) / 255.0, (z.couleur() & 255) / 255.0);
                }
                n -= 1;
            }
        }
    }

    private RenduSanctuaire() {}
}
