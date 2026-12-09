package fr.survie.potes.butin;

import fr.survie.potes.Reglages;
import java.util.List;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.ChatFormatting;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Partie Minecraft de la règle (sans Lootr) : quels objets sont ciblés, réduction d'un inventaire, message. */
public final class ButinPartage {
    private ButinPartage() {}

    /** Composants d'Apotheosis lus par leur nom (aucune dépendance de compilation vers Apotheosis). */
    private static final ResourceLocation APOTH_RARETE = ResourceLocation.fromNamespaceAndPath("apotheosis", "rarity");
    private static final ResourceLocation APOTH_AFFIXES = ResourceLocation.fromNamespaceAndPath("apotheosis", "affixes");

    /** Vrai si l'entrée de config (id ou #tag) désigne cet objet. */
    static boolean correspond(ItemStack stack, String entree) {
        String e = entree.trim();
        if (e.startsWith("#")) {
            ResourceLocation id = ResourceLocation.tryParse(e.substring(1));
            return id != null && stack.is(TagKey.create(Registries.ITEM, id));
        }
        ResourceLocation id = ResourceLocation.tryParse(e);
        return id != null && BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(id);
    }

    static boolean dansListe(ItemStack stack, List<? extends String> liste) {
        for (String e : liste) if (correspond(stack, e)) return true;
        return false;
    }

    public static boolean aAffixesApotheosis(ItemStack stack) {
        return aComposant(stack, APOTH_RARETE) || aComposant(stack, APOTH_AFFIXES);
    }

    private static boolean aComposant(ItemStack stack, ResourceLocation id) {
        DataComponentType<?> type = BuiltInRegistries.DATA_COMPONENT_TYPE.get(id);
        return type != null && stack.has(type);
    }

    /** L'objet est-il concerné par la réduction (selon la config) ? */
    public static boolean estCible(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (dansListe(stack, Reglages.OBJETS_EXCLUS.get())) return false;
        if (dansListe(stack, Reglages.OBJETS_CIBLES.get())) return true;
        return Reglages.AFFIXES_APOTHEOSIS.get() && aAffixesApotheosis(stack);
    }

    /** Objet ciblé pour l'affichage de la commande (même règle, sans la config des affixes). */
    public static boolean estCibleParListe(Item item) {
        ItemStack s = new ItemStack(item);
        return !dansListe(s, Reglages.OBJETS_EXCLUS.get()) && dansListe(s, Reglages.OBJETS_CIBLES.get());
    }

    /**
     * Réduit les objets ciblés de l'inventaire.
     * @return nombre d'objets retirés (0 = rien n'a changé)
     */
    public static int reduire(Container inv, int pourcentage, RandomSource hasard) {
        if (pourcentage >= 100) return 0;
        int retires = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!estCible(s)) continue;
            int avant = s.getCount();
            int apres = ReductionButin.reduireQuantite(avant, pourcentage, hasard::nextDouble);
            if (apres == avant) continue;
            retires += avant - apres;
            if (apres <= 0) inv.setItem(i, ItemStack.EMPTY);
            else s.setCount(apres);
        }
        if (retires > 0) inv.setChanged();
        return retires;
    }

    /** « Butin partagé : ce coffre a déjà été pillé par N joueur(s) ; vous recevez X % … » (gris, dans le chat). */
    public static void prevenir(ServerPlayer joueur, int rang, int pourcentage) {
        if (!Reglages.MESSAGE.get()) return;
        boolean un = rang == 1;
        String cle = "survie_potes.butin_partage.message." + (un ? "un" : "plusieurs");
        // Texte français de secours : affiché si le client n'a pas le mod (fichier de langue absent).
        String secours = "Butin partagé : ce coffre a déjà été pillé par %s joueur" + (un ? "" : "s")
                + " ; vous recevez %s %% des objets de valeur (minerais, lingots, gemmes, essence arcanique, objets à affixes).";
        MutableComponent m = Component.translatableWithFallback(cle, secours, rang, pourcentage);
        joueur.sendSystemMessage(m.withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}
