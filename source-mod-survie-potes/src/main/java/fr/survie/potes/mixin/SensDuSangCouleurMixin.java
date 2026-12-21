package fr.survie.potes.mixin;

import fr.survie.potes.runes.vampire.client.RenduVampires;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Aspect vampirique (client) : contour ROUGE pour les créatures du sens du sang (sauf si elles brillent déjà pour une autre raison). */
@Mixin(Entity.class)
public class SensDuSangCouleurMixin {
    @Inject(method = "getTeamColor", at = @At("HEAD"), cancellable = true)
    private void survie_potes$rouge(CallbackInfoReturnable<Integer> cir) {
        Entity e = (Entity) (Object) this;
        if (e.level().isClientSide && !e.isCurrentlyGlowing() && RenduVampires.sens(e)) cir.setReturnValue(RenduVampires.ROUGE);
    }
}
