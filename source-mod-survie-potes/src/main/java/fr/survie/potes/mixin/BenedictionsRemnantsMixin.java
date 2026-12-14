package fr.survie.potes.mixin;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Ancient Remnants : ses propres calculs de bénédictions de combat (BlessingEffect.Companion.modifyDamage / modifyArmor)
 * rendent toujours la valeur reçue, sans rien changer. Aujourd'hui (1.5.2) ils ne font déjà rien (bogue : ils testent
 * « Holder instanceof BlessingEffect », toujours faux) ; ce mixin garantit qu'une version corrigée ne s'ajouterait pas
 * à nos bénédictions refaites (fr.survie.potes.benedictions.Benedictions). Chargé seulement si Ancient Remnants est là.
 */
@Pseudo
@Mixin(targets = "dev.obscuria.ancient_remnants.common.effect.BlessingEffect$Companion", remap = false)
public abstract class BenedictionsRemnantsMixin {
    @Inject(method = "modifyDamage", at = @At("HEAD"), cancellable = true, remap = false)
    private void survie_potes$degatsInchanges(LivingEntity soi, DamageSource source, float degats, CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue(degats);
    }

    @Inject(method = "modifyArmor", at = @At("HEAD"), cancellable = true, remap = false)
    private void survie_potes$armureInchangee(LivingEntity soi, DamageSource source, float armure, CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue(armure);
    }
}
