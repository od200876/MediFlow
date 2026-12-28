package mediflow.logistique;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Lit d'hospitalisation. Il peut être dédié à l'isolement (protocole épidémique). */
public class Lit {

    private final String id;
    private final String nom;
    private final TypeLit type;
    private EtatLit etat = EtatLit.LIBRE;
    private UUID patientId;
    private boolean dedieIsolement;

    public Lit(String id, String nom, TypeLit type) {
        if (id == null || id.isBlank() || nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("L'identifiant et le nom du lit sont obligatoires");
        }
        this.id = id;
        this.nom = nom;
        this.type = Objects.requireNonNull(type, "type");
    }

    public String id() {
        return id;
    }

    public String nom() {
        return nom;
    }

    public TypeLit type() {
        return type;
    }

    public EtatLit etat() {
        return etat;
    }

    public Optional<UUID> patientId() {
        return Optional.ofNullable(patientId);
    }

    public boolean dedieIsolement() {
        return dedieIsolement;
    }

    public void attribuer(UUID patient) {
        Objects.requireNonNull(patient, "patient");
        if (etat != EtatLit.LIBRE) {
            throw new IllegalStateException("Le lit « " + nom + " » n'est pas libre (" + etat.libelle() + ")");
        }
        this.patientId = patient;
        this.etat = EtatLit.OCCUPE;
    }

    /** Libère le lit : il doit maintenant être désinfecté avant de servir à nouveau. */
    public void liberer() {
        if (etat != EtatLit.OCCUPE) {
            throw new IllegalStateException("Le lit « " + nom + " » n'est pas occupé (" + etat.libelle() + ")");
        }
        this.patientId = null;
        this.etat = EtatLit.A_DESINFECTER;
    }

    public void marquerDesinfecte() {
        if (etat != EtatLit.A_DESINFECTER) {
            throw new IllegalStateException("Le lit « " + nom + " » n'attend pas de désinfection (" + etat.libelle() + ")");
        }
        this.etat = EtatLit.LIBRE;
    }

    public void dedierIsolement(boolean dedie) {
        this.dedieIsolement = dedie;
    }
}
