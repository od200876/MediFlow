package mediflow.ui;

import java.time.Clock;
import java.util.Optional;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.BorderPane;
import javax.sql.DataSource;
import mediflow.alertes.BusAlertes;
import mediflow.audit.JournalAudit;
import mediflow.persistance.PatientRepository;
import mediflow.persistance.memoire.JournalAuditMemoire;
import mediflow.persistance.memoire.PatientRepositoryMemoire;
import mediflow.persistance.postgres.JournalAuditPostgres;
import mediflow.persistance.postgres.PatientRepositoryPostgres;
import mediflow.presenter.DossierPresenter;
import mediflow.presenter.TriagePresenter;
import mediflow.soins.ServiceDossier;
import mediflow.triage.ServiceTriage;
import mediflow.triage.StrategieCCMU;
import javafx.stage.Stage;

/**
 * Point d'entrée JavaFX et racine de composition : c'est ici, et seulement ici, que l'on assemble
 * les dépôts, les services, les Presenters et les vues. Les vues restent passives.
 */
public class MediFlowApp extends Application {

    @Override
    public void start(Stage stage) {
        Clock horloge = Clock.systemUTC();
        BusAlertes bus = new BusAlertes();
        String acteur = System.getProperty("user.name", "utilisateur");

        Optional<DataSource> source = SourceDeDonnees.depuisEnvironnement();
        PatientRepository depot = source.<PatientRepository>map(PatientRepositoryPostgres::new)
                .orElseGet(PatientRepositoryMemoire::new);
        JournalAudit audit = source.<JournalAudit>map(JournalAuditPostgres::new)
                .orElseGet(JournalAuditMemoire::new);
        String mode = source.isPresent() ? "PostgreSQL" : "mémoire (données perdues à la fermeture)";

        ServiceTriage serviceTriage = new ServiceTriage(new StrategieCCMU(), depot, bus, audit, horloge);
        ServiceDossier serviceDossier = new ServiceDossier(depot, audit, horloge);

        EcranTriage ecranTriage = new EcranTriage();
        TriagePresenter presenterTriage = new TriagePresenter(ecranTriage, serviceTriage, bus, acteur, horloge);
        ecranTriage.lier(presenterTriage);
        presenterTriage.demarrer();

        EcranDossier ecranDossier = new EcranDossier();
        ecranDossier.lier(new DossierPresenter(ecranDossier, serviceDossier, acteur));

        TabPane onglets = new TabPane(
                onglet("Triage", ecranTriage.racine()),
                onglet("Dossier médical", ecranDossier.racine()));

        BorderPane racine = new BorderPane(onglets);
        racine.setBottom(new Label("  Utilisateur : " + acteur + "   |   Stockage : " + mode));

        stage.setTitle("MediFlow");
        stage.setScene(new Scene(racine, 760, 620));
        stage.show();
    }

    private static Tab onglet(String titre, javafx.scene.Node contenu) {
        Tab tab = new Tab(titre, contenu);
        tab.setClosable(false);
        return tab;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
