package mediflow.persistance.memoire;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import mediflow.logistique.Lit;
import mediflow.persistance.LitRepository;

/** Dépôt en mémoire. Conserve l'ordre de la première sauvegarde. */
public class LitRepositoryMemoire implements LitRepository {

    private final Map<String, Lit> donnees = Collections.synchronizedMap(new LinkedHashMap<>());

    @Override
    public void sauvegarder(Lit element) {
        Objects.requireNonNull(element, "element");
        donnees.put(element.id(), element);
    }

    @Override
    public Optional<Lit> trouverParId(String id) {
        return Optional.ofNullable(donnees.get(id));
    }

    @Override
    public List<Lit> lister() {
        synchronized (donnees) {
            return List.copyOf(donnees.values());
        }
    }
}
