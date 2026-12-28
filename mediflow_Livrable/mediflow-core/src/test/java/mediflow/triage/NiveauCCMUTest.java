package mediflow.triage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class NiveauCCMUTest {

    @Test
    void seulLeNiveau5EstVital() {
        assertTrue(NiveauCCMU.CCMU_5.estVitale());
        assertFalse(NiveauCCMU.CCMU_4.estVitale());
        assertFalse(NiveauCCMU.CCMU_1.estVitale());
    }

    @Test
    void laValeurNumeriqueVaDe1A5ETSeConvertDansLesDeuxSens() {
        for (NiveauCCMU n : NiveauCCMU.values()) {
            assertEquals(n, NiveauCCMU.depuisValeur(n.valeur()));
        }
        assertEquals(1, NiveauCCMU.CCMU_1.valeur());
        assertEquals(5, NiveauCCMU.CCMU_5.valeur());
        assertThrows(IllegalArgumentException.class, () -> NiveauCCMU.depuisValeur(0));
        assertThrows(IllegalArgumentException.class, () -> NiveauCCMU.depuisValeur(6));
    }

    @Test
    void lesConstantesVitalesExigentUnHorodatage() {
        assertThrows(NullPointerException.class, () -> new ConstantesVitales(80, 120, 98, 37.0, null));
        assertTrue(new ConstantesVitales(80, 120, 98, 37.0, Instant.now()).saturationO2() == 98);
    }
}
