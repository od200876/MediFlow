package mediflow.blocs;

import java.util.Objects;

/** Réservation simultanée d'une salle, d'un chirurgien et d'un anesthésiste sur un créneau (tout ou rien). */
public record Reservation(String salleId, String chirurgienId, String anesthesisteId, Creneau creneau) {

    public Reservation {
        Objects.requireNonNull(salleId, "salleId");
        Objects.requireNonNull(chirurgienId, "chirurgienId");
        Objects.requireNonNull(anesthesisteId, "anesthesisteId");
        Objects.requireNonNull(creneau, "creneau");
    }
}
