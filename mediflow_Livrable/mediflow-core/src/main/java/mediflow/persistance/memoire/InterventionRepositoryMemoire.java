package mediflow.persistance.memoire;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import mediflow.blocs.InterventionChirurgicale;
import mediflow.persistance.InterventionRepository;

/** Dépôt d'interventions en mémoire. Conserve l'ordre de la première sauvegarde. */
public class InterventionRepositoryMemoire implements InterventionRepository {

    private final Map<UUID, InterventionChirurgicale> donnees = Collections.synchronizedMap(new LinkedHashMap<>());

    @Override
    public void sauvegarder(InterventionChirurgicale intervention) {
        Objects.requireNonNull(intervention, "intervention");
        donnees.put(intervention.id(), intervention);
    }

    @Override
    public Optional<InterventionChirurgicale> trouverParId(UUID id) {
        return Optional.ofNullable(donnees.get(id));
    }

    @Override
    public List<InterventionChirurgicale> lister() {
        synchronized (donnees) {
            return List.copyOf(donnees.values());
        }
    }
}
