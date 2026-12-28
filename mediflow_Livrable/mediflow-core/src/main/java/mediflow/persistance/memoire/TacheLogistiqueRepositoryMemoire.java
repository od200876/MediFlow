package mediflow.persistance.memoire;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import mediflow.logistique.TacheLogistique;
import mediflow.persistance.TacheLogistiqueRepository;

/** Dépôt en mémoire. Conserve l'ordre de la première sauvegarde. */
public class TacheLogistiqueRepositoryMemoire implements TacheLogistiqueRepository {

    private final Map<UUID, TacheLogistique> donnees = Collections.synchronizedMap(new LinkedHashMap<>());

    @Override
    public void sauvegarder(TacheLogistique element) {
        Objects.requireNonNull(element, "element");
        donnees.put(element.id(), element);
    }

    @Override
    public Optional<TacheLogistique> trouverParId(UUID id) {
        return Optional.ofNullable(donnees.get(id));
    }

    @Override
    public List<TacheLogistique> lister() {
        synchronized (donnees) {
            return List.copyOf(donnees.values());
        }
    }
}
