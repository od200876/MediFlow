package mediflow.logistique;

/** États d'un lit : libre, occupé, ou en attente de désinfection. */
public enum EtatLit {
    LIBRE("Libre"),
    OCCUPE("Occupé"),
    A_DESINFECTER("À désinfecter");

    private final String libelle;

    EtatLit(String libelle) {
        this.libelle = libelle;
    }

    public String libelle() {
        return libelle;
    }
}
