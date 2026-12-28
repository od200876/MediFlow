package mediflow.soins;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import mediflow.alertes.BusAlertes;
import mediflow.alertes.Evenement;
import mediflow.alertes.TypeEvenement;
import mediflow.audit.EntreeAudit;
import mediflow.audit.JournalAudit;
import mediflow.persistance.PatientRepository;
import mediflow.persistance.PrescriptionRepository;
import mediflow.triage.Patient;
import mediflow.triage.PatientIntrouvableException;

/**
 * Cas d'usage « Prescrire un traitement » (US15 à US17) : contrôle des allergies et contre-indications,
 * validation par le pharmacien avec vérification et réservation du stock, journalisation de chaque étape.
 */
public class ServicePrescription {

    private final PatientRepository patients;
    private final PrescriptionRepository prescriptions;
    private final VerificateurContreIndications verificateur;
    private final StockPharmacie stock;
    private final CatalogueMedicaments catalogue;
    private final BusAlertes bus;
    private final JournalAudit audit;
    private final Clock horloge;

    public ServicePrescription(PatientRepository patients, PrescriptionRepository prescriptions,
                               VerificateurContreIndications verificateur, StockPharmacie stock,
                               CatalogueMedicaments catalogue, BusAlertes bus, JournalAudit audit, Clock horloge) {
        this.patients = Objects.requireNonNull(patients, "patients");
        this.prescriptions = Objects.requireNonNull(prescriptions, "prescriptions");
        this.verificateur = Objects.requireNonNull(verificateur, "verificateur");
        this.stock = Objects.requireNonNull(stock, "stock");
        this.catalogue = Objects.requireNonNull(catalogue, "catalogue");
        this.bus = Objects.requireNonNull(bus, "bus");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.horloge = Objects.requireNonNull(horloge, "horloge");
    }

    /**
     * Émet une prescription « en attente de validation ».
     *
     * @param justification obligatoire seulement si le contrôle ne lève que des avertissements (dérogation journalisée)
     * @throws PrescriptionBloqueeException      allergie détectée : la prescription est refusée
     * @throws JustificationRequiseException     avertissements sans justification
     */
    public synchronized Prescription prescrire(UUID patientId, String medecin, List<LignePrescription> lignes,
                                               String justification) {
        if (lignes == null || lignes.isEmpty()) {
            throw new IllegalArgumentException("Une prescription contient au moins une ligne");
        }
        Patient patient = patients.trouverParId(patientId)
                .orElseThrow(() -> new PatientIntrouvableException(patientId));

        List<AlerteMedicale> alertes = verificateur.verifier(patient, lignes);
        List<AlerteMedicale> bloquantes = alertes.stream().filter(a -> a.niveau() == NiveauAlerte.BLOQUANTE).toList();
        if (!bloquantes.isEmpty()) {
            journaliser(medecin, "PRESCRIPTION_BLOQUEE", "patient:" + patientId + " " + bloquantes.get(0).message());
            bus.publier(new Evenement(TypeEvenement.ALLERGIE_DETECTEE, horloge.instant(), Map.of(
                    "patientId", patientId.toString(),
                    "message", "Prescription bloquée pour " + patient.identite() + " : " + bloquantes.get(0).message())));
            throw new PrescriptionBloqueeException(bloquantes);
        }
        boolean justifie = justification != null && !justification.isBlank();
        if (!alertes.isEmpty() && !justifie) {
            throw new JustificationRequiseException(alertes);
        }

        Prescription prescription = new Prescription(UUID.randomUUID(), patientId, medecin, lignes, justification,
                horloge.instant());
        prescriptions.sauvegarder(prescription);
        journaliser(medecin, "PRESCRIPTION_EMISE", "prescription:" + prescription.id() + " patient:" + patientId
                + (alertes.isEmpty() ? "" : " dérogation=" + justification.trim()));
        return prescription;
    }

    /** Validation par le pharmacien : vérifie puis réserve le stock (tout ou rien). */
    public synchronized Prescription valider(UUID prescriptionId, String pharmacien) {
        Prescription prescription = trouver(prescriptionId);
        if (prescription.statut() != StatutPrescription.EN_ATTENTE_VALIDATION) {
            throw new IllegalStateException("Prescription déjà traitée : " + prescription.statut().libelle());
        }
        try {
            stock.reserver(prescription.lignes());
        } catch (StockInsuffisantException e) {
            journaliser(pharmacien, "PRESCRIPTION_STOCK_INSUFFISANT", "prescription:" + prescriptionId + " " + e.getMessage());
            throw e;
        }
        prescription.valider(pharmacien);
        prescriptions.sauvegarder(prescription);
        journaliser(pharmacien, "PRESCRIPTION_VALIDEE", "prescription:" + prescriptionId);
        return prescription;
    }

    public synchronized Prescription refuser(UUID prescriptionId, String pharmacien, String motif) {
        Prescription prescription = trouver(prescriptionId);
        prescription.refuser(pharmacien, motif);
        prescriptions.sauvegarder(prescription);
        journaliser(pharmacien, "PRESCRIPTION_REFUSEE", "prescription:" + prescriptionId + " motif=" + motif.trim());
        return prescription;
    }

    public List<Prescription> enAttente() {
        return prescriptions.lister().stream()
                .filter(p -> p.statut() == StatutPrescription.EN_ATTENTE_VALIDATION)
                .toList();
    }

    public List<Prescription> parPatient(UUID patientId) {
        return prescriptions.lister().stream().filter(p -> p.patientId().equals(patientId)).toList();
    }

    public List<Prescription> lister() {
        return prescriptions.lister();
    }

    public CatalogueMedicaments catalogue() {
        return catalogue;
    }

    public StockPharmacie stock() {
        return stock;
    }

    private Prescription trouver(UUID id) {
        return prescriptions.trouverParId(id)
                .orElseThrow(() -> new IllegalArgumentException("Prescription introuvable : " + id));
    }

    private void journaliser(String acteur, String action, String objet) {
        audit.enregistrer(new EntreeAudit(acteur, action, objet, horloge.instant()));
    }
}
