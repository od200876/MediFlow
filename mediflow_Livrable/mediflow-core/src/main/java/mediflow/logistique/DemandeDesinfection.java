package mediflow.logistique;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Demande de désinfection d'un lit libéré ou d'une salle d'opération (US20). */
public class DemandeDesinfection extends TacheLogistique {

    private final String cible;
    private final String litId;

    /** @param litId identifiant du lit concerné, ou {@code null} pour une salle */
    public DemandeDesinfection(UUID id, String cible, String litId, Instant creeeLe) {
        super(id, creeeLe);
        this.cible = Objects.requireNonNull(cible, "cible");
        this.litId = litId;
    }

    public String cible() {
        return cible;
    }

    public Optional<String> litId() {
        return Optional.ofNullable(litId);
    }

    @Override
    public String libelle() {
        return "Désinfecter « " + cible + " »";
    }

    @Override
    public String categorie() {
        return "Désinfection";
    }
}
