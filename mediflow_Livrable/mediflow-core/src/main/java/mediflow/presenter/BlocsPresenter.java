package mediflow.presenter;

import java.time.Duration;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import mediflow.alertes.BusAlertes;
import mediflow.alertes.Evenement;
import mediflow.alertes.TypeEvenement;
import mediflow.blocs.InterventionChirurgicale;
import mediflow.blocs.ServiceBlocs;
import mediflow.blocs.VueIntervention;
import mediflow.persistance.PatientRepository;
import mediflow.triage.PatientIntrouvableException;

/** Presenter de l'écran des blocs : demande, planning, démarrage, fin, annulation et replanification. */
public class BlocsPresenter {

    private static final String CONSIGNE = "Sélectionnez d'abord une intervention dans le planning";

    private final BlocsView vue;
    private final ServiceBlocs service;
    private final PatientRepository patients;
    private final BusAlertes bus;
    private final String acteur;
    private final ZoneId zone;

    public BlocsPresenter(BlocsView vue, ServiceBlocs service, PatientRepository patients, BusAlertes bus,
                          String acteur, ZoneId zone) {
        this.vue = Objects.requireNonNull(vue, "vue");
        this.service = Objects.requireNonNull(service, "service");
        this.patients = Objects.requireNonNull(patients, "patients");
        this.bus = Objects.requireNonNull(bus, "bus");
        this.acteur = Objects.requireNonNull(acteur, "acteur");
        this.zone = Objects.requireNonNull(zone, "zone");
    }

    /** Abonne le Presenter aux événements qui modifient le planning (patron Observer). */
    public void demarrer() {
        bus.abonner(TypeEvenement.PREEMPTION_EFFECTUEE, this::surEvenement);
        bus.abonner(TypeEvenement.CONFLIT_RESSOURCES, this::surEvenement);
    }

    private void surEvenement(Evenement evenement) {
        Object message = evenement.donnees().getOrDefault("message", "");
        if (evenement.type() == TypeEvenement.CONFLIT_RESSOURCES) {
            vue.afficherErreur(message.toString());
        } else {
            vue.afficherMessage(message.toString());
        }
        surRafraichir();
    }

    public void surRafraichir() {
        vue.afficherPatients(patients.lister().stream()
                .map(p -> new Choix(p.id().toString(), p.identite()
                        + p.niveau().map(n -> " (CCMU " + n.valeur() + ")").orElse("")))
                .toList());
        List<VueIntervention> planning = service.planning();
        vue.afficherPlanning(planning.stream().map(this::ligne).toList());
    }

    public void surDemander(String patientId, String acte, String dureeMinutes) {
        executer(() -> {
            UUID id = Formats.uuid(patientId, "Choisissez d'abord un patient");
            int minutes = Formats.entier("Durée (minutes)", dureeMinutes);
            if (minutes <= 0 || minutes > 720) {
                throw new IllegalArgumentException("La durée doit être comprise entre 1 et 720 minutes");
            }
            InterventionChirurgicale i = service.demander(id, acte, Duration.ofMinutes(minutes), acteur);
            if (i.etat().nom().equals("Planifiée")) {
                vue.afficherMessage("Intervention planifiée : " + i.reservation()
                        .map(r -> Formats.horaire(r.creneau().debut(), r.creneau().fin(), zone)).orElse(""));
            } else {
                vue.afficherMessage("Demande enregistrée, en attente d'un créneau disponible");
            }
        });
    }

    public void surDemarrer(String interventionId) {
        executer(() -> {
            service.demarrer(Formats.uuid(interventionId, CONSIGNE), acteur);
            vue.afficherMessage("Intervention démarrée");
        });
    }

    public void surTerminer(String interventionId) {
        executer(() -> {
            service.terminer(Formats.uuid(interventionId, CONSIGNE), acteur);
            vue.afficherMessage("Intervention terminée : la désinfection de la salle est demandée");
        });
    }

    public void surAnnuler(String interventionId) {
        executer(() -> {
            service.annuler(Formats.uuid(interventionId, CONSIGNE), acteur);
            vue.afficherMessage("Intervention annulée");
        });
    }

    public void surReplanifier(String interventionId) {
        executer(() -> {
            InterventionChirurgicale i = service.replanifier(Formats.uuid(interventionId, CONSIGNE), acteur);
            vue.afficherMessage(i.etat().nom().equals("Planifiée") ? "Intervention replanifiée"
                    : "Toujours aucun créneau disponible");
        });
    }

    private void executer(Runnable action) {
        try {
            action.run();
        } catch (PatientIntrouvableException e) {
            vue.afficherErreur("Patient introuvable");
        } catch (IllegalArgumentException | IllegalStateException e) {
            vue.afficherErreur(e.getMessage());
        }
        surRafraichir();
    }

    private LigneIntervention ligne(VueIntervention v) {
        return new LigneIntervention(v.id().toString(), v.patient(), v.typeActe(), "CCMU " + v.urgence(), v.etat(),
                v.salle(), v.chirurgien(), v.anesthesiste(), Formats.horaire(v.debut(), v.fin(), zone));
    }
}
