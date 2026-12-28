package mediflow.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import mediflow.alertes.Evenement;
import mediflow.alertes.TypeEvenement;
import mediflow.audit.EntreeAudit;
import mediflow.blocs.VueIntervention;
import mediflow.logistique.EtatLit;
import mediflow.persistance.memoire.JournalAuditMemoire;
import mediflow.persistance.memoire.PatientRepositoryMemoire;
import mediflow.pilotage.Indicateurs;
import mediflow.triage.NiveauCCMU;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Test d'intégration : tout le métier assemblé, du triage à la logistique. */
class CompositionTest {

    private static final Instant T0 = Instant.parse("2026-12-04T10:00:00Z");

    private Composition composition;
    private JournalAuditMemoire journal;
    private List<Evenement> evenements;

    @BeforeEach
    void preparer() {
        journal = new JournalAuditMemoire();
        composition = new Composition(new PatientRepositoryMemoire(), journal, Clock.fixed(T0, ZoneOffset.UTC));
        evenements = new ArrayList<>();
        for (TypeEvenement type : TypeEvenement.values()) {
            composition.bus().abonner(type, evenements::add);
        }
    }

    private List<String> actions() {
        return journal.consulter().stream().map(EntreeAudit::action).toList();
    }

    @Test
    void leScenarioDeCriseDeroulePreemptionAllergieEtInstallation() {
        List<String> compteRendu = composition.scenario().executer("demo");

        String texte = String.join("\n", compteRendu);
        assertTrue(texte.contains("Étape 3"), texte);
        assertTrue(texte.contains("Prescription bloquée pour Lina Meziane"), texte);
        assertFalse(texte.contains("ERREUR"), texte);

        // L'urgence vitale démarre dans les 15 minutes et les deux autres interventions restent planifiées.
        List<VueIntervention> planning = composition.blocs().planning();
        assertEquals(3, planning.size());
        VueIntervention urgente = planning.stream().filter(v -> v.urgence() == 5).findFirst().orElseThrow();
        assertEquals("Planifiée", urgente.etat());
        assertTrue(Duration.between(T0, urgente.debut()).compareTo(Duration.ofMinutes(15)) <= 0);
        assertTrue(planning.stream().allMatch(v -> v.etat().equals("Planifiée")));
        assertEquals(List.of(), planificateurConflits());

        // Alertes et audit : urgence vitale, préemption, allergie.
        assertTrue(evenements.stream().anyMatch(e -> e.type() == TypeEvenement.URGENCE_VITALE));
        assertTrue(evenements.stream().anyMatch(e -> e.type() == TypeEvenement.PREEMPTION_EFFECTUEE));
        assertTrue(evenements.stream().anyMatch(e -> e.type() == TypeEvenement.ALLERGIE_DETECTEE));
        assertTrue(actions().containsAll(List.of("PATIENT_X_CREE", "INTERVENTION_PREEMPTEE", "INTERVENTION_REPLANIFIEE",
                "PRESCRIPTION_BLOQUEE", "PRESCRIPTION_VALIDEE", "LIT_ATTRIBUE")));
    }

    private List<String> planificateurConflits() {
        mediflow.blocs.Planificateur p = new mediflow.blocs.Planificateur(mediflow.demo.DonneesDemo.ressourcesBloc());
        return p.conflitsEntre(composition.blocs().reservationsActives());
    }

    @Test
    void lesIndicateursRefletentLActiviteApresLeScenario() {
        composition.scenario().executer("demo");

        Indicateurs i = composition.indicateurs().calculer();

        assertEquals(3, i.totalPatients());
        assertEquals(1, i.urgencesVitales());
        assertEquals(1, i.patientsParNiveau().get(NiveauCCMU.CCMU_1));
        assertEquals(1, i.patientsParNiveau().get(NiveauCCMU.CCMU_2));
        assertEquals(0, i.patientsNonEvalues());
        assertEquals(2, i.sallesTotal());
        assertEquals(2, i.sallesOccupees());
        assertEquals(100, i.tauxOccupationBlocs());
        assertEquals(1, i.litsOccupes());
        assertEquals(7, i.litsLibres());
        assertEquals(1, i.tachesAFaire(), "Le brancardage vers la réanimation");
        assertEquals(0, i.prescriptionsEnAttente());
        assertEquals(0, i.interventionsEnAttente());
    }

    @Test
    void terminerUneInterventionDemandeLaDesinfectionDeLaSalle() {
        composition.scenario().executer("demo");
        VueIntervention urgente = composition.blocs().planning().stream()
                .filter(v -> v.urgence() == 5).findFirst().orElseThrow();

        composition.blocs().demarrer(urgente.id(), "bloc.sam");
        composition.blocs().terminer(urgente.id(), "bloc.sam");

        assertTrue(composition.taches().lister().stream()
                .anyMatch(t -> t.categorie().equals("Désinfection") && t.libelle().contains(urgente.salle())));
    }

    @Test
    void lAttributionEtLaLiberationDUnLitPassentParLaComposition() {
        composition.scenario().executer("demo");
        String litId = composition.lits().lits().stream()
                .filter(l -> l.etat() == EtatLit.OCCUPE).findFirst().orElseThrow().id();

        composition.lits().liberer(litId, "regul.lit");

        assertEquals(1, composition.indicateurs().calculer().litsADesinfecter());
    }

    @Test
    void sansActiviteLesIndicateursSontNuls() {
        Indicateurs i = composition.indicateurs().calculer();

        assertEquals(0, i.totalPatients());
        assertEquals(0, i.sallesOccupees());
        assertEquals(0, i.tauxOccupationBlocs());
        assertEquals(8, i.litsLibres());
    }
}
