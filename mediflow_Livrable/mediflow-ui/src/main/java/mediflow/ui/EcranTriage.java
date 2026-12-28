package mediflow.ui;

import static mediflow.ui.FxUtil.surFx;

import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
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

    private final Label niveau = Ui.texte("Aucun patient évalué", "titre-section");
    private final Label badgeNiveau = Ui.texte("");
    private final Label alerte = Ui.texte("", "bandeau-urgence");
    private final Label erreur = Ui.message();
    private final Label identifiantPatient = Ui.texte("", "texte-secondaire");
    private final Label identitePatient = Ui.texte("", "titre-section");
    private final VBox resultatPatient = new VBox(8);

    private TriagePresenter presenter;

    public void lier(TriagePresenter presenter) {
        this.presenter = presenter;
    }

    public Node racine() {
        alerte.setVisible(false);
        alerte.setManaged(false);
        alerte.setMaxWidth(Double.MAX_VALUE);
        badgeNiveau.setVisible(false);
        badgeNiveau.setManaged(false);

        naissance.setPromptText("AAAA-MM-JJ");
        frequence.setPromptText("Ex. : 80");
        tension.setPromptText("Ex. : 120");
        saturation.setPromptText("Ex. : 98");
        temperature.setPromptText("Ex. : 37.0");
        identifiantReevaluation.setPromptText("Identifiant du patient (à copier depuis la carte ci-dessus)");
        HBox.setHgrow(identifiantReevaluation, Priority.ALWAYS);

        GridPane formulaire = new GridPane();
        formulaire.setHgap(18);
        formulaire.setVgap(14);
        ajouter(formulaire, 0, 0, "Nom", nom);
        ajouter(formulaire, 1, 0, "Prénom", prenom);
        ajouter(formulaire, 0, 1, "Date de naissance", naissance);
        ajouter(formulaire, 1, 1, "Fréquence cardiaque (bpm)", frequence);
        ajouter(formulaire, 0, 2, "Tension systolique (mmHg)", tension);
        ajouter(formulaire, 1, 2, "Saturation en oxygène (%)", saturation);
        ajouter(formulaire, 0, 3, "Température (°C)", temperature);
        var colonne = new javafx.scene.layout.ColumnConstraints();
        colonne.setPercentWidth(50);
        formulaire.getColumnConstraints().addAll(colonne, colonne);

        javafx.scene.control.Button enregistrer = Ui.bouton("Enregistrer et évaluer", "bouton-primaire",
                () -> presenter.surEnregistrerPatient(saisie()));
        javafx.scene.control.Button patientX = Ui.bouton("Patient X (sans identité)", "bouton-secondaire",
                () -> presenter.surCreerPatientX(saisie()));
        patientX.setTooltip(new Tooltip("Ouvre un dossier temporaire en urgence vitale : seules les constantes sont nécessaires"));

        VBox carteFormulaire = Ui.carte("Nouveau patient",
                Ui.texte("Renseignez l'identité et les constantes vitales : le niveau CCMU est calculé automatiquement.",
                        "texte-secondaire"),
                formulaire, Ui.ligne(10, enregistrer, patientX));

        javafx.scene.control.Button copier = Ui.bouton("Copier l'identifiant", "bouton-secondaire", () -> {
            String id = identifiantPatient.getText();
            if (id != null && !id.isBlank()) {
                ClipboardContent contenu = new ClipboardContent();
                contenu.putString(id);
                Clipboard.getSystemClipboard().setContent(contenu);
            }
        });
        resultatPatient.getChildren().setAll(Ui.texte("Patient enregistré", "texte-secondaire"), identitePatient,
                identifiantPatient, copier);
        resultatPatient.getStyleClass().add("carte");
        resultatPatient.setPadding(new Insets(20));
        resultatPatient.setVisible(false);
        resultatPatient.setManaged(false);

        VBox carteResultat = Ui.carte("Résultat de l'évaluation", alerte, Ui.ligne(10, niveau, badgeNiveau), erreur);

        VBox carteReevaluation = Ui.carte("Réévaluer un patient en salle d'attente",
                Ui.texte("Saisissez de nouvelles constantes ci-dessus, puis l'identifiant du patient.", "texte-secondaire"),
                Ui.ligne(10, identifiantReevaluation, Ui.bouton("Réévaluer", "bouton-secondaire",
                        () -> presenter.surReevaluer(identifiantReevaluation.getText(), saisie()))));

        return Ui.page("Triage des urgences", "Enregistrement du patient et évaluation de son état clinique",
                carteFormulaire, carteResultat, resultatPatient, carteReevaluation);
    }

    private static void ajouter(GridPane grille, int colonne, int ligne, String libelle, TextField champ) {
        champ.setMaxWidth(Double.MAX_VALUE);
        grille.add(Ui.champ(libelle, champ), colonne, ligne);
    }

    private SaisieTriage saisie() {
        return new SaisieTriage(nom.getText(), prenom.getText(), naissance.getText(), frequence.getText(),
                tension.getText(), saturation.getText(), temperature.getText());
    }

    @Override
    public void afficherNiveau(String identifiant, String identite, NiveauCCMU n) {
        surFx(() -> {
            Ui.masquer(erreur);
            identitePatient.setText(identite);
            identifiantPatient.setText(identifiant);
            resultatPatient.setVisible(true);
            resultatPatient.setManaged(true);
            niveau.setText(identite);
            badgeNiveau.setText("CCMU " + n.valeur());
            badgeNiveau.getStyleClass().removeIf(c -> c.startsWith("badge"));
            badgeNiveau.getStyleClass().addAll("badge", "badge-ccmu-" + n.valeur());
            badgeNiveau.setVisible(true);
            badgeNiveau.setManaged(true);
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
        surFx(() -> Ui.erreur(erreur, message));
    }
}
