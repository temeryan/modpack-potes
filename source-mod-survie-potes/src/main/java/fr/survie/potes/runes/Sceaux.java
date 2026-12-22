package fr.survie.potes.runes;

import io.redspace.ironsspellbooks.api.spells.IPresetSpellContainer;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.api.spells.SpellSlot;
import io.redspace.ironsspellbooks.item.SpellBook;
import io.redspace.ironsspellbooks.registries.ItemRegistry;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Desceller les sorts (créateur 2026-12-21). Certains livres (Livre du désert, Nécronomicon, Livre de l'évocateur…) et beaucoup
 * d'armes (Excalibur, Misère, Lame boréale…) ont des sorts VERROUILLÉS : la table d'inscription refuse de les sortir.
 * Sur la table des runes : l'objet au centre + une rune naissante dans l'alvéole du haut (rien d'autre) + le marteau →
 * une seule rune naissante pour TOUS les sorts scellés de l'objet.
 * - Livre : les sceaux se brisent, les sorts restent dans le livre, devenus normaux → la table d'inscription d'Iron's en tire des
 *   parchemins comme d'habitude.
 * - Autre objet (arme, bijou) : la table d'inscription n'accepte que les livres → les sorts scellés sortent tout de suite en
 *   parchemins (donnés au joueur) ; l'objet garde ses cases vides, où l'Enclume arcanique peut graver un autre sort.
 * Classe chargée seulement quand Iron's est là.
 */
public final class Sceaux {
    /** Sorts de l'objet (même si son contenu prédéfini n'a pas encore été écrit sur la pile). */
    private static ISpellContainer conteneur(ItemStack s) {
        if (s.isEmpty()) return null;
        if (ISpellContainer.isSpellContainer(s)) return ISpellContainer.get(s);
        if (s.getItem() instanceof IPresetSpellContainer p) {
            ItemStack c = s.copy();
            p.initializeSpellContainer(c);
            return ISpellContainer.isSpellContainer(c) ? ISpellContainer.get(c) : null;
        }
        return null;
    }

    public static boolean scelle(ItemStack s) {
        // un parchemin d'Iron's range TOUJOURS son sort « verrouillé » (createScrollContainer) : ce n'est pas un sceau à briser,
        // c'est l'ingrédient normal des recettes runiques (bug 1.19–1.20.0 : la table ne faisait plus que desceller)
        if (TableRunesMenu.estParchemin(s)) return false;
        ISpellContainer c = conteneur(s);
        if (c == null) return false;
        for (SpellSlot sl : c.getActiveSpells()) if (sl.isLocked()) return true;
        return false;
    }

    /** Objet scellé au centre, rune naissante en haut, toutes les autres alvéoles vides. */
    public static boolean pret(TableRunesEntite t) {
        if (!scelle(t.inv.getStackInSlot(TableRunesEntite.CENTRE))) return false;
        if (!(t.inv.getStackInSlot(1).getItem() instanceof RuneNaissante)) return false;
        for (int i = 2; i < TableRunesEntite.NB; i++) if (!t.inv.getStackInSlot(i).isEmpty()) return false;
        return true;
    }

    public static void desceller(TableRunesEntite t, Player joueur) {
        ItemStack obj = t.inv.getStackInSlot(TableRunesEntite.CENTRE).copy();
        if (!ISpellContainer.isSpellContainer(obj) && obj.getItem() instanceof IPresetSpellContainer p) p.initializeSpellContainer(obj);
        var m = ISpellContainer.get(obj).mutableCopy();
        boolean livre = obj.getItem() instanceof SpellBook;
        List<ItemStack> parchemins = new ArrayList<>();
        int n = 0;
        for (SpellSlot sl : new ArrayList<>(m.getActiveSpells())) {
            if (!sl.isLocked()) continue;
            m.removeSpellAtIndex(sl.index());
            if (livre) m.addSpellAtIndex(sl.getSpell(), sl.getLevel(), sl.index(), false);
            else {
                ItemStack p = new ItemStack(ItemRegistry.SCROLL.get());
                ISpellContainer.createScrollContainer(sl.getSpell(), sl.getLevel(), p);
                parchemins.add(p);
            }
            n++;
        }
        ISpellContainer.set(obj, m.toImmutable());
        t.inv.setStackInSlot(1, ItemStack.EMPTY);
        t.inv.setStackInSlot(TableRunesEntite.CENTRE, obj);
        for (ItemStack p : parchemins) if (!joueur.getInventory().add(p)) joueur.drop(p, false);
        if (joueur.level() instanceof ServerLevel sl) {
            var pos = t.getBlockPos();
            sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 30, 0.3, 0.2, 0.3, 0.04);
            sl.sendParticles(ParticleTypes.ENCHANT, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 40, 0.4, 0.4, 0.4, 0.6);
            sl.playSound(null, pos, SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 1.0F, 0.8F);
            sl.playSound(null, pos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 0.8F, 0.9F);
        }
        joueur.displayClientMessage(Component.translatable(livre ? "survie_potes.table_runes.descelle_livre" : "survie_potes.table_runes.descelle_objet",
                n, obj.getHoverName()).withStyle(ChatFormatting.GOLD), true);
    }

    private Sceaux() {}
}
