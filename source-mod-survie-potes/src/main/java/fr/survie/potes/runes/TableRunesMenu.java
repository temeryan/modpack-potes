package fr.survie.potes.runes;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;

/**
 * Interface de la table : cercle magique (style Reforging Table d'Apotheosis), parchemin au centre, 10 alvéoles sur un cercle.
 * Boutons : 0 = marteau (lancer), 1 = livre et plume (carnet des recettes). Les recettes ne sont pas encore écrites.
 */
public class TableRunesMenu extends AbstractContainerMenu {
    /** Positions (centre des alvéoles) dans l'interface, mêmes valeurs que la maquette runes/gui/gui_cercle.py. */
    public static final int CX = 88, CY = 84;
    public static final int[][] ALVEOLES = {{88, 36}, {116, 45}, {134, 69}, {134, 99}, {116, 123}, {88, 132}, {60, 123}, {42, 99}, {42, 69}, {60, 45}};
    public static final int BOUTON_MARTEAU = 0, BOUTON_LIVRE = 1;

    public final TableRunesEntite table;
    private final ContainerLevelAccess acces;

    public TableRunesMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, (TableRunesEntite) inv.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public TableRunesMenu(int id, Inventory inv, TableRunesEntite table) {
        super(Runes.TABLE_MENU.get(), id);
        this.table = table;
        this.acces = ContainerLevelAccess.create(table.getLevel(), table.getBlockPos());
        addSlot(new SlotItemHandler(table.inv, TableRunesEntite.CENTRE, CX - 8, CY - 8));
        for (int i = 0; i < 10; i++) addSlot(new SlotItemHandler(table.inv, i + 1, ALVEOLES[i][0] - 8, ALVEOLES[i][1] - 8));
        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 9; c++) addSlot(new Slot(inv, 9 + r * 9 + c, 9 + c * 18, 185 + r * 18));
        for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, 9 + c * 18, 243));
    }

    /** Case centrale : un parchemin de sort d'Iron's Spells. */
    public static boolean estParchemin(ItemStack s) {
        return "irons_spellbooks:scroll".equals(BuiltInRegistries.ITEM.getKey(s.getItem()).toString());
    }

    /** Case centrale aussi : un objet aux sorts scellés (livre, arme…), à desceller avec une rune naissante. */
    public static boolean estScelle(ItemStack s) {
        return net.neoforged.fml.ModList.get().isLoaded("irons_spellbooks") && Sceaux.scelle(s);
    }

    @Override
    public boolean stillValid(Player joueur) { return stillValid(acces, joueur, Runes.TABLE.get()); }

    @Override
    public ItemStack quickMoveStack(Player joueur, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack s = slot.getItem(), copie = s.copy();
        int nbTable = TableRunesEntite.NB;
        if (index < nbTable) {
            if (!moveItemStackTo(s, nbTable, slots.size(), true)) return ItemStack.EMPTY;
        } else if (s.getItem() instanceof RuneOriginelle) {
            if (!moveItemStackTo(s, 1, nbTable, false)) return ItemStack.EMPTY;
        } else if (s.getItem() instanceof RuneNaissante) {
            if (!moveItemStackTo(s, 1, 2, false)) return ItemStack.EMPTY;
        } else if (estParchemin(s) || estScelle(s)) {
            if (!moveItemStackTo(s, 0, 1, false)) return ItemStack.EMPTY;
        } else return ItemStack.EMPTY;
        if (s.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copie;
    }

    @Override
    public boolean clickMenuButton(Player joueur, int id) {
        if (joueur.level().isClientSide) return true;
        boolean irons = net.neoforged.fml.ModList.get().isLoaded("irons_spellbooks");
        String cle;
        if (id == BOUTON_LIVRE) return true;          // le grand livre s'ouvre côté client (EcranGrandLivre)
        else if (table.inv.getStackInSlot(TableRunesEntite.CENTRE).isEmpty()) cle = "survie_potes.table_runes.sans_parchemin";
        else if (irons && Sceaux.scelle(table.inv.getStackInSlot(TableRunesEntite.CENTRE))) {
            if (Sceaux.pret(table)) { Sceaux.desceller(table, joueur); cle = null; }
            else cle = "survie_potes.table_runes.sceau_aide";
        }
        else if (!table.aDesRunes()) cle = "survie_potes.table_runes.sans_runes";
        else cle = irons ? RecettesRunes.marteau(table, joueur) : "survie_potes.table_runes.inconnue";
        if (cle != null) joueur.displayClientMessage(Component.translatable(cle).withStyle(ChatFormatting.LIGHT_PURPLE), true);
        return true;
    }
}
