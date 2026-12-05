package mediflow.audit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class EntreeAuditTest {

    @Test
    void uneEntreeValideConserveSesValeurs() {
        Instant t = Instant.parse("2026-12-04T10:00:00Z");
        EntreeAudit e = new EntreeAudit("dr.martin", "PRESCRIPTION_VALIDEE", "prescription-42", t);
        assertEquals("dr.martin", e.acteur());
        assertEquals(t, e.horodatage());
    }

    @Test
    void tousLesChampsSontObligatoires() {
        Instant t = Instant.now();
        assertThrows(NullPointerException.class, () -> new EntreeAudit(null, "a", "o", t));
        assertThrows(NullPointerException.class, () -> new EntreeAudit("u", null, "o", t));
        assertThrows(NullPointerException.class, () -> new EntreeAudit("u", "a", null, t));
        assertThrows(NullPointerException.class, () -> new EntreeAudit("u", "a", "o", null));
    }
}
