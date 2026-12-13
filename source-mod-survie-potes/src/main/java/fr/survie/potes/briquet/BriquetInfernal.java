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
 * réussi coûte 1 durabilité ; 1000 utilisations, créateur 2026-12-13), mais le feu qu'il pose a le droit d'ouvrir un portail.
 * On note la case où le feu va être posé AVEC le tick de jeu : quand c'est un joueur qui utilise l'objet, NeoForge capture
 * les blocs posés et n'appelle onPlace (donc PortalSpawnEvent) qu'APRÈS la fin de useOn — un simple ThreadLocal
 * limité à l'appel ne suffisait pas (refus constaté en jeu le 2026-12-13). VerrouPortail accepte la case marquée
 * pendant le tick courant (ou le suivant).
 */
public final class BriquetInfernal extends FlintAndSteelItem {
    public static final int UTILISATIONS = 1000;

    /** Feu posé par le briquet : dimension, case, tick de jeu (serveur seulement, fil serveur). */
    record Marque(net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dim, BlockPos pos, long tick) {}
    static final java.util.List<Marque> MARQUES = new java.util.ArrayList<>();

    /** Le feu en pos (dans level) vient-il d'un Briquet infernal utilisé à ce tick ou au précédent ? (consomme la marque) */
    static boolean marque(net.minecraft.world.level.Level level, BlockPos pos) {
        long t = level.getGameTime();
        MARQUES.removeIf(m -> t - m.tick() > 1);
        return MARQUES.removeIf(m -> m.dim() == level.dimension() && m.pos().equals(pos));
    }

    public BriquetInfernal(Item.Properties p) {
        super(p);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (ctx.getLevel().isClientSide()) return super.useOn(ctx);
        net.minecraft.world.level.Level level = ctx.getLevel();
        MARQUES.removeIf(m -> level.getGameTime() - m.tick() > 1);
        MARQUES.add(new Marque(level.dimension(), ctx.getClickedPos().relative(ctx.getClickedFace()).immutable(), level.getGameTime()));
        return super.useOn(ctx);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext ctx, List<Component> lignes, TooltipFlag flag) {
        lignes.add(Component.translatable("item.survie_potes.briquet_infernal.aide").withStyle(ChatFormatting.GOLD));
        lignes.add(Component.translatable("item.survie_potes.briquet_infernal.usages",
                stack.getMaxDamage() - stack.getDamageValue(), stack.getMaxDamage()).withStyle(ChatFormatting.GRAY));
    }
}
