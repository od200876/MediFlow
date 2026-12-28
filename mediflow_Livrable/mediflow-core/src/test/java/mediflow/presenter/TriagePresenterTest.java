package mediflow.presenter;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import mediflow.alertes.BusAlertes;
import mediflow.persistance.memoire.JournalAuditMemoire;
import mediflow.persistance.memoire.PatientRepositoryMemoire;
import mediflow.triage.NiveauCCMU;
import mediflow.triage.Patient;
import mediflow.triage.ServiceTriage;
import mediflow.triage.StrategieCCMU;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TriagePresenterTest {

    private static final Clock HORLOGE = Clock.fixed(Instant.parse("2026-12-04T10:00:00Z"), ZoneOffset.UTC);

    private TriageView vue;
    private PatientRepositoryMemoire depot;
    private TriagePresenter presenter;

    @BeforeEach
    void preparer() {
        vue = mock(TriageView.class);
        depot = new PatientRepositoryMemoire();
        BusAlertes bus = new BusAlertes();
        ServiceTriage service = new ServiceTriage(new StrategieCCMU(), depot, bus,
                new JournalAuditMemoire(), HORLOGE);
        presenter = new TriagePresenter(vue, service, bus, "iao.sara", HORLOGE);
        presenter.demarrer();
    }

    private static SaisieTriage saisie(String fc, String ta, String spo2, String temp) {
        return new SaisieTriage("Diallo", "Amina", "1998-05-17", fc, ta, spo2, temp);
    }

    @Test
    void uneSaisieValideAfficheLeNiveau() {
        presenter.surEnregistrerPatient(saisie("70", "120", "98", "37,0"));

        verify(vue).afficherNiveau(anyString(), eq("Amina Diallo"), eq(NiveauCCMU.CCMU_1));
        verify(vue, never()).afficherErreur(anyString());
    }

    @Test
    void unNiveauVitalAfficheLaAlerte() {
        presenter.surEnregistrerPatient(saisie("0", "0", "70", "35"));

        verify(vue).afficherNiveau(anyString(), eq("Amina Diallo"), eq(NiveauCCMU.CCMU_5));
        verify(vue).afficherAlerteVitale("Amina Diallo");
    }

    @Test
    void unNombreInvalideAfficheUneErreurSansToucherAuMetier() {
        presenter.surEnregistrerPatient(saisie("abc", "120", "98", "37"));

        verify(vue).afficherErreur("Fréquence cardiaque : nombre entier attendu");
        verify(vue, never()).afficherNiveau(anyString(), anyString(), any());
        org.junit.jupiter.api.Assertions.assertTrue(depot.lister().isEmpty());
    }

    @Test
    void uneTemperatureInvalideEstSignalee() {
        presenter.surEnregistrerPatient(saisie("70", "120", "98", "chaud"));
        verify(vue).afficherErreur("Température : nombre attendu");
    }

    @Test
    void uneDateInvalideEstSignalee() {
        presenter.surEnregistrerPatient(
                new SaisieTriage("Diallo", "Amina", "17/05/1998", "70", "120", "98", "37"));
        verify(vue).afficherErreur("Date de naissance invalide (format AAAA-MM-JJ)");
    }

    @Test
    void uneValeurHorsLimitesEstSignalee() {
        presenter.surEnregistrerPatient(saisie("70", "120", "150", "37"));
        verify(vue).afficherErreur("Saturation en oxygène hors limites (0 à 100)");
    }

    @Test
    void unNomVideEstSignale() {
        presenter.surEnregistrerPatient(new SaisieTriage(" ", "Amina", "1998-05-17", "70", "120", "98", "37"));
        verify(vue).afficherErreur("Le nom est obligatoire");
    }

    @Test
    void creerUnPatientXAfficheLeNiveau() {
        presenter.surCreerPatientX(saisie("80", "65", "98", "37"));

        verify(vue).afficherNiveau(anyString(), anyString(), eq(NiveauCCMU.CCMU_5));
        verify(vue).afficherAlerteVitale(anyString());
    }

    @Test
    void reevaluerUnPatientConnuAfficheLeNouveauNiveau() {
        presenter.surEnregistrerPatient(saisie("70", "120", "98", "37"));
        Patient p = depot.lister().get(0);

        presenter.surReevaluer(p.id().toString(), saisie("125", "120", "98", "37"));

        verify(vue).afficherNiveau(eq(p.id().toString()), eq("Amina Diallo"), eq(NiveauCCMU.CCMU_3));
    }

    @Test
    void reevaluerUnPatientInconnuAfficheUneErreur() {
        presenter.surReevaluer(UUID.randomUUID().toString(), saisie("70", "120", "98", "37"));
        verify(vue).afficherErreur("Patient introuvable");
    }

    @Test
    void unIdentifiantInvalideAfficheUneErreur() {
        presenter.surReevaluer("pas-un-uuid", saisie("70", "120", "98", "37"));
        verify(vue).afficherErreur("Identifiant de patient invalide");
        presenter.surReevaluer(null, saisie("70", "120", "98", "37"));
        verify(vue, org.mockito.Mockito.times(2)).afficherErreur("Identifiant de patient invalide");
    }

    @Test
    void sansDemarrageAucuneAlerteNEstRelayee() {
        TriageView autreVue = mock(TriageView.class);
        BusAlertes bus = new BusAlertes();
        ServiceTriage service = new ServiceTriage(new StrategieCCMU(), new PatientRepositoryMemoire(), bus,
                new JournalAuditMemoire(), HORLOGE);
        TriagePresenter nonDemarre = new TriagePresenter(autreVue, service, bus, "iao.sara", HORLOGE);

        nonDemarre.surEnregistrerPatient(saisie("0", "0", "70", "35"));

        verify(autreVue, never()).afficherAlerteVitale(anyString());
        verifyNoInteractionsAvecErreur(autreVue);
    }

    private static void verifyNoInteractionsAvecErreur(TriageView v) {
        verify(v, never()).afficherErreur(anyString());
    }
}
