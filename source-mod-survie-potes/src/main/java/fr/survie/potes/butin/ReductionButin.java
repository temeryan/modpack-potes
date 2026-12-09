package fr.survie.potes.butin;

import java.util.List;
import java.util.function.DoubleSupplier;

/**
 * Règle du butin partagé, en calcul pur (sans Minecraft) pour être testée seule.
 *
 * <p>Rang = nombre de joueurs DISTINCTS qui ont déjà ouvert ce conteneur avant le joueur (0 = premier).
 * Le pourcentage du rang est lu dans la liste de la config (le dernier sert pour tous les rangs suivants).
 * Pour une pile ciblée de N objets : N × pourcentage, arrondi au hasard (partie fractionnaire = probabilité
 * d'avoir un objet de plus). Pour un objet seul (arme à affixes…) cela revient à le garder avec une
 * probabilité égale au pourcentage.
 */
public final class ReductionButin {
    private ReductionButin() {}

    /** Pourcentage (0–100) pour ce rang ; liste vide → 100. Valeurs hors 0–100 ramenées dans l'intervalle. */
    public static int pourcentagePourRang(int rang, List<? extends Number> pourcentages) {
        if (pourcentages == null || pourcentages.isEmpty() || rang < 0) return 100;
        int i = Math.min(rang, pourcentages.size() - 1);
        return Math.max(0, Math.min(100, pourcentages.get(i).intValue()));
    }

    /**
     * Nouvelle quantité d'une pile ciblée : floor(n × p) + 1 avec la probabilité de la partie fractionnaire.
     * @param hasard nombre au hasard dans [0, 1)
     */
    public static int reduireQuantite(int quantite, int pourcentage, DoubleSupplier hasard) {
        if (quantite <= 0) return 0;
        if (pourcentage >= 100) return quantite;
        if (pourcentage <= 0) return 0;
        long centiemes = (long) quantite * pourcentage;   // quantité × p, en centièmes (calcul exact)
        int entier = (int) (centiemes / 100);
        int reste = (int) (centiemes % 100);
        if (reste > 0 && hasard.getAsDouble() * 100 < reste) entier++;
        return entier;
    }
}
