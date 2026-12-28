package mediflow.blocs;

/** État « Planifiée » d'une intervention. */
public final class EtatPlanifiee implements EtatIntervention {

    public static final EtatPlanifiee INSTANCE = new EtatPlanifiee();

    private EtatPlanifiee() {
    }

    @Override
    public String nom() {
        return "Planifiée";
    }

    @Override
    public boolean occupeLesRessources() {
        return true;
    }

    @Override
    public boolean preemptable() {
        return true;
    }

    @Override
    public EtatIntervention preempter() {
        return EtatPreemptee.INSTANCE;
    }

    @Override
    public EtatIntervention demarrer() {
        return EtatEnCours.INSTANCE;
    }

    @Override
    public EtatIntervention annuler() {
        return EtatAnnulee.INSTANCE;
    }
}
