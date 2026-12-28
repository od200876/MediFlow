package mediflow.pilotage;

import java.time.Clock;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import mediflow.blocs.InterventionChirurgicale;
import mediflow.blocs.RessourcesBloc;
import mediflow.blocs.Salle;
import mediflow.logistique.EtatLit;
import mediflow.logistique.Lit;
import mediflow.logistique.StatutTache;
import mediflow.persistance.InterventionRepository;
import mediflow.persistance.LitRepository;
import mediflow.persistance.PatientRepository;
import mediflow.persistance.PrescriptionRepository;
import mediflow.persistance.TacheLogistiqueRepository;
import mediflow.soins.StatutPrescription;
import mediflow.triage.NiveauCCMU;
import mediflow.triage.Patient;

/** Calcule les indicateurs du tableau de bord : répartition par gravité, occupation des blocs et des lits. */
public class ServiceIndicateurs {

    private final PatientRepository patients;
    private final InterventionRepository interventions;
    private final RessourcesBloc ressources;
    private final LitRepository lits;
    private final TacheLogistiqueRepository taches;
    private final PrescriptionRepository prescriptions;
    private final Clock horloge;

    public ServiceIndicateurs(PatientRepository patients, InterventionRepository interventions,
                              RessourcesBloc ressources, LitRepository lits, TacheLogistiqueRepository taches,
                              PrescriptionRepository prescriptions, Clock horloge) {
        this.patients = Objects.requireNonNull(patients, "patients");
        this.interventions = Objects.requireNonNull(interventions, "interventions");
        this.ressources = Objects.requireNonNull(ressources, "ressources");
        this.lits = Objects.requireNonNull(lits, "lits");
        this.taches = Objects.requireNonNull(taches, "taches");
        this.prescriptions = Objects.requireNonNull(prescriptions, "prescriptions");
        this.horloge = Objects.requireNonNull(horloge, "horloge");
    }

    public Indicateurs calculer() {
        Instant maintenant = horloge.instant();

        List<Patient> tous = patients.lister();
        Map<NiveauCCMU, Integer> parNiveau = new EnumMap<>(NiveauCCMU.class);
        for (NiveauCCMU n : NiveauCCMU.values()) {
            parNiveau.put(n, 0);
        }
        int nonEvalues = 0;
        for (Patient p : tous) {
            if (p.niveau().isPresent()) {
                parNiveau.merge(p.niveau().get(), 1, Integer::sum);
            } else {
                nonEvalues++;
            }
        }

        List<InterventionChirurgicale> toutesInterventions = interventions.lister();
        List<Salle> salles = ressources.salles();
        long sallesOccupees = salles.stream().filter(s -> toutesInterventions.stream()
                .filter(InterventionChirurgicale::estActive)
                .flatMap(i -> i.reservation().stream())
                .anyMatch(r -> r.salleId().equals(s.id())
                        && !r.creneau().debut().isAfter(maintenant) && r.creneau().fin().isAfter(maintenant)))
                .count();
        long enAttente = toutesInterventions.stream().filter(i -> i.etat().enAttenteDePlanification()).count();

        List<Lit> tousLesLits = lits.lister();
        return new Indicateurs(
                tous.size(), parNiveau, nonEvalues,
                salles.size(), (int) sallesOccupees, (int) enAttente,
                compter(tousLesLits, EtatLit.LIBRE), compter(tousLesLits, EtatLit.OCCUPE),
                compter(tousLesLits, EtatLit.A_DESINFECTER),
                (int) tousLesLits.stream().filter(Lit::dedieIsolement).count(),
                (int) taches.lister().stream().filter(t -> t.statut() == StatutTache.A_FAIRE).count(),
                (int) prescriptions.lister().stream()
                        .filter(p -> p.statut() == StatutPrescription.EN_ATTENTE_VALIDATION).count());
    }

    private static int compter(List<Lit> lits, EtatLit etat) {
        return (int) lits.stream().filter(l -> l.etat() == etat).count();
    }
}
