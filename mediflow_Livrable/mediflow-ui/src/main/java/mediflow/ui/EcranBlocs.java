package mediflow.ui;

import static mediflow.ui.FxUtil.surFx;

import java.util.List;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import mediflow.presenter.BlocsPresenter;
import mediflow.presenter.BlocsView;
import mediflow.presenter.Choix;
import mediflow.presenter.LigneIntervention;

/** Vue passive des blocs opératoires : demande d'intervention et planning. */
public class EcranBlocs implements BlocsView {

    private final ComboBox<Choix> patient = Ui.comboChoix("Choisir un patient");
    private final TextField acte = new TextField();
    private final TextField duree = new TextField("60");
    private final TableView<LigneIntervention> table = Ui.tableau("Aucune intervention demandée", 300);
    private final Label message = Ui.message();

    private BlocsPresenter presenter;

    public void lier(BlocsPresenter presenter) {
        this.presenter = presenter;
    }

    @SuppressWarnings("unchecked")
    public Node racine() {
        acte.setPromptText("Ex. : Appendicectomie");
        table.getColumns().addAll(
                Ui.colonne("Patient", (LigneIntervention l) -> l.patient(), 130),
                Ui.colonne("Acte", (LigneIntervention l) -> l.acte(), 140),
                Ui.colonneBadge("Gravité", (LigneIntervention l) -> l.urgence(), Ui::classeGravite, 80),
                Ui.colonneBadge("État", (LigneIntervention l) -> l.etat(), Ui::classeEtat, 100),
                Ui.colonne("Salle", (LigneIntervention l) -> l.salle(), 70),
                Ui.colonne("Chirurgien", (LigneIntervention l) -> l.chirurgien(), 100),
                Ui.colonne("Anesthésiste", (LigneIntervention l) -> l.anesthesiste(), 100),
                Ui.colonne("Horaire", (LigneIntervention l) -> l.horaire(), 150));

        javafx.scene.control.Button demander = Ui.bouton("Demander l'intervention", "bouton-primaire",
                () -> presenter.surDemander(Ui.valeur(patient), acte.getText(), duree.getText()));
        duree.setPrefWidth(110);
        VBox champDuree = Ui.champ("Durée (min)", duree);
        champDuree.setMaxWidth(120);
        HBox.setHgrow(champDuree, Priority.NEVER);
        VBox demande = Ui.carte("Nouvelle demande d'intervention",
                new HBox(12, Ui.champ("Patient", patient), Ui.champ("Acte chirurgical", acte), champDuree,
                        new VBox(Ui.texte(" ", "etiquette"), demander)),
                Ui.texte("La gravité du patient fixe la priorité de l'intervention.", "texte-secondaire"));

        Node actions = Ui.ligne(8,
                Ui.bouton("Démarrer", "bouton-succes", () -> presenter.surDemarrer(selection())),
                Ui.bouton("Terminer", "bouton-secondaire", () -> presenter.surTerminer(selection())),
                Ui.bouton("Replanifier", "bouton-secondaire", () -> presenter.surReplanifier(selection())),
                Ui.bouton("Annuler", "bouton-danger", () -> presenter.surAnnuler(selection())),
                Ui.espaceur(),
                Ui.bouton("Actualiser", "bouton-secondaire", () -> presenter.surRafraichir()));
        VBox planning = Ui.carte("Planning des blocs", table, actions);

        Label regle = Ui.texte("Règle de crise : une urgence vitale (CCMU 5) démarre dans les 15 minutes. "
                + "Si le bloc est saturé, l'intervention la moins urgente est préemptée puis replanifiée. "
                + "Une intervention déjà en cours n'est jamais interrompue.", "encart-info");
        regle.setWrapText(true);

        return Ui.page("Blocs opératoires", "Planification, préemption par les urgences vitales et suivi des interventions",
                regle, message, demande, planning);
    }

    private String selection() {
        return Ui.cleSelection(table, LigneIntervention::id);
    }

    @Override
    public void afficherPatients(List<Choix> patients) {
        surFx(() -> Ui.remplacer(patient, patients));
    }

    @Override
    public void afficherPlanning(List<LigneIntervention> lignes) {
        surFx(() -> Ui.remplacer(table, lignes, LigneIntervention::id));
    }

    @Override
    public void afficherMessage(String texte) {
        surFx(() -> Ui.succes(message, texte));
    }

    @Override
    public void afficherErreur(String texte) {
        surFx(() -> Ui.erreur(message, texte));
    }
}
