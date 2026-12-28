package mediflow.soins;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import mediflow.audit.EntreeAudit;
import mediflow.persistance.memoire.JournalAuditMemoire;
import mediflow.persistance.memoire.PatientRepositoryMemoire;
import mediflow.triage.Patient;
import mediflow.triage.PatientIntrouvableException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ServiceDossierTest {

    private static final Instant T0 = Instant.parse("2026-12-04T10:00:00Z");

    private PatientRepositoryMemoire depot;
    private JournalAuditMemoire journal;
    private ServiceDossier service;
    private Patient patient;

    @BeforeEach
    void preparer() {
        depot = new PatientRepositoryMemoire();
        journal = new JournalAuditMemoire();
        service = new ServiceDossier(depot, journal, Clock.fixed(T0, ZoneOffset.UTC));
        patient = new Patient(UUID.randomUUID(), "Diallo", "Amina", null);
        depot.sauvegarder(patient);
    }

    @Test
    void consulterRenvoieLePatient() {
        assertEquals(patient.id(), service.consulter(patient.id()).id());
    }

    @Test
    void consulterUnPatientInconnuLeveUneException() {
        assertThrows(PatientIntrouvableException.class, () -> service.consulter(UUID.randomUUID()));
    }

    @Test
    void ajouterUneAllergieLaSauvegardeEtLaJournalise() {
        service.ajouterAllergie(patient.id(), " pénicilline ", GraviteAllergie.SEVERE, "dr.martin");

        assertEquals(1, depot.trouverParId(patient.id()).orElseThrow().allergies().size());
        EntreeAudit e = journal.consulter().get(0);
        assertEquals("ALLERGIE_AJOUTEE", e.action());
        assertEquals("dr.martin", e.acteur());
        assertEquals(T0, e.horodatage());
        assertEquals("patient:" + patient.id() + " substance=pénicilline", e.objet());
    }

    @Test
    void ajouterDeuxFoisLaMemeAllergieEstRefuse() {
        service.ajouterAllergie(patient.id(), "latex", GraviteAllergie.LEGERE, "dr.martin");
        assertThrows(IllegalArgumentException.class,
                () -> service.ajouterAllergie(patient.id(), "Latex", GraviteAllergie.LEGERE, "dr.martin"));
        assertEquals(1, journal.consulter().size());
    }

    @Test
    void lesArgumentsNullsSontRefuses() {
        assertThrows(NullPointerException.class, () -> new ServiceDossier(null, journal, Clock.systemUTC()));
        assertThrows(NullPointerException.class, () -> new ServiceDossier(depot, null, Clock.systemUTC()));
        assertThrows(NullPointerException.class, () -> new ServiceDossier(depot, journal, null));
    }
}
