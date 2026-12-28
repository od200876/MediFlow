package mediflow.presenter;

import java.util.Arrays;
import java.util.Objects;
import java.util.UUID;
import mediflow.logistique.AucunLitDisponibleException;
import mediflow.logistique.Lit;
import mediflow.logistique.ProtocoleIsolement;
import mediflow.logistique.ServiceIsolement;
import mediflow.logistique.ServiceLits;
import mediflow.logistique.ServiceTaches;
import mediflow.logistique.TacheLogistique;
import mediflow.logistique.TypeLit;
import mediflow.persistance.PatientRepository;
import mediflow.triage.PatientIntrouvableException;

/** Presenter des lits : attribution, libération, tâches de brancardage et de désinfection, isolement épidémique. */
public class LitsPresenter {

    private final LitsView vue;
    private final ServiceLits lits;
    private final ServiceTaches taches;
    private final ServiceIsolement isolement;
    private final PatientRepository patients;
    private final String acteur;

    public LitsPresenter(LitsView vue, ServiceLits lits, ServiceTaches taches, ServiceIsolement isolement,
                         PatientRepository patients, String acteur) {
        this.vue = Objects.requireNonNull(vue, "vue");
        this.lits = Objects.requireNonNull(lits, "lits");
        this.taches = Objects.requireNonNull(taches, "taches");
        this.isolement = Objects.requireNonNull(isolement, "isolement");
        this.patients = Objects.requireNonNull(patients, "patients");
        this.acteur = Objects.requireNonNull(acteur, "acteur");
    }

    public void surRafraichir() {
        vue.afficherPatients(patients.lister().stream()
                .map(p -> new Choix(p.id().toString(), p.identite())).toList());
        vue.afficherTypes(Arrays.stream(TypeLit.values()).map(t -> new Choix(t.name(), t.libelle())).toList());
        vue.afficherLits(lits.lits().stream().map(this::ligne).toList());
        vue.afficherTaches(taches.lister().stream().map(LitsPresenter::ligne).toList());
        vue.afficherIsolement(isolement.protocoleActif().map(LitsPresenter::decrire)
                .orElse("Aucun protocole d'isolement actif"));
    }

    public void surAttribuer(String patientId, String type, boolean avecIsolement) {
        executer(() -> {
            UUID id = Formats.uuid(patientId, "Choisissez d'abord un patient");
            TypeLit typeLit;
            try {
                typeLit = TypeLit.valueOf(type == null ? "" : type);
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Choisissez un type de lit");
            }
            Lit lit = lits.attribuerLit(id, typeLit, avecIsolement, acteur);
            vue.afficherMessage("Lit attribué : " + lit.nom() + ". Une demande de brancardage a été créée.");
        });
    }

    public void surLiberer(String litId) {
        executer(() -> {
            if (litId == null || litId.isBlank()) {
                throw new IllegalArgumentException("Sélectionnez d'abord un lit");
            }
            Lit lit = lits.liberer(litId, acteur);
            vue.afficherMessage("Lit libéré : " + lit.nom() + ". Une désinfection a été demandée.");
        });
    }

    public void surPrendreEnCharge(String tacheId) {
        executer(() -> {
            taches.prendreEnCharge(Formats.uuid(tacheId, "Sélectionnez d'abord une tâche"), acteur);
            vue.afficherMessage("Tâche prise en charge");
        });
    }

    public void surTerminerTache(String tacheId) {
        executer(() -> {
            taches.terminer(Formats.uuid(tacheId, "Sélectionnez d'abord une tâche"), acteur);
            vue.afficherMessage("Tâche terminée");
        });
    }

    public void surActiverIsolement(String pathogene, String nombreLits) {
        executer(() -> {
            ProtocoleIsolement p = isolement.activer(pathogene, Formats.entier("Nombre de lits", nombreLits), acteur);
            vue.afficherMessage("Protocole activé : " + p.litsDedies() + " lit(s) dédié(s) à l'isolement");
        });
    }

    public void surDesactiverIsolement() {
        executer(() -> {
            isolement.desactiver(acteur);
            vue.afficherMessage("Protocole d'isolement désactivé");
        });
    }

    private void executer(Runnable action) {
        try {
            action.run();
        } catch (PatientIntrouvableException e) {
            vue.afficherErreur("Patient introuvable");
        } catch (AucunLitDisponibleException | IllegalArgumentException | IllegalStateException e) {
            vue.afficherErreur(e.getMessage());
        }
        surRafraichir();
    }

    private LigneLit ligne(Lit lit) {
        String patient = lit.patientId()
                .flatMap(patients::trouverParId).map(p -> p.identite()).orElse("");
        return new LigneLit(lit.id(), lit.nom(), lit.type().libelle(), lit.etat().libelle(), patient,
                lit.dedieIsolement() ? "Dédié isolement" : "");
    }

    private static LigneTache ligne(TacheLogistique t) {
        return new LigneTache(t.id().toString(), t.categorie(), t.libelle(), t.statut().libelle());
    }

    private static String decrire(ProtocoleIsolement p) {
        return "Protocole actif : " + p.pathogene() + " (" + p.litsDedies() + " lit(s) dédié(s))";
    }
}
