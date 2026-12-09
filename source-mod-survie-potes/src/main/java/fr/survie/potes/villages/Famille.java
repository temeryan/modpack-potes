package fr.survie.potes.villages;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;

/** Les 3 familles de bâtiments « venus d'autres mods » qu'on gère, reconnues par l'identifiant de leur modèle (.nbt). */
public enum Famille {
    PRETRE("maison du prêtre (Iron's Spellbooks)"),
    CHARPENTIER("maison du charpentier (Sawmill)"),
    MORE_VILLAGERS("maison More Villagers");

    public final String nom;

    Famille(String nom) { this.nom = nom; }

    private static final Map<StructurePoolElement, Object> CACHE = new WeakHashMap<>();
    private static final Object AUCUNE = new Object();

    /** Identifiant du modèle d'un élément de pool (« mod:chemin »), ou null (élément vide, liste, etc.). */
    public static String modele(StructurePoolElement e) {
        if (e instanceof SinglePoolElement s) {
            return s.template.left().map(Object::toString).orElse(null);
        }
        return null;
    }

    public static Famille de(String modele) {
        if (modele == null) return null;
        if (modele.startsWith("irons_spellbooks:") && modele.contains("priest_house")) return PRETRE;
        if (modele.startsWith("sawmill:")) return CHARPENTIER;
        if (modele.startsWith("morevillagers:village/")) return MORE_VILLAGERS;
        return null;
    }

    /** Famille d'un élément (mise en cache : appelé à chaque tirage de pool pendant la génération). */
    public static Famille de(StructurePoolElement e) {
        Object f;
        synchronized (CACHE) { f = CACHE.get(e); }
        if (f == null) {
            Famille calc = de(modele(e));
            f = calc == null ? AUCUNE : calc;
            synchronized (CACHE) { CACHE.put(e, f); }
        }
        return f == AUCUNE ? null : (Famille) f;
    }
}
