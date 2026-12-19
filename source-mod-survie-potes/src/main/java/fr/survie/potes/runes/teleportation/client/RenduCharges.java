package fr.survie.potes.runes.teleportation.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import fr.survie.potes.SurviePotes;
import fr.survie.potes.runes.Runes;
import fr.survie.potes.runes.teleportation.Charges;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;

/**
 * CLIENT : les deux cercles de charge de la Téléportation runique, dressés face au regard du lanceur et centrés sur lui.
 * Proche = T6 « Hexagones » (les 6 runes), lointain = M4c « Double spirale » (viseur : son milieu = le point visé).
 * Pendant la charge, ils s'éloignent un peu, tournent de plus en plus vite (couches en sens opposés) et respirent ;
 * des symboles de runes violets apparaissent autour.
 */
public final class RenduCharges {
    private static final ResourceLocation[] PROCHE = {tex("proche_ext"), tex("proche_int")}, LOIN = {tex("loin_ext"), tex("loin_int")};

    private static ResourceLocation tex(String n) { return ResourceLocation.fromNamespaceAndPath(SurviePotes.MODID, "textures/misc/teleportation_" + n + ".png"); }

    public static void brancher() {
        NeoForge.EVENT_BUS.addListener(RenduCharges::rendu);
        NeoForge.EVENT_BUS.addListener(RenduCharges::particules);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut e) -> Charges.CLIENT.clear());
    }

    private static void rendu(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || Charges.CLIENT.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float pt = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        float temps = mc.level.getGameTime() + pt;
        Vec3 cam = e.getCamera().getPosition();
        PoseStack ps = e.getPoseStack();
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        int r = (Charges.COULEUR_ENDER >> 16) & 255, g = (Charges.COULEUR_ENDER >> 8) & 255, b = Charges.COULEUR_ENDER & 255;
        for (var en : Charges.CLIENT.entrySet()) {
            Entity ent = mc.level.getEntity(en.getKey());
            if (ent == null) continue;
            float t = Math.max(0, (temps - en.getValue()) / 20F);          // secondes de charge
            float eloigne = 1 - (float) Math.exp(-t / 8.0);                 // s'éloignent un peu, de moins en moins vite
            // rotation lente qui s'accélère doucement (créateur : « tourne trop vite ») : 5°/s au départ, au plus 25°/s
            double e2 = Math.max(0, temps - en.getValue());               // ticks de charge ; vitesse = 0,25 → 1,25 °/tick en 20 s
            float ang = (float) (e2 <= 400 ? 0.25 * e2 + e2 * e2 / 800.0 : 0.25 * e2 + 200 + (e2 - 400));
            float souffle = 0.7F + 0.3F * Mth.sin(temps * 0.2F);
            int a = (int) (200 * souffle * Math.min(1, t * 3 + 0.2F));
            Vec3 oeil = ent.getEyePosition(pt), f = ent.getViewVector(pt).normalize();
            Vec3 droite = f.cross(new Vec3(0, 1, 0));
            droite = droite.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : droite.normalize();
            Vec3 haut = droite.cross(f).normalize();
            boolean moi = ent == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson();
            double dProche = (moi ? 1.4 : 1.1) + 0.5 * eloigne, dLoin = (moi ? 3.2 : 2.6) + 1.8 * eloigne;
            disque(ps, buf, PROCHE[0], oeil.add(f.scale(dProche)), droite, haut, 1.15F, ang * 0.5F, r, g, b, a, cam);
            disque(ps, buf, PROCHE[1], oeil.add(f.scale(dProche + 0.01)), droite, haut, 1.15F, -ang * 0.8F, r, g, b, a, cam);
            disque(ps, buf, LOIN[0], oeil.add(f.scale(dLoin)), droite, haut, 0.85F, -ang * 0.4F, r, g, b, a, cam);
            disque(ps, buf, LOIN[1], oeil.add(f.scale(dLoin + 0.01)), droite, haut, 0.85F, ang * 1.2F, r, g, b, a, cam);
        }
        for (ResourceLocation t : PROCHE) buf.endBatch(RenderType.entityTranslucentEmissive(t));
        for (ResourceLocation t : LOIN) buf.endBatch(RenderType.entityTranslucentEmissive(t));
    }

    private static void disque(PoseStack ps, MultiBufferSource buf, ResourceLocation tex, Vec3 c, Vec3 droite, Vec3 haut, float R,
                               float angDeg, int r, int g, int b, int a, Vec3 cam) {
        VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucentEmissive(tex));
        double an = Math.toRadians(angDeg), co = Math.cos(an), si = Math.sin(an);
        Vec3 u = droite.scale(co).add(haut.scale(si)).scale(R), v = haut.scale(co).subtract(droite.scale(si)).scale(R);
        Vec3 n = droite.cross(haut);
        Matrix4f m = ps.last().pose();
        double[][] coins = {{-1, -1, 0, 1}, {1, -1, 1, 1}, {1, 1, 1, 0}, {-1, 1, 0, 0}};
        for (int pass = 0; pass < 2; pass++) {
            for (int k = 0; k < 4; k++) {
                double[] q = coins[pass == 0 ? k : 3 - k];
                Vec3 p = c.add(u.scale(q[0])).add(v.scale(q[1])).subtract(cam);
                vc.addVertex(m, (float) p.x, (float) p.y, (float) p.z).setColor(r, g, b, a).setUv((float) q[2], (float) q[3])
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(ps.last(), (float) n.x, (float) n.y, (float) n.z);
            }
        }
    }

    private static int relacheDepuis = 0;
    private static boolean envoye = false;

    /**
     * Relâchement : Iron's arrête un sort maintenu quand on relâche le clic droit, mais PAS quand on l'a lancé avec une touche de
     * lancement rapide. Tant que la Téléportation runique charge, on surveille donc toutes les touches de lancement : dès
     * qu'aucune n'est plus enfoncée (2 ticks de suite), on prévient le serveur, qui déclenche la téléportation.
     */
    private static void surveillerTouche(Minecraft mc) {
        boolean charge = io.redspace.ironsspellbooks.player.ClientMagicData.isCasting()
                && String.valueOf(io.redspace.ironsspellbooks.player.ClientMagicData.getCastingSpellId()).endsWith("teleportation_runique");
        if (!charge) { relacheDepuis = 0; envoye = false; return; }
        boolean tenue = mc.options.keyUse.isDown() || io.redspace.ironsspellbooks.player.KeyMappings.SPELLBOOK_CAST_ACTIVE_KEYMAP.isDown();
        for (var k : io.redspace.ironsspellbooks.player.KeyMappings.QUICK_CAST_MAPPINGS) tenue |= k.isDown();
        relacheDepuis = tenue ? 0 : relacheDepuis + 1;
        if (relacheDepuis >= 2 && !envoye) {
            net.neoforged.neoforge.network.PacketDistributor.sendToServer(new Charges.Relache());
            envoye = true;
        }
    }

    private static void particules(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && !mc.isPaused()) surveillerTouche(mc);
        if (mc.level == null || mc.isPaused() || Charges.CLIENT.isEmpty()) return;
        for (var en : Charges.CLIENT.entrySet()) {
            Entity ent = mc.level.getEntity(en.getKey());
            if (ent == null || mc.level.random.nextFloat() > 0.35F) continue;
            Vec3 f = ent.getViewVector(1), o = ent.getEyePosition(1).add(f.scale(1.2 + mc.level.random.nextDouble() * 2.5));
            mc.level.addParticle(Runes.PARTICULE_RUNE.get(), o.x + (mc.level.random.nextDouble() - 0.5) * 2.2,
                    o.y + (mc.level.random.nextDouble() - 0.5) * 2.2, o.z + (mc.level.random.nextDouble() - 0.5) * 2.2,
                    ((Charges.COULEUR_ENDER >> 16) & 255) / 255.0, ((Charges.COULEUR_ENDER >> 8) & 255) / 255.0, (Charges.COULEUR_ENDER & 255) / 255.0);
        }
    }

    private RenduCharges() {}
}
