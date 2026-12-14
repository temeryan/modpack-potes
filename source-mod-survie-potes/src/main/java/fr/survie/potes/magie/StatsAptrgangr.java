package fr.survie.potes.magie;

/**
 * Chiffres du sort « Invocation : Aptrgangr » (sans aucune classe d'Iron's ni de Cataclysm : testables seuls).
 * Puissance du sort (Iron's) = (BASE + PAR_NIVEAU × (niveau − 1)) × spell_power × ice_spell_power × multiplicateur de config :
 * sans équipement 60 au niveau 1 → 100 au niveau 5. Vie et attaque = puissance / 100 × l'Aptrgangr sauvage
 * (cataclysm:aptrgangr de Cataclysm 3.33, Aptrgangr_Entity.aptrgangr() : 160 PV, 18 d'attaque).
 * Durée, recharge, incantation : comme « Conjurer : Kobolédiator » de Cataclysm Spellbooks (10 min, 200 s, 4 s).
 */
public final class StatsAptrgangr {
    public static final double VIE_SAUVAGE = 160.0;
    public static final double ATTAQUE_SAUVAGE = 18.0;
    public static final int NIVEAU_MAX = 5;
    public static final int PUISSANCE_BASE = 60;
    public static final int PUISSANCE_PAR_NIVEAU = 10;
    public static final int DUREE = 12000;  // 10 min

    private StatsAptrgangr() {}

    /** Puissance sans équipement (spell_power = ice_spell_power = 1) : 60/70/80/90/100. */
    public static double puissanceDeBase(int niveau) { return PUISSANCE_BASE + PUISSANCE_PAR_NIVEAU * (niveau - 1); }

    public static double vie(double puissance) { return arrondi(VIE_SAUVAGE * puissance / 100.0); }
    public static double attaque(double puissance) { return arrondi(ATTAQUE_SAUVAGE * puissance / 100.0); }

    private static double arrondi(double v) { return Math.round(v * 1000.0) / 1000.0; }
}
