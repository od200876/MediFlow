package mediflow.soins;

/** Cycle de vie d'une prescription. */
public enum StatutPrescription {
    EN_ATTENTE_VALIDATION("En attente de validation"),
    VALIDEE("Validée"),
    REFUSEE("Refusée");

    private final String libelle;

    StatutPrescription(String libelle) {
        this.libelle = libelle;
    }

    public String libelle() {
        return libelle;
    }
}
