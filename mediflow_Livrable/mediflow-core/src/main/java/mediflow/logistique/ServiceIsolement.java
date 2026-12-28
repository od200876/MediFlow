package mediflow.logistique;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import mediflow.alertes.BusAlertes;
import mediflow.alertes.Evenement;
import mediflow.alertes.TypeEvenement;
import mediflow.audit.EntreeAudit;
import mediflow.audit.JournalAudit;
import mediflow.persistance.LitRepository;

/**
 * Protocole d'isolement épidémique (US23, changement de périmètre du Sprint 3) : des lits libres sont dédiés
 * aux patients contagieux et ne sont plus attribués aux autres patients.
 */
public class ServiceIsolement {

    private final LitRepository lits;
    private final BusAlertes bus;
    private final JournalAudit audit;
    private final Clock horloge;
    private ProtocoleIsolement protocole;

    public ServiceIsolement(LitRepository lits, BusAlertes bus, JournalAudit audit, Clock horloge) {
        this.lits = Objects.requireNonNull(lits, "lits");
        this.bus = Objects.requireNonNull(bus, "bus");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.horloge = Objects.requireNonNull(horloge, "horloge");
    }

    public synchronized Optional<ProtocoleIsolement> protocoleActif() {
        return Optional.ofNullable(protocole);
    }

    /** Dédie jusqu'à {@code nombreLits} lits libres à l'isolement. */
    public synchronized ProtocoleIsolement activer(String pathogene, int nombreLits, String acteur) {
        if (protocole != null) {
            throw new IllegalStateException("Un protocole d'isolement est déjà actif (" + protocole.pathogene() + ")");
        }
        if (pathogene == null || pathogene.isBlank()) {
            throw new IllegalArgumentException("Le pathogène est obligatoire");
        }
        if (nombreLits <= 0) {
            throw new IllegalArgumentException("Le nombre de lits doit être strictement positif");
        }
        List<Lit> libres = lits.lister().stream()
                .filter(l -> l.etat() == EtatLit.LIBRE && !l.dedieIsolement())
                .limit(nombreLits)
                .toList();
        if (libres.isEmpty()) {
            throw new AucunLitDisponibleException("Aucun lit libre à dédier à l'isolement");
        }
        libres.forEach(l -> {
            l.dedierIsolement(true);
            lits.sauvegarder(l);
        });
        protocole = new ProtocoleIsolement(pathogene.trim(), horloge.instant(), libres.size());
        audit.enregistrer(new EntreeAudit(acteur, "ISOLEMENT_ACTIVE",
                "pathogene=" + protocole.pathogene() + " lits=" + libres.size(), horloge.instant()));
        bus.publier(new Evenement(TypeEvenement.ISOLEMENT_ACTIVE, horloge.instant(), Map.of(
                "message", "Protocole d'isolement activé : " + protocole.pathogene() + " (" + libres.size() + " lit(s) dédié(s))")));
        return protocole;
    }

    /** Rend tous les lits dédiés à leur usage normal. */
    public synchronized void desactiver(String acteur) {
        if (protocole == null) {
            throw new IllegalStateException("Aucun protocole d'isolement n'est actif");
        }
        lits.lister().stream().filter(Lit::dedieIsolement).forEach(l -> {
            l.dedierIsolement(false);
            lits.sauvegarder(l);
        });
        audit.enregistrer(new EntreeAudit(acteur, "ISOLEMENT_DESACTIVE", "pathogene=" + protocole.pathogene(),
                horloge.instant()));
        protocole = null;
    }
}
