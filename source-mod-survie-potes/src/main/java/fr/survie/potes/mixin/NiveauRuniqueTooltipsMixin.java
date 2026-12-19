package fr.survie.potes.mixin;

import fr.survie.potes.runes.SortsRuniques;
import io.redspace.ironsspellbooks.api.spells.SpellData;
import io.redspace.ironsspellbooks.util.TooltipsUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** CLIENT, seulement si Iron's est là : infobulles des parchemins et grimoires — « Sort runique » au lieu de « Niveau 1 ». */
@Mixin(value = TooltipsUtils.class, remap = false)
public abstract class NiveauRuniqueTooltipsMixin {
    @Inject(method = "getLevelComponenet", at = @At("HEAD"), cancellable = true, remap = false)
    private static void survie_potes$niveauRunique(SpellData data, LivingEntity e, CallbackInfoReturnable<MutableComponent> cir) {
        if (data != null && SortsRuniques.estRunique(data.getSpell().getSpellResource())) cir.setReturnValue(Component.translatable(SortsRuniques.MARQUE));
    }

    @Redirect(method = {"formatScrollTooltip", "formatActiveSpellTooltip"}, remap = false, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/chat/Component;translatable(Ljava/lang/String;[Ljava/lang/Object;)Lnet/minecraft/network/chat/MutableComponent;"))
    private static MutableComponent survie_potes$ligneNiveau(String cle, Object[] args) {
        return SortsRuniques.remplacer(cle, args);
    }
}
