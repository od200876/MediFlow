package mediflow.soins;

import java.time.Clock;
import java.util.Objects;
import java.util.UUID;
import mediflow.audit.EntreeAudit;
import mediflow.audit.JournalAudit;
import mediflow.persistance.PatientRepository;
import mediflow.triage.Patient;
import mediflow.triage.PatientIntrouvableException;

/** Consultation du dossier médical (US07) et enregistrement des allergies connues. */
public class ServiceDossier {

    private final PatientRepository depot;
    private final JournalAudit audit;
    private final Clock horloge;

    public ServiceDossier(PatientRepository depot, JournalAudit audit, Clock horloge) {
        this.depot = Objects.requireNonNull(depot, "depot");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.horloge = Objects.requireNonNull(horloge, "horloge");
    }

    public Patient consulter(UUID patientId) {
        return depot.trouverParId(patientId).orElseThrow(() -> new PatientIntrouvableException(patientId));
    }

    public Patient ajouterAllergie(UUID patientId, String substance, GraviteAllergie gravite, String acteur) {
        Patient patient = consulter(patientId);
        patient.ajouterAllergie(new Allergie(substance, gravite));
        depot.sauvegarder(patient);
        audit.enregistrer(new EntreeAudit(acteur, "ALLERGIE_AJOUTEE",
                "patient:" + patientId + " substance=" + substance.trim(), horloge.instant()));
        return patient;
    }
}
