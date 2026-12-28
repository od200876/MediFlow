package mediflow.blocs;

import java.util.Collection;
import java.util.List;

/** Patron Strategy : classe les interventions que l'on peut préempter, de la première à sacrifier à la dernière. */
public interface StrategiePreemption {
    List<InterventionChirurgicale> classerCandidates(Collection<InterventionChirurgicale> interventions,
                                                     InterventionChirurgicale urgente);
}
