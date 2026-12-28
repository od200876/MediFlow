package mediflow.persistance.memoire;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import mediflow.persistance.PrescriptionRepository;
import mediflow.soins.Prescription;

/** Dépôt de prescriptions en mémoire. Conserve l'ordre de la première sauvegarde. */
public class PrescriptionRepositoryMemoire implements PrescriptionRepository {

    private final Map<UUID, Prescription> donnees = Collections.synchronizedMap(new LinkedHashMap<>());

    @Override
    public void sauvegarder(Prescription prescription) {
        Objects.requireNonNull(prescription, "prescription");
        donnees.put(prescription.id(), prescription);
    }

    @Override
    public Optional<Prescription> trouverParId(UUID id) {
        return Optional.ofNullable(donnees.get(id));
    }

    @Override
    public List<Prescription> lister() {
        synchronized (donnees) {
            return List.copyOf(donnees.values());
        }
    }
}
