package fr.survie.potes.runes;

import fr.survie.potes.magie.MagieIrons;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.api.spells.SpellData;
import io.redspace.ironsspellbooks.registries.ItemRegistry;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Recettes des sorts runiques sur la table : parchemin d'un sort de base AU NIVEAU MAX au centre + exactement les runes de la
 * recette (ordre libre, aucune autre). Le marteau transforme le parchemin ; la recette s'inscrit dans le carnet (livre et plume)
 * du joueur. Classe chargée seulement si Iron's est là.
 */
public final class RecettesRunes {
    record Recette(String cle, Supplier<AbstractSpell> base, String runes, Supplier<AbstractSpell> resultat) {}

    private static final String CARNET = "survie_potes_recettes_runiques";

    static Recette[] recettes() {
        return new Recette[]{ new Recette("sanctuaire_celeste", SpellRegistry.ANGEL_WINGS_SPELL, "zgsa", MagieIrons.SORT_SANCTUAIRE),
                new Recette("teleportation_runique", SpellRegistry.TELEPORT_SPELL, "pvxilf", MagieIrons.SORT_TELEPORTATION) };
    }

    /** Marteau : renvoie la clé de message à afficher. */
    public static String marteau(TableRunesEntite table, Player joueur) {
        ItemStack centre = table.inv.getStackInSlot(TableRunesEntite.CENTRE);
        ISpellContainer sc = ISpellContainer.get(centre);
        SpellData sort = sc == null ? null : sc.getSpellAtIndex(0);
        Set<Character> poses = new HashSet<>();
        int nb = 0;
        for (int i = 1; i < TableRunesEntite.NB; i++)
            if (table.inv.getStackInSlot(i).getItem() instanceof RuneOriginelle r) { poses.add(r.lettre); nb++; }
        for (Recette rec : recettes()) {
            if (sort == null || sort.getSpell() != rec.base().get()) continue;
            Set<Character> voulues = new HashSet<>();
            for (char c : rec.runes().toCharArray()) voulues.add(c);
            if (nb != voulues.size() || !poses.equals(voulues)) continue;
            if (sort.getLevel() < rec.base().get().getMaxLevel()) return "survie_potes.table_runes.niveau_max";
            ItemStack parchemin = new ItemStack(ItemRegistry.SCROLL.get());
            ISpellContainer.createScrollContainer(rec.resultat().get(), 1, parchemin);
            table.inv.setStackInSlot(TableRunesEntite.CENTRE, ItemStack.EMPTY);
            for (int i = 1; i < TableRunesEntite.NB; i++) table.inv.setStackInSlot(i, ItemStack.EMPTY);
            table.inv.setStackInSlot(TableRunesEntite.CENTRE, parchemin);
            if (joueur.level() instanceof ServerLevel sl) {
                var p = table.getBlockPos();
                sl.sendParticles(ParticleTypes.END_ROD, p.getX() + 0.5, p.getY() + 1.1, p.getZ() + 0.5, 30, 0.3, 0.3, 0.3, 0.05);
                sl.playSound(null, p, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1.0F, 1.2F);
            }
            noter(joueur, rec.cle());
            joueur.displayClientMessage(Component.translatable("survie_potes.table_runes.reussite", parchemin.getHoverName()).withStyle(ChatFormatting.GOLD), true);
            return null;
        }
        return "survie_potes.table_runes.inconnue";
    }

    private static void noter(Player j, String cle) {
        ListTag l = j.getPersistentData().getList(CARNET, Tag.TAG_STRING);
        for (Tag t : l) if (cle.equals(t.getAsString())) return;
        l.add(StringTag.valueOf(cle));
        j.getPersistentData().put(CARNET, l);
    }

    /** Livre et plume : écrit dans le tchat les recettes connues du joueur. */
    public static void carnet(Player j) {
        ListTag l = j.getPersistentData().getList(CARNET, Tag.TAG_STRING);
        if (l.isEmpty()) { j.sendSystemMessage(Component.translatable("survie_potes.table_runes.carnet_vide").withStyle(ChatFormatting.GRAY)); return; }
        j.sendSystemMessage(Component.translatable("survie_potes.table_runes.carnet_titre").withStyle(ChatFormatting.GOLD));
        for (Tag t : l) j.sendSystemMessage(Component.literal(" • ").append(Component.translatable("survie_potes.recette." + t.getAsString())).withStyle(ChatFormatting.YELLOW));
    }

    private RecettesRunes() {}
}
