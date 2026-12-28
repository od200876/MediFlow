package mediflow.soins;

/** Gravité d'une allergie connue. */
public enum GraviteAllergie {
    LEGERE("légère"), MODEREE("modérée"), SEVERE("sévère");

    private final String libelle;

    GraviteAllergie(String libelle) {
        this.libelle = libelle;
    }

    public String libelle() {
        return libelle;
    }
}
