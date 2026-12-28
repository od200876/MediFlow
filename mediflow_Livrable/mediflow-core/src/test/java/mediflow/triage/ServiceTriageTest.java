package mediflow.triage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import mediflow.alertes.BusAlertes;
import mediflow.alertes.Evenement;
import mediflow.alertes.TypeEvenement;
import mediflow.audit.EntreeAudit;
import mediflow.persistance.memoire.JournalAuditMemoire;
import mediflow.persistance.memoire.PatientRepositoryMemoire;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ServiceTriageTest {

    private static final Instant T0 = Instant.parse("2026-12-04T10:00:00Z");
    private static final Clock HORLOGE = Clock.fixed(T0, ZoneOffset.UTC);

    private PatientRepositoryMemoire depot;
    private JournalAuditMemoire journal;
    private BusAlertes bus;
    private List<Evenement> alertes;
    private ServiceTriage service;

    @BeforeEach
    void preparer() {
        depot = new PatientRepositoryMemoire();
        journal = new JournalAuditMemoire();
        bus = new BusAlertes();
        alertes = new ArrayList<>();
        bus.abonner(TypeEvenement.URGENCE_VITALE, alertes::add);
        service = new ServiceTriage(new StrategieCCMU(), depot, bus, journal, HORLOGE);
    }

    private static ConstantesVitales stables() {
        return new ConstantesVitales(70, 120, 98, 37.0, T0);
    }

    private static ConstantesVitales critiques() {
        return new ConstantesVitales(0, 0, 70, 35.0, T0);
    }

    @Test
    void enregistrerUnPatientCalculeSonNiveauEtLeSauvegarde() {
        Patient p = service.enregistrer("Diallo", "Amina", LocalDate.of(1998, 5, 17), stables(), "iao.sara");

        assertEquals(NiveauCCMU.CCMU_1, p.niveau().orElseThrow());
        assertEquals(1, p.constantes().size());
        assertTrue(depot.trouverParId(p.id()).isPresent());
        assertTrue(alertes.isEmpty());
    }

    @Test
    void enregistrerJournaliseLEnregistrementEtLEvaluation() {
        Patient p = service.enregistrer("Diallo", "Amina", null, stables(), "iao.sara");

        List<EntreeAudit> entrees = journal.consulter();
        assertEquals(2, entrees.size());
        assertEquals("PATIENT_ENREGISTRE", entrees.get(0).action());
        assertEquals("TRIAGE_EVALUATION", entrees.get(1).action());
        assertEquals("iao.sara", entrees.get(1).acteur());
        assertEquals(T0, entrees.get(1).horodatage());
        assertTrue(entrees.get(1).objet().contains(p.id().toString()));
        assertTrue(entrees.get(1).objet().contains("CCMU_1"));
    }

    @Test
    void unNiveauVitalPubliesUneAlerte() {
        Patient p = service.enregistrer("Traoré", "Moussa", null, critiques(), "iao.sara");

        assertEquals(NiveauCCMU.CCMU_5, p.niveau().orElseThrow());
        assertEquals(1, alertes.size());
        Evenement e = alertes.get(0);
        assertEquals(TypeEvenement.URGENCE_VITALE, e.type());
        assertEquals(p.id().toString(), e.donnees().get("patientId"));
        assertEquals("Moussa Traoré", e.donnees().get("identite"));
    }

    @Test
    void creerUnPatientXOuvreUnDossierSansIdentite() {
        PatientTemporaire x = service.creerPatientX(critiques(), "iao.sara");

        assertTrue(x.identifiantTemporaire().startsWith("X-"));
        assertEquals(NiveauCCMU.CCMU_5, x.niveau().orElseThrow());
        assertTrue(depot.trouverParId(x.id()).isPresent());
        assertEquals("PATIENT_X_CREE", journal.consulter().get(0).action());
        assertEquals(1, alertes.size());
    }

    @Test
    void reevaluerMetAJourLeNiveauEtAjouteLesConstantes() {
        Patient p = service.enregistrer("Diallo", "Amina", null, stables(), "iao.sara");

        Patient reevalue = service.reevaluer(p.id(), critiques(), "iao.paul");

        assertEquals(NiveauCCMU.CCMU_5, reevalue.niveau().orElseThrow());
        assertEquals(NiveauCCMU.CCMU_5, depot.trouverParId(p.id()).orElseThrow().niveau().orElseThrow());
        assertEquals(2, depot.trouverParId(p.id()).orElseThrow().constantes().size());
        EntreeAudit derniere = journal.consulter().get(journal.consulter().size() - 1);
        assertEquals("TRIAGE_REEVALUATION", derniere.action());
        assertEquals("iao.paul", derniere.acteur());
        assertEquals(1, alertes.size());
    }

    @Test
    void reevaluerUnPatientInconnuLeveUneException() {
        assertThrows(PatientIntrouvableException.class,
                () -> service.reevaluer(UUID.randomUUID(), stables(), "iao.sara"));
    }

    @Test
    void lesArgumentsInvalidesSontRefuses() {
        assertThrows(NullPointerException.class,
                () -> service.enregistrer("Diallo", "Amina", null, null, "iao.sara"));
        assertThrows(IllegalArgumentException.class,
                () -> service.enregistrer("", "Amina", null, stables(), "iao.sara"));
        assertThrows(NullPointerException.class,
                () -> new ServiceTriage(null, depot, bus, journal, HORLOGE));
        assertThrows(NullPointerException.class,
                () -> new ServiceTriage(new StrategieCCMU(), depot, bus, journal, null));
    }
}
