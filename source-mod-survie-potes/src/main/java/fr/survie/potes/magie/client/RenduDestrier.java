package fr.survie.potes.magie.client;

import fr.survie.potes.magie.DestrierSquelette;
import fr.survie.potes.magie.MagieIrons;
import net.minecraft.client.model.HorseModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.AbstractHorseRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** CLIENT : le destrier invoqué s'affiche exactement comme le cheval squelette vanilla (modèle, texture, selle). */
public class RenduDestrier extends AbstractHorseRenderer<DestrierSquelette, HorseModel<DestrierSquelette>> {
    private static final ResourceLocation TEXTURE = ResourceLocation.withDefaultNamespace("textures/entity/horse/horse_skeleton.png");

    public RenduDestrier(EntityRendererProvider.Context ctx) {
        super(ctx, new HorseModel<>(ctx.bakeLayer(ModelLayers.SKELETON_HORSE)), 1.0F);
    }

    @Override
    public ResourceLocation getTextureLocation(DestrierSquelette entity) { return TEXTURE; }

    public static void enregistrer(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(MagieIrons.DESTRIER_SQUELETTE.get(), RenduDestrier::new);
    }
}
