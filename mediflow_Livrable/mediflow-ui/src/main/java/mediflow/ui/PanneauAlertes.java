package mediflow.ui;

import static mediflow.ui.FxUtil.surFx;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import mediflow.presenter.AlertesView;
import mediflow.presenter.LigneAlerte;

/** Centre d'alertes : les événements du bus, les plus récents en premier, colorés selon leur gravité. */
public class PanneauAlertes implements AlertesView {

    private static final int MAX = 100;

    private final ObservableList<LigneAlerte> alertes = FXCollections.observableArrayList();
    private final IntegerProperty nombre = new SimpleIntegerProperty();

    IntegerProperty nombre() {
        return nombre;
    }

    Node racine() {
        ListView<LigneAlerte> liste = new ListView<>(alertes);
        liste.setPlaceholder(new Label("Aucune alerte pour le moment"));
        liste.setPrefHeight(340);
        liste.setCellFactory(l -> new ListCell<>() {
            @Override
            protected void updateItem(LigneAlerte a, boolean vide) {
                super.updateItem(a, vide);
                if (vide || a == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                Label heure = Ui.texte(a.heure(), "alerte-heure");
                heure.setMinWidth(36);
                Label message = Ui.texte(a.message());
                message.setWrapText(true);
                message.maxWidthProperty().bind(liste.widthProperty().subtract(110));
                HBox.setHgrow(message, Priority.ALWAYS);
                HBox ligne = new HBox(10, heure, message);
                ligne.setAlignment(Pos.CENTER_LEFT);
                ligne.getStyleClass().addAll("alerte-ligne", "alerte-" + a.gravite().toLowerCase());
                setGraphic(ligne);
                setText(null);
                setPrefWidth(0);
                setStyle("-fx-padding: 3 4 3 4;");
            }
        });
        return Ui.carte("Centre d'alertes", liste);
    }

    @Override
    public void ajouterAlerte(LigneAlerte alerte) {
        surFx(() -> {
            alertes.add(0, alerte);
            if (alertes.size() > MAX) {
                alertes.remove(MAX, alertes.size());
            }
            nombre.set(alertes.size());
        });
    }
}
