package fr.survie.potes.runes;

import fr.survie.potes.magie.MagieIrons;
import fr.survie.potes.runes.savoir.Savoir;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.api.spells.SpellData;
import io.redspace.ironsspellbooks.registries.ItemRegistry;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Recettes des sorts runiques sur la table (créateur 2026-12-20 : la POSITION de chaque rune compte). Parchemin du sort de base
 * au niveau max au centre + chaque rune dans SON alvéole (0 = en haut, sens des aiguilles d'une montre), les autres alvéoles vides.
 * On peut trouver une recette en devinant : la réussir l'inscrit entièrement dans le grand livre. Chargée seulement si Iron's est là.
 */
public final class RecettesRunes {
    public record Recette(String cle, Supplier<AbstractSpell> base, String iconeBase, Map<Integer, Character> positions,
                          Supplier<AbstractSpell> resultat, int lignes) {}

    private static Map<Integer, Character> pos(Object... p) {
        Map<Integer, Character> m = new LinkedHashMap<>();
        for (int i = 0; i < p.length; i += 2) m.put((Integer) p[i], (Character) p[i + 1]);
        return m;
    }

    /** Ordre = ordre des pages du grand livre. */
    public static final List<Recette> TOUTES = List.of(
            // Zénith en haut, Souffle à droite, Aube en bas, Gravité à gauche (boussole céleste)
            new Recette("sanctuaire_celeste", SpellRegistry.ANGEL_WINGS_SPELL, "angel_wing", pos(0, 'z', 3, 's', 5, 'a', 7, 'g'), MagieIrons.SORT_SANCTUAIRE, 5),
            // Passage en haut, Nexus en bas, Voile / Lien, Infini / Flux de part et d'autre (symétrique)
            new Recette("teleportation_runique", SpellRegistry.TELEPORT_SPELL, "teleport", pos(0, 'p', 2, 'v', 3, 'i', 5, 'x', 7, 'f', 8, 'l'), MagieIrons.SORT_TELEPORTATION, 5),
            // pentagone : Ygg en haut, puis Souffle, Aube, Cycle, Harmonie
            new Recette("jardin_ygg", SpellRegistry.OAKSKIN_SPELL, "oakskin", pos(0, 'y', 2, 's', 4, 'a', 6, 'c', 8, 'h'), MagieIrons.SORT_YGG, 6),
            // Lien en haut, Néant à droite-bas, Voile en bas (créateur 2026-12-21 : 3 runes, Cycle retiré)
            new Recette("aspect_vampirique", SpellRegistry.DEVOUR_SPELL, "devour", pos(0, 'l', 3, 'n', 5, 'v'), MagieIrons.SORT_VAMPIRE, 5));

    public static Recette parCle(String cle) {
        for (Recette r : TOUTES) if (r.cle().equals(cle)) return r;
        return null;
    }

    /** Marteau : renvoie la clé de message à afficher (null = réussite, message déjà envoyé). */
    public static String marteau(TableRunesEntite table, Player joueur) {
        ItemStack centre = table.inv.getStackInSlot(TableRunesEntite.CENTRE);
        ISpellContainer sc = ISpellContainer.get(centre);
        SpellData sort = sc == null ? null : sc.getSpellAtIndex(0);
        for (Recette rec : TOUTES) {
            if (sort == null || sort.getSpell() != rec.base().get()) continue;
            boolean ok = true;
            for (int i = 0; i < 10 && ok; i++) {
                ItemStack s = table.inv.getStackInSlot(i + 1);
                Character voulu = rec.positions().get(i);
                if (voulu == null) ok = s.isEmpty();
                else ok = s.getItem() instanceof RuneOriginelle r && r.lettre == voulu;
            }
            if (!ok) continue;
            if (sort.getLevel() < rec.base().get().getMaxLevel()) return "survie_potes.table_runes.niveau_max";
            ItemStack parchemin = new ItemStack(ItemRegistry.SCROLL.get());
            ISpellContainer.createScrollContainer(rec.resultat().get(), 1, parchemin);
            for (int i = 1; i < TableRunesEntite.NB; i++) table.inv.setStackInSlot(i, ItemStack.EMPTY);
            table.inv.setStackInSlot(TableRunesEntite.CENTRE, parchemin);
            if (joueur.level() instanceof ServerLevel sl) {
                var p = table.getBlockPos();
                sl.sendParticles(ParticleTypes.END_ROD, p.getX() + 0.5, p.getY() + 1.1, p.getZ() + 0.5, 30, 0.3, 0.3, 0.3, 0.05);
                sl.playSound(null, p, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1.0F, 1.2F);
            }
            boolean valide = joueur instanceof ServerPlayer sp && Savoir.fabrique(sp, rec);
            joueur.displayClientMessage(Component.translatable("survie_potes.table_runes.reussite", parchemin.getHoverName()).withStyle(ChatFormatting.GOLD), true);
            if (!valide) joueur.sendSystemMessage(Component.translatable("survie_potes.table_runes.sans_premiere_page").withStyle(ChatFormatting.GRAY));
            return null;
        }
        return "survie_potes.table_runes.inconnue";
    }

    private RecettesRunes() {}
}
