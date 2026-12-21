package fr.survie.potes.runes;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Contenu de la table : case 0 = parchemin ou objet scellé (centre), cases 1 à 10 = alvéoles des runes (rune naissante : alvéole du haut seulement) (synchronisées au client pour l'affichage flottant). */
public class TableRunesEntite extends BlockEntity {
    public static final int CENTRE = 0, NB = 11;

    public final ItemStackHandler inv = new ItemStackHandler(NB) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            if (level != null && !level.isClientSide) {
                majEtat();
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            }
        }

        @Override
        public int getSlotLimit(int slot) { return 1; }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (slot == CENTRE) return TableRunesMenu.estParchemin(stack) || TableRunesMenu.estScelle(stack);
            return stack.getItem() instanceof RuneOriginelle || (slot == 1 && stack.getItem() instanceof RuneNaissante);
        }
    };

    public TableRunesEntite(BlockPos pos, BlockState state) {
        super(Runes.TABLE_ENTITE.get(), pos, state);
    }

    public boolean aDesRunes() {
        for (int i = 1; i < NB; i++) if (!inv.getStackInSlot(i).isEmpty()) return true;
        return false;
    }

    private void majEtat() {
        BlockState s = getBlockState();
        boolean actif = aDesRunes();
        if (s.hasProperty(TableRunesBloc.ACTIF) && s.getValue(TableRunesBloc.ACTIF) != actif)
            level.setBlock(worldPosition, s.setValue(TableRunesBloc.ACTIF, actif), 3);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.saveAdditional(tag, reg);
        tag.put("contenu", inv.serializeNBT(reg));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.loadAdditional(tag, reg);
        if (tag.contains("contenu")) inv.deserializeNBT(reg, tag.getCompound("contenu"));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider reg) { return saveWithoutMetadata(reg); }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
