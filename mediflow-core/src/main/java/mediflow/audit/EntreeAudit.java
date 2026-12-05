package mediflow.audit;

import java.time.Instant;
import java.util.Objects;

/** Entrée immuable du journal d'audit : qui, quoi, sur quel objet, quand. */
public record EntreeAudit(String acteur, String action, String objet, Instant horodatage) {

    public EntreeAudit {
        Objects.requireNonNull(acteur, "acteur");
        Objects.requireNonNull(action, "action");
        Objects.requireNonNull(objet, "objet");
        Objects.requireNonNull(horodatage, "horodatage");
    }
}
