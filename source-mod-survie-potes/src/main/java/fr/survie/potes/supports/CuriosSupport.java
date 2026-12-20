package fr.survie.potes.supports;

import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;

/**
 * Curios des supports d'armure (classe chargée seulement si Curios est là). Les supports ont les MÊMES emplacements typés qu'un
 * joueur (datapack survie_potes_regles §11, par-dessus Curious Armor Stands) → on échange case par case, chaque objet revient à sa place.
 */
final class CuriosSupport {
    /** Échange les emplacements Curios communs où le support a un objet (tous si {@code tout}). Renvoie vrai si quelque chose a bougé. */
    static boolean echanger(Player p, ArmorStand s, boolean tout) {
        var invJ = CuriosApi.getCuriosInventory(p).orElse(null);
        var invS = CuriosApi.getCuriosInventory(s).orElse(null);
        if (invJ == null || invS == null) return false;
        boolean bouge = false;
        for (var e : invJ.getCurios().entrySet()) {
            var hs = invS.getStacksHandler(e.getKey()).orElse(null);
            if (hs == null) continue;
            var a = e.getValue().getStacks();
            var b = hs.getStacks();
            for (int i = 0; i < Math.min(a.getSlots(), b.getSlots()); i++) {
                ItemStack x = a.getStackInSlot(i), y = b.getStackInSlot(i);
                if (y.isEmpty() && (!tout || x.isEmpty())) continue;
                a.setStackInSlot(i, y.copy()); b.setStackInSlot(i, x.copy()); bouge = true;
            }
        }
        return bouge;
    }

    /** Le support ne porte aucun curio ? */
    static boolean vide(ArmorStand s) {
        var inv = CuriosApi.getCuriosInventory(s).orElse(null);
        if (inv == null) return true;
        for (var h : inv.getCurios().values()) for (int i = 0; i < h.getStacks().getSlots(); i++) if (!h.getStacks().getStackInSlot(i).isEmpty()) return false;
        return true;
    }

    /** objet qui se porte dans un emplacement Curios (laissé à Curious Armor Stands pour l'équiper au clic droit) */
    static boolean estCurio(ItemStack s, Player p) { return !s.isEmpty() && !CuriosApi.getItemStackSlots(s, p.level()).isEmpty(); }

    private CuriosSupport() {}
}
