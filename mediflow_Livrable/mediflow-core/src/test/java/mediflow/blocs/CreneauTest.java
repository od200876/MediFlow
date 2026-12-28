package mediflow.blocs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class CreneauTest {

    private static final Instant T0 = Instant.parse("2026-12-04T10:00:00Z");

    private static Creneau creneau(int debutMin, int finMin) {
        return new Creneau(T0.plusSeconds(debutMin * 60L), T0.plusSeconds(finMin * 60L));
    }

    @Test
    void laDureeEstLaDifferenceEntreFinEtDebut() {
        assertEquals(Duration.ofMinutes(45), creneau(0, 45).duree());
    }

    @Test
    void laFinDoitSuivreLeDebut() {
        assertThrows(IllegalArgumentException.class, () -> creneau(30, 30));
        assertThrows(IllegalArgumentException.class, () -> creneau(30, 10));
        assertThrows(NullPointerException.class, () -> new Creneau(null, T0));
        assertThrows(NullPointerException.class, () -> new Creneau(T0, null));
    }

    @Test
    void desCreneauxQuiSeRecouvrentSeChevauchent() {
        assertTrue(creneau(0, 60).chevauche(creneau(30, 90)));
        assertTrue(creneau(30, 90).chevauche(creneau(0, 60)));
        assertTrue(creneau(0, 60).chevauche(creneau(10, 20)));
    }

    @Test
    void desCreneauxQuiSeTouchentOuSontSeparesNeSeChevauchentPas() {
        assertFalse(creneau(0, 60).chevauche(creneau(60, 120)));
        assertFalse(creneau(60, 120).chevauche(creneau(0, 60)));
        assertFalse(creneau(0, 30).chevauche(creneau(90, 120)));
    }
}
