package mediflow.blocs;

/** État « Préemptée » d'une intervention. */
public final class EtatPreemptee implements EtatIntervention {

    public static final EtatPreemptee INSTANCE = new EtatPreemptee();

    private EtatPreemptee() {
    }

    @Override
    public String nom() {
        return "Préemptée";
    }

    @Override
    public boolean enAttenteDePlanification() {
        return true;
    }

    @Override
    public EtatIntervention planifier() {
        return EtatPlanifiee.INSTANCE;
    }

    @Override
    public EtatIntervention annuler() {
        return EtatAnnulee.INSTANCE;
    }
}
