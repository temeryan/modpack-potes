package fr.survie.potes.briquet;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import fr.survie.potes.Reglages;
import fr.survie.potes.SurviePotes;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * Verrou du Nether : un portail ne s'ouvre que si le feu vient d'un Briquet infernal.
 * NeoForge 21.1 lance BlockEvent.PortalSpawnEvent dans BaseFireBlock.onPlace (tout feu posé dans l'Overworld ou le Nether
 * DANS un cadre d'obsidienne : briquet d'amadou, boule de feu, distributeur, propagation du feu, lave, foudre, autres mods
 * qui posent du feu). On l'annule sauf si la case est celle du feu posé par BriquetInfernal.useOn pendant ce même appel.
 * Les portails de retour (PortalForcer, à l'arrivée dans une dimension) posent leurs blocs directement : pas d'événement,
 * pas touchés. Les portails en ruine sont générés éteints : il faut le briquet.
 */
public final class VerrouPortail {
    public static void portail(BlockEvent.PortalSpawnEvent e) {
        if (!Reglages.VERROU_PORTAIL.get() || !(e.getLevel() instanceof ServerLevel level)) return;
        BlockPos pos = e.getPos();
        if (BriquetInfernal.marque(level, pos)) {
            SurviePotes.LOG.info("[briquet] portail du Nether ouvert par un Briquet infernal en {} ({})", pos.toShortString(), level.dimension().location());
            return;
        }
        e.setCanceled(true);
        SurviePotes.LOG.info("[briquet] portail refusé en {} ({}) : feu qui ne vient pas d'un Briquet infernal", pos.toShortString(), level.dimension().location());
        Component msg = Component.translatable("survie_potes.briquet.refus");
        for (ServerPlayer p : level.players()) {
            if (p.blockPosition().distSqr(pos) <= 24 * 24) p.displayClientMessage(msg, true);
        }
    }

    /** /survie_potes briquet essai|vanille <pos> : « clic » sur le dessus du bloc <pos> avec un Briquet infernal neuf
     *  (même code que l'objet) ou un briquet d'amadou vanilla, sans joueur ; dit si un portail est apparu au-dessus. */
    public static LiteralArgumentBuilder<CommandSourceStack> commande() {
        return Commands.literal("briquet")
                .then(Commands.literal("essai").then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .executes(c -> essai(c.getSource(), BlockPosArgument.getLoadedBlockPos(c, "pos"), true))))
                .then(Commands.literal("vanille").then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .executes(c -> essai(c.getSource(), BlockPosArgument.getLoadedBlockPos(c, "pos"), false))));
    }

    private static int essai(CommandSourceStack src, BlockPos pos, boolean briquet) {
        ServerLevel level = src.getLevel();
        ItemStack stack = briquet ? new ItemStack(ObjetsBriquet.BRIQUET_INFERNAL.get()) : new ItemStack(Items.FLINT_AND_STEEL);
        UseOnContext ctx = new UseOnContext(level, null, InteractionHand.MAIN_HAND, stack,
                new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false));
        InteractionResult r = stack.useOn(ctx); // ItemStack.useOn : même chemin qu'un joueur (capture des blocs par NeoForge, onPlace après useOn)
        boolean portail = level.getBlockState(pos.above()).is(Blocks.NETHER_PORTAL);
        String txt = (briquet ? "Briquet infernal" : "briquet d'amadou") + " sur " + pos.toShortString() + " : " + r
                + " ; portail au-dessus : " + (portail ? "OUI" : "non") + " (" + level.getBlockState(pos.above()).getBlock() + ")";
        SurviePotes.LOG.info("[briquet essai] {}", txt);
        src.sendSuccess(() -> Component.literal(txt), false);
        return portail ? 1 : 0;
    }

    private VerrouPortail() {}
}
