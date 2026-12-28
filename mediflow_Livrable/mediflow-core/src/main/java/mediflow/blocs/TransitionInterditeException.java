package mediflow.blocs;

/** Action impossible depuis l'état actuel d'une intervention. */
public class TransitionInterditeException extends IllegalStateException {
    private static final long serialVersionUID = 1L;

    public TransitionInterditeException(String etat, String action) {
        super("Action impossible : « " + action + " » depuis l'état « " + etat + " »");
    }
}
