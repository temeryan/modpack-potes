package fr.survie.potes.mixin;

import dev.shadowsoffire.apotheosis.affix.Affix;
import dev.shadowsoffire.apotheosis.affix.AffixType;
import dev.shadowsoffire.apotheosis.loot.LootController;
import dev.shadowsoffire.apotheosis.loot.LootRarity;
import dev.shadowsoffire.placebo.reload.DynamicHolder;
import fr.survie.potes.armures.ArmuresMage;
import java.util.stream.Stream;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Apotheosis : toutes les stats proposées (butin, reforge, table d'augmentation) passent par ici → filtre des armures de mage. */
@Mixin(value = LootController.class, remap = false)
public class AffixesMageMixin {
    @Inject(method = "getAvailableAffixes", at = @At("RETURN"), cancellable = true)
    private static void survie_potes$armuresMage(ItemStack stack, LootRarity rarity, AffixType type,
                                                 CallbackInfoReturnable<Stream<DynamicHolder<Affix>>> cir) {
        cir.setReturnValue(cir.getReturnValue().filter(h -> ArmuresMage.permise(stack, h.getId())));
    }
}
