package fr.survie.potes.armures;

import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;

/**
 * Armures de mage à la reforge d'Apotheosis (créateur 2026-12-21). Une armure « de mage » donne de base au moins une stat
 * d'Iron's (mana, puissance de sort ou d'école, résistance aux sorts…). Sur elle, on RETIRE les stats de défense physique
 * (armure, armure en %, robustesse, dégâts physiques réduits, recul, effet Résistance) et on AJOUTE les stats de mage
 * (affixes survie_potes:mage/…, pack de règles §12 : mana max, régénération, puissance de son école, résistance aux sorts,
 * coût en mana, temps d'incantation). Ces stats de mage ne tombent jamais sur une armure normale.
 */
public final class ArmuresMage {
    /** Stats de défense physique retirées des armures de mage. */
    public static final Set<ResourceLocation> RETIREES = Set.of(
            ResourceLocation.parse("apotheosis:armor/attribute/ironforged"),
            ResourceLocation.parse("apotheosis:armor/attribute/adamantine"),
            ResourceLocation.parse("apotheosis:armor/attribute/steel_touched"),
            ResourceLocation.parse("apotheosis:armor/attribute/stalwart"),
            ResourceLocation.parse("apotheosis:armor/dmg_reduction/blockading"),
            ResourceLocation.parse("apotheosis:armor/mob_effect/bolstering"));

    public static boolean estMage(ItemStack s) {
        if (!(s.getItem() instanceof ArmorItem)) return false;
        for (var e : s.getAttributeModifiers().modifiers()) {
            ResourceLocation id = BuiltInRegistries.ATTRIBUTE.getKey(e.attribute().value());
            if (id != null && id.getNamespace().equals("irons_spellbooks")) return true;
        }
        return false;
    }

    /** Cette stat peut-elle tomber sur cet objet ? (en plus des règles d'Apotheosis) */
    public static boolean permise(ItemStack s, ResourceLocation affixe) {
        boolean deMage = affixe.getNamespace().equals("survie_potes") && affixe.getPath().startsWith("mage/");
        if (deMage) return estMage(s);
        return !RETIREES.contains(affixe) || !estMage(s);
    }

    private ArmuresMage() {}
}
