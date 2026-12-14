package fr.survie.potes.benedictions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CourbesTest {
    @Test
    void formeOriginale() {
        // l'original (plafond ×2 = +100 %) : +3 % @16, +13 % @32, +34 % @48, +100 % @64
        assertEquals(3, Courbes.pourcent(Courbes.chasseur(16, 1.0)));
        assertEquals(13, Courbes.pourcent(Courbes.chasseur(32, 1.0)));
        assertEquals(34, Courbes.pourcent(Courbes.chasseur(48, 1.0)));
        assertEquals(100, Courbes.pourcent(Courbes.chasseur(64, 1.0)));
    }

    @Test
    void chasseurPlafonne() {
        assertEquals(0, Courbes.pourcent(Courbes.chasseur(0, 0.5)));
        assertEquals(2, Courbes.pourcent(Courbes.chasseur(16, 0.5)));
        assertEquals(7, Courbes.pourcent(Courbes.chasseur(32, 0.5)));
        assertEquals(17, Courbes.pourcent(Courbes.chasseur(48, 0.5)));
        assertEquals(50, Courbes.pourcent(Courbes.chasseur(64, 0.5)));
        assertEquals(50, Courbes.pourcent(Courbes.chasseur(500, 0.5)));
    }

    @Test
    void guerrierPlafonne() {
        assertEquals(0, Courbes.pourcent(Courbes.guerrier(0, 0.5)));
        assertEquals(2, Courbes.pourcent(Courbes.guerrier(3, 0.5)));
        assertEquals(7, Courbes.pourcent(Courbes.guerrier(6, 0.5)));
        assertEquals(17, Courbes.pourcent(Courbes.guerrier(9, 0.5)));
        assertEquals(50, Courbes.pourcent(Courbes.guerrier(12, 0.5)));
        assertEquals(50, Courbes.pourcent(Courbes.guerrier(40, 0.5)));
    }

    @Test
    void sentinelle() {
        assertEquals(0, Courbes.pourcent(Courbes.sentinelle(1.0, 0.2)));
        assertEquals(5, Courbes.pourcent(Courbes.sentinelle(0.5, 0.2)));
        assertEquals(12, Courbes.pourcent(Courbes.sentinelle(0.25, 0.2)));
        assertEquals(20, Courbes.pourcent(Courbes.sentinelle(0.10, 0.2)));
        assertEquals(20, Courbes.pourcent(Courbes.sentinelle(0.01, 0.2)));
        // monte sans à-coup quand la vie baisse
        double avant = -1;
        for (int i = 100; i >= 0; i--) {
            double r = Courbes.sentinelle(i / 100.0, 0.2);
            assertTrue(r >= avant && r <= 0.2 + 1e-9);
            avant = r;
        }
    }
}
