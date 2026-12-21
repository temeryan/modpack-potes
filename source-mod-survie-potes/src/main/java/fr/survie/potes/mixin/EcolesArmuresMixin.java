package fr.survie.potes.mixin;

import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Iron's × Apotheosis devine l'école d'un objet d'après ses stats, mais ne lit que les stats POSÉES sur l'objet : les armures
 * d'Iron's déclarent les leurs « par défaut » (getDefaultAttributeModifiers) → aucune école reconnue. On ajoute ces stats par
 * défaut, pour que les stats d'école des armures de mage (pack de règles §12) suivent l'école de l'armure.
 */
@Mixin(targets = "dev.muon.irons_apothic.util.GearSchools", remap = false)
public class EcolesArmuresMixin {
    @Inject(method = "collectAttributes", at = @At("RETURN"))
    private static void survie_potes$statsParDefaut(ItemStack stack, CallbackInfoReturnable<List<Holder<Attribute>>> cir) {
        if (!stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY).modifiers().isEmpty()) return;
        List<Holder<Attribute>> l = cir.getReturnValue();
        for (var e : stack.getItem().getDefaultAttributeModifiers(stack).modifiers()) if (!l.contains(e.attribute())) l.add(e.attribute());
    }
}
