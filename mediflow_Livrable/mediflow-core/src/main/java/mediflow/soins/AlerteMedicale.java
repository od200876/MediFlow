package mediflow.soins;

import java.util.Objects;

/** Alerte levée lors du contrôle d'une prescription. */
public record AlerteMedicale(NiveauAlerte niveau, String message) {

    public AlerteMedicale {
        Objects.requireNonNull(niveau, "niveau");
        Objects.requireNonNull(message, "message");
    }
}
