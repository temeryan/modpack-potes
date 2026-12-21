package fr.survie.potes.runes.vampire.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import fr.survie.potes.SurviePotes;
import fr.survie.potes.runes.vampire.Vampires;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;

/**
 * CLIENT : Aspect vampirique. Cercle « Croissant et crocs » (3 couches, sens opposés) vertical dans le DOS de chaque joueur dont
 * l'aspect est actif (suit la rotation du corps, invisible en vue 1re personne), qui bat comme un cœur (plus vite blessé) ;
 * iris rouges sur le visage (couche ajoutée au rendu du joueur) ; sens du sang : {@link #sens} (mixins sur le contour lumineux).
 */
public final class RenduVampires {
    private static final ResourceLocation[] COUCHES = new ResourceLocation[3];
    static { for (int i = 0; i < 3; i++) COUCHES[i] = ResourceLocation.fromNamespaceAndPath(SurviePotes.MODID, "textures/misc/vampire_" + (i + 1) + ".png"); }
    private static final ResourceLocation BLANC = ResourceLocation.fromNamespaceAndPath(SurviePotes.MODID, "textures/misc/blanc.png");
    private static final float[] VITESSES = {6F, -10F, 14F};     // degrés par seconde
    private static final float RAYON = 0.8F;                     // 1,6 bloc de diamètre
    public static final int ROUGE = 0xC8202D;

    public static void brancher(IEventBus bus) {
        NeoForge.EVENT_BUS.addListener(RenduVampires::rendu);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> Vampires.CLIENT.clear());
        bus.addListener(RenduVampires::couches);
    }

    /** Sens du sang : cette créature doit-elle être surlignée pour le joueur local ? (toutes les créatures, pas les joueurs) */
    public static boolean sens(Entity e) {
        if (Vampires.CLIENT.isEmpty() || !(e instanceof Mob) || !e.isAlive()) return false;
        Player moi = Minecraft.getInstance().player;
        if (moi == null) return false;
        Float r = Vampires.CLIENT.get(moi.getUUID());
        return r != null && e.distanceToSqr(moi) <= r * r;
    }

    private static void rendu(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || Vampires.CLIENT.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float pt = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 cam = e.getCamera().getPosition();
        PoseStack ps = e.getPoseStack();
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        float t = (mc.level.getGameTime() + pt) / 20F;
        for (Player p : mc.level.players()) {
            if (!Vampires.CLIENT.containsKey(p.getUUID()) || p.isInvisible() || p.isSpectator()) continue;
            if (p == mc.player && mc.options.getCameraType().isFirstPerson()) continue;
            double x = Mth.lerp(pt, p.xo, p.getX()), y = Mth.lerp(pt, p.yo, p.getY()), z = Mth.lerp(pt, p.zo, p.getZ());
            float yaw = Mth.rotLerp(pt, p.yBodyRotO, p.yBodyRot) * Mth.DEG_TO_RAD;
            float fx = -Mth.sin(yaw), fz = Mth.cos(yaw);                       // devant le joueur
            double h = p.isCrouching() ? 1.05 : 1.32;
            double cx = x - fx * 0.38, cy = y + h, cz = z - fz * 0.38;          // derrière les omoplates
            float vie = p.getHealth() / Math.max(1, p.getMaxHealth());
            float rythme = 1.0F + (1 - vie) * 1.5F;                            // battements par seconde
            float phase = (t * rythme) % 1F;
            float battement = (float) Math.exp(-phase * 9) + 0.6F * (float) Math.exp(-Math.max(0, phase - 0.18F) * 9) * (phase > 0.18F ? 1 : 0);
            int a = (int) (150 + 90 * Math.min(1, battement));
            ps.pushPose();
            ps.translate(cx - cam.x, cy - cam.y, cz - cam.z);
            Matrix4f m = ps.last().pose();
            for (int l = 0; l < 3; l++) {
                VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucentEmissive(COUCHES[l]));
                float ang = t * VITESSES[l] * Mth.DEG_TO_RAD, co = Mth.cos(ang), si = Mth.sin(ang);
                float d = -0.012F * l;                                           // couches légèrement décalées vers l'arrière
                float[][] q = {{-1, -1, 0, 1}, {-1, 1, 0, 0}, {1, 1, 1, 0}, {1, -1, 1, 1}};
                for (int s = 0; s < 4; s++) sommet(vc, m, ps, q[s], co, si, fx, fz, d, a);
                for (int s = 3; s >= 0; s--) sommet(vc, m, ps, q[s], co, si, fx, fz, d, a);
            }
            ps.popPose();
        }
        for (ResourceLocation c : COUCHES) buf.endBatch(RenderType.entityTranslucentEmissive(c));
    }

    /** (u, v) dans [-1, 1] sur le plan du cercle : axe « droite » du joueur et axe vertical, tournés de l'angle de la couche. */
    private static void sommet(VertexConsumer vc, Matrix4f m, PoseStack ps, float[] q, float co, float si, float fx, float fz, float d, int a) {
        float u = (q[0] * co - q[1] * si) * RAYON, v = (q[0] * si + q[1] * co) * RAYON;
        float rx = fz, rz = -fx;                                               // droite (perpendiculaire horizontale)
        vc.addVertex(m, rx * u + fx * d, v, rz * u + fz * d).setColor(205, 30, 45, a).setUv(q[2], q[3])
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(ps.last(), -fx, 0, -fz);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void couches(EntityRenderersEvent.AddLayers e) {
        for (PlayerSkin.Model modele : e.getSkins()) {
            if (e.getSkin(modele) instanceof PlayerRenderer r) r.addLayer(new Yeux(r));
        }
    }

    /** Iris rouges (2 pixels du visage, comme le modèle E1), seulement quand l'aspect est actif. */
    private static final class Yeux extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
        Yeux(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) { super(parent); }

        @Override
        public void render(PoseStack ps, MultiBufferSource buf, int lumiere, AbstractClientPlayer p, float a1, float a2, float pt, float a3, float a4, float a5) {
            if (!Vampires.CLIENT.containsKey(p.getUUID()) || p.isInvisible()) return;
            ps.pushPose();
            getParentModel().head.translateAndRotate(ps);
            VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucentEmissive(BLANC));
            Matrix4f m = ps.last().pose();
            float z = -4.02F / 16F, y0 = -4F / 16F, y1 = -3F / 16F;
            for (float[] x : new float[][]{{-2F / 16F, -1F / 16F}, {1F / 16F, 2F / 16F}}) {
                float[][] c = {{x[0], y0}, {x[0], y1}, {x[1], y1}, {x[1], y0}};
                for (float[] s : c) vc.addVertex(m, s[0], s[1], z).setColor(190, 15, 30, 255).setUv(0, 0)
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(ps.last(), 0, 0, -1);
            }
            ps.popPose();
        }
    }

    private RenduVampires() {}
}
