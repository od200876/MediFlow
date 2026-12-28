package mediflow.logistique;

/** Avancement d'une tâche logistique. */
public enum StatutTache {
    A_FAIRE("À faire"),
    EN_COURS("En cours"),
    TERMINEE("Terminée");

    private final String libelle;

    StatutTache(String libelle) {
        this.libelle = libelle;
    }

    public String libelle() {
        return libelle;
    }
}
