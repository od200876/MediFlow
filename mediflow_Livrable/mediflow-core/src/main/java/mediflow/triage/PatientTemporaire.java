package mediflow.triage;

import java.time.LocalDate;
import java.util.UUID;

/** Patient « X » : dossier ouvert en urgence vitale, sans identité connue. */
public class PatientTemporaire extends Patient {

    private final String identifiantTemporaire;

    public PatientTemporaire(UUID id, String identifiantTemporaire) {
        super(id, "Inconnu", identifiantTemporaire, null);
        this.identifiantTemporaire = identifiantTemporaire.trim();
    }

    public String identifiantTemporaire() {
        return identifiantTemporaire;
    }

    /** Nom d'affichage : « Patient X-… », puisque l'identité réelle est inconnue. */
    @Override
    public String identite() {
        return "Patient " + identifiantTemporaire;
    }

    /**
     * Rattache une identité réelle au dossier : renvoie un patient de même identifiant
     * qui conserve tout l'historique (constantes, allergies, niveau).
     */
    public Patient rattacherIdentite(String nom, String prenom, LocalDate dateNaissance) {
        Patient patient = new Patient(id(), nom, prenom, dateNaissance);
        constantes().forEach(patient::ajouterConstantes);
        allergies().forEach(patient::ajouterAllergie);
        niveau().ifPresent(patient::definirNiveau);
        return patient;
    }
}
