package mediflow.soins;

import java.util.List;
import mediflow.triage.Patient;

/** Contrôle d'une prescription avant son enregistrement. */
public interface VerificateurContreIndications {
    List<AlerteMedicale> verifier(Patient patient, List<LignePrescription> lignes);
}
