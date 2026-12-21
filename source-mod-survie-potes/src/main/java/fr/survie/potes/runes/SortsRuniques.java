package fr.survie.potes.runes;

import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;

/**
 * Sorts RUNIQUES (créateur 2026-12-20) : un seul niveau, leur puissance dépend du porteur (puissance de l'école) → on n'affiche
 * jamais « Niveau 1 ». Les mixins sur Iron's (TooltipsUtils, roue des sorts) remplacent « Niveau %s » par « Sort runique ».
 */
public final class SortsRuniques {
    public static final Set<ResourceLocation> IDS = Set.of(
            ResourceLocation.fromNamespaceAndPath("survie_potes", "sanctuaire_celeste"),
            ResourceLocation.fromNamespaceAndPath("survie_potes", "teleportation_runique"),
            ResourceLocation.fromNamespaceAndPath("survie_potes", "jardin_ygg"),
            ResourceLocation.fromNamespaceAndPath("survie_potes", "aspect_vampirique"));
    public static final String MARQUE = "survie_potes.marque_runique";

    public static boolean estRunique(ResourceLocation id) { return id != null && IDS.contains(id); }

    /** Remplace « Niveau %s » quand l'argument est notre marque (niveau d'un sort runique) ; sinon, appel normal. */
    public static MutableComponent remplacer(String cle, Object[] args) {
        if (args != null && args.length == 1 && args[0] instanceof Component c && c.getContents() instanceof TranslatableContents tc
                && MARQUE.equals(tc.getKey()) && (cle.equals("tooltip.irons_spellbooks.level") || cle.equals("ui.irons_spellbooks.level")))
            return Component.translatable("survie_potes.sort_runique");
        return Component.translatable(cle, args);
    }

    private SortsRuniques() {}
}
