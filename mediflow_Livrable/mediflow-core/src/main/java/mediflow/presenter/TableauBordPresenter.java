package mediflow.presenter;

import java.util.ArrayList;
import java.util.Objects;
import mediflow.demo.ScenarioCrise;
import mediflow.pilotage.Indicateurs;
import mediflow.pilotage.ServiceIndicateurs;
import mediflow.triage.NiveauCCMU;

/** Presenter du tableau de bord : indicateurs et lancement de la simulation de crise. */
public class TableauBordPresenter {

    private final TableauBordView vue;
    private final ServiceIndicateurs indicateurs;
    private final ScenarioCrise scenario;
    private final String acteur;

    public TableauBordPresenter(TableauBordView vue, ServiceIndicateurs indicateurs, ScenarioCrise scenario,
                                String acteur) {
        this.vue = Objects.requireNonNull(vue, "vue");
        this.indicateurs = Objects.requireNonNull(indicateurs, "indicateurs");
        this.scenario = Objects.requireNonNull(scenario, "scenario");
        this.acteur = Objects.requireNonNull(acteur, "acteur");
    }

    public void surRafraichir() {
        try {
            Indicateurs i = indicateurs.calculer();
            vue.afficherIndicateurs(new IndicateursAffiches(
                    i.totalPatients(),
                    i.urgencesVitales(),
                    new ArrayList<>(java.util.Arrays.stream(NiveauCCMU.values())
                            .map(n -> i.patientsParNiveau().getOrDefault(n, 0)).toList()),
                    i.patientsNonEvalues(),
                    i.tauxOccupationBlocs(),
                    i.sallesOccupees() + " / " + i.sallesTotal() + " salles occupées",
                    i.interventionsEnAttente(),
                    i.litsLibres(), i.litsOccupes(), i.litsADesinfecter(), i.litsDedies(),
                    i.tachesAFaire(), i.prescriptionsEnAttente()));
        } catch (RuntimeException e) {
            vue.afficherErreur("Impossible de calculer les indicateurs : " + e.getMessage());
        }
    }

    public void surLancerScenario() {
        try {
            vue.afficherCompteRendu(scenario.executer(acteur));
        } catch (RuntimeException e) {
            vue.afficherErreur("Le scénario a échoué : " + e.getMessage());
        }
        surRafraichir();
    }
}
