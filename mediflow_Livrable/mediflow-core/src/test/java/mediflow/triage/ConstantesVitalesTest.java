package mediflow.triage;

import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class ConstantesVitalesTest {

    private static final Instant T0 = Instant.parse("2026-12-04T10:00:00Z");

    @Test
    void desValeursPlausiblesSontAcceptees() {
        new ConstantesVitales(0, 0, 0, 25.0, T0);
        new ConstantesVitales(300, 300, 100, 45.0, T0);
    }

    @Test
    void desValeursImplausiblesSontRefusees() {
        assertThrows(IllegalArgumentException.class, () -> new ConstantesVitales(-1, 120, 98, 37.0, T0));
        assertThrows(IllegalArgumentException.class, () -> new ConstantesVitales(301, 120, 98, 37.0, T0));
        assertThrows(IllegalArgumentException.class, () -> new ConstantesVitales(80, -1, 98, 37.0, T0));
        assertThrows(IllegalArgumentException.class, () -> new ConstantesVitales(80, 301, 98, 37.0, T0));
        assertThrows(IllegalArgumentException.class, () -> new ConstantesVitales(80, 120, 101, 37.0, T0));
        assertThrows(IllegalArgumentException.class, () -> new ConstantesVitales(80, 120, -1, 37.0, T0));
        assertThrows(IllegalArgumentException.class, () -> new ConstantesVitales(80, 120, 98, 24.9, T0));
        assertThrows(IllegalArgumentException.class, () -> new ConstantesVitales(80, 120, 98, 45.1, T0));
    }
}
