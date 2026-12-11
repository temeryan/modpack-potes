package fr.survie.potes.mixin;

import dev.ftb.mods.ftblibrary.util.TooltipList;
import dev.ftb.mods.ftbquests.client.gui.quests.QuestButton;
import dev.ftb.mods.ftbquests.quest.Quest;
import fr.survie.potes.SurviePotes;
import fr.survie.potes.quetes.QuiAValide;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * CLIENT, chargé seulement si FTB Quests est là (requiredMods). Sous l'infobulle d'une quête du livre (titre, sous-titre…),
 * ajoute « Validée par : A, B » ou « Personne ne l'a encore validée » (table envoyée par le serveur, voir QuiAValide).
 * Vaut aussi pour les liens de quête (QuestLinkButton hérite de QuestButton ; « quest » = la quête liée).
 */
@Mixin(value = QuestButton.class, remap = false)
public abstract class QuestButtonMixin {
    @Shadow @Final Quest quest;

    @Inject(method = "addMouseOverText", at = @At("TAIL"), remap = false)
    private void survie_potes$quiAValide(TooltipList list, CallbackInfo ci) {
        try {
            if (quest == null) return;
            for (Component c : QuiAValide.lignes(quest.id)) list.add(c);
        } catch (Throwable t) {
            SurviePotes.LOG.debug("« qui a validé » : infobulle non complétée", t);
        }
    }
}
