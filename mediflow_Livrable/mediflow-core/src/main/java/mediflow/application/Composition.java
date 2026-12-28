package mediflow.application;

import java.time.Clock;
import java.util.Objects;
import mediflow.alertes.BusAlertes;
import mediflow.alertes.TypeEvenement;
import mediflow.audit.JournalAudit;
import mediflow.blocs.Planificateur;
import mediflow.blocs.RessourcesBloc;
import mediflow.blocs.ServiceBlocs;
import mediflow.blocs.StrategiePreemptionMoinsPrioritaire;
import mediflow.demo.DonneesDemo;
import mediflow.demo.ScenarioCrise;
import mediflow.logistique.ServiceIsolement;
import mediflow.logistique.ServiceLits;
import mediflow.logistique.ServiceTaches;
import mediflow.persistance.InterventionRepository;
import mediflow.persistance.LitRepository;
import mediflow.persistance.PatientRepository;
import mediflow.persistance.PrescriptionRepository;
import mediflow.persistance.TacheLogistiqueRepository;
import mediflow.persistance.memoire.InterventionRepositoryMemoire;
import mediflow.persistance.memoire.LitRepositoryMemoire;
import mediflow.persistance.memoire.PrescriptionRepositoryMemoire;
import mediflow.persistance.memoire.TacheLogistiqueRepositoryMemoire;
import mediflow.pilotage.ServiceIndicateurs;
import mediflow.soins.ServiceDossier;
import mediflow.soins.ServicePrescription;
import mediflow.triage.ServiceTriage;
import mediflow.triage.StrategieCCMU;

/**
 * Assemble tout le métier. Les patients et le journal d'audit viennent de l'extérieur (mémoire ou PostgreSQL) ;
 * les interventions, prescriptions, lits et tâches sont conservés en mémoire (voir la documentation du projet).
 */
public class Composition {

    private final Clock horloge;
    private final BusAlertes bus = new BusAlertes();
    private final PatientRepository patients;
    private final JournalAudit audit;
    private final InterventionRepository interventions = new InterventionRepositoryMemoire();
    private final PrescriptionRepository prescriptions = new PrescriptionRepositoryMemoire();
    private final LitRepository lits = new LitRepositoryMemoire();
    private final TacheLogistiqueRepository taches = new TacheLogistiqueRepositoryMemoire();
    private final RessourcesBloc ressources = DonneesDemo.ressourcesBloc();

    private final ServiceTriage triage;
    private final ServiceDossier dossier;
    private final ServiceBlocs blocs;
    private final ServicePrescription prescription;
    private final ServiceLits serviceLits;
    private final ServiceTaches serviceTaches;
    private final ServiceIsolement isolement;
    private final ServiceIndicateurs indicateurs;
    private final ScenarioCrise scenario;

    public Composition(PatientRepository patients, JournalAudit audit, Clock horloge) {
        this.patients = Objects.requireNonNull(patients, "patients");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.horloge = Objects.requireNonNull(horloge, "horloge");
        DonneesDemo.peuplerLits(lits);

        triage = new ServiceTriage(new StrategieCCMU(), patients, bus, audit, horloge);
        dossier = new ServiceDossier(patients, audit, horloge);
        blocs = new ServiceBlocs(interventions, patients, new Planificateur(ressources),
                new StrategiePreemptionMoinsPrioritaire(), bus, audit, horloge);
        prescription = new ServicePrescription(patients, prescriptions, DonneesDemo.verificateur(),
                DonneesDemo.stock(), DonneesDemo.catalogue(), bus, audit, horloge);
        serviceLits = new ServiceLits(lits, taches, patients, audit, horloge);
        serviceTaches = new ServiceTaches(taches, lits, audit, horloge);
        isolement = new ServiceIsolement(lits, bus, audit, horloge);
        indicateurs = new ServiceIndicateurs(patients, interventions, ressources, lits, taches, prescriptions, horloge);
        scenario = new ScenarioCrise(triage, dossier, blocs, prescription, serviceLits, horloge);

        // Une intervention terminée déclenche la désinfection de sa salle.
        bus.abonner(TypeEvenement.INTERVENTION_TERMINEE, serviceTaches::surInterventionTerminee);
    }

    public Clock horloge() {
        return horloge;
    }

    public BusAlertes bus() {
        return bus;
    }

    public PatientRepository patients() {
        return patients;
    }

    public JournalAudit audit() {
        return audit;
    }

    public ServiceTriage triage() {
        return triage;
    }

    public ServiceDossier dossier() {
        return dossier;
    }

    public ServiceBlocs blocs() {
        return blocs;
    }

    public ServicePrescription prescription() {
        return prescription;
    }

    public ServiceLits lits() {
        return serviceLits;
    }

    public ServiceTaches taches() {
        return serviceTaches;
    }

    public ServiceIsolement isolement() {
        return isolement;
    }

    public ServiceIndicateurs indicateurs() {
        return indicateurs;
    }

    public ScenarioCrise scenario() {
        return scenario;
    }
}
