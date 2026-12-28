package mediflow.logistique;

import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import mediflow.alertes.Evenement;
import mediflow.audit.EntreeAudit;
import mediflow.audit.JournalAudit;
import mediflow.persistance.LitRepository;
import mediflow.persistance.TacheLogistiqueRepository;

/** Suivi des tâches logistiques : prise en charge et achèvement (un lit désinfecté redevient libre). */
public class ServiceTaches {

    private final TacheLogistiqueRepository taches;
    private final LitRepository lits;
    private final JournalAudit audit;
    private final Clock horloge;

    public ServiceTaches(TacheLogistiqueRepository taches, LitRepository lits, JournalAudit audit, Clock horloge) {
        this.taches = Objects.requireNonNull(taches, "taches");
        this.lits = Objects.requireNonNull(lits, "lits");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.horloge = Objects.requireNonNull(horloge, "horloge");
    }

    public List<TacheLogistique> lister() {
        return taches.lister();
    }

    public synchronized TacheLogistique prendreEnCharge(UUID tacheId, String acteur) {
        TacheLogistique tache = trouver(tacheId);
        tache.prendreEnCharge();
        taches.sauvegarder(tache);
        journaliser(acteur, "TACHE_PRISE_EN_CHARGE", tache);
        return tache;
    }

    public synchronized TacheLogistique terminer(UUID tacheId, String acteur) {
        TacheLogistique tache = trouver(tacheId);
        tache.terminer();
        taches.sauvegarder(tache);
        if (tache instanceof DemandeDesinfection desinfection) {
            desinfection.litId().flatMap(lits::trouverParId).ifPresent(lit -> {
                if (lit.etat() == EtatLit.A_DESINFECTER) {
                    lit.marquerDesinfecte();
                    lits.sauvegarder(lit);
                }
            });
        }
        journaliser(acteur, "TACHE_TERMINEE", tache);
        return tache;
    }

    /** Abonné au bus d'alertes : une salle d'opération libérée doit être désinfectée. */
    public synchronized void surInterventionTerminee(Evenement evenement) {
        Object salle = evenement.donnees().get("salle");
        if (salle == null) {
            return;
        }
        DemandeDesinfection demande = new DemandeDesinfection(UUID.randomUUID(), salle.toString(), null, horloge.instant());
        taches.sauvegarder(demande);
        journaliser("système", "TACHE_CREEE", demande);
    }

    private TacheLogistique trouver(UUID id) {
        return taches.trouverParId(id).orElseThrow(() -> new IllegalArgumentException("Tâche introuvable : " + id));
    }

    private void journaliser(String acteur, String action, TacheLogistique tache) {
        audit.enregistrer(new EntreeAudit(acteur, action, "tache:" + tache.id() + " " + tache.libelle(),
                horloge.instant()));
    }
}
