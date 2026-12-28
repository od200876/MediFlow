package mediflow.soins;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import mediflow.triage.Patient;

/** Bloque toute prescription d'un médicament contenant une substance à laquelle le patient est allergique (RG1). */
public class VerificateurAllergies implements VerificateurContreIndications {

    @Override
    public List<AlerteMedicale> verifier(Patient patient, List<LignePrescription> lignes) {
        Set<String> messages = new LinkedHashSet<>();
        for (LignePrescription ligne : lignes) {
            for (String substance : ligne.medicament().substances()) {
                for (Allergie allergie : patient.allergies()) {
                    if (Normalisation.cle(allergie.substance()).equals(Normalisation.cle(substance))) {
                        messages.add("Allergie à « " + allergie.substance() + " » (" + allergie.gravite().libelle()
                                + ") : " + ligne.medicament().nom() + " contient « " + substance + " »");
                    }
                }
            }
        }
        List<AlerteMedicale> alertes = new ArrayList<>();
        messages.forEach(m -> alertes.add(new AlerteMedicale(NiveauAlerte.BLOQUANTE, m)));
        return alertes;
    }
}
