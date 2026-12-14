package fr.survie.potes.magie;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StatsAptrgangrTest {
    @Test
    void puissanceParNiveau() {
        double[] attendu = {60, 70, 80, 90, 100};
        for (int n = 1; n <= 5; n++) assertEquals(attendu[n - 1], StatsAptrgangr.puissanceDeBase(n), 1e-9);
    }

    @Test
    void vieEtAttaqueSansEquipement() {
        double[] vie = {96, 112, 128, 144, 160};
        double[] attaque = {10.8, 12.6, 14.4, 16.2, 18};
        for (int n = 1; n <= 5; n++) {
            double p = StatsAptrgangr.puissanceDeBase(n);
            assertEquals(vie[n - 1], StatsAptrgangr.vie(p), 1e-9);
            assertEquals(attaque[n - 1], StatsAptrgangr.attaque(p), 1e-9);
        }
    }

    @Test
    void puissanceDeGlace() {  // +20 % / +50 % de puissance de glace multiplient tout
        assertEquals(115.2, StatsAptrgangr.vie(60 * 1.2), 1e-9);
        assertEquals(240, StatsAptrgangr.vie(100 * 1.5), 1e-9);
        assertEquals(27, StatsAptrgangr.attaque(100 * 1.5), 1e-9);
    }
}
