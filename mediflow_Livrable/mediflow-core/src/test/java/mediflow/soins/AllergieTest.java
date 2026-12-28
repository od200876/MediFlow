package mediflow.soins;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class AllergieTest {

    @Test
    void uneAllergieConserveSesValeurs() {
        Allergie a = new Allergie("pénicilline", GraviteAllergie.SEVERE);
        assertEquals("pénicilline", a.substance());
        assertEquals(GraviteAllergie.SEVERE, a.gravite());
    }

    @Test
    void laSubstanceEtLaGraviteSontObligatoires() {
        assertThrows(IllegalArgumentException.class, () -> new Allergie(" ", GraviteAllergie.LEGERE));
        assertThrows(IllegalArgumentException.class, () -> new Allergie(null, GraviteAllergie.LEGERE));
        assertThrows(NullPointerException.class, () -> new Allergie("latex", null));
    }
}
