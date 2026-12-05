package mediflow.persistance.memoire;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import mediflow.persistance.PatientRepository;
import mediflow.triage.Patient;

/** Dépôt de patients en mémoire. */
public class PatientRepositoryMemoire implements PatientRepository {

    private final Map<UUID, Patient> donnees = new ConcurrentHashMap<>();

    @Override
    public void sauvegarder(Patient patient) {
        Objects.requireNonNull(patient, "patient");
        donnees.put(patient.id(), patient);
    }

    @Override
    public Optional<Patient> trouverParId(UUID id) {
        return Optional.ofNullable(donnees.get(id));
    }

    @Override
    public List<Patient> lister() {
        return List.copyOf(donnees.values());
    }
}
