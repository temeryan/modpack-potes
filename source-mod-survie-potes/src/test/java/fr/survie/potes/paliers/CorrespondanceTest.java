package fr.survie.potes.paliers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class CorrespondanceTest {
    private static final Map<String, String> T = Correspondance.lire(List.of("minecraft:the_nether=ascent", "minecraft:the_end=pinnacle"));

    @Test
    void nether() { assertEquals("ascent", Correspondance.palierPour(T, "minecraft:the_nether", "haven")); }

    @Test
    void end() { assertEquals("pinnacle", Correspondance.palierPour(T, "minecraft:the_end", "haven")); }

    @Test
    void autresDimensions() {
        assertEquals("haven", Correspondance.palierPour(T, "minecraft:overworld", "haven"));
        assertEquals("haven", Correspondance.palierPour(T, "twilightforest:twilight_forest", "haven"));
    }

    @Test
    void defautInvalide() { assertEquals("haven", Correspondance.palierPour(T, "minecraft:overworld", "n_importe_quoi")); }

    @Test
    void entrees() {
        assertTrue(Correspondance.entreeValide("minecraft:the_nether=ascent"));
        assertTrue(Correspondance.entreeValide(" minecraft:the_end = pinnacle "));
        assertFalse(Correspondance.entreeValide("minecraft:the_nether=ascension"));
        assertFalse(Correspondance.entreeValide("the_nether=ascent"));
        assertFalse(Correspondance.entreeValide("=ascent"));
        assertFalse(Correspondance.entreeValide("minecraft:the_nether"));
    }

    @Test
    void invalidesIgnorees() {
        assertEquals(Map.of("minecraft:the_end", "summit"),
                Correspondance.lire(List.of("faux", "minecraft:the_end=pinnacle", "minecraft:the_end=summit")));
    }
}
