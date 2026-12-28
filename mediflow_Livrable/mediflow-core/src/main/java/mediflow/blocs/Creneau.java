package mediflow.blocs;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/** Plage horaire [début, fin[ utilisée pour réserver les ressources du bloc. */
public record Creneau(Instant debut, Instant fin) {

    public Creneau {
        Objects.requireNonNull(debut, "debut");
        Objects.requireNonNull(fin, "fin");
        if (!fin.isAfter(debut)) {
            throw new IllegalArgumentException("La fin du créneau doit être postérieure à son début");
        }
    }

    /** Deux créneaux se chevauchent s'ils partagent au moins un instant (les bornes qui se touchent ne comptent pas). */
    public boolean chevauche(Creneau autre) {
        return debut.isBefore(autre.fin) && autre.debut.isBefore(fin);
    }

    public Duration duree() {
        return Duration.between(debut, fin);
    }
}
