package mediflow.soins;

import java.util.Objects;

/** Allergie connue d'un patient, à une substance donnée. */
public record Allergie(String substance, GraviteAllergie gravite) {

    public Allergie {
        Objects.requireNonNull(gravite, "gravite");
        if (substance == null || substance.isBlank()) {
            throw new IllegalArgumentException("La substance de l'allergie est obligatoire");
        }
    }
}
