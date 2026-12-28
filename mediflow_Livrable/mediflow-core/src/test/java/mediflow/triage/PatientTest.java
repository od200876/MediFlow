package mediflow.triage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import mediflow.soins.Allergie;
import mediflow.soins.GraviteAllergie;
import org.junit.jupiter.api.Test;

class PatientTest {

    private static ConstantesVitales constantes(int fc) {
        return new ConstantesVitales(fc, 120, 98, 37.0, Instant.parse("2026-12-04T10:00:00Z"));
    }

    @Test
    void unPatientExposeSonIdentite() {
        UUID id = UUID.randomUUID();
        Patient p = new Patient(id, " Diallo ", "Amina", LocalDate.of(1998, 5, 17));
        assertEquals(id, p.id());
        assertEquals("Diallo", p.nom());
        assertEquals("Amina Diallo", p.identite());
        assertEquals(LocalDate.of(1998, 5, 17), p.dateNaissance().orElseThrow());
    }

    @Test
    void leNomEtLePrenomSontObligatoires() {
        assertThrows(IllegalArgumentException.class, () -> new Patient(UUID.randomUUID(), "", "Amina", null));
        assertThrows(IllegalArgumentException.class, () -> new Patient(UUID.randomUUID(), "Diallo", null, null));
        assertThrows(NullPointerException.class, () -> new Patient(null, "Diallo", "Amina", null));
    }

    @Test
    void lesConstantesEtLesAllergiesSontConservees() {
        Patient p = new Patient(UUID.randomUUID(), "Diallo", "Amina", null);
        assertTrue(p.dernieresConstantes().isEmpty());
        assertTrue(p.niveau().isEmpty());

        p.ajouterConstantes(constantes(70));
        p.ajouterConstantes(constantes(90));
        p.ajouterAllergie(new Allergie("pénicilline", GraviteAllergie.SEVERE));
        p.definirNiveau(NiveauCCMU.CCMU_2);

        assertEquals(2, p.constantes().size());
        assertEquals(90, p.dernieresConstantes().orElseThrow().frequenceCardiaque());
        assertEquals(1, p.allergies().size());
        assertEquals(NiveauCCMU.CCMU_2, p.niveau().orElseThrow());
        assertTrue(p.dateNaissance().isEmpty());
    }

    @Test
    void lesListesExposeesNeSontPasModifiables() {
        Patient p = new Patient(UUID.randomUUID(), "Diallo", "Amina", null);
        assertThrows(UnsupportedOperationException.class, () -> p.constantes().add(constantes(70)));
        assertThrows(UnsupportedOperationException.class,
                () -> p.allergies().add(new Allergie("latex", GraviteAllergie.LEGERE)));
    }

    @Test
    void uneAllergieDejaConnueEstRefusee() {
        Patient p = new Patient(UUID.randomUUID(), "Diallo", "Amina", null);
        p.ajouterAllergie(new Allergie("Pénicilline", GraviteAllergie.SEVERE));
        assertThrows(IllegalArgumentException.class,
                () -> p.ajouterAllergie(new Allergie("pénicilline", GraviteAllergie.LEGERE)));
        assertEquals(1, p.allergies().size());
    }

    @Test
    void lesArgumentsNullsSontRefuses() {
        Patient p = new Patient(UUID.randomUUID(), "Diallo", "Amina", null);
        assertThrows(NullPointerException.class, () -> p.ajouterConstantes(null));
        assertThrows(NullPointerException.class, () -> p.ajouterAllergie(null));
        assertThrows(NullPointerException.class, () -> p.definirNiveau(null));
    }
}
