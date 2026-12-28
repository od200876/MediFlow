package mediflow.blocs;

/** Chirurgien, avec sa spécialité. */
public class Chirurgien extends PersonnelMedical {

    private final String specialite;

    public Chirurgien(String id, String nom, String specialite) {
        super(id, nom);
        this.specialite = specialite == null ? "" : specialite;
    }

    public String specialite() {
        return specialite;
    }
}
