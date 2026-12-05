package mediflow.triage;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import mediflow.soins.Allergie;
import mediflow.soins.GraviteAllergie;
import org.junit.jupiter.api.Test;

class PatientTemporaireTest {

    @Test
    void unPatientXPorteUnIdentifiantTemporaire() {
        PatientTemporaire x = new PatientTemporaire(UUID.randomUUID(), "X-AB12CD34");
        assertEquals("X-AB12CD34", x.identifiantTemporaire());
        assertEquals("X-AB12CD34 Inconnu", x.identite());
    }

    @Test
    void lerattachementConserveLHistorique() {
        UUID id = UUID.randomUUID();
        PatientTemporaire x = new PatientTemporaire(id, "X-AB12CD34");
        x.ajouterConstantes(new ConstantesVitales(0, 0, 0, 35.0, Instant.parse("2026-12-04T10:00:00Z")));
        x.ajouterAllergie(new Allergie("latex", GraviteAllergie.MODEREE));
        x.definirNiveau(NiveauCCMU.CCMU_5);

        Patient identifie = x.rattacherIdentite("Traoré", "Moussa", LocalDate.of(1980, 1, 2));

        assertEquals(id, identifie.id());
        assertEquals("Moussa Traoré", identifie.identite());
        assertEquals(1, identifie.constantes().size());
        assertEquals(1, identifie.allergies().size());
        assertEquals(NiveauCCMU.CCMU_5, identifie.niveau().orElseThrow());
    }
}
