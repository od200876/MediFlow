package mediflow.blocs;

/** État « Clôturée » d'une intervention. */
public final class EtatCloturee implements EtatIntervention {

    public static final EtatCloturee INSTANCE = new EtatCloturee();

    private EtatCloturee() {
    }

    @Override
    public String nom() {
        return "Clôturée";
    }
}
