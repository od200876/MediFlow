package mediflow.pilotage;

import java.util.Map;
import mediflow.triage.NiveauCCMU;

/** Photographie de l'activité à un instant donné. */
public record Indicateurs(
        int totalPatients,
        Map<NiveauCCMU, Integer> patientsParNiveau,
        int patientsNonEvalues,
        int sallesTotal,
        int sallesOccupees,
        int interventionsEnAttente,
        int litsLibres,
        int litsOccupes,
        int litsADesinfecter,
        int litsDedies,
        int tachesAFaire,
        int prescriptionsEnAttente) {

    /** Taux d'occupation des blocs, en pourcentage (0 s'il n'y a aucune salle). */
    public int tauxOccupationBlocs() {
        return sallesTotal == 0 ? 0 : Math.round(100f * sallesOccupees / sallesTotal);
    }

    public int urgencesVitales() {
        return patientsParNiveau.getOrDefault(NiveauCCMU.CCMU_5, 0);
    }
}
