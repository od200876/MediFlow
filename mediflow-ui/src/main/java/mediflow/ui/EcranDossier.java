package mediflow.ui;

import static mediflow.ui.FxUtil.surFx;

import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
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

/** Vue passive du dossier médical : consultation et ajout d'allergies. */
public class EcranDossier implements DossierView {

    private final TextField identifiant = new TextField();
    private final TextField substance = new TextField();
    private final ComboBox<String> gravite =
            new ComboBox<>(FXCollections.observableArrayList("légère", "modérée", "sévère"));

    private final Label identite = new Label("Aucun dossier affiché");
    private final Label details = new Label();
    private final ListView<String> allergies = new ListView<>();
    private final ListView<String> constantes = new ListView<>();
    private final Label erreur = new Label();

    private DossierPresenter presenter;

    public void lier(DossierPresenter presenter) {
        this.presenter = presenter;
    }

    public Node racine() {
        identifiant.setPromptText("identifiant du patient");
        substance.setPromptText("substance");
        gravite.getSelectionModel().selectFirst();
        identite.setStyle("-fx-font-size: 16; -fx-font-weight: bold;");
        erreur.setStyle("-fx-text-fill: #B03A2E;");
        allergies.setPrefHeight(110);
        constantes.setPrefHeight(150);

        Button consulter = new Button("Consulter");
        consulter.setOnAction(e -> presenter.surConsulter(identifiant.getText()));
        Button ajouter = new Button("Ajouter l'allergie");
        ajouter.setOnAction(e -> presenter.surAjouterAllergie(
                identifiant.getText(), substance.getText(), gravite.getValue()));

        HBox recherche = new HBox(8, identifiant, consulter);
        HBox.setHgrow(identifiant, Priority.ALWAYS);
        HBox ajout = new HBox(8, substance, gravite, ajouter);
        HBox.setHgrow(substance, Priority.ALWAYS);

        VBox racine = new VBox(8, recherche, identite, details, new Label("Allergies"), allergies,
                ajout, new Label("Constantes vitales"), constantes, erreur);
        racine.setPadding(new Insets(14));
        return racine;
    }

    @Override
    public void afficherDossier(DossierPatient dossier) {
        surFx(() -> {
            erreur.setText("");
            identifiant.setText(dossier.identifiant());
            identite.setText(dossier.identite());
            details.setText("Né(e) le : " + dossier.dateNaissance() + "   |   Gravité : " + dossier.niveau());
            allergies.setItems(FXCollections.observableArrayList(dossier.allergies()));
            constantes.setItems(FXCollections.observableArrayList(dossier.constantes()));
        });
    }

    @Override
    public void afficherErreur(String message) {
        surFx(() -> erreur.setText(message));
    }
}
