package mediflow.audit;

import java.util.List;

/**
 * Journal d'audit en ajout seul : volontairement, aucune méthode de modification
 * ni de suppression n'existe.
 */
public interface JournalAudit {
    void enregistrer(EntreeAudit entree);

    List<EntreeAudit> consulter();
}
