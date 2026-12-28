package mediflow.ui;

import java.util.List;
import java.util.function.Function;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.collections.FXCollections;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableView;
import javafx.util.StringConverter;
import mediflow.presenter.Choix;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/** Petite boîte à outils : composants cohérents avec la feuille de style mediflow.css. */
final class Ui {

    private Ui() {
    }

    static Label texte(String texte, String... classes) {
        Label label = new Label(texte);
        label.getStyleClass().addAll(classes);
        if (java.util.Arrays.asList(classes).contains("texte-secondaire")) {
            label.setWrapText(true);
        }
        return label;
    }

    /** Carte blanche à coins arrondis, avec un titre facultatif. */
    static VBox carte(String titre, Node... contenu) {
        VBox carte = new VBox(12);
        carte.getStyleClass().add("carte");
        if (titre != null) {
            carte.getChildren().add(texte(titre, "titre-section"));
        }
        carte.getChildren().addAll(contenu);
        return carte;
    }

    static VBox champ(String libelle, Node controle) {
        VBox champ = new VBox(5, texte(libelle, "etiquette"), controle);
        HBox.setHgrow(champ, Priority.ALWAYS);
        return champ;
    }

    static Button bouton(String libelle, String style, Runnable action) {
        Button bouton = new Button(libelle);
        bouton.getStyleClass().add(style);
        bouton.setOnAction(e -> action.run());
        return bouton;
    }

    static Label badge(String texte, String classe) {
        return texte(texte, "badge", classe);
    }

    static HBox ligne(double espace, Node... noeuds) {
        HBox ligne = new HBox(espace, noeuds);
        ligne.setAlignment(Pos.CENTER_LEFT);
        return ligne;
    }

    static Region espaceur() {
        Region espaceur = new Region();
        HBox.setHgrow(espaceur, Priority.ALWAYS);
        return espaceur;
    }

    /** Message de retour : masqué tant qu'il est vide. */
    static Label message() {
        Label label = new Label();
        label.setWrapText(true);
        masquer(label);
        return label;
    }

    static void succes(Label label, String texte) {
        afficher(label, texte, "message-succes");
    }

    static void erreur(Label label, String texte) {
        afficher(label, texte, "message-erreur");
    }

    static void avertissement(Label label, String texte) {
        afficher(label, texte, "message-avertissement");
    }

    static void masquer(Label label) {
        label.setText("");
        label.setVisible(false);
        label.setManaged(false);
    }

    private static void afficher(Label label, String texte, String classe) {
        label.getStyleClass().removeAll("message-succes", "message-erreur", "message-avertissement");
        label.getStyleClass().add(classe);
        label.setText(texte);
        label.setVisible(true);
        label.setManaged(true);
    }

    /** Page défilante : titre, sous-titre puis contenu. */
    static ScrollPane page(String titre, String sousTitre, Node... contenu) {
        VBox racine = new VBox(18);
        racine.getStyleClass().add("page-contenu");
        racine.getChildren().add(new VBox(4, texte(titre, "titre-page"), texte(sousTitre, "sous-titre")));
        racine.getChildren().addAll(contenu);
        ScrollPane page = new ScrollPane(racine);
        page.setFitToWidth(true);
        page.getStyleClass().add("page");
        return page;
    }

    // ---------- tableaux

    static <T> TableColumn<T, String> colonne(String titre, Function<T, String> valeur, double largeur) {
        TableColumn<T, String> colonne = new TableColumn<>(titre);
        colonne.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(valeur.apply(c.getValue())));
        colonne.setPrefWidth(largeur);
        colonne.setMinWidth(largeur * 0.9);
        return colonne;
    }

    /** Colonne dont la valeur est affichée sous forme de pastille colorée. */
    static <T> TableColumn<T, String> colonneBadge(String titre, Function<T, String> valeur,
                                                   Function<String, String> classe, double largeur) {
        TableColumn<T, String> colonne = colonne(titre, valeur, largeur);
        colonne.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean vide) {
                super.updateItem(item, vide);
                if (vide || item == null || item.isBlank()) {
                    setGraphic(null);
                    setText(null);
                } else {
                    setText(null);
                    setGraphic(badge(item, classe.apply(item)));
                }
            }
        });
        return colonne;
    }

    static String classeGravite(String urgence) {
        return "badge-ccmu-" + urgence.replaceAll("\\D", "");
    }

    static String classeEtat(String etat) {
        return switch (etat) {
            case "Planifiée", "Occupé", "En cours" -> "badge-bleu";
            case "Libre", "Validée", "Terminée" -> "badge-vert";
            case "Préemptée", "À désinfecter", "En attente de validation", "À faire" -> "badge-orange";
            case "Annulée", "Refusée" -> "badge-rouge";
            default -> "badge-gris";
        };
    }

    // ---------- listes déroulantes et tableaux

    static ComboBox<Choix> comboChoix(String invite) {
        ComboBox<Choix> combo = new ComboBox<>();
        combo.setPromptText(invite);
        combo.setMaxWidth(Double.MAX_VALUE);
        combo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Choix choix) {
                return choix == null ? "" : choix.libelle();
            }

            @Override
            public Choix fromString(String texte) {
                return null;
            }
        });
        return combo;
    }

    /** Valeur technique du choix sélectionné, ou chaîne vide. */
    static String valeur(ComboBox<Choix> combo) {
        Choix choix = combo.getValue();
        return choix == null ? "" : choix.valeur();
    }

    /** Remplace les options en conservant la sélection quand elle existe encore. */
    static void remplacer(ComboBox<Choix> combo, List<Choix> choix) {
        String avant = valeur(combo);
        combo.setItems(FXCollections.observableArrayList(choix));
        choix.stream().filter(c -> c.valeur().equals(avant)).findFirst().ifPresent(combo::setValue);
    }

    static <T> TableView<T> tableau(String messageVide, double hauteur) {
        TableView<T> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPlaceholder(new Label(messageVide));
        table.setPrefHeight(hauteur);
        table.setMinHeight(hauteur);
        return table;
    }

    /** Remplace les lignes d'un tableau en conservant la ligne sélectionnée (reconnue par sa clé). */
    static <T> void remplacer(TableView<T> table, List<T> lignes, Function<T, String> cle) {
        T selection = table.getSelectionModel().getSelectedItem();
        String cleAvant = selection == null ? null : cle.apply(selection);
        table.setItems(FXCollections.observableArrayList(lignes));
        if (cleAvant != null) {
            lignes.stream().filter(l -> cle.apply(l).equals(cleAvant)).findFirst()
                    .ifPresent(table.getSelectionModel()::select);
        }
    }

    static <T> String cleSelection(TableView<T> table, Function<T, String> cle) {
        T selection = table.getSelectionModel().getSelectedItem();
        return selection == null ? "" : cle.apply(selection);
    }

    static Insets marges(double v) {
        return new Insets(v);
    }
}
