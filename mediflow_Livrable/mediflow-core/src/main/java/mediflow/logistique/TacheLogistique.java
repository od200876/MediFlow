package mediflow.logistique;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Tâche confiée à l'équipe logistique (brancardage, désinfection). */
public abstract class TacheLogistique {

    private final UUID id;
    private final Instant creeeLe;
    private StatutTache statut = StatutTache.A_FAIRE;

    protected TacheLogistique(UUID id, Instant creeeLe) {
        this.id = Objects.requireNonNull(id, "id");
        this.creeeLe = Objects.requireNonNull(creeeLe, "creeeLe");
    }

    public UUID id() {
        return id;
    }

    public Instant creeeLe() {
        return creeeLe;
    }

    public StatutTache statut() {
        return statut;
    }

    /** Intitulé lisible de la tâche. */
    public abstract String libelle();

    /** Type de tâche affiché à l'écran. */
    public abstract String categorie();

    public void prendreEnCharge() {
        if (statut != StatutTache.A_FAIRE) {
            throw new IllegalStateException("La tâche n'est pas à faire (" + statut.libelle() + ")");
        }
        statut = StatutTache.EN_COURS;
    }

    public void terminer() {
        if (statut != StatutTache.EN_COURS) {
            throw new IllegalStateException("La tâche doit d'abord être prise en charge (" + statut.libelle() + ")");
        }
        statut = StatutTache.TERMINEE;
    }
}
