package mediflow.presenter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import mediflow.persistance.PatientRepository;
import mediflow.soins.JustificationRequiseException;
import mediflow.soins.LignePrescription;
import mediflow.soins.Medicament;
import mediflow.soins.Prescription;
import mediflow.soins.PrescriptionBloqueeException;
import mediflow.soins.ServicePrescription;
import mediflow.soins.StockInsuffisantException;
import mediflow.triage.PatientIntrouvableException;

/** Presenter des prescriptions : composition de l'ordonnance, émission, validation et refus par la pharmacie. */
public class PrescriptionsPresenter {

    private final PrescriptionsView vue;
    private final ServicePrescription service;
    private final PatientRepository patients;
    private final String acteur;
    private final List<LignePrescription> brouillon = new ArrayList<>();

    public PrescriptionsPresenter(PrescriptionsView vue, ServicePrescription service, PatientRepository patients,
                                  String acteur) {
        this.vue = Objects.requireNonNull(vue, "vue");
        this.service = Objects.requireNonNull(service, "service");
        this.patients = Objects.requireNonNull(patients, "patients");
        this.acteur = Objects.requireNonNull(acteur, "acteur");
    }

    public void surRafraichir() {
        vue.afficherPatients(patients.lister().stream()
                .map(p -> new Choix(p.id().toString(), p.identite())).toList());
        vue.afficherMedicaments(service.catalogue().tous().stream()
                .map(m -> new Choix(m.code(), m.nom())).toList());
        vue.afficherBrouillon(descriptionsBrouillon());
        List<LignePharmacie> lignes = new ArrayList<>(service.lister().stream().map(this::ligne).toList());
        Collections.reverse(lignes);
        vue.afficherPrescriptions(lignes);
        vue.afficherStock(service.stock().instantane().entrySet().stream()
                .map(e -> new LigneStock(e.getKey(), nomMedicament(e.getKey()), e.getValue())).toList());
    }

    public void surAjouterLigne(String codeMedicament, String quantite, String posologie, String voie, String dureeJours) {
        try {
            Medicament medicament = service.catalogue().parCode(codeMedicament == null ? "" : codeMedicament)
                    .orElseThrow(() -> new IllegalArgumentException("Choisissez un médicament"));
            brouillon.add(new LignePrescription(medicament, Formats.entier("Quantité", quantite), posologie, voie,
                    Formats.entier("Durée (jours)", dureeJours)));
            vue.afficherBrouillon(descriptionsBrouillon());
        } catch (IllegalArgumentException e) {
            vue.afficherErreur(e.getMessage());
        }
    }

    public void surRetirerDerniereLigne() {
        if (!brouillon.isEmpty()) {
            brouillon.remove(brouillon.size() - 1);
        }
        vue.afficherBrouillon(descriptionsBrouillon());
    }

    public void surViderBrouillon() {
        brouillon.clear();
        vue.afficherBrouillon(descriptionsBrouillon());
    }

    /** Émet l'ordonnance en cours de composition. */
    public void surEmettre(String patientId, String justification) {
        try {
            UUID id = Formats.uuid(patientId, "Choisissez d'abord un patient");
            if (brouillon.isEmpty()) {
                throw new IllegalArgumentException("Ajoutez au moins un médicament à l'ordonnance");
            }
            service.prescrire(id, acteur, List.copyOf(brouillon), justification);
            brouillon.clear();
            vue.afficherMessage("Prescription émise, en attente de validation par la pharmacie");
        } catch (PrescriptionBloqueeException e) {
            vue.afficherErreur("Prescription bloquée : " + e.getMessage());
        } catch (JustificationRequiseException e) {
            vue.demanderJustification(e.getMessage());
        } catch (PatientIntrouvableException e) {
            vue.afficherErreur("Patient introuvable");
        } catch (IllegalArgumentException e) {
            vue.afficherErreur(e.getMessage());
        }
        surRafraichir();
    }

    public void surValider(String prescriptionId) {
        try {
            service.valider(Formats.uuid(prescriptionId, "Sélectionnez d'abord une prescription"), acteur);
            vue.afficherMessage("Prescription validée, stock mis à jour");
        } catch (StockInsuffisantException e) {
            vue.afficherErreur(e.getMessage());
        } catch (IllegalArgumentException | IllegalStateException e) {
            vue.afficherErreur(e.getMessage());
        }
        surRafraichir();
    }

    public void surRefuser(String prescriptionId, String motif) {
        try {
            service.refuser(Formats.uuid(prescriptionId, "Sélectionnez d'abord une prescription"), acteur, motif);
            vue.afficherMessage("Prescription refusée");
        } catch (IllegalArgumentException | IllegalStateException e) {
            vue.afficherErreur(e.getMessage());
        }
        surRafraichir();
    }

    private List<String> descriptionsBrouillon() {
        return brouillon.stream().map(PrescriptionsPresenter::decrire).toList();
    }

    private static String decrire(LignePrescription l) {
        return l.medicament().nom() + " × " + l.quantite() + " : " + l.posologie() + ", voie " + l.voie()
                + ", " + l.dureeJours() + " j";
    }

    private LignePharmacie ligne(Prescription p) {
        String contenu = String.join(" ; ", p.lignes().stream()
                .map(l -> l.medicament().nom() + " × " + l.quantite()).toList());
        String detail = p.motifRefus().map(m -> "Motif du refus : " + m)
                .or(() -> p.justification().map(j -> "Dérogation : " + j)).orElse("");
        String nomPatient = patients.trouverParId(p.patientId()).map(x -> x.identite()).orElse("patient inconnu");
        return new LignePharmacie(p.id().toString(), nomPatient, p.medecin(), contenu, p.statut().libelle(), detail);
    }

    private String nomMedicament(String code) {
        return service.catalogue().parCode(code).map(Medicament::nom).orElse(code);
    }
}
