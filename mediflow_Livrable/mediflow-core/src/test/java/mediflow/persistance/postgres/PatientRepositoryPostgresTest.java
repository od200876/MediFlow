package mediflow.persistance.postgres;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import mediflow.persistance.PersistanceException;
import mediflow.soins.Allergie;
import mediflow.soins.GraviteAllergie;
import mediflow.triage.ConstantesVitales;
import mediflow.triage.NiveauCCMU;
import mediflow.triage.Patient;
import mediflow.triage.PatientTemporaire;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PatientRepositoryPostgresTest {

    private static final Instant T0 = Instant.parse("2026-12-04T10:00:00Z");

    private PatientRepositoryPostgres depot;

    @BeforeEach
    void preparer() throws Exception {
        assumeTrue(BaseDeTest.disponible(), "Base mediflow_test non disponible : test ignoré");
        BaseDeTest.reinitialiser();
        depot = new PatientRepositoryPostgres(BaseDeTest.source());
    }

    private static Patient patientComplet() {
        Patient p = new Patient(UUID.randomUUID(), "Diallo", "Amina", LocalDate.of(1998, 5, 17));
        p.ajouterConstantes(new ConstantesVitales(70, 120, 98, 37.25, T0));
        p.ajouterConstantes(new ConstantesVitales(125, 118, 97, 38.0, T0.plusSeconds(600)));
        p.ajouterAllergie(new Allergie("pénicilline", GraviteAllergie.SEVERE));
        p.ajouterAllergie(new Allergie("latex", GraviteAllergie.LEGERE));
        p.definirNiveau(NiveauCCMU.CCMU_3);
        return p;
    }

    @Test
    void unPatientSauvegardeEstRelisIdentique() {
        Patient p = patientComplet();
        depot.sauvegarder(p);

        Patient lu = depot.trouverParId(p.id()).orElseThrow();

        assertEquals("Amina Diallo", lu.identite());
        assertEquals(LocalDate.of(1998, 5, 17), lu.dateNaissance().orElseThrow());
        assertEquals(NiveauCCMU.CCMU_3, lu.niveau().orElseThrow());
        assertEquals(2, lu.constantes().size());
        assertEquals(37.25, lu.constantes().get(0).temperature());
        assertEquals(T0, lu.constantes().get(0).horodatage());
        assertEquals(125, lu.dernieresConstantes().orElseThrow().frequenceCardiaque());
        assertEquals(List.of(new Allergie("pénicilline", GraviteAllergie.SEVERE),
                new Allergie("latex", GraviteAllergie.LEGERE)), lu.allergies());
    }

    @Test
    void unPatientSansDonneesOptionnellesEstRelu() {
        Patient p = new Patient(UUID.randomUUID(), "Traoré", "Moussa", null);
        depot.sauvegarder(p);

        Patient lu = depot.trouverParId(p.id()).orElseThrow();

        assertTrue(lu.dateNaissance().isEmpty());
        assertTrue(lu.niveau().isEmpty());
        assertTrue(lu.constantes().isEmpty());
        assertTrue(lu.allergies().isEmpty());
    }

    @Test
    void unPatientXEstRelCommePatientTemporaire() {
        PatientTemporaire x = new PatientTemporaire(UUID.randomUUID(), "X-AB12CD34");
        x.ajouterConstantes(new ConstantesVitales(0, 0, 70, 35.0, T0));
        x.definirNiveau(NiveauCCMU.CCMU_5);
        depot.sauvegarder(x);

        Patient lu = depot.trouverParId(x.id()).orElseThrow();

        PatientTemporaire temporaire = assertInstanceOf(PatientTemporaire.class, lu);
        assertEquals("X-AB12CD34", temporaire.identifiantTemporaire());
        assertEquals(NiveauCCMU.CCMU_5, temporaire.niveau().orElseThrow());
    }

    @Test
    void sauvegarderDeNouveauMetAJourSansDoublons() {
        Patient p = patientComplet();
        depot.sauvegarder(p);

        p.ajouterConstantes(new ConstantesVitales(80, 120, 98, 37.0, T0.plusSeconds(1200)));
        p.definirNiveau(NiveauCCMU.CCMU_1);
        depot.sauvegarder(p);

        Patient lu = depot.trouverParId(p.id()).orElseThrow();
        assertEquals(3, lu.constantes().size());
        assertEquals(2, lu.allergies().size());
        assertEquals(NiveauCCMU.CCMU_1, lu.niveau().orElseThrow());
        assertEquals(1, depot.lister().size());
    }

    @Test
    void rattacherUneIdentiteTransformeLeDossierTemporaire() {
        PatientTemporaire x = new PatientTemporaire(UUID.randomUUID(), "X-AB12CD34");
        x.ajouterConstantes(new ConstantesVitales(0, 0, 70, 35.0, T0));
        x.definirNiveau(NiveauCCMU.CCMU_5);
        depot.sauvegarder(x);

        depot.sauvegarder(x.rattacherIdentite("Traoré", "Moussa", LocalDate.of(1980, 1, 2)));

        Patient lu = depot.trouverParId(x.id()).orElseThrow();
        assertFalse(lu instanceof PatientTemporaire);
        assertEquals("Moussa Traoré", lu.identite());
        assertEquals(1, lu.constantes().size());
        assertEquals(NiveauCCMU.CCMU_5, lu.niveau().orElseThrow());
        assertEquals(1, depot.lister().size());
    }

    @Test
    void listerRenvoieLesPatientsDansLOrdreDeCreation() {
        Patient a = patientComplet();
        Patient b = new Patient(UUID.randomUUID(), "Traoré", "Moussa", null);
        depot.sauvegarder(a);
        depot.sauvegarder(b);

        List<Patient> tous = depot.lister();

        assertEquals(List.of(a.id(), b.id()), tous.stream().map(Patient::id).toList());
        assertEquals(2, tous.get(0).constantes().size());
        assertEquals(0, tous.get(1).constantes().size());
    }

    @Test
    void unPatientInconnuEstAbsent() {
        assertTrue(depot.trouverParId(UUID.randomUUID()).isEmpty());
        assertTrue(depot.lister().isEmpty());
    }

    @Test
    void unEchecEnCoursDeSauvegardeAnnuleToutLEnregistrement() {
        Patient p = new Patient(UUID.randomUUID(), "Diallo", "Amina", null);
        p.ajouterConstantes(new ConstantesVitales(70, 120, 98, 37.0, T0));
        // Substance de 121 caractères : refusée par la base (VARCHAR(120)) APRÈS l'insertion du patient.
        p.ajouterAllergie(new Allergie("x".repeat(121), GraviteAllergie.LEGERE));

        assertThrows(PersistanceException.class, () -> depot.sauvegarder(p));

        assertTrue(depot.trouverParId(p.id()).isEmpty(), "le patient ne doit pas être resté en base");
    }

    @Test
    void lesArgumentsNullsSontRefuses() {
        assertThrows(NullPointerException.class, () -> depot.sauvegarder(null));
        assertThrows(NullPointerException.class, () -> depot.trouverParId(null));
        assertThrows(NullPointerException.class, () -> new PatientRepositoryPostgres(null));
    }
}
