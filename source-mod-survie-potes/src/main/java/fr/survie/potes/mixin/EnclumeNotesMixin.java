package fr.survie.potes.mixin;

import fr.survie.potes.runes.Runes;
import io.redspace.ironsspellbooks.gui.arcane_anvil.ArcaneAnvilMenu;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Enclume arcanique d'Iron's (créateur 2026-12-20) : Livre Enchaîné + rune naissante (dans n'importe quel ordre) → Notes de
 * savoir runique. Les deux cases de l'enclume acceptent tout, et prendre le résultat retire 1 objet de chaque case (Iron's).
 */
@Mixin(value = ArcaneAnvilMenu.class, remap = false)
public abstract class EnclumeNotesMixin extends ItemCombinerMenu {
    protected EnclumeNotesMixin(MenuType<?> t, int id, Inventory inv, ContainerLevelAccess acces) { super(t, id, inv, acces); }

    @Inject(method = "createResult", at = @At("TAIL"), remap = false)
    private void survie_potes$notes(CallbackInfo ci) {
        ItemStack a = inputSlots.getItem(0), b = inputSlots.getItem(1);
        if ((enchaine(a) && naissante(b)) || (enchaine(b) && naissante(a))) {
            resultSlots.setItem(0, new ItemStack(Runes.NOTES_SAVOIR.get()));
            broadcastChanges();
        }
    }

    private static boolean enchaine(ItemStack s) { return "irons_spellbooks:chained_book".equals(BuiltInRegistries.ITEM.getKey(s.getItem()).toString()); }
    private static boolean naissante(ItemStack s) { return s.is(Runes.RUNE_NAISSANTE.get()); }
}
