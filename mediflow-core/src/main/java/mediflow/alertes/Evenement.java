package mediflow.alertes;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;

/** Événement immuable publié sur le bus d'alertes. */
public record Evenement(TypeEvenement type, Instant horodatage, Map<String, Object> donnees) {

    public Evenement {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(horodatage, "horodatage");
        donnees = (donnees == null) ? Map.of() : Map.copyOf(donnees);
    }
}
