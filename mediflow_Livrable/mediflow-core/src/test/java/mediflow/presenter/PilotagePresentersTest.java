package mediflow.presenter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import mediflow.alertes.BusAlertes;
import mediflow.alertes.Evenement;
import mediflow.alertes.TypeEvenement;
import mediflow.audit.EntreeAudit;
import mediflow.application.Composition;
import mediflow.demo.DonneesDemo;
import mediflow.demo.ScenarioCrise;
import mediflow.persistance.memoire.InterventionRepositoryMemoire;
import mediflow.persistance.memoire.LitRepositoryMemoire;
import mediflow.persistance.memoire.PrescriptionRepositoryMemoire;
import mediflow.persistance.memoire.TacheLogistiqueRepositoryMemoire;
import mediflow.persistance.memoire.JournalAuditMemoire;
import mediflow.pilotage.Indicateurs;
import mediflow.pilotage.ServiceIndicateurs;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PilotagePresentersTest {

    private static final Instant T0 = PresenterFixtures.T0;

    // ---------- tableau de bord

    private static final class FausseVueTableau implements TableauBordView {
        IndicateursAffiches indicateurs;
        List<String> compteRendu = List.of();
        final List<String> erreurs = new ArrayList<>();

        @Override
        public void afficherIndicateurs(IndicateursAffiches i) {
            indicateurs = i;
        }

        @Override
        public void afficherCompteRendu(List<String> l) {
            compteRendu = l;
        }

        @Override
        public void afficherErreur(String m) {
            erreurs.add(m);
        }
    }

    @Test
    void leTableauDeBordAfficheLesIndicateursALOuverture() {
        PresenterFixtures f = new PresenterFixtures();
        FausseVueTableau vue = new FausseVueTableau();
        TableauBordPresenter presenter = new TableauBordPresenter(vue, f.composition.indicateurs(),
                f.composition.scenario(), "demo");
        f.stable("Karim", "Benali");

        presenter.surRafraichir();

        IndicateursAffiches i = vue.indicateurs;
        assertEquals(1, i.totalPatients());
        assertEquals(0, i.urgencesVitales());
        assertEquals(List.of(1, 0, 0, 0, 0), i.patientsParNiveau());
        assertEquals("0 / 2 salles occupées", i.detailBlocs());
        assertEquals(0, i.tauxOccupationBlocs());
        assertEquals(8, i.litsLibres());
    }

    @Test
    void lancerLeScenarioAfficheSonCompteRenduEtMetAJourLesIndicateurs() {
        PresenterFixtures f = new PresenterFixtures();
        FausseVueTableau vue = new FausseVueTableau();
        TableauBordPresenter presenter = new TableauBordPresenter(vue, f.composition.indicateurs(),
                f.composition.scenario(), "demo");

        presenter.surLancerScenario();

        assertTrue(vue.compteRendu.size() > 10);
        assertTrue(vue.compteRendu.get(0).startsWith("Étape 1"));
        assertEquals(3, vue.indicateurs.totalPatients());
        assertEquals(1, vue.indicateurs.urgencesVitales());
        assertEquals(100, vue.indicateurs.tauxOccupationBlocs());
        assertTrue(vue.erreurs.isEmpty());
    }

    @Test
    void uneDefaillanceDesIndicateursEstAfficheeSansFairePlanterLApplication() {
        PresenterFixtures f = new PresenterFixtures();
        FausseVueTableau vue = new FausseVueTableau();
        ServiceIndicateurs enPanne = new ServiceIndicateurs(f.patients, new InterventionRepositoryMemoire(),
                DonneesDemo.ressourcesBloc(), new LitRepositoryMemoire(), new TacheLogistiqueRepositoryMemoire(),
                new PrescriptionRepositoryMemoire(), Clock.fixed(T0, ZoneOffset.UTC)) {
            @Override
            public Indicateurs calculer() {
                throw new IllegalStateException("base indisponible");
            }
        };

        new TableauBordPresenter(vue, enPanne, f.composition.scenario(), "demo").surRafraichir();

        assertEquals(List.of("Impossible de calculer les indicateurs : base indisponible"), vue.erreurs);
    }

    @Test
    void uneDefaillanceDuScenarioEstAfficheeEtLesIndicateursRestentAffiches() {
        PresenterFixtures f = new PresenterFixtures();
        FausseVueTableau vue = new FausseVueTableau();
        Composition c = f.composition;
        ScenarioCrise enPanne = new ScenarioCrise(c.triage(), c.dossier(), c.blocs(), c.prescription(), c.lits(),
                Clock.fixed(T0, ZoneOffset.UTC)) {
            @Override
            public List<String> executer(String acteur) {
                throw new IllegalStateException("scénario interrompu");
            }
        };

        new TableauBordPresenter(vue, c.indicateurs(), enPanne, "demo").surLancerScenario();

        assertEquals(List.of("Le scénario a échoué : scénario interrompu"), vue.erreurs);
        assertEquals(0, vue.indicateurs.totalPatients());
    }

    // ---------- journal

    private static final class FausseVueJournal implements JournalView {
        List<LigneJournal> entrees = List.of();
        final List<String> erreurs = new ArrayList<>();

        @Override
        public void afficherEntrees(List<LigneJournal> e) {
            entrees = e;
        }

        @Override
        public void afficherErreur(String m) {
            erreurs.add(m);
        }
    }

    @Test
    void leJournalAfficheLesEntreesRecentesEnPremierAvecLHeureLocale() {
        JournalAuditMemoire journal = new JournalAuditMemoire();
        journal.enregistrer(new EntreeAudit("dr.martin", "ACTION_A", "objet-1", T0));
        journal.enregistrer(new EntreeAudit("dr.martin", "ACTION_B", "objet-2", T0.plusSeconds(90)));
        FausseVueJournal vue = new FausseVueJournal();

        new JournalPresenter(vue, journal, ZoneOffset.ofHours(1)).surRafraichir();

        assertEquals(2, vue.entrees.size());
        assertEquals("ACTION_B", vue.entrees.get(0).action());
        assertEquals("04/12/2026 11:01:30", vue.entrees.get(0).horodatage());
        assertEquals("dr.martin", vue.entrees.get(1).acteur());
    }

    @Test
    void leJournalLimiteLAffichageAuxCinqCentsDernieresEntrees() {
        JournalAuditMemoire journal = new JournalAuditMemoire();
        for (int i = 0; i < 600; i++) {
            journal.enregistrer(new EntreeAudit("u", "ACTION_" + i, "o", T0.plusSeconds(i)));
        }
        FausseVueJournal vue = new FausseVueJournal();

        new JournalPresenter(vue, journal, ZoneOffset.UTC).surRafraichir();

        assertEquals(500, vue.entrees.size());
        assertEquals("ACTION_599", vue.entrees.get(0).action());
    }

    @Test
    void uneLectureDuJournalEnEchecAfficheUneErreur() {
        FausseVueJournal vue = new FausseVueJournal();
        mediflow.audit.JournalAudit enPanne = new mediflow.audit.JournalAudit() {
            @Override
            public void enregistrer(EntreeAudit entree) {
            }

            @Override
            public List<EntreeAudit> consulter() {
                throw new IllegalStateException("connexion perdue");
            }
        };

        new JournalPresenter(vue, enPanne, ZoneOffset.UTC).surRafraichir();

        assertEquals(List.of("Impossible de lire le journal : connexion perdue"), vue.erreurs);
    }

    // ---------- alertes

    @Test
    void chaqueTypeDEvenementDevientUneAlerteDeLaBonneGravite() {
        BusAlertes bus = new BusAlertes();
        List<LigneAlerte> alertes = new ArrayList<>();
        new AlertesPresenter(alertes::add, bus, Clock.fixed(T0, ZoneOffset.ofHours(1))).demarrer();

        bus.publier(new Evenement(TypeEvenement.URGENCE_VITALE, T0, Map.of("identite", "Moussa Traoré")));
        bus.publier(new Evenement(TypeEvenement.URGENCE_VITALE, T0, Map.of()));
        bus.publier(new Evenement(TypeEvenement.ALLERGIE_DETECTEE, T0, Map.of("message", "Allergie détectée")));
        bus.publier(new Evenement(TypeEvenement.PREEMPTION_EFFECTUEE, T0, Map.of("message", "Préemption faite")));
        bus.publier(new Evenement(TypeEvenement.CONFLIT_RESSOURCES, T0, Map.of("message", "Conflit")));
        bus.publier(new Evenement(TypeEvenement.ISOLEMENT_ACTIVE, T0, Map.of("message", "Isolement")));
        bus.publier(new Evenement(TypeEvenement.INTERVENTION_TERMINEE, T0, Map.of("message", "Terminée")));

        assertEquals(7, alertes.size());
        assertEquals(new LigneAlerte("CRITIQUE", "11:00", "Urgence vitale : Moussa Traoré"), alertes.get(0));
        assertEquals("Urgence vitale : patient inconnu", alertes.get(1).message());
        assertEquals("CRITIQUE", alertes.get(2).gravite());
        assertEquals("ATTENTION", alertes.get(3).gravite());
        assertEquals("ATTENTION", alertes.get(4).gravite());
        assertEquals("ATTENTION", alertes.get(5).gravite());
        assertEquals("INFO", alertes.get(6).gravite());
    }
}
