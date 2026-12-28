package mediflow.blocs;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import mediflow.alertes.BusAlertes;
import mediflow.alertes.Evenement;
import mediflow.alertes.TypeEvenement;
import mediflow.audit.EntreeAudit;
import mediflow.audit.JournalAudit;
import mediflow.persistance.InterventionRepository;
import mediflow.persistance.PatientRepository;
import mediflow.triage.NiveauCCMU;
import mediflow.triage.Patient;
import mediflow.triage.PatientIntrouvableException;

/**
 * Cas d'usage des blocs opératoires (US08 à US13) : demande, planification, détection de conflits,
 * préemption par une urgence vitale, replanification et suivi du cycle de vie.
 *
 * <p>Toutes les opérations sont sérialisées ({@code synchronized}) : la réservation de la salle, du chirurgien
 * et de l'anesthésiste est atomique (tout ou rien) et deux demandes simultanées ne peuvent pas se partager
 * les mêmes ressources. Règle RG3 : une urgence vitale démarre dans les 15 minutes.
 */
public class ServiceBlocs {

    public static final Duration DELAI_MAX_URGENCE = Duration.ofMinutes(15);
    private static final Duration PAS_URGENCE = Duration.ofMinutes(5);

    private final InterventionRepository interventions;
    private final PatientRepository patients;
    private final Planificateur planificateur;
    private final StrategiePreemption strategie;
    private final BusAlertes bus;
    private final JournalAudit audit;
    private final Clock horloge;

    public ServiceBlocs(InterventionRepository interventions, PatientRepository patients, Planificateur planificateur,
                        StrategiePreemption strategie, BusAlertes bus, JournalAudit audit, Clock horloge) {
        this.interventions = Objects.requireNonNull(interventions, "interventions");
        this.patients = Objects.requireNonNull(patients, "patients");
        this.planificateur = Objects.requireNonNull(planificateur, "planificateur");
        this.strategie = Objects.requireNonNull(strategie, "strategie");
        this.bus = Objects.requireNonNull(bus, "bus");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.horloge = Objects.requireNonNull(horloge, "horloge");
    }

    /** US08 : crée la demande puis tente de la planifier (avec préemption s'il s'agit d'une urgence vitale). */
    public synchronized InterventionChirurgicale demander(UUID patientId, String typeActe, Duration duree,
                                                          String acteur) {
        Patient patient = patients.trouverParId(patientId)
                .orElseThrow(() -> new PatientIntrouvableException(patientId));
        NiveauCCMU urgence = patient.niveau().orElse(NiveauCCMU.CCMU_1);
        InterventionChirurgicale intervention =
                new InterventionChirurgicale(UUID.randomUUID(), patientId, typeActe, duree, urgence, maintenant());
        interventions.sauvegarder(intervention);
        journaliser(acteur, "INTERVENTION_DEMANDEE", intervention, "urgence=" + urgence.name());
        planifierAutomatiquement(intervention, acteur);
        return intervention;
    }

    /** Nouvelle tentative de planification d'une intervention en attente (demandée ou préemptée). */
    public synchronized InterventionChirurgicale replanifier(UUID interventionId, String acteur) {
        InterventionChirurgicale intervention = trouver(interventionId);
        if (!intervention.etat().enAttenteDePlanification()) {
            throw new TransitionInterditeException(intervention.etat().nom(), "planifier");
        }
        planifierAutomatiquement(intervention, acteur);
        return intervention;
    }

    public synchronized InterventionChirurgicale demarrer(UUID interventionId, String acteur) {
        InterventionChirurgicale i = trouver(interventionId);
        i.demarrer();
        interventions.sauvegarder(i);
        journaliser(acteur, "INTERVENTION_DEMARREE", i, "");
        return i;
    }

    /** Termine l'intervention, libère ses ressources et prévient la logistique (désinfection de la salle). */
    public synchronized InterventionChirurgicale terminer(UUID interventionId, String acteur) {
        InterventionChirurgicale i = trouver(interventionId);
        String salle = i.reservation().map(r -> planificateur.nomSalle(r.salleId())).orElse("salle inconnue");
        i.terminer();
        interventions.sauvegarder(i);
        journaliser(acteur, "INTERVENTION_TERMINEE", i, "salle=" + salle);
        bus.publier(new Evenement(TypeEvenement.INTERVENTION_TERMINEE, maintenant(), Map.of(
                "interventionId", i.id().toString(),
                "salle", salle,
                "message", "Intervention terminée : " + i.typeActe() + " (" + salle + ")")));
        return i;
    }

