package fr.survie.potes.butin;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class ReductionButinTest {
    private static final List<Integer> DEFAUT = List.of(100, 75, 50, 30);

    @Test
    void pourcentageParRang() {
        assertEquals(100, ReductionButin.pourcentagePourRang(0, DEFAUT));
        assertEquals(75, ReductionButin.pourcentagePourRang(1, DEFAUT));
        assertEquals(50, ReductionButin.pourcentagePourRang(2, DEFAUT));
        assertEquals(30, ReductionButin.pourcentagePourRang(3, DEFAUT));
        assertEquals(30, ReductionButin.pourcentagePourRang(4, DEFAUT));
        assertEquals(30, ReductionButin.pourcentagePourRang(57, DEFAUT));
        assertEquals(100, ReductionButin.pourcentagePourRang(3, List.of()));
        assertEquals(100, ReductionButin.pourcentagePourRang(1, List.of(100, 150)));
        assertEquals(0, ReductionButin.pourcentagePourRang(1, List.of(100, -5)));
    }

    @Test
    void quantitesExactes() {
        assertEquals(8, ReductionButin.reduireQuantite(8, 100, () -> 0.0));
        assertEquals(6, ReductionButin.reduireQuantite(8, 75, () -> 0.999));   // 8 × 0,75 = 6 pile
        assertEquals(4, ReductionButin.reduireQuantite(8, 50, () -> 0.0));
        assertEquals(0, ReductionButin.reduireQuantite(8, 0, () -> 0.0));
        assertEquals(0, ReductionButin.reduireQuantite(0, 75, () -> 0.0));
    }

    @Test
    void arrondiAuHasard() {
        // 5 × 0,30 = 1,5 → 1 ou 2 selon le hasard (seuil 0,5)
        assertEquals(2, ReductionButin.reduireQuantite(5, 30, () -> 0.49));
        assertEquals(1, ReductionButin.reduireQuantite(5, 30, () -> 0.50));
        // objet seul à 75 % : gardé si hasard < 0,75
        assertEquals(1, ReductionButin.reduireQuantite(1, 75, () -> 0.74));
        assertEquals(0, ReductionButin.reduireQuantite(1, 75, () -> 0.75));
    }

    @Test
    void moyenneEgaleAuPourcentage() {
        Random r = new Random(42);
        for (int pct : new int[] {75, 50, 30}) {
            for (int q : new int[] {1, 3, 7, 64}) {
                long total = 0;
                int n = 200_000;
                for (int i = 0; i < n; i++) total += ReductionButin.reduireQuantite(q, pct, r::nextDouble);
                double attendu = q * pct / 100.0;
                assertEquals(attendu, (double) total / n, 0.02 * Math.max(1, attendu), "q=" + q + " pct=" + pct);
            }
        }
    }
}
