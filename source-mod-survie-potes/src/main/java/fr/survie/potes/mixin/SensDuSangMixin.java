package fr.survie.potes.mixin;

import fr.survie.potes.runes.vampire.client.RenduVampires;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Aspect vampirique (client) : les créatures proches ont le contour lumineux (visible à travers les murs), pour soi seul. */
@Mixin(Minecraft.class)
public class SensDuSangMixin {
    @Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
    private void survie_potes$sens(Entity e, CallbackInfoReturnable<Boolean> cir) {
        if (RenduVampires.sens(e)) cir.setReturnValue(true);
    }
}