    public synchronized InterventionChirurgicale annuler(UUID interventionId, String acteur) {
        InterventionChirurgicale i = trouver(interventionId);
        i.annuler();
        interventions.sauvegarder(i);
        journaliser(acteur, "INTERVENTION_ANNULEE", i, "");
        return i;
    }

    public synchronized InterventionChirurgicale cloturer(UUID interventionId, String acteur) {
        InterventionChirurgicale i = trouver(interventionId);
        i.cloturer();
        interventions.sauvegarder(i);
        journaliser(acteur, "INTERVENTION_CLOTUREE", i, "");
        return i;
    }

    /** US12 : le planning, les interventions occupant des ressources d'abord (par heure de début). */
    public synchronized List<VueIntervention> planning() {
        return interventions.lister().stream()
                .sorted(Comparator
                        .comparing((InterventionChirurgicale i) -> i.reservation().isPresent() ? 0 : 1)
                        .thenComparing(i -> i.reservation().map(r -> r.creneau().debut()).orElse(i.creeeLe())))
                .map(this::vue)
                .toList();
    }

    /** US13 : les interventions en cours ou planifiées d'un anesthésiste. */
    public synchronized List<VueIntervention> affectationsAnesthesiste(String anesthesisteId) {
        return interventions.lister().stream()
                .filter(InterventionChirurgicale::estActive)
                .filter(i -> i.reservation().map(r -> r.anesthesisteId().equals(anesthesisteId)).orElse(false))
                .map(this::vue)
                .toList();
    }

    public synchronized List<Reservation> reservationsActives() {
        return interventions.lister().stream()
                .filter(InterventionChirurgicale::estActive)
                .flatMap(i -> i.reservation().stream())
                .toList();
    }

    // ---------- planification

    private void planifierAutomatiquement(InterventionChirurgicale intervention, String acteur) {
        if (intervention.urgence().estVitale()) {
            planifierUrgence(intervention, acteur);
        } else {
            planifierStandard(intervention, acteur);
        }
    }

    private void planifierStandard(InterventionChirurgicale intervention, String acteur) {
        Optional<Reservation> reservation =
                planificateur.trouverCreneau(intervention.duree(), maintenant(), reservationsActives());
        if (reservation.isPresent()) {
            intervention.planifier(reservation.get());
            interventions.sauvegarder(intervention);
            journaliser(acteur, "INTERVENTION_PLANIFIEE", intervention, decrire(reservation.get()));
        } else {
            journaliser(acteur, "INTERVENTION_EN_ATTENTE", intervention, "aucun créneau libre dans l'horizon de recherche");
        }
    }

