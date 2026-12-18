package fr.survie.potes.runes;

import io.redspace.ironsspellbooks.block.alchemist_cauldron.AlchemistCauldronTile;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * Chaudron d'alchimiste d'Iron's (créateur 2026-12-19) : clic droit avec une pierre runique vierge (ou une rune naissante) sur un
 * chaudron contenant de l'encre → 250 mB de l'encre la plus rare sont consommés ; chance : commune 2 %, peu commune 6 %, rare 18 %,
 * épique 45 %, légendaire 100 % (rune naissante : 100 % avec n'importe quelle encre). Réussite : la rune devient une rune originelle
 * tirée au hasard parmi les 26. Échec : la rune reste, l'encre est perdue. Les recettes du chaudron d'Iron's n'ont pas de hasard,
 * d'où ce crochet sur le clic.
 */
public final class ChaudronRunes {
    private static final String[] ENCRES = {"common_ink", "uncommon_ink", "rare_ink", "epic_ink", "legendary_ink"};
    private static final float[] CHANCES = {0.02F, 0.06F, 0.18F, 0.45F, 1.0F};
    private static final int DOSE = 250;

    public static void clic(PlayerInteractEvent.RightClickBlock e) {
        Level level = e.getLevel();
        BlockPos pos = e.getPos();
        if (!"irons_spellbooks:alchemist_cauldron".equals(BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).toString())) return;
        ItemStack main = e.getItemStack();
        boolean naissante = main.getItem() instanceof RuneNaissante;
        boolean vierge = "irons_spellbooks:blank_rune".equals(BuiltInRegistries.ITEM.getKey(main.getItem()).toString());
        if (!naissante && !vierge) return;
        if (!(level.getBlockEntity(pos) instanceof AlchemistCauldronTile chaudron) || chaudron.fluidCapability == null) return;
        IFluidHandler h = chaudron.fluidCapability;
        int rang = -1; FluidStack encre = FluidStack.EMPTY;
        for (int t = 0; t < h.getTanks(); t++) {
            FluidStack f = h.getFluidInTank(t);
            if (f.isEmpty() || f.getAmount() < DOSE) continue;
            var id = BuiltInRegistries.FLUID.getKey(f.getFluid());
            if (!"irons_spellbooks".equals(id.getNamespace())) continue;
            for (int i = 0; i < ENCRES.length; i++) if (ENCRES[i].equals(id.getPath()) && i > rang) { rang = i; encre = f; }
        }
        if (rang < 0) return;                       // pas d'encre : le chaudron fait son travail normal
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        if (level.isClientSide) return;
        Player joueur = e.getEntity();
        h.drain(encre.copyWithAmount(DOSE), IFluidHandler.FluidAction.EXECUTE);
        chaudron.setChanged();
        level.sendBlockUpdated(pos, level.getBlockState(pos), level.getBlockState(pos), 3);
        ServerLevel sl = (ServerLevel) level;
        double x = pos.getX() + 0.5, y = pos.getY() + 0.9, z = pos.getZ() + 0.5;
        if (naissante || level.random.nextFloat() < CHANCES[rang]) {
            if (!joueur.getAbilities().instabuild) main.shrink(1);
            RuneOriginelle rune = Runes.RUNES.get(level.random.nextInt(Runes.RUNES.size())).get();
            ItemStack obtenue = new ItemStack(rune);
            if (!joueur.getInventory().add(obtenue)) joueur.drop(obtenue, false);
            sl.sendParticles(ParticleTypes.ENCHANT, x, y + 0.3, z, 40, 0.3, 0.4, 0.3, 0.6);
            sl.sendParticles(ParticleTypes.END_ROD, x, y, z, 8, 0.2, 0.2, 0.2, 0.03);
            level.playSound(null, pos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.0F, 1.2F);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 1.0F);
            joueur.displayClientMessage(Component.translatable("survie_potes.chaudron.reussite", obtenue.getHoverName()).withStyle(ChatFormatting.LIGHT_PURPLE), true);
        } else {
            sl.sendParticles(ParticleTypes.SMOKE, x, y, z, 15, 0.25, 0.1, 0.25, 0.02);
            level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.6F, 1.3F);
            joueur.displayClientMessage(Component.translatable("survie_potes.chaudron.echec").withStyle(ChatFormatting.GRAY), true);
        }
    }

    private ChaudronRunes() {}
}
