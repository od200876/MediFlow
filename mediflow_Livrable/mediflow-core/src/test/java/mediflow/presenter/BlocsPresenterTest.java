package mediflow.presenter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import mediflow.triage.Patient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BlocsPresenterTest {

    private static final class FausseVue implements BlocsView {
        List<Choix> patients = List.of();
        List<LigneIntervention> planning = List.of();
        final List<String> messages = new ArrayList<>();
        final List<String> erreurs = new ArrayList<>();

        @Override
        public void afficherPatients(List<Choix> p) {
            patients = p;
        }

        @Override
        public void afficherPlanning(List<LigneIntervention> l) {
            planning = l;
        }

        @Override
        public void afficherMessage(String m) {
            messages.add(m);
        }

        @Override
        public void afficherErreur(String m) {
            erreurs.add(m);
        }
    }

    private PresenterFixtures f;
    private FausseVue vue;
    private BlocsPresenter presenter;

    @BeforeEach
    void preparer() {
        f = new PresenterFixtures();
        vue = new FausseVue();
        presenter = new BlocsPresenter(vue, f.composition.blocs(), f.patients, f.composition.bus(), "regul.sara",
                PresenterFixtures.ZONE);
        presenter.demarrer();
    }

    @Test
    void rafraichirListeLesPatientsAvecLeurGraviteEtLePlanning() {
        f.stable("Karim", "Benali");
        f.patients.sauvegarder(new Patient(UUID.randomUUID(), "Inconnu", "Sans niveau", null));

        presenter.surRafraichir();

        assertEquals(2, vue.patients.size());
        assertEquals("Karim Benali (CCMU 1)", vue.patients.get(0).libelle());
        assertEquals("Sans niveau Inconnu", vue.patients.get(1).libelle());
        assertTrue(vue.planning.isEmpty());
    }

    @Test
    void demanderUneInterventionLaPlanifieEtAfficheLeCreneau() {
        Patient p = f.stable("Karim", "Benali");

        presenter.surDemander(p.id().toString(), "Appendicectomie", "60");

        assertEquals(List.of("Intervention planifiée : 04/12 10:00 – 11:00"), vue.messages);
        assertEquals(1, vue.planning.size());
        LigneIntervention l = vue.planning.get(0);
        assertEquals("Karim Benali", l.patient());
        assertEquals("Appendicectomie", l.acte());
        assertEquals("CCMU 1", l.urgence());
        assertEquals("Planifiée", l.etat());
        assertEquals("Bloc A", l.salle());
        assertEquals("Dr Haddad", l.chirurgien());
        assertEquals("Dr Kaci", l.anesthesiste());
        assertEquals("04/12 10:00 – 11:00", l.horaire());
    }

    @Test
    void desSaisiesInvalidesAfficheUneErreurSansCreerDIntervention() {
        Patient p = f.stable("Karim", "Benali");

        presenter.surDemander("", "Acte", "60");
        presenter.surDemander(p.id().toString(), "Acte", "abc");
        presenter.surDemander(p.id().toString(), "Acte", "0");
        presenter.surDemander(p.id().toString(), "Acte", "9999");
        presenter.surDemander(p.id().toString(), " ", "30");
        presenter.surDemander(UUID.randomUUID().toString(), "Acte", "30");

        assertEquals(List.of("Choisissez d'abord un patient", "Durée (minutes) : nombre entier attendu",
                "La durée doit être comprise entre 1 et 720 minutes", "La durée doit être comprise entre 1 et 720 minutes",
                "Le type d'acte est obligatoire", "Patient introuvable"), vue.erreurs);
        assertTrue(vue.planning.isEmpty());
    }

    @Test
    void uneUrgenceVitaleDeclencheLaPreemptionEtLePresenterEnEstPrevenu() {
        Patient karim = f.stable("Karim", "Benali");
        Patient lina = f.stable("Lina", "Meziane");
        Patient moussa = f.vital("Moussa", "Traoré");
        presenter.surDemander(karim.id().toString(), "Appendicectomie", "60");
        presenter.surDemander(lina.id().toString(), "Fracture", "45");
        vue.messages.clear();

        presenter.surDemander(moussa.id().toString(), "Laparotomie", "90");

        assertTrue(vue.messages.stream().anyMatch(m -> m.startsWith("Préemption :")), vue.messages.toString());
        assertEquals(3, vue.planning.size());
        assertTrue(vue.planning.stream().allMatch(l -> l.etat().equals("Planifiée")));
        assertEquals("CCMU 5", vue.planning.stream().filter(l -> l.patient().equals("Moussa Traoré"))
                .findFirst().orElseThrow().urgence());
    }

    @Test
    void unConflitDeRessourcesAfficheUneErreur() {
        presenter.surDemander(f.vital("Un", "Test").id().toString(), "Acte", "60");
        presenter.surDemander(f.vital("Deux", "Test").id().toString(), "Acte", "60");

        presenter.surDemander(f.vital("Trois", "Test").id().toString(), "Acte", "60");

        assertTrue(vue.erreurs.stream().anyMatch(m -> m.startsWith("Aucune intervention préemptable")), vue.erreurs.toString());
        assertTrue(vue.messages.contains("Demande enregistrée, en attente d'un créneau disponible"));
    }

    @Test
    void leCycleDeVieSeConduitDepuisLePlanning() {
        Patient p = f.stable("Karim", "Benali");
        presenter.surDemander(p.id().toString(), "Appendicectomie", "60");
        String id = vue.planning.get(0).id();

        presenter.surDemarrer(id);
        assertEquals("En cours", vue.planning.get(0).etat());
        presenter.surTerminer(id);
        assertEquals("Terminée", vue.planning.get(0).etat());

        assertTrue(vue.messages.contains("Intervention démarrée"));
        assertTrue(vue.messages.contains("Intervention terminée : la désinfection de la salle est demandée"));
        assertTrue(f.composition.taches().lister().stream().anyMatch(t -> t.categorie().equals("Désinfection")));
    }

    @Test
    void annulerEtReplanifierSontPrisEnCharge() {
        Patient p = f.stable("Karim", "Benali");
        presenter.surDemander(p.id().toString(), "Appendicectomie", "60");
        String id = vue.planning.get(0).id();

        presenter.surReplanifier(id);
        assertEquals(1, vue.erreurs.size(), "Une intervention déjà planifiée ne se replanifie pas");

        presenter.surAnnuler(id);
        assertEquals("Annulée", vue.planning.get(0).etat());
        assertTrue(vue.messages.contains("Intervention annulée"));
    }

    @Test
    void sansSelectionOuAvecUneActionInterditeUneErreurExpliciteEstAffichee() {
        presenter.surDemarrer("");
        presenter.surTerminer(null);
        presenter.surAnnuler("pas-un-uuid");
        presenter.surReplanifier("");
        presenter.surDemarrer(UUID.randomUUID().toString());

        assertEquals(4, vue.erreurs.stream()
                .filter(m -> m.equals("Sélectionnez d'abord une intervention dans le planning")).count());
        assertTrue(vue.erreurs.get(4).startsWith("Intervention introuvable"));
    }
}
