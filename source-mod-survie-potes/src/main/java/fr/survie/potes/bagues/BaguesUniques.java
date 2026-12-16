package fr.survie.potes.bagues;

import fr.survie.potes.Reglages;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.TriState;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.event.CurioCanEquipEvent;

/**
 * Bagues (créateur 2026-12-16) : les 4 emplacements « ring » (Iron's, 2) et « rings » (Cataclysm, 2) acceptent toutes les
 * bagues (tags mis en commun par notre datapack), mais on ne peut pas porter DEUX FOIS la même bague (même objet, mêmes
 * composants : deux bagues d'affinité d'écoles différentes restent possibles). Classe chargée seulement si Curios est là.
 */
public final class BaguesUniques {
    private static final List<String> EMPLACEMENTS = List.of("ring", "rings");

    private BaguesUniques() {}

    public static void peutEquiper(CurioCanEquipEvent e) {
        if (!Reglages.BAGUES_UNIQUES.get()) return;
        SlotContext ici = e.getSlotContext();
        if (!EMPLACEMENTS.contains(ici.identifier())) return;
        ItemStack bague = e.getStack();
        boolean doublon = CuriosApi.getCuriosInventory(ici.entity()).map(inv -> {
            for (String id : EMPLACEMENTS) {
                var h = inv.getStacksHandler(id).orElse(null);
                if (h == null) continue;
                var piles = h.getStacks();
                for (int i = 0; i < piles.getSlots(); i++) {
                    if (id.equals(ici.identifier()) && i == ici.index()) continue;   // l'emplacement visé lui-même
                    if (ItemStack.isSameItemSameComponents(piles.getStackInSlot(i), bague)) return true;
                }
            }
            return false;
        }).orElse(false);
        if (doublon) e.setEquipResult(TriState.FALSE);
    }
}
