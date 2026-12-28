package mediflow.persistance;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import mediflow.soins.Prescription;

/** Dépôt des prescriptions. */
public interface PrescriptionRepository {
    void sauvegarder(Prescription prescription);

    Optional<Prescription> trouverParId(UUID id);

    /** Toutes les prescriptions, dans l'ordre d'enregistrement. */
    List<Prescription> lister();
}
