package mediflow.blocs;

/** État « Annulée » d'une intervention. */
public final class EtatAnnulee implements EtatIntervention {

    public static final EtatAnnulee INSTANCE = new EtatAnnulee();

    private EtatAnnulee() {
    }

    @Override
    public String nom() {
        return "Annulée";
    }
}
