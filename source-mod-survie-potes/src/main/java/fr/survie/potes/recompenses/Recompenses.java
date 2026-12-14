package fr.survie.potes.recompenses;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * /survie_potes recompense … : objets AU HASARD des récompenses de quêtes « Gros boss » (FTB Quests n'a pas de récompense
 * « parchemin / gemme au hasard » : une récompense « commande » appelle ceci, avec les droits op 2 donnés par FTB).
 * L'objet va dans l'inventaire (au sol s'il est plein) et le joueur lit « Récompense : [objet] » dans le tchat.
 */
public final class Recompenses {
    private Recompenses() {}

    public static LiteralArgumentBuilder<CommandSourceStack> commande() {
        LiteralArgumentBuilder<CommandSourceStack> r = Commands.literal("recompense");
        if (ModList.get().isLoaded("irons_spellbooks")) r.then(ParcheminIrons.commande()).then(ParcheminIrons.essai());
        if (ModList.get().isLoaded("apotheosis")) r.then(GemmeApotheosis.commande()).then(GemmeApotheosis.essai());
        return r;
    }

    static void donner(ServerPlayer j, ItemStack s) {
        Component nom = s.getDisplayName();
        ItemHandlerHelper.giveItemToPlayer(j, s);
        j.sendSystemMessage(Component.translatable("survie_potes.recompense.recue", nom).withStyle(ChatFormatting.GOLD));
    }
}
