package mediflow.blocs;

import static mediflow.blocs.BlocsFixtures.HORLOGE;
import static mediflow.blocs.BlocsFixtures.T0;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import mediflow.alertes.BusAlertes;
import mediflow.alertes.Evenement;
import mediflow.alertes.TypeEvenement;
import mediflow.audit.EntreeAudit;
import mediflow.persistance.memoire.InterventionRepositoryMemoire;
import mediflow.persistance.memoire.JournalAuditMemoire;
import mediflow.persistance.memoire.PatientRepositoryMemoire;
import mediflow.persistance.memoire.RessourcesBlocMemoire;
import mediflow.triage.NiveauCCMU;
import mediflow.triage.Patient;
import mediflow.triage.PatientIntrouvableException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ServiceBlocsTest {

    private PatientRepositoryMemoire patients;
    private InterventionRepositoryMemoire interventions;
    private JournalAuditMemoire journal;
    private List<Evenement> evenements;
    private Planificateur planificateur;
    private ServiceBlocs service;

    @BeforeEach
    void preparer() {
        monter(BlocsFixtures.ressourcesStandard());
    }

    private void monter(RessourcesBlocMemoire ressources) {
        patients = new PatientRepositoryMemoire();
        interventions = new InterventionRepositoryMemoire();
        journal = new JournalAuditMemoire();
        BusAlertes bus = new BusAlertes();
        evenements = new ArrayList<>();
        for (TypeEvenement type : TypeEvenement.values()) {
            bus.abonner(type, e -> {
                synchronized (evenements) {
                    evenements.add(e);
                }
            });
        }
        planificateur = new Planificateur(ressources);
        service = new ServiceBlocs(interventions, patients, planificateur, new StrategiePreemptionMoinsPrioritaire(),
                bus, journal, HORLOGE);
    }

    private Patient patient(String prenom, NiveauCCMU niveau) {
        return BlocsFixtures.patient(patients, prenom, "Test", niveau);
    }

    private InterventionChirurgicale demander(Patient p, int minutes) {
        return service.demander(p.id(), "Acte " + p.prenom(), Duration.ofMinutes(minutes), "regul.sara");
    }

    private List<String> actions() {
        return journal.consulter().stream().map(EntreeAudit::action).toList();
    }

    private long nombreEvenements(TypeEvenement type) {
        return evenements.stream().filter(e -> e.type() == type).count();
    }

    private void assertInvariants() {
        assertEquals(List.of(), planificateur.conflitsEntre(service.reservationsActives()),
                "Un chirurgien, un anesthésiste ou une salle est réservé deux fois en même temps");
    }

    // ---------- planification standard

    @Test
    void uneDemandeNonUrgenteEstPlanifieeImmediatementQuandToutEstLibre() {
        InterventionChirurgicale i = demander(patient("Karim", NiveauCCMU.CCMU_2), 60);

        assertEquals("Planifiée", i.etat().nom());
        Reservation r = i.reservation().orElseThrow();
        assertEquals(T0, r.creneau().debut());
        assertEquals("S1", r.salleId());
        assertEquals(List.of("INTERVENTION_DEMANDEE", "INTERVENTION_PLANIFIEE"), actions());
    }

    @Test
    void lUrgenceEstCelleDuPatientEtSeParDefautCcmu1() {
        Patient sansNiveau = new Patient(UUID.randomUUID(), "Test", "Anonyme", null);
        patients.sauvegarder(sansNiveau);

        InterventionChirurgicale i = demander(sansNiveau, 30);

        assertEquals(NiveauCCMU.CCMU_1, i.urgence());
    }

    @Test
    void deuxDemandesSimultaneesUtilisentDesRessourcesDifferentes() {
        InterventionChirurgicale a = demander(patient("Karim", NiveauCCMU.CCMU_1), 60);
        InterventionChirurgicale b = demander(patient("Lina", NiveauCCMU.CCMU_2), 45);

        assertEquals(T0, b.reservation().orElseThrow().creneau().debut());
        assertFalse(a.reservation().orElseThrow().salleId().equals(b.reservation().orElseThrow().salleId()));
        assertFalse(a.reservation().orElseThrow().chirurgienId().equals(b.reservation().orElseThrow().chirurgienId()));
        assertInvariants();
    }

    @Test
    void uneTroisiemeDemandeEstDecaleeJusquALaPremiereLiberation() {
        demander(patient("Karim", NiveauCCMU.CCMU_1), 60);
        demander(patient("Lina", NiveauCCMU.CCMU_2), 45);

        InterventionChirurgicale c = demander(patient("Sofiane", NiveauCCMU.CCMU_2), 30);

        assertEquals(T0.plusSeconds(45 * 60L), c.reservation().orElseThrow().creneau().debut());
        assertInvariants();
    }

    @Test
    void lesDemandesInvalidesSontRefusees() {
        assertThrows(PatientIntrouvableException.class,
                () -> service.demander(UUID.randomUUID(), "Acte", Duration.ofMinutes(30), "regul.sara"));
        Patient p = patient("Karim", NiveauCCMU.CCMU_1);
        assertThrows(IllegalArgumentException.class, () -> service.demander(p.id(), " ", Duration.ofMinutes(30), "x"));
        assertThrows(IllegalArgumentException.class, () -> service.demander(p.id(), "Acte", Duration.ZERO, "x"));
    }

    // ---------- urgences vitales

    @Test
    void uneUrgenceVitaleEstPlanifieeSansPreemptionQuandUneSalleEstLibre() {
        demander(patient("Karim", NiveauCCMU.CCMU_1), 60);

        InterventionChirurgicale urgente = demander(patient("Moussa", NiveauCCMU.CCMU_5), 90);

        assertEquals("Planifiée", urgente.etat().nom());
        assertEquals(T0, urgente.reservation().orElseThrow().creneau().debut());
        assertEquals(0, nombreEvenements(TypeEvenement.PREEMPTION_EFFECTUEE));
        assertFalse(actions().contains("INTERVENTION_PREEMPTEE"));
        assertInvariants();
    }

    @Test
    void uneUrgenceVitalePreempteLInterventionLaMoinsUrgenteEtLaReplanifie() {
        InterventionChirurgicale karim = demander(patient("Karim", NiveauCCMU.CCMU_1), 60);
        InterventionChirurgicale lina = demander(patient("Lina", NiveauCCMU.CCMU_2), 45);

        InterventionChirurgicale urgente = demander(patient("Moussa", NiveauCCMU.CCMU_5), 90);

        // RG3 : l'urgence vitale démarre dans les 15 minutes.
        Duration attente = Duration.between(T0, urgente.reservation().orElseThrow().creneau().debut());
        assertTrue(attente.compareTo(ServiceBlocs.DELAI_MAX_URGENCE) <= 0, "L'urgence démarre trop tard : " + attente);
        assertEquals("Planifiée", urgente.etat().nom());
        // La moins urgente (Karim, CCMU 1) a été libérée puis replanifiée après la fin de Lina.
        assertEquals("Planifiée", karim.etat().nom());
        assertEquals(T0.plusSeconds(45 * 60L), karim.reservation().orElseThrow().creneau().debut());
        // Lina, plus urgente, n'a pas été touchée.
        assertEquals(T0, lina.reservation().orElseThrow().creneau().debut());
        assertEquals(1, nombreEvenements(TypeEvenement.PREEMPTION_EFFECTUEE));
        assertTrue(actions().contains("INTERVENTION_PREEMPTEE"));
        assertTrue(actions().contains("INTERVENTION_REPLANIFIEE"));
        assertInvariants();
    }

    @Test
    void lEvenementDePreemptionDecritLesInterventionsConcernees() {
        demander(patient("Karim", NiveauCCMU.CCMU_1), 60);
        demander(patient("Lina", NiveauCCMU.CCMU_2), 45);

        demander(patient("Moussa", NiveauCCMU.CCMU_5), 90);

        Evenement e = evenements.stream().filter(x -> x.type() == TypeEvenement.PREEMPTION_EFFECTUEE)
                .findFirst().orElseThrow();
        assertEquals("1", e.donnees().get("preemptees"));
        assertEquals("1", e.donnees().get("replanifiees"));
        String message = (String) e.donnees().get("message");
        assertTrue(message.contains("Karim"), message);
        assertTrue(message.contains("Moussa"), message);
    }

    @Test
    void uneUrgenceNePeutPasPreempterUneAutreUrgenceVitale() {
        demander(patient("Un", NiveauCCMU.CCMU_5), 60);
        demander(patient("Deux", NiveauCCMU.CCMU_5), 60);

        InterventionChirurgicale troisieme = demander(patient("Trois", NiveauCCMU.CCMU_5), 60);

        assertEquals("Demandée", troisieme.etat().nom());
        assertTrue(troisieme.reservation().isEmpty());
        assertEquals(1, nombreEvenements(TypeEvenement.CONFLIT_RESSOURCES));
        assertTrue(actions().contains("PREEMPTION_IMPOSSIBLE"));
        assertEquals(0, nombreEvenements(TypeEvenement.PREEMPTION_EFFECTUEE));
        assertInvariants();
    }

    @Test
    void uneInterventionEnCoursNEstJamaisPreemptee() {
        InterventionChirurgicale karim = demander(patient("Karim", NiveauCCMU.CCMU_1), 60);
        InterventionChirurgicale lina = demander(patient("Lina", NiveauCCMU.CCMU_2), 45);
        service.demarrer(karim.id(), "bloc.sam");
        service.demarrer(lina.id(), "bloc.sam");

        InterventionChirurgicale urgente = demander(patient("Moussa", NiveauCCMU.CCMU_5), 90);

        assertEquals("Demandée", urgente.etat().nom());
        assertEquals("En cours", karim.etat().nom());
        assertEquals("En cours", lina.etat().nom());
        assertEquals(1, nombreEvenements(TypeEvenement.CONFLIT_RESSOURCES));
        assertInvariants();
    }

    @Test
    void laPreemptionPeutLibererPlusieursInterventionsEnCascade() {
        monter(BlocsFixtures.ressourcesUneSalle());
        InterventionChirurgicale karim = demander(patient("Karim", NiveauCCMU.CCMU_1), 60);
        InterventionChirurgicale lina = demander(patient("Lina", NiveauCCMU.CCMU_2), 60);
        assertEquals(T0.plusSeconds(3600), lina.reservation().orElseThrow().creneau().debut());

        // Une seule salle : l'urgence de 90 minutes recouvre les deux interventions, les deux doivent être libérées.
        InterventionChirurgicale urgente = demander(patient("Moussa", NiveauCCMU.CCMU_5), 90);

        assertEquals(T0, urgente.reservation().orElseThrow().creneau().debut());
        assertEquals("2", ((String) evenements.stream().filter(e -> e.type() == TypeEvenement.PREEMPTION_EFFECTUEE)
                .findFirst().orElseThrow().donnees().get("preemptees")));
        // Replanification par priorité : Lina (CCMU 2) d'abord, puis Karim (CCMU 1).
        assertEquals(T0.plusSeconds(90 * 60L), lina.reservation().orElseThrow().creneau().debut());
        assertEquals(T0.plusSeconds(150 * 60L), karim.reservation().orElseThrow().creneau().debut());
        assertInvariants();
    }

    // ---------- cycle de vie

    @Test
    void leCycleDeVieEstJournaliseEtPrevientLaLogistiqueALaFin() {
        InterventionChirurgicale i = demander(patient("Karim", NiveauCCMU.CCMU_1), 60);

        service.demarrer(i.id(), "bloc.sam");
        service.terminer(i.id(), "bloc.sam");
        service.cloturer(i.id(), "bloc.sam");

        assertEquals("Clôturée", i.etat().nom());
        assertEquals(List.of("INTERVENTION_DEMANDEE", "INTERVENTION_PLANIFIEE", "INTERVENTION_DEMARREE",
                "INTERVENTION_TERMINEE", "INTERVENTION_CLOTUREE"), actions());
        Evenement fin = evenements.stream().filter(e -> e.type() == TypeEvenement.INTERVENTION_TERMINEE)
                .findFirst().orElseThrow();
        assertEquals("Bloc A", fin.donnees().get("salle"));
    }

    @Test
    void uneInterventionTermineeLiberesSesRessources() {
        InterventionChirurgicale a = demander(patient("Karim", NiveauCCMU.CCMU_1), 60);
        demander(patient("Lina", NiveauCCMU.CCMU_2), 60);
        service.demarrer(a.id(), "bloc.sam");
        service.terminer(a.id(), "bloc.sam");

        InterventionChirurgicale suivante = demander(patient("Sofiane", NiveauCCMU.CCMU_1), 30);

        assertEquals(T0, suivante.reservation().orElseThrow().creneau().debut());
        assertEquals(1, service.reservationsActives().stream().filter(r -> r.salleId().equals("S2")).count());
        assertInvariants();
    }

    @Test
    void annulerLibereLesRessourcesEtLesActionsInterditesSontRefusees() {
        InterventionChirurgicale i = demander(patient("Karim", NiveauCCMU.CCMU_1), 60);
        service.annuler(i.id(), "regul.sara");

        assertEquals("Annulée", i.etat().nom());
        assertTrue(service.reservationsActives().isEmpty());
        assertThrows(TransitionInterditeException.class, () -> service.demarrer(i.id(), "bloc.sam"));
        assertThrows(IllegalArgumentException.class, () -> service.demarrer(UUID.randomUUID(), "bloc.sam"));
    }

    @Test
    void replanifierNEstPossibleQueSiLInterventionEstEnAttente() {
        InterventionChirurgicale i = demander(patient("Karim", NiveauCCMU.CCMU_1), 60);

        assertThrows(TransitionInterditeException.class, () -> service.replanifier(i.id(), "regul.sara"));
    }

    @Test
    void sansAucuneSalleLaDemandeResteEnAttente() {
        monter(new RessourcesBlocMemoire(List.of(), List.of(new Chirurgien("C1", "Dr Haddad", "")),
                List.of(new Anesthesiste("A1", "Dr Kaci"))));

        InterventionChirurgicale i = demander(patient("Karim", NiveauCCMU.CCMU_1), 60);

        assertEquals("Demandée", i.etat().nom());
        assertTrue(actions().contains("INTERVENTION_EN_ATTENTE"));
        assertEquals("Demandée", service.replanifier(i.id(), "regul.sara").etat().nom());
    }

    // ---------- lectures

    @Test
    void lePlanningListeLesInterventionsAvecLeursRessourcesParHeureDeDebut() {
        demander(patient("Karim", NiveauCCMU.CCMU_1), 60);
        demander(patient("Lina", NiveauCCMU.CCMU_2), 45);
        demander(patient("Sofiane", NiveauCCMU.CCMU_2), 30);

        List<VueIntervention> planning = service.planning();

        assertEquals(3, planning.size());
        assertEquals("Karim Test", planning.get(0).patient());
        assertEquals("Bloc A", planning.get(0).salle());
        assertEquals("Dr Haddad", planning.get(0).chirurgien());
        assertEquals("Dr Kaci", planning.get(0).anesthesiste());
        assertEquals(1, planning.get(0).urgence());
        assertEquals("Planifiée", planning.get(0).etat());
        assertEquals(T0.plusSeconds(45 * 60L), planning.get(2).debut());
    }

    @Test
    void lesAffectationsDUnAnesthesisteNeContiennentQueSesInterventionsActives() {
        demander(patient("Karim", NiveauCCMU.CCMU_1), 60);
        InterventionChirurgicale lina = demander(patient("Lina", NiveauCCMU.CCMU_2), 45);

        assertEquals(1, service.affectationsAnesthesiste("A1").size());
        assertEquals("Lina Test", service.affectationsAnesthesiste("A2").get(0).patient());

        service.annuler(lina.id(), "regul.sara");
        assertTrue(service.affectationsAnesthesiste("A2").isEmpty());
        assertTrue(service.affectationsAnesthesiste("inconnu").isEmpty());
    }

    @Test
    void uneInterventionPasEncorePlanifieeApparaitSansRessourceDansLePlanning() {
        monter(new RessourcesBlocMemoire(List.of(), List.of(), List.of()));
        demander(patient("Karim", NiveauCCMU.CCMU_1), 60);

        VueIntervention v = service.planning().get(0);

        assertEquals("Demandée", v.etat());
        assertEquals("", v.salle());
        assertEquals(null, v.debut());
    }

    // ---------- concurrence

    @Test
    void desUrgencesVitalesSimultaneesNeSePartagentJamaisLesMemesRessources() throws Exception {
        List<Patient> urgents = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            urgents.add(patient("Urgent" + i, NiveauCCMU.CCMU_5));
        }
        ExecutorService pool = Executors.newFixedThreadPool(10);
        CountDownLatch depart = new CountDownLatch(1);
        List<Future<InterventionChirurgicale>> futures = new ArrayList<>();
        for (Patient p : urgents) {
            futures.add(pool.submit(() -> {
                depart.await();
                return demander(p, 60);
            }));
        }
        depart.countDown();
        List<InterventionChirurgicale> resultats = new ArrayList<>();
        for (Future<InterventionChirurgicale> f : futures) {
            resultats.add(f.get(30, TimeUnit.SECONDS));
        }
        pool.shutdown();
        assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS));

        long planifiees = resultats.stream().filter(i -> i.etat().nom().equals("Planifiée")).count();
        assertEquals(2, planifiees, "Seules deux salles sont disponibles dans la fenêtre de 15 minutes");
        assertEquals(18, nombreEvenements(TypeEvenement.CONFLIT_RESSOURCES));
        assertInvariants();
    }

    @Test
    void desDemandesStandardSimultaneesRestentSansConflit() throws Exception {
        List<Patient> malades = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            malades.add(patient("Patient" + i, NiveauCCMU.CCMU_2));
        }
        ExecutorService pool = Executors.newFixedThreadPool(8);
        List<Future<InterventionChirurgicale>> futures = new ArrayList<>();
        for (Patient p : malades) {
            futures.add(pool.submit(() -> demander(p, 30)));
        }
        for (Future<InterventionChirurgicale> f : futures) {
            assertEquals("Planifiée", f.get(30, TimeUnit.SECONDS).etat().nom());
        }
        pool.shutdown();

        assertEquals(30, service.reservationsActives().size());
        assertInvariants();
    }
}
