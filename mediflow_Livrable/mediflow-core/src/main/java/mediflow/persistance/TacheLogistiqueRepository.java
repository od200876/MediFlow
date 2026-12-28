package mediflow.persistance;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import mediflow.logistique.TacheLogistique;

/** Dépôt des tâches logistiques. */
public interface TacheLogistiqueRepository {
    void sauvegarder(TacheLogistique tache);

    Optional<TacheLogistique> trouverParId(UUID id);

    /** Toutes les tâches, dans l'ordre d'enregistrement. */
    List<TacheLogistique> lister();
}
