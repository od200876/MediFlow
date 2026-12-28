package mediflow.presenter;

/** Entrée du journal d'audit affichée à l'écran. */
public record LigneJournal(String horodatage, String acteur, String action, String objet) {
}
