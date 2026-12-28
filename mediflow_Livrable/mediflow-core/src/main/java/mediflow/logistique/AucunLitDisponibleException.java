package mediflow.logistique;

/** Aucun lit ne répond à la demande. */
public class AucunLitDisponibleException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public AucunLitDisponibleException(String message) {
        super(message);
    }
}
