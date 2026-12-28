package mediflow.ui;

import static mediflow.ui.FxUtil.surFx;

import java.util.List;
import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import mediflow.presenter.Choix;
import mediflow.presenter.LigneLit;
import mediflow.presenter.LigneTache;
import mediflow.presenter.LitsPresenter;
import mediflow.presenter.LitsView;

/** Vue passive des lits : attribution, libération, tâches logistiques et isolement épidémique. */
public class EcranLits implements LitsView {

    private final ComboBox<Choix> patient = Ui.comboChoix("Choisir un patient");
    private final ComboBox<Choix> type = Ui.comboChoix("Type de lit");
    private final CheckBox contagieux = new CheckBox("Patient contagieux (lit d'isolement)");
    private final TextField pathogene = new TextField();
    private final TextField nombre = new TextField("2");
    private final Label statutIsolement = Ui.texte("", "kpi-detail");
    private final TableView<LigneLit> tableLits = Ui.tableau("Aucun lit", 390);
    private final TableView<LigneTache> tableTaches = Ui.tableau("Aucune tâche logistique", 190);
    private final Label message = Ui.message();

    private LitsPresenter presenter;

    public void lier(LitsPresenter presenter) {
        this.presenter = presenter;
    }

    @SuppressWarnings("unchecked")
    public Node racine() {
        pathogene.setPromptText("Ex. : rougeole, grippe aviaire");
        tableLits.getColumns().addAll(
                Ui.colonne("Lit", (LigneLit l) -> l.nom(), 110),
                Ui.colonne("Type", (LigneLit l) -> l.type(), 150),
                Ui.colonneBadge("État", (LigneLit l) -> l.etat(), Ui::classeEtat, 110),
                Ui.colonne("Patient", (LigneLit l) -> l.patient(), 180),
                Ui.colonneBadge("Isolement", (LigneLit l) -> l.isolement(), c -> "badge-rouge", 150));
        tableTaches.getColumns().addAll(
                Ui.colonne("Catégorie", (LigneTache l) -> l.categorie(), 110),
                Ui.colonne("Tâche", (LigneTache l) -> l.libelle(), 400),
                Ui.colonneBadge("Statut", (LigneTache l) -> l.statut(), Ui::classeEtat, 120));

        VBox attribution = Ui.carte("Attribuer un lit",
                Ui.champ("Patient", patient), Ui.champ("Type de lit", type), contagieux,
                Ui.bouton("Attribuer le lit", "bouton-primaire",
                        () -> presenter.surAttribuer(Ui.valeur(patient), Ui.valeur(type), contagieux.isSelected())),
                Ui.texte("Une demande de brancardage est créée automatiquement.", "texte-secondaire"));

        VBox isolement = Ui.carte("Isolement épidémique", statutIsolement,
                Ui.champ("Pathogène", pathogene), Ui.champ("Nombre de lits à dédier", nombre),
                Ui.ligne(8, Ui.bouton("Activer", "bouton-danger",
                                () -> presenter.surActiverIsolement(pathogene.getText(), nombre.getText())),
                        Ui.bouton("Désactiver", "bouton-secondaire", () -> presenter.surDesactiverIsolement())));

        VBox gauche = new VBox(16, attribution, isolement);
        gauche.setPrefWidth(330);
        gauche.setMinWidth(310);

        VBox lits = Ui.carte("Lits", tableLits,
                Ui.ligne(8, Ui.bouton("Libérer le lit sélectionné", "bouton-secondaire",
                        () -> presenter.surLiberer(Ui.cleSelection(tableLits, LigneLit::id))),
                        Ui.espaceur(), Ui.bouton("Actualiser", "bouton-secondaire", () -> presenter.surRafraichir())));
        VBox taches = Ui.carte("Tâches logistiques (brancardage et désinfection)", tableTaches,
                Ui.ligne(8, Ui.bouton("Prendre en charge", "bouton-secondaire",
                                () -> presenter.surPrendreEnCharge(Ui.cleSelection(tableTaches, LigneTache::id))),
                        Ui.bouton("Terminer", "bouton-succes",
                                () -> presenter.surTerminerTache(Ui.cleSelection(tableTaches, LigneTache::id)))));
        VBox droite = new VBox(16, lits, taches);
        HBox.setHgrow(droite, Priority.ALWAYS);

        return Ui.page("Lits et logistique", "Disponibilité des lits, brancardage, désinfection et protocole d'isolement",
                message, new HBox(16, gauche, droite));
    }

    @Override
    public void afficherPatients(List<Choix> patients) {
        surFx(() -> Ui.remplacer(patient, patients));
    }

    @Override
    public void afficherTypes(List<Choix> types) {
        surFx(() -> Ui.remplacer(type, types));
    }

    @Override
    public void afficherLits(List<LigneLit> lits) {
        surFx(() -> Ui.remplacer(tableLits, lits, LigneLit::id));
    }

    @Override
    public void afficherTaches(List<LigneTache> taches) {
        surFx(() -> Ui.remplacer(tableTaches, taches, LigneTache::id));
    }

    @Override
    public void afficherIsolement(String statut) {
        surFx(() -> statutIsolement.setText(statut));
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
