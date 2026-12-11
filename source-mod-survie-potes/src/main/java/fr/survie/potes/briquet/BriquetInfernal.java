package fr.survie.potes.briquet;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

/**
 * Briquet infernal : se comporte EXACTEMENT comme un briquet d'amadou (allume feu, bougies, feux de camp ; chaque usage
 * réussi coûte 1 durabilité ; 4 utilisations), mais le feu qu'il pose a le droit d'ouvrir un portail du Nether.
 * Pendant l'appel au code vanilla, on note la case où le feu va être posé : VerrouPortail laisse passer le portail
 * seulement si l'événement PortalSpawnEvent vient de cette case-là, dans ce même appel.
 */
public final class BriquetInfernal extends FlintAndSteelItem {
    public static final int UTILISATIONS = 4;
    /** Case du feu posé par le briquet, le temps de l'appel (serveur seulement). */
    static final ThreadLocal<BlockPos> FEU_DU_BRIQUET = new ThreadLocal<>();

    public BriquetInfernal(Item.Properties p) {
        super(p);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (ctx.getLevel().isClientSide()) return super.useOn(ctx);
        FEU_DU_BRIQUET.set(ctx.getClickedPos().relative(ctx.getClickedFace()).immutable());
        try {
            return super.useOn(ctx);
        } finally {
            FEU_DU_BRIQUET.remove();
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext ctx, List<Component> lignes, TooltipFlag flag) {
        lignes.add(Component.translatable("item.survie_potes.briquet_infernal.aide").withStyle(ChatFormatting.GOLD));
        lignes.add(Component.translatable("item.survie_potes.briquet_infernal.usages",
                stack.getMaxDamage() - stack.getDamageValue(), stack.getMaxDamage()).withStyle(ChatFormatting.GRAY));
    }
}
