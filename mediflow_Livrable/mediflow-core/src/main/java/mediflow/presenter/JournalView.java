package mediflow.presenter;

import java.util.List;

/** Vue passive du journal d'audit (lecture seule). */
public interface JournalView {
    void afficherEntrees(List<LigneJournal> entrees);

    void afficherErreur(String message);
}
