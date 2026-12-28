package mediflow.blocs;

/** État « Demandée » d'une intervention. */
public final class EtatDemandee implements EtatIntervention {

    public static final EtatDemandee INSTANCE = new EtatDemandee();

    private EtatDemandee() {
    }

    @Override
    public String nom() {
        return "Demandée";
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
