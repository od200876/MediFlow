package mediflow.logistique;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Demande de transport d'un patient, créée automatiquement lors de l'attribution d'un lit (US19). */
public class DemandeBrancardage extends TacheLogistique {

    private final UUID patientId;
    private final String origine;
    private final String destination;

    public DemandeBrancardage(UUID id, UUID patientId, String origine, String destination, Instant creeeLe) {
        super(id, creeeLe);
        this.patientId = Objects.requireNonNull(patientId, "patientId");
        this.origine = Objects.requireNonNull(origine, "origine");
        this.destination = Objects.requireNonNull(destination, "destination");
    }

    public UUID patientId() {
        return patientId;
    }

    public String origine() {
        return origine;
    }

    public String destination() {
        return destination;
    }

    @Override
    public String libelle() {
        return "Transporter le patient de « " + origine + " » vers « " + destination + " »";
    }

    @Override
    public String categorie() {
        return "Brancardage";
    }
}
