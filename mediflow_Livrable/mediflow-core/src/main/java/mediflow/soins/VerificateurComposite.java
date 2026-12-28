package mediflow.soins;

import java.util.ArrayList;
import java.util.List;
import mediflow.triage.Patient;

/** Enchaîne plusieurs contrôles et regroupe leurs alertes. */
public class VerificateurComposite implements VerificateurContreIndications {

    private final List<VerificateurContreIndications> verificateurs;

    public VerificateurComposite(List<VerificateurContreIndications> verificateurs) {
        this.verificateurs = List.copyOf(verificateurs);
    }

    @Override
    public List<AlerteMedicale> verifier(Patient patient, List<LignePrescription> lignes) {
        List<AlerteMedicale> alertes = new ArrayList<>();
        verificateurs.forEach(v -> alertes.addAll(v.verifier(patient, lignes)));
        return alertes;
    }
}
