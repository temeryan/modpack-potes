package fr.survie.potes.runes.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import fr.survie.potes.SurviePotes;
import fr.survie.potes.runes.RuneOriginelle;
import fr.survie.potes.runes.TableRunesEntite;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;

/**
 * Runes qui flottent au-dessus de la table : chaque rune posée affiche son symbole au-dessus de SON creux du dessus
 * (alvéole i de l'interface = creux i de la table), à sa hauteur propre, et « respire » (lumière qui monte et redescend,
 * 3,2 s par souffle, chaque rune décalée). Symbole toujours tourné vers le joueur, pleine lumière.
 */
public class RenduTableRunes implements BlockEntityRenderer<TableRunesEntite> {
    /** Centre des 10 creux du dessus (texels sur 32) et hauteur au-dessus du dessus (texels), = maquettes runes/table2. */
    private static final float[][] CREUX = {{5, 5}, {4, 15}, {5, 26}, {19, 5}, {28, 7}, {23, 12}, {17, 22}, {14, 28}, {22, 28}, {29, 26}};
    private static final float[] HAUTEUR = {11.7f, 19.1f, 14.9f, 20.5f, 21.0f, 7.6f, 6.3f, 26.1f, 12.2f, 11.6f};
    private static final float TAILLE = 0.34f;

    public RenduTableRunes(BlockEntityRendererProvider.Context ctx) {}

    private static ResourceLocation glyphe(char l) {
        return ResourceLocation.fromNamespaceAndPath(SurviePotes.MODID, "textures/misc/glyphe_" + l + ".png");
    }

    @Override
    public void render(TableRunesEntite table, float pt, PoseStack pose, MultiBufferSource buf, int lumiere, int superpo) {
        if (table.getLevel() == null) return;
        float temps = table.getLevel().getGameTime() + pt;
        for (int i = 0; i < 10; i++) {
            ItemStack s = table.inv.getStackInSlot(i + 1);
            if (!(s.getItem() instanceof RuneOriginelle rune)) continue;
            float souffle = 0.5f - 0.5f * Mth.cos((float) (2 * Math.PI) * (temps / 64f + i * 0.137f));
            int a = (int) (255 * (0.45f + 0.55f * souffle));
            int c = (int) (150 + 105 * souffle);
            pose.pushPose();
            pose.translate(CREUX[i][0] / 32f, 12 / 16f + HAUTEUR[i] / 32f, CREUX[i][1] / 32f);
            pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
            pose.scale(TAILLE, TAILLE, TAILLE);
            VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucentEmissive(glyphe(rune.lettre)));
            PoseStack.Pose p = pose.last();
            Matrix4f m = p.pose();
            sommet(vc, m, p, -0.5f, -0.5f, 0, 1, c, a);
            sommet(vc, m, p, 0.5f, -0.5f, 1, 1, c, a);
            sommet(vc, m, p, 0.5f, 0.5f, 1, 0, c, a);
            sommet(vc, m, p, -0.5f, 0.5f, 0, 0, c, a);
            // face arrière (au cas où le rendu supprime les faces cachées)
            sommet(vc, m, p, -0.5f, 0.5f, 0, 0, c, a);
            sommet(vc, m, p, 0.5f, 0.5f, 1, 0, c, a);
            sommet(vc, m, p, 0.5f, -0.5f, 1, 1, c, a);
            sommet(vc, m, p, -0.5f, -0.5f, 0, 1, c, a);
            pose.popPose();
        }
    }

    private static void sommet(VertexConsumer vc, Matrix4f m, PoseStack.Pose p, float x, float y, float u, float v, int c, int a) {
        vc.addVertex(m, x, y, 0).setColor(c, c, 255, a).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(p, 0, 1, 0);
    }

    @Override
    public AABB getRenderBoundingBox(TableRunesEntite table) {
        return new AABB(table.getBlockPos()).expandTowards(0, 1.5, 0);
    }
}
