package fr.survie.potes.mixin;

import fr.survie.potes.butin.lootr.LootrButin;
import net.minecraft.server.level.ServerPlayer;
import noobanidus.mods.lootr.common.api.data.ILootrInfoProvider;
import noobanidus.mods.lootr.common.api.data.LootFiller;
import noobanidus.mods.lootr.common.data.LootrInventory;
import noobanidus.mods.lootr.common.data.LootrSavedData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lootr n'a pas d'événement « butin d'un joueur généré » : on se place à la sortie de
 * LootrSavedData.createInventory(provider, ServerPlayer, filler), la seule méthode qui crée et remplit
 * l'inventaire personnel d'un joueur (appelée une fois par joueur et par conteneur).
 * Config de mixin chargée seulement si Lootr est présent (requiredMods dans neoforge.mods.toml) ;
 * non obligatoire : si Lootr change cette méthode, rien ne plante (SurviePotes.verifierBranchement l'écrit dans le log).
 */
@Mixin(value = LootrSavedData.class, remap = false)
public abstract class LootrSavedDataMixin {
    @Inject(method = "createInventory(Lnoobanidus/mods/lootr/common/api/data/ILootrInfoProvider;Lnet/minecraft/server/level/ServerPlayer;Lnoobanidus/mods/lootr/common/api/data/LootFiller;)Lnoobanidus/mods/lootr/common/data/LootrInventory;",
            at = @At("RETURN"))
    private void survie_potes$butinPartage(ILootrInfoProvider provider, ServerPlayer joueur, LootFiller filler,
                                          CallbackInfoReturnable<LootrInventory> cir) {
        LootrButin.apresRemplissage((LootrSavedData) (Object) this, provider, joueur, cir.getReturnValue());
    }
}
