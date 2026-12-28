package mediflow.ui;

import static mediflow.ui.FxUtil.surFx;

import java.util.List;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import mediflow.presenter.JournalPresenter;
import mediflow.presenter.JournalView;
import mediflow.presenter.LigneJournal;

/** Vue passive du journal d'audit : lecture seule, entrées les plus récentes en premier. */
public class EcranJournal implements JournalView {

    private final TableView<LigneJournal> table = Ui.tableau("Le journal est vide", 560);
    private final Label erreur = Ui.message();

    private JournalPresenter presenter;

    public void lier(JournalPresenter presenter) {
        this.presenter = presenter;
    }

    @SuppressWarnings("unchecked")
    public Node racine() {
        table.getColumns().addAll(
                Ui.colonne("Date et heure", (LigneJournal l) -> l.horodatage(), 150),
                Ui.colonne("Acteur", (LigneJournal l) -> l.acteur(), 130),
                Ui.colonneBadge("Action", (LigneJournal l) -> l.action(), a -> "badge-gris", 210),
                Ui.colonne("Objet", (LigneJournal l) -> l.objet(), 480));
        Label regle = Ui.texte("Journal en ajout seul : aucune entrée ne peut être modifiée ni supprimée, "
                + "pas même directement dans la base de données.", "encart-info");
        regle.setWrapText(true);
        return Ui.page("Journal d'audit", "Traçabilité médico-légale : qui a fait quoi, et quand",
                regle, erreur, Ui.carte(null, table,
                        Ui.bouton("Actualiser", "bouton-secondaire", () -> presenter.surRafraichir())));
    }

    @Override
    public void afficherEntrees(List<LigneJournal> entrees) {
        surFx(() -> {
            Ui.masquer(erreur);
            table.setItems(javafx.collections.FXCollections.observableArrayList(entrees));
        });
    }

    @Override
    public void afficherErreur(String message) {
        surFx(() -> Ui.erreur(erreur, message));
    }
}
