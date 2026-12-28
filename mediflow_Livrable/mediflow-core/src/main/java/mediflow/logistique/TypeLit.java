package mediflow.logistique;

/** Catégories de lits. */
public enum TypeLit {
    REANIMATION("Réanimation"),
    CHIRURGIE("Chirurgie"),
    MEDECINE_INTERNE("Médecine interne");

    private final String libelle;

    TypeLit(String libelle) {
        this.libelle = libelle;
    }

    public String libelle() {
        return libelle;
    }
}
