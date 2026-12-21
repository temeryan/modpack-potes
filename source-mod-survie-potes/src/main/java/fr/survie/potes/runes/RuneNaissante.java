package fr.survie.potes.runes;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Rune naissante : 3 runes originelles identiques à l'établi. Plongée dans n'importe quelle encre du chaudron, elle devient à coup sûr une rune originelle (tirée au hasard).
 * Sur la table des runes (alvéole du haut) : brise les sceaux des sorts d'un livre ou d'une arme ({@link Sceaux}). */
public class RuneNaissante extends Item {
    public RuneNaissante(Properties p) { super(p); }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lignes, TooltipFlag flag) {
        lignes.add(Component.translatable("item.survie_potes.rune_naissante.usage").withStyle(ChatFormatting.GRAY));
        lignes.add(Component.translatable("item.survie_potes.rune_naissante.sceaux").withStyle(ChatFormatting.GRAY));
    }
}
