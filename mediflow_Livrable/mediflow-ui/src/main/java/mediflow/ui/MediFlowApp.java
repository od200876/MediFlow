package mediflow.ui;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javax.sql.DataSource;
import mediflow.application.Composition;
import mediflow.audit.JournalAudit;
import mediflow.persistance.PatientRepository;
import mediflow.persistance.memoire.JournalAuditMemoire;
import mediflow.persistance.memoire.PatientRepositoryMemoire;
import mediflow.persistance.postgres.JournalAuditPostgres;
import mediflow.persistance.postgres.PatientRepositoryPostgres;
import mediflow.presenter.AlertesPresenter;
import mediflow.presenter.BlocsPresenter;
import mediflow.presenter.DossierPresenter;
import mediflow.presenter.JournalPresenter;
import mediflow.presenter.LitsPresenter;
import mediflow.presenter.PrescriptionsPresenter;
import mediflow.presenter.TableauBordPresenter;
import mediflow.presenter.TriagePresenter;

/**
 * Point d'entrée JavaFX et racine de composition de l'interface : c'est ici, et seulement ici, que l'on assemble
 * les Presenters et les vues. Les vues restent passives ; tout le métier est dans {@link Composition}.
 */
public class MediFlowApp extends Application {

    private final List<Runnable> ouvertures = new ArrayList<>();
    private final List<Node> pages = new ArrayList<>();
    private final List<String> titres = new ArrayList<>();
    private final List<ToggleButton> navigation = new ArrayList<>();
    private final ToggleGroup groupe = new ToggleGroup();
    private final StackPane contenu = new StackPane();
    private final Label titrePage = Ui.texte("", "topbar-titre");

    // Accessibles à l'outil de capture d'écran (même paquetage).
    Composition composition;
    TriagePresenter presenterTriage;
    TableauBordPresenter presenterTableauBord;
    DossierPresenter presenterDossier;

