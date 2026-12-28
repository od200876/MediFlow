package mediflow.persistance;

import java.util.List;
import java.util.Optional;
import mediflow.logistique.Lit;

/** Dépôt des lits. */
public interface LitRepository {
    void sauvegarder(Lit lit);

    Optional<Lit> trouverParId(String id);

    /** Tous les lits, dans l'ordre d'enregistrement. */
    List<Lit> lister();
}
