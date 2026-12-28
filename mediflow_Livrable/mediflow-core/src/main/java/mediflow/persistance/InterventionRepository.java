package mediflow.persistance;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import mediflow.blocs.InterventionChirurgicale;

/** Dépôt des interventions chirurgicales. */
public interface InterventionRepository {
    void sauvegarder(InterventionChirurgicale intervention);

    Optional<InterventionChirurgicale> trouverParId(UUID id);

    /** Toutes les interventions, dans l'ordre d'enregistrement. */
    List<InterventionChirurgicale> lister();
}