    @Override
    public void start(Stage stage) {
        Clock horloge = Clock.systemDefaultZone();
        String acteur = System.getProperty("user.name", "utilisateur");

        Optional<DataSource> source = SourceDeDonnees.depuisEnvironnement();
        PatientRepository patients = source.<PatientRepository>map(PatientRepositoryPostgres::new)
                .orElseGet(PatientRepositoryMemoire::new);
        JournalAudit audit = source.<JournalAudit>map(JournalAuditPostgres::new).orElseGet(JournalAuditMemoire::new);
        String mode = source.isPresent() ? "PostgreSQL" : "mémoire";

        composition = new Composition(patients, audit, horloge);

        // --- vues et presenters
        PanneauAlertes alertes = new PanneauAlertes();
        new AlertesPresenter(alertes, composition.bus(), horloge).demarrer();

        EcranTableauBord ecranTableauBord = new EcranTableauBord(alertes);
        presenterTableauBord = new TableauBordPresenter(ecranTableauBord, composition.indicateurs(),
                composition.scenario(), acteur);
        ecranTableauBord.lier(presenterTableauBord);

        EcranTriage ecranTriage = new EcranTriage();
        presenterTriage = new TriagePresenter(ecranTriage, composition.triage(), composition.bus(), acteur, horloge);
        ecranTriage.lier(presenterTriage);
        presenterTriage.demarrer();

        EcranDossier ecranDossier = new EcranDossier();
        presenterDossier = new DossierPresenter(ecranDossier, composition.dossier(), acteur, horloge.getZone());
        ecranDossier.lier(presenterDossier);

        EcranBlocs ecranBlocs = new EcranBlocs();
        BlocsPresenter presenterBlocs = new BlocsPresenter(ecranBlocs, composition.blocs(), composition.patients(),
                composition.bus(), acteur, horloge.getZone());
        ecranBlocs.lier(presenterBlocs);
        presenterBlocs.demarrer();

        EcranPrescriptions ecranPrescriptions = new EcranPrescriptions();
        PrescriptionsPresenter presenterPrescriptions = new PrescriptionsPresenter(ecranPrescriptions,
                composition.prescription(), composition.patients(), acteur);
        ecranPrescriptions.lier(presenterPrescriptions);

        EcranLits ecranLits = new EcranLits();
        LitsPresenter presenterLits = new LitsPresenter(ecranLits, composition.lits(), composition.taches(),
                composition.isolement(), composition.patients(), acteur);
        ecranLits.lier(presenterLits);

        EcranJournal ecranJournal = new EcranJournal();
        JournalPresenter presenterJournal = new JournalPresenter(ecranJournal, composition.audit(), horloge.getZone());
        ecranJournal.lier(presenterJournal);

        // --- navigation
        VBox barreLaterale = new VBox(4);
        barreLaterale.getStyleClass().add("sidebar");
        barreLaterale.setPrefWidth(250);
        barreLaterale.setMinWidth(250);
        barreLaterale.getChildren().addAll(Ui.texte("MediFlow", "logo"),
                Ui.texte("Régulation des urgences et des blocs", "logo-sous-titre"));

        section(barreLaterale, "ACCUEIL");
        page(barreLaterale, "Tableau de bord", ecranTableauBord.racine(), presenterTableauBord::surRafraichir);
        section(barreLaterale, "PARCOURS PATIENT");
        page(barreLaterale, "Triage", ecranTriage.racine(), () -> { });
        page(barreLaterale, "Dossier médical", ecranDossier.racine(), () -> { });
        section(barreLaterale, "BLOCS ET SOINS");
        page(barreLaterale, "Blocs opératoires", ecranBlocs.racine(), presenterBlocs::surRafraichir);
        page(barreLaterale, "Prescriptions", ecranPrescriptions.racine(), presenterPrescriptions::surRafraichir);
        section(barreLaterale, "LOGISTIQUE");
        page(barreLaterale, "Lits et logistique", ecranLits.racine(), presenterLits::surRafraichir);
        section(barreLaterale, "CONTRÔLE");
        page(barreLaterale, "Journal d'audit", ecranJournal.racine(), presenterJournal::surRafraichir);

        Region ressort = new Region();
        VBox.setVgrow(ressort, Priority.ALWAYS);
        barreLaterale.getChildren().addAll(ressort,
                Ui.texte("Utilisateur : " + acteur, "sidebar-pied"),
                Ui.texte("Projet de génie logiciel 3A", "sidebar-pied"));

        // --- barre du haut
        Label stockage = Ui.texte("Stockage : " + mode, "pastille");
        Label pastilleAlertes = Ui.texte("Alertes : 0", "pastille", "pastille-alerte");
        pastilleAlertes.setOnMouseClicked(e -> naviguer(0));
        alertes.nombre().addListener((obs, ancien, nouveau) -> pastilleAlertes.setText("Alertes : " + nouveau));
        HBox barreHaute = new HBox(12, titrePage, Ui.espaceur(), pastilleAlertes, stockage);
        barreHaute.getStyleClass().add("topbar");
        barreHaute.setAlignment(Pos.CENTER_LEFT);

        BorderPane racine = new BorderPane();
        racine.setLeft(barreLaterale);
        racine.setTop(barreHaute);
        racine.setCenter(contenu);
        BorderPane.setMargin(contenu, Insets.EMPTY);

        groupe.selectedToggleProperty().addListener((obs, ancien, nouveau) -> {
            if (nouveau == null) {
                ancien.setSelected(true);
            } else {
                naviguer(navigation.indexOf(nouveau));
            }
        });

        Scene scene = new Scene(racine, 1360, 860);
        scene.getStylesheets().add(MediFlowApp.class.getResource("/mediflow.css").toExternalForm());
        stage.setTitle("MediFlow : régulation des urgences et des blocs opératoires");
        stage.setMinWidth(1180);
        stage.setMinHeight(700);
        stage.setScene(scene);
        stage.show();

        navigation.get(0).setSelected(true);
    }

    private static void section(VBox barre, String titre) {
        barre.getChildren().add(Ui.texte(titre, "nav-section"));
    }

    private void page(VBox barre, String titre, Node page, Runnable ouverture) {
        ToggleButton bouton = new ToggleButton(titre);
        bouton.getStyleClass().add("nav-bouton");
        bouton.setToggleGroup(groupe);
        bouton.setMaxWidth(Double.MAX_VALUE);
        barre.getChildren().add(bouton);
        navigation.add(bouton);
        pages.add(page);
        titres.add(titre);
        ouvertures.add(ouverture);
        page.setVisible(false);
        contenu.getChildren().add(page);
    }

    /** Affiche la page demandée et la rafraîchit. */
    void naviguer(int index) {
        for (int i = 0; i < pages.size(); i++) {
            pages.get(i).setVisible(i == index);
        }
        titrePage.setText("MediFlow  ›  " + titres.get(index));
        if (!navigation.get(index).isSelected()) {
            navigation.get(index).setSelected(true);
        }
        ouvertures.get(index).run();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
