package fr.survie.potes.paliers;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Lecture du réglage « par_dimension » ("minecraft:the_nether=ascent") : dimension → nom de palier Apotheosis.
 * Sans aucune classe d'Apotheosis (utilisable dans Reglages et dans les tests JUnit).
 */
public final class Correspondance {
    private Correspondance() {}

    /** Noms des paliers d'Apotheosis (WorldTier.getSerializedName), dans l'ordre 1 → 5. */
    public static final List<String> PALIERS = List.of("haven", "frontier", "ascent", "summit", "pinnacle");

    public static boolean entreeValide(String s) {
        int i = s.indexOf('=');
        if (i <= 0) return false;
        String dim = s.substring(0, i).trim();
        String palier = s.substring(i + 1).trim();
        return dim.contains(":") && !dim.contains(" ") && PALIERS.contains(palier);
    }

    /** Entrées invalides ignorées ; si une dimension apparaît deux fois, la dernière gagne. */
    public static Map<String, String> lire(List<? extends String> entrees) {
        Map<String, String> m = new HashMap<>();
        for (String s : entrees) {
            if (!entreeValide(s)) continue;
            int i = s.indexOf('=');
            m.put(s.substring(0, i).trim(), s.substring(i + 1).trim());
        }
        return m;
    }

    /** Palier (nom) pour une dimension (ex. "minecraft:the_nether"). */
    public static String palierPour(Map<String, String> table, String dimension, String defaut) {
        return table.getOrDefault(dimension, PALIERS.contains(defaut) ? defaut : "haven");
    }
}
