package mediflow.blocs;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import mediflow.triage.NiveauCCMU;

/** Intervention chirurgicale : le contexte du patron State. */
public class InterventionChirurgicale {

    /** Plus urgente d'abord ; à urgence égale, la plus ancienne d'abord. */
    public static final Comparator<InterventionChirurgicale> PAR_PRIORITE = (a, b) -> {
        int c = b.urgence().compareTo(a.urgence());
        return c != 0 ? c : a.creeeLe().compareTo(b.creeeLe());
    };

    private final UUID id;
    private final UUID patientId;
    private final String typeActe;
    private final Duration duree;
    private final NiveauCCMU urgence;
    private final Instant creeeLe;
    private EtatIntervention etat = EtatDemandee.INSTANCE;
    private Reservation reservation;

    public InterventionChirurgicale(UUID id, UUID patientId, String typeActe, Duration duree,
                                    NiveauCCMU urgence, Instant creeeLe) {
        this.id = Objects.requireNonNull(id, "id");
        this.patientId = Objects.requireNonNull(patientId, "patientId");
        if (typeActe == null || typeActe.isBlank()) {
            throw new IllegalArgumentException("Le type d'acte est obligatoire");
        }
        this.typeActe = typeActe.trim();
        Objects.requireNonNull(duree, "duree");
        if (duree.isZero() || duree.isNegative()) {
            throw new IllegalArgumentException("La durée de l'intervention doit être positive");
        }
        this.duree = duree;
        this.urgence = Objects.requireNonNull(urgence, "urgence");
        this.creeeLe = Objects.requireNonNull(creeeLe, "creeeLe");
    }

    public UUID id() {
        return id;
    }

    public UUID patientId() {
        return patientId;
    }

    public String typeActe() {
        return typeActe;
    }

    public Duration duree() {
        return duree;
    }

    public NiveauCCMU urgence() {
        return urgence;
    }

    public Instant creeeLe() {
        return creeeLe;
    }

    public EtatIntervention etat() {
        return etat;
    }

    public Optional<Reservation> reservation() {
        return Optional.ofNullable(reservation);
    }

    /** Vrai si l'intervention occupe actuellement une salle et son personnel. */
    public boolean estActive() {
        return etat.occupeLesRessources() && reservation != null;
    }

    public void planifier(Reservation nouvelle) {
        Objects.requireNonNull(nouvelle, "reservation");
        if (nouvelle.creneau().duree().compareTo(duree) < 0) {
            throw new IllegalArgumentException("Le créneau réservé est plus court que la durée de l'intervention");
        }
        EtatIntervention suivant = etat.planifier();
        this.reservation = nouvelle;
        this.etat = suivant;
    }

    /** Libère les ressources au profit d'une urgence vitale. */
    public void preempter() {
        EtatIntervention suivant = etat.preempter();
        this.etat = suivant;
        this.reservation = null;
    }

    public void demarrer() {
        this.etat = etat.demarrer();
    }

    public void terminer() {
        this.etat = etat.terminer();
    }

    public void annuler() {
        this.etat = etat.annuler();
    }

    public void cloturer() {
        this.etat = etat.cloturer();
    }
}
