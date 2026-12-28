package mediflow.blocs;

/** Salle d'opération. */
public record Salle(String id, String nom) {

    public Salle {
        if (id == null || id.isBlank() || nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("L'identifiant et le nom de la salle sont obligatoires");
        }
    }
}
