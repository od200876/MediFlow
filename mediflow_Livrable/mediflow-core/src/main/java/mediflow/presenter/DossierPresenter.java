package mediflow.presenter;

import java.text.Normalizer;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import mediflow.persistance.PersistanceException;
import mediflow.soins.GraviteAllergie;
import mediflow.soins.ServiceDossier;
import mediflow.triage.Patient;
import mediflow.triage.PatientIntrouvableException;

/** Presenter de l'écran du dossier médical (MVP, Passive View). */
public class DossierPresenter {

    private final DossierView vue;
    private final ServiceDossier service;
    private final String acteur;
    private final ZoneId zone;

    public DossierPresenter(DossierView vue, ServiceDossier service, String acteur, ZoneId zone) {
        this.vue = Objects.requireNonNull(vue, "vue");
        this.service = Objects.requireNonNull(service, "service");
        this.acteur = Objects.requireNonNull(acteur, "acteur");
        this.zone = Objects.requireNonNull(zone, "zone");
    }

    public void surConsulter(String identifiantTexte) {
        executer(() -> vue.afficherDossier(presenter(service.consulter(lireId(identifiantTexte)), zone)));
    }

    public void surAjouterAllergie(String identifiantTexte, String substance, String graviteTexte) {
        executer(() -> {
            UUID id = lireId(identifiantTexte);
            GraviteAllergie gravite = lireGravite(graviteTexte);
            vue.afficherDossier(presenter(service.ajouterAllergie(id, substance, gravite, acteur), zone));
        });
    }

    private void executer(Runnable action) {
        try {
            action.run();
        } catch (PatientIntrouvableException e) {
            vue.afficherErreur("Patient introuvable");
        } catch (IllegalArgumentException e) {
            vue.afficherErreur(e.getMessage());
        } catch (PersistanceException e) {
            vue.afficherErreur(Erreurs.baseDeDonnees(e));
        } catch (RuntimeException e) {
            vue.afficherErreur(Erreurs.inattendue(e));
        }
    }

    private static UUID lireId(String texte) {
        try {
            return UUID.fromString(texte == null ? "" : texte.trim());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Identifiant de patient invalide");
        }
    }

    private static GraviteAllergie lireGravite(String texte) {
        String normalise = Normalizer.normalize(texte == null ? "" : texte.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toUpperCase(Locale.ROOT);
        try {
            return GraviteAllergie.valueOf(normalise);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Gravité invalide (légère, modérée ou sévère)");
        }
    }

    private static DossierPatient presenter(Patient p, ZoneId zone) {
        List<String> allergies = p.allergies().stream()
                .map(a -> a.substance() + " (" + a.gravite().libelle() + ")")
                .toList();
        List<String> constantes = p.constantes().stream()
                .map(c -> String.format(Locale.FRANCE, "FC %d, TA %d, SpO2 %d %%, T %.1f °C (%s)",
                        c.frequenceCardiaque(), c.tensionSystolique(), c.saturationO2(),
                        c.temperature(), Formats.dateHeureComplete(c.horodatage(), zone)))
                .toList();
        return new DossierPatient(
                p.id().toString(),
                p.identite(),
                p.dateNaissance().map(Object::toString).orElse("inconnue"),
                p.niveau().map(n -> "CCMU " + n.valeur()).orElse("Non évalué"),
                allergies,
                constantes);
    }
}
