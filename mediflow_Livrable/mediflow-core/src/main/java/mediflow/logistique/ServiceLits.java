package mediflow.logistique;

import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import mediflow.audit.EntreeAudit;
import mediflow.audit.JournalAudit;
import mediflow.persistance.LitRepository;
import mediflow.persistance.PatientRepository;
import mediflow.persistance.TacheLogistiqueRepository;
import mediflow.triage.PatientIntrouvableException;

/**
 * Gestion des lits (US18) : attribution selon les disponibilités, avec demande de brancardage automatique (US19),
 * et libération qui déclenche la désinfection du lit (US20).
 */
public class ServiceLits {

    private final LitRepository lits;
    private final TacheLogistiqueRepository taches;
    private final PatientRepository patients;
    private final JournalAudit audit;
    private final Clock horloge;

    public ServiceLits(LitRepository lits, TacheLogistiqueRepository taches, PatientRepository patients,
                       JournalAudit audit, Clock horloge) {
        this.lits = Objects.requireNonNull(lits, "lits");
        this.taches = Objects.requireNonNull(taches, "taches");
        this.patients = Objects.requireNonNull(patients, "patients");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.horloge = Objects.requireNonNull(horloge, "horloge");
    }

    /**
     * Attribue le premier lit libre du type demandé. Un patient contagieux ({@code isolement}) reçoit un lit dédié
     * à l'isolement ; les autres patients n'en reçoivent jamais.
     *
     * @throws AucunLitDisponibleException si aucun lit ne convient
     */
    public synchronized Lit attribuerLit(UUID patientId, TypeLit type, boolean isolement, String acteur) {
        patients.trouverParId(patientId).orElseThrow(() -> new PatientIntrouvableException(patientId));
        boolean dejaHospitalise = lits.lister().stream().anyMatch(l -> l.patientId().filter(patientId::equals).isPresent());
        if (dejaHospitalise) {
            throw new IllegalStateException("Ce patient occupe déjà un lit");
        }
        Lit lit = lits.lister().stream()
                .filter(l -> l.etat() == EtatLit.LIBRE && l.type() == type && l.dedieIsolement() == isolement)
                .findFirst()
                .orElseThrow(() -> new AucunLitDisponibleException("Aucun lit " + (isolement ? "d'isolement " : "")
                        + "libre en " + type.libelle()));
        lit.attribuer(patientId);
        lits.sauvegarder(lit);
        taches.sauvegarder(new DemandeBrancardage(UUID.randomUUID(), patientId, "Urgences", lit.nom(), horloge.instant()));
        journaliser(acteur, "LIT_ATTRIBUE", "lit:" + lit.id() + " patient:" + patientId);
        return lit;
    }

    /** Libère un lit occupé ; une désinfection est demandée automatiquement. */
    public synchronized Lit liberer(String litId, String acteur) {
        Lit lit = lits.trouverParId(litId)
                .orElseThrow(() -> new IllegalArgumentException("Lit introuvable : " + litId));
        lit.liberer();
        lits.sauvegarder(lit);
        taches.sauvegarder(new DemandeDesinfection(UUID.randomUUID(), lit.nom(), lit.id(), horloge.instant()));
        journaliser(acteur, "LIT_LIBERE", "lit:" + lit.id());
        return lit;
    }

    public List<Lit> lits() {
        return lits.lister();
    }

    private void journaliser(String acteur, String action, String objet) {
        audit.enregistrer(new EntreeAudit(acteur, action, objet, horloge.instant()));
    }
}
