package mediflow.persistance;

/** Échec d'un accès à la base de données. */
public class PersistanceException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public PersistanceException(String message, Throwable cause) {
        super(message, cause);
    }
}
