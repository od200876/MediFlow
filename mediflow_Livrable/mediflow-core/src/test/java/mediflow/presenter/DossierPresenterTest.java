package mediflow.presenter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import mediflow.persistance.memoire.JournalAuditMemoire;
import mediflow.persistance.memoire.PatientRepositoryMemoire;
import mediflow.soins.Allergie;
import mediflow.soins.GraviteAllergie;
import mediflow.soins.ServiceDossier;
import mediflow.triage.ConstantesVitales;
import mediflow.triage.NiveauCCMU;
import mediflow.triage.Patient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class DossierPresenterTest {

    private static final Instant T0 = Instant.parse("2026-12-04T10:00:00Z");

    private DossierView vue;
    private PatientRepositoryMemoire depot;
    private DossierPresenter presenter;
    private Patient patient;

    @BeforeEach
    void preparer() {
        vue = mock(DossierView.class);
        depot = new PatientRepositoryMemoire();
        ServiceDossier service = new ServiceDossier(depot, new JournalAuditMemoire(), Clock.fixed(T0, ZoneOffset.UTC));
        presenter = new DossierPresenter(vue, service, "dr.martin", java.time.ZoneOffset.UTC);
        patient = new Patient(UUID.randomUUID(), "Diallo", "Amina", LocalDate.of(1998, 5, 17));
        patient.ajouterConstantes(new ConstantesVitales(70, 120, 98, 37.0, T0));
        patient.ajouterAllergie(new Allergie("latex", GraviteAllergie.MODEREE));
        patient.definirNiveau(NiveauCCMU.CCMU_2);
        depot.sauvegarder(patient);
    }

    private DossierPatient dossierAffiche() {
        ArgumentCaptor<DossierPatient> captor = ArgumentCaptor.forClass(DossierPatient.class);
        verify(vue).afficherDossier(captor.capture());
        return captor.getValue();
    }

    @Test
    void consulterAfficheLeDossierFormate() {
        presenter.surConsulter(patient.id().toString());

        DossierPatient d = dossierAffiche();
        assertEquals("Amina Diallo", d.identite());
        assertEquals("1998-05-17", d.dateNaissance());
        assertEquals("CCMU 2", d.niveau());
        assertEquals(List.of("latex (modérée)"), d.allergies());
        assertEquals(1, d.constantes().size());
        assertEquals("FC 70, TA 120, SpO2 98 %, T 37,0 °C (04/12/2026 10:00)", d.constantes().get(0));
    }

    @Test
    void unPatientSansDonneesAfficheDesValeursParDefaut() {
        Patient vide = new Patient(UUID.randomUUID(), "Traoré", "Moussa", null);
        depot.sauvegarder(vide);

        presenter.surConsulter(vide.id().toString());

        DossierPatient d = dossierAffiche();
        assertEquals("inconnue", d.dateNaissance());
        assertEquals("Non évalué", d.niveau());
        assertEquals(List.of(), d.allergies());
    }

    @Test
    void ajouterUneAllergieAcceptePlusieursEcrituresDeLaGravite() {
        presenter.surAjouterAllergie(patient.id().toString(), "pénicilline", "Sévère");

        assertEquals(2, depot.trouverParId(patient.id()).orElseThrow().allergies().size());
        verify(vue).afficherDossier(any());
        verify(vue, never()).afficherErreur(any());
    }

    @Test
    void uneGraviteInconnueAfficheUneErreur() {
        presenter.surAjouterAllergie(patient.id().toString(), "pénicilline", "terrible");
        verify(vue).afficherErreur("Gravité invalide (légère, modérée ou sévère)");
        presenter.surAjouterAllergie(patient.id().toString(), "pénicilline", null);
        verify(vue, org.mockito.Mockito.times(2)).afficherErreur("Gravité invalide (légère, modérée ou sévère)");
    }

    @Test
    void uneAllergieEnDoubleAfficheUneErreur() {
        presenter.surAjouterAllergie(patient.id().toString(), "LATEX", "legere");
        verify(vue).afficherErreur("Allergie déjà enregistrée : LATEX");
    }

    @Test
    void uneSubstanceVideAfficheUneErreur() {
        presenter.surAjouterAllergie(patient.id().toString(), " ", "legere");
        verify(vue).afficherErreur("La substance de l'allergie est obligatoire");
    }

    @Test
    void unIdentifiantInvalideOuInconnuAfficheUneErreur() {
        presenter.surConsulter("abc");
        verify(vue).afficherErreur("Identifiant de patient invalide");
        presenter.surConsulter(null);
        verify(vue, org.mockito.Mockito.times(2)).afficherErreur("Identifiant de patient invalide");
        presenter.surConsulter(UUID.randomUUID().toString());
        verify(vue).afficherErreur("Patient introuvable");
        presenter.surAjouterAllergie(UUID.randomUUID().toString(), "latex", "legere");
        verify(vue, org.mockito.Mockito.times(2)).afficherErreur("Patient introuvable");
    }
}
