package mediflow.triage;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import mediflow.alertes.BusAlertes;
import mediflow.alertes.Evenement;
import mediflow.alertes.TypeEvenement;
import mediflow.audit.EntreeAudit;
import mediflow.audit.JournalAudit;
import mediflow.persistance.PatientRepository;

/**
 * Cas d'usage du triage : enregistrement, patient X, évaluation et réévaluation de la gravité.
 * Chaque action est journalisée, et un niveau vital déclenche une alerte sur le bus.
 */
public class ServiceTriage {

    private final StrategieGravite strategie;
    private final PatientRepository depot;
    private final BusAlertes bus;
    private final JournalAudit audit;
    private final Clock horloge;

    public ServiceTriage(StrategieGravite strategie, PatientRepository depot, BusAlertes bus,
                         JournalAudit audit, Clock horloge) {
        this.strategie = Objects.requireNonNull(strategie, "strategie");
        this.depot = Objects.requireNonNull(depot, "depot");
        this.bus = Objects.requireNonNull(bus, "bus");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.horloge = Objects.requireNonNull(horloge, "horloge");
    }

    /** US01 et US03 : enregistre un patient identifié et calcule son niveau CCMU. */
    public Patient enregistrer(String nom, String prenom, LocalDate dateNaissance,
                               ConstantesVitales constantes, String acteur) {
        Patient patient = new Patient(UUID.randomUUID(), nom, prenom, dateNaissance);
        journaliser(acteur, "PATIENT_ENREGISTRE", "patient:" + patient.id());
        evaluerEtSauvegarder(patient, constantes, acteur, "TRIAGE_EVALUATION");
        return patient;
    }

    /** US02 : ouvre un dossier « Patient X » sans identité, puis calcule son niveau CCMU. */
    public PatientTemporaire creerPatientX(ConstantesVitales constantes, String acteur) {
        UUID id = UUID.randomUUID();
        PatientTemporaire patient =
                new PatientTemporaire(id, "X-" + id.toString().substring(0, 8).toUpperCase());
        journaliser(acteur, "PATIENT_X_CREE", "patient:" + id);
        evaluerEtSauvegarder(patient, constantes, acteur, "TRIAGE_EVALUATION");
        return patient;
    }

    /**
     * US04 : réévalue la gravité d'un patient en salle d'attente avec de nouvelles constantes.
     * Renvoie le patient mis à jour (son nouveau niveau est dans {@code patient.niveau()}).
     */
    public Patient reevaluer(UUID patientId, ConstantesVitales constantes, String acteur) {
        Patient patient = depot.trouverParId(patientId)
                .orElseThrow(() -> new PatientIntrouvableException(patientId));
        evaluerEtSauvegarder(patient, constantes, acteur, "TRIAGE_REEVALUATION");
        return patient;
    }

    private NiveauCCMU evaluerEtSauvegarder(Patient patient, ConstantesVitales constantes,
                                            String acteur, String action) {
        Objects.requireNonNull(constantes, "constantes");
        patient.ajouterConstantes(constantes);
        NiveauCCMU niveau = strategie.evaluer(constantes);
        patient.definirNiveau(niveau);
        depot.sauvegarder(patient);

        Instant maintenant = horloge.instant();
        audit.enregistrer(new EntreeAudit(acteur, action,
                "patient:" + patient.id() + " -> " + niveau.name(), maintenant));
        if (niveau.estVitale()) {
            bus.publier(new Evenement(TypeEvenement.URGENCE_VITALE, maintenant, Map.of(
                    "patientId", patient.id().toString(),
                    "identite", patient.identite(),
                    "niveau", niveau.name())));
        }
        return niveau;
    }

    private void journaliser(String acteur, String action, String objet) {
        audit.enregistrer(new EntreeAudit(acteur, action, objet, horloge.instant()));
    }
}
