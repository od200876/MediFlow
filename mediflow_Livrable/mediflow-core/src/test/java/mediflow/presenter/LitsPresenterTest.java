package mediflow.presenter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import mediflow.triage.Patient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LitsPresenterTest {

    private static final class FausseVue implements LitsView {
        List<Choix> patients = List.of();
        List<Choix> types = List.of();
        List<LigneLit> lits = List.of();
        List<LigneTache> taches = List.of();
        String isolement = "";
        final List<String> messages = new ArrayList<>();
        final List<String> erreurs = new ArrayList<>();

        @Override
        public void afficherPatients(List<Choix> p) {
            patients = p;
        }

        @Override
        public void afficherTypes(List<Choix> t) {
            types = t;
        }

        @Override
        public void afficherLits(List<LigneLit> l) {
            lits = l;
        }

        @Override
        public void afficherTaches(List<LigneTache> t) {
            taches = t;
        }

        @Override
        public void afficherIsolement(String s) {
            isolement = s;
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
    private LitsPresenter presenter;
    private Patient amina;

    @BeforeEach
    void preparer() {
        f = new PresenterFixtures();
        vue = new FausseVue();
        presenter = new LitsPresenter(vue, f.composition.lits(), f.composition.taches(), f.composition.isolement(),
                f.patients, "regul.lit");
        amina = f.stable("Amina", "Diallo");
    }

    private LigneLit lit(String id) {
        return vue.lits.stream().filter(l -> l.id().equals(id)).findFirst().orElseThrow();
    }

    @Test
    void rafraichirAfficheLesLitsLesTypesEtLEtatDeLIsolement() {
        presenter.surRafraichir();

        assertEquals(8, vue.lits.size());
        assertEquals(3, vue.types.size());
        assertEquals("Réanimation", vue.types.get(0).libelle());
        assertEquals("REANIMATION", vue.types.get(0).valeur());
        assertEquals("Libre", lit("R1").etat());
        assertEquals("Aucun protocole d'isolement actif", vue.isolement);
        assertTrue(vue.taches.isEmpty());
    }

    @Test
    void attribuerUnLitAfficheLePatientEtCreeLeBrancardage() {
        presenter.surAttribuer(amina.id().toString(), "REANIMATION", false);

        assertEquals("Occupé", lit("R1").etat());
        assertEquals("Amina Diallo", lit("R1").patient());
        assertEquals(1, vue.taches.size());
        assertEquals("Brancardage", vue.taches.get(0).categorie());
        assertEquals("À faire", vue.taches.get(0).statut());
        assertEquals(List.of("Lit attribué : Réa 1. Une demande de brancardage a été créée."), vue.messages);
    }

    @Test
    void libererUnLitDemandeLaDesinfectionPuisLeLitRedevientLibre() {
        presenter.surAttribuer(amina.id().toString(), "CHIRURGIE", false);
        presenter.surLiberer("C1");

        assertEquals("À désinfecter", lit("C1").etat());
        LigneTache desinfection = vue.taches.get(1);
        assertEquals("Désinfection", desinfection.categorie());

        presenter.surPrendreEnCharge(desinfection.id());
        assertEquals("En cours", vue.taches.get(1).statut());
        presenter.surTerminerTache(desinfection.id());

        assertEquals("Terminée", vue.taches.get(1).statut());
        assertEquals("Libre", lit("C1").etat());
    }

    @Test
    void lesSaisiesInvalidesEtLesImpossibilitesAfficheUneErreur() {
        presenter.surAttribuer("", "REANIMATION", false);
        presenter.surAttribuer(amina.id().toString(), "", false);
        presenter.surAttribuer(amina.id().toString(), "SPATIAL", false);
        presenter.surAttribuer(UUID.randomUUID().toString(), "REANIMATION", false);
        presenter.surAttribuer(amina.id().toString(), "REANIMATION", true);
        presenter.surLiberer(" ");
        presenter.surLiberer("R1");
        presenter.surPrendreEnCharge("");
        presenter.surTerminerTache(null);

        assertEquals(List.of("Choisissez d'abord un patient", "Choisissez un type de lit", "Choisissez un type de lit",
                "Patient introuvable", "Aucun lit d'isolement libre en Réanimation", "Sélectionnez d'abord un lit",
                "Le lit « Réa 1 » n'est pas occupé (Libre)", "Sélectionnez d'abord une tâche",
                "Sélectionnez d'abord une tâche"), vue.erreurs);
    }

    @Test
    void leProtocoleDIsolementDedieDesLitsEtSeDesactive() {
        presenter.surActiverIsolement("Rougeole", "2");

        assertEquals("Protocole actif : Rougeole (2 lit(s) dédié(s))", vue.isolement);
        assertEquals("Dédié isolement", lit("R1").isolement());
        assertEquals("Dédié isolement", lit("R2").isolement());
        assertEquals(List.of("Protocole activé : 2 lit(s) dédié(s) à l'isolement"), vue.messages);

        presenter.surAttribuer(amina.id().toString(), "REANIMATION", true);
        assertEquals("Amina Diallo", lit("R1").patient());

        presenter.surDesactiverIsolement();
        assertEquals("Aucun protocole d'isolement actif", vue.isolement);
        assertEquals("", lit("R2").isolement());
    }

    @Test
    void lIsolementAfficheDesErreursClaires() {
        presenter.surActiverIsolement("", "2");
        presenter.surActiverIsolement("Rougeole", "beaucoup");
        presenter.surActiverIsolement("Rougeole", "0");
        presenter.surDesactiverIsolement();

        assertEquals(List.of("Le pathogène est obligatoire", "Nombre de lits : nombre entier attendu",
                "Le nombre de lits doit être strictement positif", "Aucun protocole d'isolement n'est actif"),
                vue.erreurs);
    }
}
