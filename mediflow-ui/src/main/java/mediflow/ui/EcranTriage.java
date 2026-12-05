package mediflow.ui;

import static mediflow.ui.FxUtil.surFx;

import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import mediflow.presenter.SaisieTriage;
import mediflow.presenter.TriagePresenter;
import mediflow.presenter.TriageView;
import mediflow.triage.NiveauCCMU;

/** Vue passive de l'écran de triage : elle affiche et relaie les clics, sans aucune logique métier. */
public class EcranTriage implements TriageView {

    private final TextField nom = new TextField();
    private final TextField prenom = new TextField();
    private final TextField naissance = new TextField();
    private final TextField frequence = new TextField();
    private final TextField tension = new TextField();
    private final TextField saturation = new TextField();
    private final TextField temperature = new TextField();
    private final TextField identifiantReevaluation = new TextField();

    private final Label niveau = new Label("Aucun patient évalué");
    private final Label alerte = new Label();
    private final Label erreur = new Label();

    private TriagePresenter presenter;

    public void lier(TriagePresenter presenter) {
        this.presenter = presenter;
    }

    public Node racine() {
        naissance.setPromptText("AAAA-MM-JJ");
        identifiantReevaluation.setPromptText("identifiant du patient (affiché dans le dossier)");
        alerte.setStyle("-fx-text-fill: white; -fx-background-color: #B03A2E; -fx-padding: 6; -fx-font-weight: bold;");
        alerte.setVisible(false);
        alerte.setManaged(false);
        erreur.setStyle("-fx-text-fill: #B03A2E;");
        niveau.setStyle("-fx-font-size: 16; -fx-font-weight: bold;");

        GridPane formulaire = new GridPane();
        formulaire.setHgap(8);
        formulaire.setVgap(6);
        ajouterLigne(formulaire, 0, "Nom", nom);
        ajouterLigne(formulaire, 1, "Prénom", prenom);
        ajouterLigne(formulaire, 2, "Date de naissance", naissance);
        ajouterLigne(formulaire, 3, "Fréquence cardiaque (bpm)", frequence);
        ajouterLigne(formulaire, 4, "Tension systolique (mmHg)", tension);
        ajouterLigne(formulaire, 5, "Saturation O2 (%)", saturation);
        ajouterLigne(formulaire, 6, "Température (°C)", temperature);

        Button enregistrer = new Button("Enregistrer et évaluer");
        enregistrer.setOnAction(e -> presenter.surEnregistrerPatient(saisie()));
        Button patientX = new Button("Patient X (sans identité)");
        patientX.setOnAction(e -> presenter.surCreerPatientX(saisie()));
        Button reevaluer = new Button("Réévaluer");
        reevaluer.setOnAction(e -> presenter.surReevaluer(identifiantReevaluation.getText(), saisie()));

        VBox racine = new VBox(10, alerte, formulaire, new HBox(8, enregistrer, patientX),
                new HBox(8, identifiantReevaluation, reevaluer), niveau, erreur);
        HBox.setHgrow(identifiantReevaluation, javafx.scene.layout.Priority.ALWAYS);
        racine.setPadding(new Insets(14));
        return racine;
    }

    private static void ajouterLigne(GridPane grille, int ligne, String libelle, TextField champ) {
        grille.add(new Label(libelle), 0, ligne);
        grille.add(champ, 1, ligne);
    }

    private SaisieTriage saisie() {
        return new SaisieTriage(nom.getText(), prenom.getText(), naissance.getText(), frequence.getText(),
                tension.getText(), saturation.getText(), temperature.getText());
    }

    @Override
    public void afficherNiveau(String identite, NiveauCCMU n) {
        surFx(() -> {
            erreur.setText("");
            niveau.setText(identite + " : niveau CCMU " + n.valeur());
        });
    }

    @Override
    public void afficherAlerteVitale(String identite) {
        surFx(() -> {
            alerte.setText("URGENCE VITALE : " + identite);
            alerte.setVisible(true);
            alerte.setManaged(true);
        });
    }

    @Override
    public void afficherErreur(String message) {
        surFx(() -> erreur.setText(message));
    }
}
