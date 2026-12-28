package mediflow.blocs;

import static mediflow.blocs.BlocsFixtures.T0;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.List;
import java.util.UUID;
import mediflow.triage.NiveauCCMU;
import org.junit.jupiter.api.Test;

class StrategiePreemptionTest {

    private final StrategiePreemption strategie = new StrategiePreemptionMoinsPrioritaire();

    private static InterventionChirurgicale planifiee(NiveauCCMU urgence, int minutesApresT0) {
        InterventionChirurgicale i = new InterventionChirurgicale(UUID.randomUUID(), UUID.randomUUID(), "Acte",
                Duration.ofMinutes(60), urgence, T0.plusSeconds(minutesApresT0 * 60L));
        i.planifier(new Reservation("S1", "C1", "A1", new Creneau(T0, T0.plusSeconds(3600))));
        return i;
    }

    private static InterventionChirurgicale urgente() {
        return new InterventionChirurgicale(UUID.randomUUID(), UUID.randomUUID(), "Urgence", Duration.ofMinutes(60),
                NiveauCCMU.CCMU_5, T0.plusSeconds(3600));
    }

    @Test
    void lesMoinsUrgentesSontSacrifieesEnPremierPuisLesPlusRecentes() {
        InterventionChirurgicale a = planifiee(NiveauCCMU.CCMU_3, 0);
        InterventionChirurgicale b = planifiee(NiveauCCMU.CCMU_1, 10);
        InterventionChirurgicale c = planifiee(NiveauCCMU.CCMU_1, 20);

        List<InterventionChirurgicale> ordre = strategie.classerCandidates(List.of(a, b, c), urgente());

        assertEquals(List.of(c, b, a), ordre);
    }

    @Test
    void uneInterventionDeGraviteEgaleOuSuperieureNEstJamaisCandidate() {
        InterventionChirurgicale egale = planifiee(NiveauCCMU.CCMU_5, 0);
        InterventionChirurgicale quatre = planifiee(NiveauCCMU.CCMU_4, 0);

        assertEquals(List.of(quatre), strategie.classerCandidates(List.of(egale, quatre), urgente()));
        assertTrue(strategie.classerCandidates(List.of(egale), urgente()).isEmpty());
    }

    @Test
    void seulesLesInterventionsPlanifieesSontCandidates() {
        InterventionChirurgicale enCours = planifiee(NiveauCCMU.CCMU_1, 0);
        enCours.demarrer();
        InterventionChirurgicale demandee = new InterventionChirurgicale(UUID.randomUUID(), UUID.randomUUID(), "Acte",
                Duration.ofMinutes(60), NiveauCCMU.CCMU_1, T0);

        assertTrue(strategie.classerCandidates(List.of(enCours, demandee), urgente()).isEmpty());
    }
}
