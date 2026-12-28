package mediflow.blocs;

/** Membre du personnel du bloc (classe de base). */
public abstract class PersonnelMedical {

    private final String id;
    private final String nom;

    protected PersonnelMedical(String id, String nom) {
        if (id == null || id.isBlank() || nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("L'identifiant et le nom du personnel sont obligatoires");
        }
        this.id = id;
        this.nom = nom;
    }

    public String id() {
        return id;
    }

    public String nom() {
        return nom;
    }
}
