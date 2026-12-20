package fr.survie.potes.supports;

import io.redspace.ironsspellbooks.item.SpellBook;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;

/** Emplacement « grimoire » de Curios (Iron's Spells). Classe chargée seulement si Curios ET Iron's sont installés. */
final class Grimoire {
    static boolean estGrimoire(ItemStack s) { return !s.isEmpty() && s.getItem() instanceof SpellBook; }

    static ItemStack lire(Player p) {
        return CuriosApi.getCuriosInventory(p).flatMap(i -> i.getStacksHandler("spellbook"))
                .map(h -> h.getSlots() > 0 ? h.getStacks().getStackInSlot(0) : ItemStack.EMPTY).orElse(ItemStack.EMPTY);
    }

    /** vrai si l'emplacement existe et a été rempli */
    static boolean ecrire(Player p, ItemStack s) {
        return CuriosApi.getCuriosInventory(p).flatMap(i -> i.getStacksHandler("spellbook")).map(h -> {
            if (h.getSlots() == 0) return false;
            h.getStacks().setStackInSlot(0, s);
            return true;
        }).orElse(false);
    }

    private Grimoire() {}
}
