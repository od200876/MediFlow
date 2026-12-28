package mediflow.blocs;

/** État « En cours » d'une intervention. */
public final class EtatEnCours implements EtatIntervention {

    public static final EtatEnCours INSTANCE = new EtatEnCours();

    private EtatEnCours() {
    }

    @Override
    public String nom() {
        return "En cours";
    }

    @Override
    public boolean occupeLesRessources() {
        return true;
    }

    @Override
    public EtatIntervention terminer() {
        return EtatTerminee.INSTANCE;
    }
}