    private void planifierUrgence(InterventionChirurgicale urgente, String acteur) {
        Instant maintenant = maintenant();
        Instant limite = maintenant.plus(DELAI_MAX_URGENCE);
        List<Reservation> actives = reservationsActives();

        Optional<Reservation> directe =
                planificateur.trouverReservation(urgente.duree(), maintenant, limite, PAS_URGENCE, actives);
        if (directe.isPresent()) {
            urgente.planifier(directe.get());
            interventions.sauvegarder(urgente);
            journaliser(acteur, "INTERVENTION_PLANIFIEE", urgente, "urgence vitale, " + decrire(directe.get()));
            return;
        }

        // Préemption : on libère, une à une, les interventions désignées par la stratégie, jusqu'à pouvoir démarrer à temps.
        List<InterventionChirurgicale> candidates = strategie.classerCandidates(interventions.lister(), urgente);
        Set<Reservation> liberees = new HashSet<>();
        List<InterventionChirurgicale> aPreempter = new ArrayList<>();
        Reservation retenue = null;
        for (InterventionChirurgicale candidate : candidates) {
            aPreempter.add(candidate);
            candidate.reservation().ifPresent(liberees::add);
            List<Reservation> restantes = actives.stream().filter(r -> !liberees.contains(r)).toList();
            Optional<Reservation> possible =
                    planificateur.trouverReservation(urgente.duree(), maintenant, limite, PAS_URGENCE, restantes);
            if (possible.isPresent()) {
                retenue = possible.get();
                break;
            }
        }

        if (retenue == null) {
            String message = "Aucune intervention préemptable : " + decrireIntervention(urgente)
                    + " ne peut pas démarrer dans les " + DELAI_MAX_URGENCE.toMinutes() + " minutes";
            journaliser(acteur, "PREEMPTION_IMPOSSIBLE", urgente, "");
            bus.publier(new Evenement(TypeEvenement.CONFLIT_RESSOURCES, maintenant, Map.of(
                    "interventionId", urgente.id().toString(), "message", message)));
            return;
        }

        List<String> noms = new ArrayList<>();
        for (InterventionChirurgicale preemptee : aPreempter) {
            preemptee.preempter();
            interventions.sauvegarder(preemptee);
            noms.add(decrireIntervention(preemptee));
            journaliser(acteur, "INTERVENTION_PREEMPTEE", preemptee,
                    "au profit de intervention:" + urgente.id() + " (urgence vitale)");
        }
        urgente.planifier(retenue);
        interventions.sauvegarder(urgente);
        journaliser(acteur, "INTERVENTION_PLANIFIEE", urgente, "après préemption, " + decrire(retenue));

        int replanifiees = 0;
        List<InterventionChirurgicale> ordre = new ArrayList<>(aPreempter);
        ordre.sort(InterventionChirurgicale.PAR_PRIORITE);
        for (InterventionChirurgicale preemptee : ordre) {
            Optional<Reservation> nouvelle =
                    planificateur.trouverCreneau(preemptee.duree(), maintenant, reservationsActives());
            if (nouvelle.isPresent()) {
                preemptee.planifier(nouvelle.get());
                interventions.sauvegarder(preemptee);
                journaliser(acteur, "INTERVENTION_REPLANIFIEE", preemptee, decrire(nouvelle.get()));
                replanifiees++;
            } else {
                bus.publier(new Evenement(TypeEvenement.CONFLIT_RESSOURCES, maintenant, Map.of(
                        "interventionId", preemptee.id().toString(),
                        "message", "Intervention préemptée non replanifiée : " + decrireIntervention(preemptee))));
            }
        }
        bus.publier(new Evenement(TypeEvenement.PREEMPTION_EFFECTUEE, maintenant, Map.of(
                "interventionId", urgente.id().toString(),
                "preemptees", String.valueOf(aPreempter.size()),
                "replanifiees", String.valueOf(replanifiees),
                "message", "Préemption : " + String.join(", ", noms) + " libérée(s) au profit de "
                        + decrireIntervention(urgente))));
    }

    // ---------- utilitaires

    private InterventionChirurgicale trouver(UUID id) {
        return interventions.trouverParId(id)
                .orElseThrow(() -> new IllegalArgumentException("Intervention introuvable : " + id));
    }

    private Instant maintenant() {
        return horloge.instant();
    }

    private String decrire(Reservation r) {
        return "salle=" + planificateur.nomSalle(r.salleId())
                + ", chirurgien=" + planificateur.nomChirurgien(r.chirurgienId())
                + ", anesthésiste=" + planificateur.nomAnesthesiste(r.anesthesisteId())
                + ", début=" + r.creneau().debut();
    }

    private String identitePatient(UUID patientId) {
        return patients.trouverParId(patientId).map(Patient::identite).orElse("patient " + patientId);
    }

    private String decrireIntervention(InterventionChirurgicale i) {
        return i.typeActe() + " de " + identitePatient(i.patientId());
    }

    private void journaliser(String acteur, String action, InterventionChirurgicale i, String detail) {
        String objet = "intervention:" + i.id() + (detail.isEmpty() ? "" : " " + detail);
        audit.enregistrer(new EntreeAudit(acteur, action, objet, maintenant()));
    }

    private VueIntervention vue(InterventionChirurgicale i) {
        Optional<Reservation> r = i.reservation();
        return new VueIntervention(
                i.id(),
                identitePatient(i.patientId()),
                i.typeActe(),
                i.urgence().valeur(),
                i.etat().nom(),
                r.map(x -> planificateur.nomSalle(x.salleId())).orElse(""),
                r.map(x -> planificateur.nomChirurgien(x.chirurgienId())).orElse(""),
                r.map(x -> planificateur.nomAnesthesiste(x.anesthesisteId())).orElse(""),
                r.map(x -> x.creneau().debut()).orElse(null),
                r.map(x -> x.creneau().fin()).orElse(null));
    }
}
