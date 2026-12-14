package fr.survie.potes.benedictions;

/**
 * Courbes des 3 bénédictions de combat d'Ancient Remnants, refaites par notre mod (décision du créateur 2026-12-14, option B).
 * Toutes rendent une FRACTION (0,5 = 50 %). Aucune classe Minecraft ici (testé par BenedictionsTest).
 *
 * Original (Ancient Remnants 1.5.2, code mort dans NeoForge) : bonus = 1 × easeInCircle(t) → jusqu'à ×2.
 * Nous : même forme de courbe, mise à l'échelle du plafond (« max ») réglé dans survie_potes-common.toml.
 */
public final class Courbes {
    /** Distance (blocs) à laquelle le Chasseur atteint son plafond (comme l'original). */
    public static final double CHASSEUR_DISTANCE_MAX = 64.0;
    /** Nombre de monstres hostiles à 12 blocs ou moins pour lequel le Guerrier atteint son plafond (comme l'original). */
    public static final double GUERRIER_MONSTRES_MAX = 12.0;
    /** Rayon (blocs, boîte autour du joueur comme l'original) où l'on compte les monstres du Guerrier. */
    public static final double GUERRIER_RAYON = 12.0;

    /** Sentinelle : (part de vie restante, part du plafond atteinte), interpolée en ligne droite entre ces points. */
    static final double[][] SENTINELLE_POINTS = {{1.0, 0.0}, {0.5, 0.25}, {0.25, 0.6}, {0.10, 1.0}};

    private Courbes() {}

    static double borne01(double t) {
        return t < 0 ? 0 : (t > 1 ? 1 : t);
    }

    /** easeInCircle de Fragmentum : 1 − √(1 − t²). */
    static double easeInCircle(double t) {
        t = borne01(t);
        return 1.0 - Math.sqrt(1.0 - t * t);
    }

    /** Chasseur : bonus de dégâts d'un tir selon la distance tireur → cible (blocs). */
    public static double chasseur(double distance, double max) {
        return max * easeInCircle(distance / CHASSEUR_DISTANCE_MAX);
    }

    /** Guerrier : bonus de dégâts au corps à corps selon le nombre de monstres hostiles autour du joueur. */
    public static double guerrier(int monstres, double max) {
        return max * easeInCircle(monstres / GUERRIER_MONSTRES_MAX);
    }

    /** Sentinelle : réduction des dégâts subis selon la part de vie restante (1 = pleine vie). */
    public static double sentinelle(double partVie, double max) {
        double[][] p = SENTINELLE_POINTS;
        if (partVie >= p[0][0]) return 0.0;
        for (int i = 1; i < p.length; i++) {
            if (partVie >= p[i][0]) {
                double t = (p[i - 1][0] - partVie) / (p[i - 1][0] - p[i][0]);
                return max * (p[i - 1][1] + t * (p[i][1] - p[i - 1][1]));
            }
        }
        return max * p[p.length - 1][1];
    }

    /** Pourcentage arrondi (0,169 → 17) pour les infobulles et le log. */
    public static int pourcent(double fraction) {
        return (int) Math.round(fraction * 100.0);
    }
}
