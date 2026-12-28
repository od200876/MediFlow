package mediflow.ui;

import static mediflow.ui.FxUtil.surFx;

import java.util.List;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import mediflow.presenter.Choix;
import mediflow.presenter.LignePharmacie;
import mediflow.presenter.LigneStock;
import mediflow.presenter.PrescriptionsPresenter;
import mediflow.presenter.PrescriptionsView;

/** Vue passive des prescriptions (côté médecin) et de la pharmacie (validation, stock). */
public class EcranPrescriptions implements PrescriptionsView {

    private final ComboBox<Choix> patient = Ui.comboChoix("Choisir un patient");
    private final ComboBox<Choix> medicament = Ui.comboChoix("Choisir un médicament");
    private final TextField quantite = new TextField("1");
    private final TextField posologie = new TextField("1 unité 3 fois par jour");
    private final TextField voie = new TextField("orale");
    private final TextField duree = new TextField("5");
    private final TextField justification = new TextField();
    private final ListView<String> brouillon = new ListView<>();
    private final Label messageMedecin = Ui.message();
    private final TableView<LignePharmacie> table = Ui.tableau("Aucune prescription", 260);
    private final TextField motif = new TextField();
    private final TableView<LigneStock> stock = Ui.tableau("Stock vide", 420);
    private final Label messagePharmacie = Ui.message();

    private PrescriptionsPresenter presenter;

    public void lier(PrescriptionsPresenter presenter) {
        this.presenter = presenter;
    }

    @SuppressWarnings("unchecked")
    public Node racine() {
        justification.setPromptText("Justification (obligatoire en cas d'avertissement)");
        motif.setPromptText("Motif du refus");
        HBox.setHgrow(motif, Priority.ALWAYS);
        brouillon.setPrefHeight(120);
        brouillon.setPlaceholder(new Label("L'ordonnance est vide"));

        VBox medecin = Ui.carte("Nouvelle ordonnance (médecin)",
                Ui.champ("Patient", patient),
                Ui.champ("Médicament", medicament),
                new HBox(10, Ui.champ("Quantité", quantite), Ui.champ("Durée (jours)", duree)),
                Ui.champ("Posologie", posologie),
                Ui.champ("Voie d'administration", voie),
                Ui.bouton("Ajouter à l'ordonnance", "bouton-secondaire", () -> presenter.surAjouterLigne(
                        Ui.valeur(medicament), quantite.getText(), posologie.getText(), voie.getText(), duree.getText())),
                Ui.texte("Ordonnance en cours", "etiquette"),
                brouillon,
                Ui.ligne(8, Ui.bouton("Retirer la dernière", "bouton-secondaire", () -> presenter.surRetirerDerniereLigne()),
                        Ui.bouton("Vider", "bouton-danger", () -> presenter.surViderBrouillon())),
                Ui.champ("Justification d'une dérogation", justification),
                Ui.bouton("Émettre l'ordonnance", "bouton-primaire",
                        () -> presenter.surEmettre(Ui.valeur(patient), justification.getText())),
                messageMedecin);
        medecin.setPrefWidth(400);
        medecin.setMinWidth(380);

        table.getColumns().addAll(
                Ui.colonne("Patient", (LignePharmacie l) -> l.patient(), 130),
                Ui.colonne("Médecin", (LignePharmacie l) -> l.medecin(), 100),
                Ui.colonne("Contenu", (LignePharmacie l) -> l.contenu(), 240),
                Ui.colonneBadge("Statut", (LignePharmacie l) -> l.statut(), Ui::classeEtat, 190),
                Ui.colonne("Détail", (LignePharmacie l) -> l.detail(), 230));
        VBox pharmacie = Ui.carte("Pharmacie : validation des prescriptions", table,
                Ui.ligne(8, Ui.bouton("Valider", "bouton-succes", () -> presenter.surValider(selection())), motif,
                        Ui.bouton("Refuser", "bouton-danger", () -> presenter.surRefuser(selection(), motif.getText()))),
                messagePharmacie);

        stock.getColumns().addAll(
                Ui.colonne("Code", (LigneStock l) -> l.code(), 70),
                Ui.colonne("Médicament", (LigneStock l) -> l.nom(), 200),
                Ui.colonneBadge("Quantité", (LigneStock l) -> String.valueOf(l.quantite()),
                        q -> Integer.parseInt(q) < 5 ? "badge-rouge" : "badge-vert", 90));
        VBox carteStock = Ui.carte("Stock de la pharmacie", stock);
        HBox.setHgrow(carteStock, Priority.ALWAYS);

        Label regle = Ui.texte("Toute prescription est contrôlée avant son enregistrement : une allergie la bloque, "
                + "une interaction exige une justification. Le stock n'est retiré qu'à la validation du pharmacien.",
                "encart-info");
        regle.setWrapText(true);
        return Ui.page("Prescriptions et pharmacie", "Ordonnances, contrôle des contre-indications et gestion du stock",
                regle, new HBox(16, medecin, carteStock), pharmacie);
    }

    private String selection() {
        return Ui.cleSelection(table, LignePharmacie::id);
    }

    @Override
    public void afficherPatients(List<Choix> patients) {
        surFx(() -> Ui.remplacer(patient, patients));
    }

    @Override
    public void afficherMedicaments(List<Choix> medicaments) {
        surFx(() -> Ui.remplacer(medicament, medicaments));
    }

    @Override
    public void afficherBrouillon(List<String> lignes) {
        surFx(() -> brouillon.setItems(FXCollections.observableArrayList(lignes)));
    }

    @Override
    public void afficherPrescriptions(List<LignePharmacie> prescriptions) {
        surFx(() -> Ui.remplacer(table, prescriptions, LignePharmacie::id));
    }

    @Override
    public void afficherStock(List<LigneStock> lignes) {
        surFx(() -> Ui.remplacer(stock, lignes, LigneStock::code));
    }

    @Override
    public void afficherMessage(String texte) {
        surFx(() -> {
            Ui.succes(messageMedecin, texte);
            Ui.succes(messagePharmacie, texte);
            justification.clear();
        });
    }

    @Override
    public void demanderJustification(String avertissements) {
        surFx(() -> {
            Ui.avertissement(messageMedecin, avertissements
                    + ". Saisissez une justification puis cliquez de nouveau sur « Émettre l'ordonnance ».");
            justification.requestFocus();
        });
    }

    @Override
    public void afficherErreur(String texte) {
        surFx(() -> {
            Ui.erreur(messageMedecin, texte);
            Ui.erreur(messagePharmacie, texte);
        });
    }
}
