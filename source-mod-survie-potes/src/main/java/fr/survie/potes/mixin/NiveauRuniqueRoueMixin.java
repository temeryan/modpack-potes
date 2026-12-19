package fr.survie.potes.mixin;

import fr.survie.potes.runes.SortsRuniques;
import io.redspace.ironsspellbooks.gui.overlays.SpellWheelOverlay;
import net.minecraft.network.chat.MutableComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** CLIENT, seulement si Iron's est là : roue de sélection des sorts — « Sort runique » au lieu de « Niveau 1 ». */
@Mixin(value = SpellWheelOverlay.class, remap = false)
public abstract class NiveauRuniqueRoueMixin {
    @Redirect(method = "render", remap = false, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/chat/Component;translatable(Ljava/lang/String;[Ljava/lang/Object;)Lnet/minecraft/network/chat/MutableComponent;"))
    private MutableComponent survie_potes$niveau(String cle, Object[] args) {
        return SortsRuniques.remplacer(cle, args);
    }
}
