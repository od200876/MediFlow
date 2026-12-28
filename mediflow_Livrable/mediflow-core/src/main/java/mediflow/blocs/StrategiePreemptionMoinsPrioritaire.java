package mediflow.blocs;

import java.util.Collection;
import java.util.List;

/**
 * Sacrifie d'abord les interventions les moins urgentes ; à urgence égale, la dernière demandée.
 * Une intervention n'est jamais préemptée par une intervention de gravité égale ou inférieure,
 * ni lorsqu'elle est déjà en cours. Critère à valider avec le Product Owner.
 */
public class StrategiePreemptionMoinsPrioritaire implements StrategiePreemption {

    @Override
    public List<InterventionChirurgicale> classerCandidates(Collection<InterventionChirurgicale> interventions,
                                                            InterventionChirurgicale urgente) {
        return interventions.stream()
                .filter(i -> i.etat().preemptable())
                .filter(i -> i.urgence().compareTo(urgente.urgence()) < 0)
                .sorted((a, b) -> {
                    int c = a.urgence().compareTo(b.urgence());
                    return c != 0 ? c : b.creeeLe().compareTo(a.creeeLe());
                })
                .toList();
    }
}
