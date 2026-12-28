package mediflow.soins;

import static mediflow.soins.SoinsFixtures.AMOXICILLINE;
import static mediflow.soins.SoinsFixtures.ASPIRINE;
import static mediflow.soins.SoinsFixtures.HORLOGE;
import static mediflow.soins.SoinsFixtures.PARACETAMOL;
import static mediflow.soins.SoinsFixtures.WARFARINE;
import static mediflow.soins.SoinsFixtures.ligne;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import mediflow.alertes.BusAlertes;
import mediflow.alertes.Evenement;
import mediflow.alertes.TypeEvenement;
import mediflow.audit.EntreeAudit;
import mediflow.persistance.memoire.JournalAuditMemoire;
import mediflow.persistance.memoire.PatientRepositoryMemoire;
import mediflow.persistance.memoire.PrescriptionRepositoryMemoire;
import mediflow.triage.Patient;
import mediflow.triage.PatientIntrouvableException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ServicePrescriptionTest {

    private PatientRepositoryMemoire patients;
    private JournalAuditMemoire journal;
    private StockPharmacie stock;
    private List<Evenement> evenements;
    private ServicePrescription service;
    private Patient lina;
    private Patient karim;

    @BeforeEach
    void preparer() {
        patients = new PatientRepositoryMemoire();
        journal = new JournalAuditMemoire();
        stock = SoinsFixtures.stock();
        BusAlertes bus = new BusAlertes();
        evenements = new ArrayList<>();
        bus.abonner(TypeEvenement.ALLERGIE_DETECTEE, evenements::add);
        service = new ServicePrescription(patients, new PrescriptionRepositoryMemoire(), SoinsFixtures.verificateur(),
                stock, SoinsFixtures.catalogue(), bus, journal, HORLOGE);
        lina = new Patient(UUID.randomUUID(), "Meziane", "Lina", null);
        lina.ajouterAllergie(new Allergie("pénicilline", GraviteAllergie.SEVERE));
        karim = new Patient(UUID.randomUUID(), "Benali", "Karim", null);
        patients.sauvegarder(lina);
        patients.sauvegarder(karim);
    }

    private List<String> actions() {
        return journal.consulter().stream().map(EntreeAudit::action).toList();
    }

    @Test
    void uneOrdonnanceSansProblemeEstEmiseEnAttenteDeValidation() {
        Prescription p = service.prescrire(karim.id(), "dr.martin", List.of(ligne(PARACETAMOL, 2)), null);

        assertEquals(StatutPrescription.EN_ATTENTE_VALIDATION, p.statut());
        assertEquals(1, service.enAttente().size());
        assertEquals(List.of("PRESCRIPTION_EMISE"), actions());
        assertEquals(20, stock.quantite("PARA"), "Le stock n'est touché qu'à la validation");
    }

    @Test
    void uneAllergieBloqueLaPrescriptionLaJournaliseEtAlerte() {
        PrescriptionBloqueeException e = assertThrows(PrescriptionBloqueeException.class,
                () -> service.prescrire(lina.id(), "dr.martin", List.of(ligne(AMOXICILLINE, 1)), "je force"));

        assertEquals(1, e.alertes().size());
        assertTrue(service.lister().isEmpty(), "Aucune prescription ne doit être enregistrée");
        assertEquals(List.of("PRESCRIPTION_BLOQUEE"), actions());
        assertEquals(1, evenements.size());
        assertTrue(((String) evenements.get(0).donnees().get("message")).contains("Lina Meziane"));
    }

    @Test
    void uneInteractionExigeUneJustificationPuisPasseSiElleEstDonnee() {
        List<LignePrescription> lignes = List.of(ligne(WARFARINE, 1), ligne(ASPIRINE, 1));

        JustificationRequiseException e = assertThrows(JustificationRequiseException.class,
                () -> service.prescrire(karim.id(), "dr.martin", lignes, " "));
        assertEquals(1, e.alertes().size());
        assertTrue(service.lister().isEmpty());

        Prescription p = service.prescrire(karim.id(), "dr.martin", lignes, "Patient sous surveillance INR");

        assertEquals("Patient sous surveillance INR", p.justification().orElseThrow());
        assertTrue(journal.consulter().get(0).objet().contains("dérogation=Patient sous surveillance INR"));
    }

    @Test
    void lesParametresInvalidesSontRefuses() {
        assertThrows(PatientIntrouvableException.class,
                () -> service.prescrire(UUID.randomUUID(), "dr.martin", List.of(ligne(PARACETAMOL, 1)), null));
        assertThrows(IllegalArgumentException.class, () -> service.prescrire(karim.id(), "dr.martin", List.of(), null));
        assertThrows(IllegalArgumentException.class, () -> service.prescrire(karim.id(), "dr.martin", null, null));
    }

    @Test
    void lePharmacienValideEtLeStockEstReserve() {
        Prescription p = service.prescrire(karim.id(), "dr.martin", List.of(ligne(PARACETAMOL, 4)), null);

        service.valider(p.id(), "pharma.nadia");

        assertEquals(StatutPrescription.VALIDEE, p.statut());
        assertEquals(16, stock.quantite("PARA"));
        assertTrue(service.enAttente().isEmpty());
        assertEquals(List.of("PRESCRIPTION_EMISE", "PRESCRIPTION_VALIDEE"), actions());
    }

    @Test
    void unStockInsuffisantRefuseLaValidationEtLaisseLaPrescriptionEnAttente() {
        Prescription p = service.prescrire(karim.id(), "dr.martin",
                List.of(ligne(PARACETAMOL, 2), ligne(WARFARINE, 2)), null);

        assertThrows(StockInsuffisantException.class, () -> service.valider(p.id(), "pharma.nadia"));

        assertEquals(StatutPrescription.EN_ATTENTE_VALIDATION, p.statut());
        assertEquals(20, stock.quantite("PARA"));
        assertEquals("PRESCRIPTION_STOCK_INSUFFISANT", actions().get(1));
    }

    @Test
    void lePharmacienPeutRefuserAvecUnMotif() {
        Prescription p = service.prescrire(karim.id(), "dr.martin", List.of(ligne(PARACETAMOL, 1)), null);

        service.refuser(p.id(), "pharma.nadia", "Posologie à revoir");

        assertEquals(StatutPrescription.REFUSEE, p.statut());
        assertTrue(journal.consulter().get(1).objet().contains("motif=Posologie à revoir"));
        assertThrows(IllegalArgumentException.class, () -> service.refuser(UUID.randomUUID(), "pharma.nadia", "x"));
    }

    @Test
    void unePrescriptionDejaTraiteeNePeutPlusEtreValidee() {
        Prescription p = service.prescrire(karim.id(), "dr.martin", List.of(ligne(PARACETAMOL, 1)), null);
        service.valider(p.id(), "pharma.nadia");

        assertThrows(IllegalStateException.class, () -> service.valider(p.id(), "pharma.nadia"));
        assertEquals(19, stock.quantite("PARA"), "Le stock ne doit pas être retiré deux fois");
        assertThrows(IllegalArgumentException.class, () -> service.valider(UUID.randomUUID(), "pharma.nadia"));
    }

    @Test
    void lesListesSontFiltrees() {
        Prescription pk = service.prescrire(karim.id(), "dr.martin", List.of(ligne(PARACETAMOL, 1)), null);
        service.prescrire(lina.id(), "dr.martin", List.of(ligne(PARACETAMOL, 1)), null);
        service.valider(pk.id(), "pharma.nadia");

        assertEquals(2, service.lister().size());
        assertEquals(1, service.enAttente().size());
        assertEquals(1, service.parPatient(karim.id()).size());
        assertEquals(SoinsFixtures.catalogue().tous().size(), service.catalogue().tous().size());
        assertEquals(19, service.stock().quantite("PARA"));
    }
}
