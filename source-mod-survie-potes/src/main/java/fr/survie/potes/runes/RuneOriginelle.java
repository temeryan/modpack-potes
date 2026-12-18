package fr.survie.potes.runes;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Une rune originelle : une lettre de l'alphabet d'enchantement gravée sur la rune vierge d'Iron's. */
public class RuneOriginelle extends Item {
    public final char lettre;

    public RuneOriginelle(char lettre, Properties p) {
        super(p);
        this.lettre = lettre;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lignes, TooltipFlag flag) {
        lignes.add(Component.translatable("item.survie_potes.rune.lettre", String.valueOf(Character.toUpperCase(lettre))).withStyle(ChatFormatting.GRAY));
        lignes.add(Component.translatable("item.survie_potes.rune.usage").withStyle(ChatFormatting.DARK_PURPLE));
    }
}
