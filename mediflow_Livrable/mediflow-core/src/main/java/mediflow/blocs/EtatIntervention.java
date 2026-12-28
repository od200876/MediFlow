package mediflow.blocs;

/**
 * Patron State : chaque état décrit les transitions autorisées. Par défaut, toute transition est interdite ;
 * un état concret n'autorise que les siennes et renvoie l'état suivant.
 */
public interface EtatIntervention {

    String nom();

    /** L'intervention occupe-t-elle sa salle et son personnel dans ce état ? */
    default boolean occupeLesRessources() {
        return false;
    }

    /** Peut-elle être préemptée par une urgence vitale ? (jamais une intervention en cours) */
    default boolean preemptable() {
        return false;
    }

    /** Attend-elle une réservation ? */
    default boolean enAttenteDePlanification() {
        return false;
    }

    default EtatIntervention planifier() {
        throw new TransitionInterditeException(nom(), "planifier");
    }

    default EtatIntervention preempter() {
        throw new TransitionInterditeException(nom(), "préempter");
    }

    default EtatIntervention demarrer() {
        throw new TransitionInterditeException(nom(), "démarrer");
    }

    default EtatIntervention terminer() {
        throw new TransitionInterditeException(nom(), "terminer");
    }

    default EtatIntervention annuler() {
        throw new TransitionInterditeException(nom(), "annuler");
    }

    default EtatIntervention cloturer() {
        throw new TransitionInterditeException(nom(), "clôturer");
    }
}
