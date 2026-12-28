package mediflow.presenter;

/** Alerte du centre d'alertes. La gravité vaut CRITIQUE, ATTENTION ou INFO. */
public record LigneAlerte(String gravite, String heure, String message) {
}
