package mediflow.soins;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import mediflow.triage.Patient;

/** Avertit lorsque deux substances réputées interagir figurent dans la même prescription. */
public class VerificateurInteractions implements VerificateurContreIndications {

    private final List<List<String>> paires;

    /** @param paires couples de substances à surveiller, par exemple {@code List.of("warfarine", "aspirine")} */
    public VerificateurInteractions(List<List<String>> paires) {
        this.paires = List.copyOf(paires);
    }

    @Override
    public List<AlerteMedicale> verifier(Patient patient, List<LignePrescription> lignes) {
        Set<String> presentes = new HashSet<>();
        for (LignePrescription ligne : lignes) {
            ligne.medicament().substances().forEach(s -> presentes.add(Normalisation.cle(s)));
        }
        List<AlerteMedicale> alertes = new ArrayList<>();
        for (List<String> paire : paires) {
            String a = Normalisation.cle(paire.get(0));
            String b = Normalisation.cle(paire.get(1));
            if (presentes.contains(a) && presentes.contains(b)) {
                alertes.add(new AlerteMedicale(NiveauAlerte.AVERTISSEMENT,
                        "Interaction possible : « " + paire.get(0) + " » et « " + paire.get(1) + " »"));
            }
        }
        return alertes;
    }
}
