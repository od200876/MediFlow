package mediflow.ui;

import static mediflow.ui.FxUtil.surFx;

import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import mediflow.presenter.DossierPatient;
import mediflow.presenter.DossierPresenter;
import mediflow.presenter.DossierView;

/** Vue passive du dossier médical : consultation, allergies et constantes vitales. */
public class EcranDossier implements DossierView {

    private final TextField identifiant = new TextField();
    private final TextField substance = new TextField();
    private final ComboBox<String> gravite =
            new ComboBox<>(FXCollections.observableArrayList("légère", "modérée", "sévère"));

    private final Label identite = Ui.texte("Aucun dossier affiché", "titre-section");
    private final Label niveau = Ui.texte("");
    private final Label details = Ui.texte("", "texte-secondaire");
    private final ListView<String> allergies = new ListView<>();
    private final ListView<String> constantes = new ListView<>();
    private final Label erreur = Ui.message();

    private DossierPresenter presenter;

    public void lier(DossierPresenter presenter) {
        this.presenter = presenter;
    }

    public Node racine() {
        identifiant.setPromptText("Identifiant du patient (copié depuis l'écran de triage)");
        HBox.setHgrow(identifiant, Priority.ALWAYS);
        substance.setPromptText("Substance (ex. : pénicilline)");
        HBox.setHgrow(substance, Priority.ALWAYS);
        gravite.getSelectionModel().selectFirst();
        niveau.setVisible(false);
        niveau.setManaged(false);
        allergies.setPrefHeight(120);
        allergies.setPlaceholder(new Label("Aucune allergie connue"));
        constantes.setPrefHeight(170);
        constantes.setPlaceholder(new Label("Aucune constante enregistrée"));

        VBox recherche = Ui.carte("Rechercher un dossier", Ui.ligne(10, identifiant,
                Ui.bouton("Consulter", "bouton-primaire", () -> presenter.surConsulter(identifiant.getText()))));

        VBox carteIdentite = Ui.carte(null, Ui.ligne(12, identite, niveau), details);
        VBox carteAllergies = Ui.carte("Allergies connues", allergies,
                Ui.ligne(10, substance, gravite, Ui.bouton("Ajouter l'allergie", "bouton-secondaire",
                        () -> presenter.surAjouterAllergie(identifiant.getText(), substance.getText(), gravite.getValue()))),
                Ui.texte("Une prescription contenant cette substance sera bloquée automatiquement.", "texte-secondaire"));
        VBox carteConstantes = Ui.carte("Constantes vitales", constantes);

        return Ui.page("Dossier médical", "Consultation du dossier, des allergies et de l'historique des constantes",
                recherche, erreur, carteIdentite, carteAllergies, carteConstantes);
    }

    @Override
    public void afficherDossier(DossierPatient dossier) {
        surFx(() -> {
            Ui.masquer(erreur);
            identifiant.setText(dossier.identifiant());
            identite.setText(dossier.identite());
            details.setText("Né(e) le : " + dossier.dateNaissance());
            niveau.setText(dossier.niveau());
            niveau.getStyleClass().removeIf(c -> c.startsWith("badge"));
            niveau.getStyleClass().addAll("badge", dossier.niveau().startsWith("CCMU")
                    ? "badge-ccmu-" + dossier.niveau().replaceAll("\\D", "") : "badge-gris");
            niveau.setVisible(true);
            niveau.setManaged(true);
            allergies.setItems(FXCollections.observableArrayList(dossier.allergies()));
            constantes.setItems(FXCollections.observableArrayList(dossier.constantes()));
        });
    }

    @Override
    public void afficherErreur(String message) {
        surFx(() -> Ui.erreur(erreur, message));
    }
}
