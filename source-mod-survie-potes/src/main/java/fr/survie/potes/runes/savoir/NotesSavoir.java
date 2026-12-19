package fr.survie.potes.runes.savoir;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Notes de savoir runique : Livre Enchaîné d'Iron's + rune naissante à l'Enclume arcanique. Clic droit = un morceau de savoir. */
public class NotesSavoir extends Item {
    public NotesSavoir(Properties p) { super(p); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player joueur, InteractionHand main) {
        ItemStack s = joueur.getItemInHand(main);
        if (level.isClientSide) return InteractionResultHolder.success(s);
        Component msg = Savoir.debloquer((ServerPlayer) joueur);
        if (msg == null) {
            joueur.displayClientMessage(Component.translatable("survie_potes.savoir.deja_tout").withStyle(ChatFormatting.GRAY), true);
            return InteractionResultHolder.fail(s);
        }
        if (!joueur.getAbilities().instabuild) s.shrink(1);
        joueur.sendSystemMessage(msg);
        level.playSound(null, joueur.getX(), joueur.getY(), joueur.getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 0.8F);
        level.playSound(null, joueur.getX(), joueur.getY(), joueur.getZ(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.7F, 1.3F);
        ((ServerLevel) level).sendParticles(ParticleTypes.ENCHANT, joueur.getX(), joueur.getY() + 1.4, joueur.getZ(), 40, 0.4, 0.5, 0.4, 0.8);
        return InteractionResultHolder.consume(s);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lignes, TooltipFlag flag) {
        lignes.add(Component.translatable("item.survie_potes.notes_savoir_runique.usage").withStyle(ChatFormatting.GRAY));
    }
}
