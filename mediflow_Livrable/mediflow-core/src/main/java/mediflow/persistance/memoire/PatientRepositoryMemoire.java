package mediflow.persistance.memoire;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import mediflow.persistance.PatientRepository;
import mediflow.triage.Patient;

/** Dépôt de patients en mémoire. Conserve l'ordre d'enregistrement. */
public class PatientRepositoryMemoire implements PatientRepository {

    private final Map<UUID, Patient> donnees = Collections.synchronizedMap(new LinkedHashMap<>());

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
        synchronized (donnees) {
            return List.copyOf(donnees.values());
        }
    }
}
