package fr.survie.potes.runes;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Table des runes originelles : pavé de 12 px de haut (comme l'Augmenting Table d'Apotheosis), brisé en 3 morceaux (texture),
 * 10 creux sur le dessus. ACTIF = au moins une rune posée (décidé par le créateur) : textures animées (lueur qui coule et respire).
 */
public class TableRunesBloc extends BaseEntityBlock {
    public static final MapCodec<TableRunesBloc> CODEC = simpleCodec(TableRunesBloc::new);
    public static final BooleanProperty ACTIF = BooleanProperty.create("actif");
    private static final VoxelShape FORME = Block.box(0, 0, 0, 16, 12, 16);

    public TableRunesBloc(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(ACTIF, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(ACTIF); }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return FORME; }

    @Override
    protected RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new TableRunesEntite(pos, state); }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player joueur, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof TableRunesEntite table) {
            joueur.openMenu(new SimpleMenuProvider((id, inv, j) -> new TableRunesMenu(id, inv, table),
                    Component.translatable("container.survie_potes.table_runes")), buf -> buf.writeBlockPos(pos));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState neuf, boolean deplace) {
        if (!state.is(neuf.getBlock()) && level.getBlockEntity(pos) instanceof TableRunesEntite table) {
            for (int i = 0; i < table.inv.getSlots(); i++) Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), table.inv.getStackInSlot(i));
        }
        super.onRemove(state, level, pos, neuf, deplace);
    }
}
