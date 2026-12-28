package mediflow.blocs;

/** État « Terminée » d'une intervention. */
public final class EtatTerminee implements EtatIntervention {

    public static final EtatTerminee INSTANCE = new EtatTerminee();

    private EtatTerminee() {
    }

    @Override
    public String nom() {
        return "Terminée";
    }

    @Override
    public EtatIntervention cloturer() {
        return EtatCloturee.INSTANCE;
    }
}
