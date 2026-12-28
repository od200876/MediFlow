package mediflow.presenter;

import java.util.List;

/** Indicateurs du tableau de bord, prêts à afficher. */
public record IndicateursAffiches(
        int totalPatients,
        int urgencesVitales,
        List<Integer> patientsParNiveau,
        int patientsNonEvalues,
        int tauxOccupationBlocs,
        String detailBlocs,
        int interventionsEnAttente,
        int litsLibres,
        int litsOccupes,
        int litsADesinfecter,
        int litsDedies,
        int tachesAFaire,
        int prescriptionsEnAttente) {
}
