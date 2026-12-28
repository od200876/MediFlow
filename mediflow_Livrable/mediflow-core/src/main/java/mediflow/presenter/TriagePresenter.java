package mediflow.presenter;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Objects;
import java.util.UUID;
import mediflow.alertes.BusAlertes;
import mediflow.alertes.Evenement;
import mediflow.alertes.TypeEvenement;
import mediflow.persistance.PersistanceException;
import mediflow.triage.ConstantesVitales;
import mediflow.triage.Patient;
import mediflow.triage.PatientIntrouvableException;
import mediflow.triage.ServiceTriage;

/** Presenter de l'écran de triage (MVP, variante Passive View). Aucune dépendance à JavaFX. */
public class TriagePresenter {

    private final TriageView vue;
    private final ServiceTriage service;
    private final BusAlertes bus;
    private final String acteur;
    private final Clock horloge;

    public TriagePresenter(TriageView vue, ServiceTriage service, BusAlertes bus,
                           String acteur, Clock horloge) {
        this.vue = Objects.requireNonNull(vue, "vue");
        this.service = Objects.requireNonNull(service, "service");
        this.bus = Objects.requireNonNull(bus, "bus");
        this.acteur = Objects.requireNonNull(acteur, "acteur");
        this.horloge = Objects.requireNonNull(horloge, "horloge");
    }

    /** Abonne le Presenter aux alertes d'urgence vitale (patron Observer). */
    public void demarrer() {
        bus.abonner(TypeEvenement.URGENCE_VITALE, this::surUrgenceVitale);
    }

    public void surEnregistrerPatient(SaisieTriage saisie) {
        executer(() -> {
            ConstantesVitales constantes = lireConstantes(saisie);
            LocalDate naissance = lireDate(saisie.dateNaissance());
            Patient patient = service.enregistrer(saisie.nom(), saisie.prenom(), naissance, constantes, acteur);
            afficher(patient);
        });
    }

    public void surCreerPatientX(SaisieTriage saisie) {
        executer(() -> afficher(service.creerPatientX(lireConstantes(saisie), acteur)));
    }

    public void surReevaluer(String identifiantPatient, SaisieTriage saisie) {
        executer(() -> {
            UUID id;
            try {
                id = UUID.fromString(identifiantPatient == null ? "" : identifiantPatient.trim());
            } catch (IllegalArgumentException e) {
                throw new SaisieInvalide("Identifiant de patient invalide");
            }
            afficher(service.reevaluer(id, lireConstantes(saisie), acteur));
        });
    }

    private void surUrgenceVitale(Evenement evenement) {
        Object identite = evenement.donnees().getOrDefault("identite", "patient inconnu");
        vue.afficherAlerteVitale(identite.toString());
    }

    private void afficher(Patient patient) {
        vue.afficherNiveau(patient.id().toString(), patient.identite(), patient.niveau().orElseThrow());
    }

    private void executer(Runnable action) {
        try {
            action.run();
        } catch (SaisieInvalide | IllegalArgumentException e) {
            vue.afficherErreur(e.getMessage());
        } catch (PatientIntrouvableException e) {
            vue.afficherErreur("Patient introuvable");
        } catch (PersistanceException e) {
            vue.afficherErreur(Erreurs.baseDeDonnees(e));
        } catch (RuntimeException e) {
            vue.afficherErreur(Erreurs.inattendue(e));
        }
    }

    private ConstantesVitales lireConstantes(SaisieTriage saisie) {
        Instant maintenant = Instant.now(horloge);
        return new ConstantesVitales(
                lireEntier("Fréquence cardiaque", saisie.frequenceCardiaque()),
                lireEntier("Tension systolique", saisie.tensionSystolique()),
                lireEntier("Saturation en oxygène", saisie.saturationO2()),
                lireDecimal("Température", saisie.temperature()),
                maintenant);
    }

    private static int lireEntier(String libelle, String texte) {
        try {
            return Integer.parseInt(texte == null ? "" : texte.trim());
        } catch (NumberFormatException e) {
            throw new SaisieInvalide(libelle + " : nombre entier attendu");
        }
    }

    private static double lireDecimal(String libelle, String texte) {
        try {
            return Double.parseDouble((texte == null ? "" : texte.trim()).replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new SaisieInvalide(libelle + " : nombre attendu");
        }
    }

    private static LocalDate lireDate(String texte) {
        try {
            return LocalDate.parse(texte == null ? "" : texte.trim());
        } catch (DateTimeParseException e) {
            throw new SaisieInvalide("Date de naissance invalide (format AAAA-MM-JJ)");
        }
    }

    /** Erreur de saisie détectée avant tout appel au métier. */
    private static final class SaisieInvalide extends RuntimeException {
        private static final long serialVersionUID = 1L;

        SaisieInvalide(String message) {
            super(message);
        }
    }
}
