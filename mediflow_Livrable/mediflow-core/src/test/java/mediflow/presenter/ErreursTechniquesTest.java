package mediflow.presenter;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import mediflow.alertes.BusAlertes;
import mediflow.persistance.PatientRepository;
import mediflow.persistance.PersistanceException;
import mediflow.persistance.memoire.JournalAuditMemoire;
import mediflow.soins.ServiceDossier;
import mediflow.triage.Patient;
import mediflow.triage.ServiceTriage;
import mediflow.triage.StrategieCCMU;
import org.junit.jupiter.api.Test;

/** Une panne technique ne doit jamais rester silencieuse : l'utilisateur voit un message. */
class ErreursTechniquesTest {

    private static final Clock HORLOGE = Clock.fixed(Instant.parse("2026-12-04T10:00:00Z"), ZoneOffset.UTC);

    /** Dépôt dont chaque opération échoue comme le ferait une base sans schéma. */
    private static PatientRepository depotEnPanne(RuntimeException erreur) {
        return new PatientRepository() {
            @Override
            public void sauvegarder(Patient patient) {
                throw erreur;
            }

            @Override
            public Optional<Patient> trouverParId(UUID id) {
                throw erreur;
            }

            @Override
            public List<Patient> lister() {
                throw erreur;
            }
        };
    }

    private static TriagePresenter presenterTriage(TriageView vue, PatientRepository depot) {
        BusAlertes bus = new BusAlertes();
        ServiceTriage service = new ServiceTriage(new StrategieCCMU(), depot, bus, new JournalAuditMemoire(), HORLOGE);
        return new TriagePresenter(vue, service, bus, "iao.sara", HORLOGE);
    }

    private static final SaisieTriage SAISIE =
            new SaisieTriage("Diallo", "Amina", "1998-05-17", "70", "120", "98", "37");

    @Test
    void uneBaseSansSchemaAfficheUnMessageAuTriage() {
        TriageView vue = mock(TriageView.class);
        PersistanceException panne = new PersistanceException("Échec de la sauvegarde du patient",
                new SQLException("ERREUR: la relation « patient » n'existe pas\n  Position : 13"));

        presenterTriage(vue, depotEnPanne(panne)).surEnregistrerPatient(SAISIE);

        verify(vue).afficherErreur("Erreur d'accès à la base de données : Échec de la sauvegarde du patient "
                + "(ERREUR: la relation « patient » n'existe pas)");
        verify(vue, never()).afficherNiveau(anyString(), anyString(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void uneErreurInattendueAfficheUnMessageAuTriage() {
        TriageView vue = mock(TriageView.class);

        presenterTriage(vue, depotEnPanne(new IllegalStateException("boum"))).surEnregistrerPatient(SAISIE);

        verify(vue).afficherErreur("Erreur inattendue : java.lang.IllegalStateException: boum");
    }

    @Test
    void uneBaseEnPanneAfficheUnMessageAuDossier() {
        DossierView vue = mock(DossierView.class);
        PersistanceException panne = new PersistanceException("Échec de la lecture du patient", null);
        ServiceDossier service = new ServiceDossier(depotEnPanne(panne), new JournalAuditMemoire(), HORLOGE);
        DossierPresenter presenter = new DossierPresenter(vue, service, "dr.martin", java.time.ZoneOffset.UTC);

        presenter.surConsulter(UUID.randomUUID().toString());

        verify(vue).afficherErreur("Erreur d'accès à la base de données : Échec de la lecture du patient");
    }

    @Test
    void uneErreurInattendueAfficheUnMessageAuDossier() {
        DossierView vue = mock(DossierView.class);
        ServiceDossier service = new ServiceDossier(depotEnPanne(new IllegalStateException("boum")),
                new JournalAuditMemoire(), HORLOGE);

        new DossierPresenter(vue, service, "dr.martin", java.time.ZoneOffset.UTC).surConsulter(UUID.randomUUID().toString());

        verify(vue).afficherErreur("Erreur inattendue : java.lang.IllegalStateException: boum");
    }
}
