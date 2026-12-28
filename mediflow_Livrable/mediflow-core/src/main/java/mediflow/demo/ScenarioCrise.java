package mediflow.demo;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import mediflow.blocs.InterventionChirurgicale;
import mediflow.blocs.ServiceBlocs;
import mediflow.blocs.VueIntervention;
import mediflow.logistique.Lit;
import mediflow.logistique.ServiceLits;
import mediflow.logistique.TypeLit;
import mediflow.soins.GraviteAllergie;
import mediflow.soins.LignePrescription;
import mediflow.soins.Prescription;
import mediflow.soins.PrescriptionBloqueeException;
import mediflow.soins.ServiceDossier;
import mediflow.soins.ServicePrescription;
import mediflow.triage.ConstantesVitales;
import mediflow.triage.Patient;
import mediflow.triage.PatientTemporaire;
import mediflow.triage.ServiceTriage;

/**
 * Simulation de crise de la soutenance : deux interventions occupent le bloc, une urgence vitale arrive sans identité,
 * l'une des interventions est préemptée puis replanifiée, une prescription est bloquée par une allergie,
 * puis le patient est installé en réanimation. Tout passe par les services métier (rien n'est simulé).
 */
public class ScenarioCrise {

    private final ServiceTriage triage;
    private final ServiceDossier dossier;
    private final ServiceBlocs blocs;
    private final ServicePrescription prescriptions;
    private final ServiceLits lits;
    private final Clock horloge;

    public ScenarioCrise(ServiceTriage triage, ServiceDossier dossier, ServiceBlocs blocs,
                         ServicePrescription prescriptions, ServiceLits lits, Clock horloge) {
        this.triage = Objects.requireNonNull(triage, "triage");
        this.dossier = Objects.requireNonNull(dossier, "dossier");
        this.blocs = Objects.requireNonNull(blocs, "blocs");
        this.prescriptions = Objects.requireNonNull(prescriptions, "prescriptions");
        this.lits = Objects.requireNonNull(lits, "lits");
        this.horloge = Objects.requireNonNull(horloge, "horloge");
    }

    /** Déroule le scénario et renvoie son compte rendu, ligne par ligne. */
    public List<String> executer(String acteur) {
        List<String> log = new ArrayList<>();
        Instant maintenant = horloge.instant();

        log.add("Étape 1 : deux patients stables sont opérés en programmé");
        Patient karim = triage.enregistrer("Benali", "Karim", LocalDate.of(1989, 3, 14),
                new ConstantesVitales(72, 125, 98, 36.8, maintenant), acteur);
        InterventionChirurgicale appendicectomie =
                blocs.demander(karim.id(), "Appendicectomie", Duration.ofMinutes(60), acteur);
        log.add("  " + karim.identite() + " (CCMU " + karim.niveau().orElseThrow().valeur() + ") : "
                + appendicectomie.etat().nom() + decrire(appendicectomie));

        Patient lina = triage.enregistrer("Meziane", "Lina", LocalDate.of(1994, 11, 2),
                new ConstantesVitales(105, 130, 97, 37.2, maintenant), acteur);
        InterventionChirurgicale fracture = blocs.demander(lina.id(), "Réduction de fracture", Duration.ofMinutes(45), acteur);
        log.add("  " + lina.identite() + " (CCMU " + lina.niveau().orElseThrow().valeur() + ") : "
                + fracture.etat().nom() + decrire(fracture));
        dossier.ajouterAllergie(lina.id(), "pénicilline", GraviteAllergie.SEVERE, acteur);
        log.add("  Allergie sévère à la pénicilline enregistrée au dossier de " + lina.identite());

        log.add("Étape 2 : une urgence vitale arrive, sans identité");
        PatientTemporaire x = triage.creerPatientX(new ConstantesVitales(35, 60, 80, 35.2, maintenant), acteur);
        log.add("  " + x.identite() + " : niveau CCMU " + x.niveau().orElseThrow().valeur() + " (alerte d'urgence vitale diffusée)");

        log.add("Étape 3 : le bloc est saturé, la préemption se déclenche");
        InterventionChirurgicale urgente = blocs.demander(x.id(), "Laparotomie en urgence", Duration.ofMinutes(90), acteur);
        log.add("  Laparotomie en urgence : " + urgente.etat().nom() + decrire(urgente));
        for (VueIntervention v : blocs.planning()) {
            if (v.patient().equals(karim.identite()) || v.patient().equals(lina.identite())) {
                log.add("  " + v.patient() + " : " + v.etat() + (v.debut() == null ? "" : " à " + heure(v.debut())
                        + " en " + v.salle()));
            }
        }

        log.add("Étape 4 : une prescription est contrôlée");
        LignePrescription amoxicilline = ligne("AMOX");
        try {
            prescriptions.prescrire(lina.id(), "dr.demo", List.of(amoxicilline), null);
            log.add("  ERREUR : la prescription aurait dû être bloquée");
        } catch (PrescriptionBloqueeException e) {
            log.add("  Prescription bloquée pour " + lina.identite() + " : " + e.getMessage());
        }
        Prescription paracetamol = prescriptions.prescrire(karim.id(), "dr.demo", List.of(ligne("PARA")), null);
        prescriptions.valider(paracetamol.id(), "pharmacien.demo");
        log.add("  Paracétamol prescrit à " + karim.identite() + " et validé par la pharmacie (stock restant : "
                + prescriptions.stock().quantite("PARA") + ")");

        log.add("Étape 5 : l'urgence vitale est installée en réanimation");
        Lit lit = lits.attribuerLit(x.id(), TypeLit.REANIMATION, false, acteur);
        log.add("  " + x.identite() + " installé en « " + lit.nom() + " », demande de brancardage créée");

        log.add("Scénario terminé. Consultez le planning des blocs, le journal d'audit et le centre d'alertes.");
        return log;
    }

    private LignePrescription ligne(String code) {
        return new LignePrescription(prescriptions.catalogue().parCode(code).orElseThrow(), 2,
                "1 unité 3 fois par jour", "orale", 5);
    }

    private String decrire(InterventionChirurgicale i) {
        return i.reservation()
                .map(r -> " à " + heure(r.creneau().debut()) + " (début dans "
                        + Duration.between(horloge.instant(), r.creneau().debut()).toMinutes() + " min)")
                .orElse("");
    }

    private String heure(Instant instant) {
        return DateTimeFormatter.ofPattern("HH:mm").withZone(horloge.getZone()).format(instant);
    }
}
