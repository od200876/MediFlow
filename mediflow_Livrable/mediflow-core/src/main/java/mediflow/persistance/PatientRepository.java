package mediflow.persistance;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import mediflow.triage.Patient;

/** Dépôt des patients. Implémentations : mémoire (tests) et PostgreSQL. */
public interface PatientRepository {
    void sauvegarder(Patient patient);

    Optional<Patient> trouverParId(UUID id);

    List<Patient> lister();
}
