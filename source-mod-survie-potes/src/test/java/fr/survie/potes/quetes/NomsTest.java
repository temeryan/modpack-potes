package fr.survie.potes.quetes;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class NomsTest {
    @Test
    void unSeul() { assertEquals(List.of("Kuibzk"), Noms.parLignes(List.of("Kuibzk"))); }

    @Test
    void deux() { assertEquals(List.of("Kuibzk, Laayana"), Noms.parLignes(List.of("Kuibzk", "Laayana"))); }

    @Test
    void quatrePileUneLigne() { assertEquals(List.of("A, B, C, D"), Noms.parLignes(List.of("A", "B", "C", "D"))); }

    @Test
    void sixSurDeuxLignes() {
        assertEquals(List.of("A, B, C, D,", "E, F"), Noms.parLignes(List.of("A", "B", "C", "D", "E", "F")));
    }

    @Test
    void personne() { assertEquals(List.of(), Noms.parLignes(List.of())); }
}
