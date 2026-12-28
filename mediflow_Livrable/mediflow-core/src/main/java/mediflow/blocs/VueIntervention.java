package mediflow.blocs;

import java.time.Instant;
import java.util.UUID;

/** Lecture seule d'une intervention, avec les noms des ressources, prête à être présentée. */
public record VueIntervention(
        UUID id,
        String patient,
        String typeActe,
        int urgence,
        String etat,
        String salle,
        String chirurgien,
        String anesthesiste,
        Instant debut,
        Instant fin) {
}
