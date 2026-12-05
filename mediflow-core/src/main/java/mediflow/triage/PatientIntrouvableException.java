package mediflow.triage;

import java.util.UUID;

/** Aucun patient ne correspond à l'identifiant demandé. */
public class PatientIntrouvableException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public PatientIntrouvableException(UUID id) {
        super("Patient introuvable : " + id);
    }
}
