package mediflow.triage;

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
    void lesConstantesVitalesExigentUnHorodatage() {
        assertThrows(NullPointerException.class, () -> new ConstantesVitales(80, 120, 98, 37.0, null));
        assertTrue(new ConstantesVitales(80, 120, 98, 37.0, Instant.now()).saturationO2() == 98);
    }
}
