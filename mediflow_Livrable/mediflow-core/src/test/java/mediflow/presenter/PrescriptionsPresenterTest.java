package mediflow.presenter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import mediflow.soins.GraviteAllergie;
import mediflow.triage.Patient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PrescriptionsPresenterTest {

    private static final class FausseVue implements PrescriptionsView {
        List<Choix> patients = List.of();
        List<Choix> medicaments = List.of();
        List<String> brouillon = List.of();
        List<LignePharmacie> prescriptions = List.of();
        List<LigneStock> stock = List.of();
        final List<String> messages = new ArrayList<>();
        final List<String> erreurs = new ArrayList<>();
        final List<String> justifications = new ArrayList<>();

        @Override
        public void afficherPatients(List<Choix> p) {
            patients = p;
        }

        @Override
        public void afficherMedicaments(List<Choix> m) {
            medicaments = m;
        }

        @Override
        public void afficherBrouillon(List<String> l) {
            brouillon = l;
        }

        @Override
        public void afficherPrescriptions(List<LignePharmacie> p) {
            prescriptions = p;
        }

        @Override
        public void afficherStock(List<LigneStock> s) {
            stock = s;
        }

        @Override
        public void afficherMessage(String m) {
            messages.add(m);
        }

        @Override
        public void demanderJustification(String a) {
            justifications.add(a);
        }

        @Override
        public void afficherErreur(String m) {
            erreurs.add(m);
        }
    }

    private PresenterFixtures f;
    private FausseVue vue;
    private PrescriptionsPresenter presenter;
    private Patient karim;

    @BeforeEach
    void preparer() {
        f = new PresenterFixtures();
        vue = new FausseVue();
        presenter = new PrescriptionsPresenter(vue, f.composition.prescription(), f.patients, "dr.martin");
        karim = f.stable("Karim", "Benali");
    }

    private void ajouter(String code, String quantite) {
        presenter.surAjouterLigne(code, quantite, "1 unité 3 fois par jour", "orale", "5");
    }

    @Test
    void rafraichirAfficheLesPatientsLeCatalogueEtLeStock() {
        presenter.surRafraichir();

        assertEquals(1, vue.patients.size());
        assertEquals(8, vue.medicaments.size());
        assertEquals("Adrénaline 1 mg", vue.medicaments.get(0).libelle());
        assertEquals(8, vue.stock.size());
        assertEquals(100, vue.stock.stream().filter(s -> s.code().equals("PARA")).findFirst().orElseThrow().quantite());
        assertEquals("Paracétamol 500 mg", vue.stock.stream().filter(s -> s.code().equals("PARA"))
                .findFirst().orElseThrow().nom());
    }

    @Test
    void lOrdonnanceSeComposeLigneParLigne() {
        ajouter("PARA", "2");
        ajouter("IBU", "1");
        assertEquals(2, vue.brouillon.size());
        assertEquals("Paracétamol 500 mg × 2 : 1 unité 3 fois par jour, voie orale, 5 j", vue.brouillon.get(0));

        presenter.surRetirerDerniereLigne();
        assertEquals(1, vue.brouillon.size());
        presenter.surViderBrouillon();
        assertTrue(vue.brouillon.isEmpty());
        presenter.surRetirerDerniereLigne();
        assertTrue(vue.brouillon.isEmpty());
    }

    @Test
    void desLignesInvalidesSontRefuseesAvecUnMessageClair() {
        presenter.surAjouterLigne("", "2", "p", "orale", "5");
        presenter.surAjouterLigne("PARA", "x", "p", "orale", "5");
        presenter.surAjouterLigne("PARA", "0", "p", "orale", "5");
        presenter.surAjouterLigne("PARA", "1", " ", "orale", "5");
        presenter.surAjouterLigne("PARA", "1", "p", "orale", "abc");
        presenter.surAjouterLigne(null, "1", "p", "orale", "5");

        assertEquals(List.of("Choisissez un médicament", "Quantité : nombre entier attendu",
                "La quantité doit être strictement positive", "La posologie est obligatoire",
                "Durée (jours) : nombre entier attendu", "Choisissez un médicament"), vue.erreurs);
        assertTrue(vue.brouillon.isEmpty());
    }

    @Test
    void emettreEnregistreLOrdonnanceEtVideLeBrouillon() {
        ajouter("PARA", "2");

        presenter.surEmettre(karim.id().toString(), "");

        assertEquals(List.of("Prescription émise, en attente de validation par la pharmacie"), vue.messages);
        assertTrue(vue.brouillon.isEmpty());
        assertEquals(1, vue.prescriptions.size());
        LignePharmacie l = vue.prescriptions.get(0);
        assertEquals("Karim Benali", l.patient());
        assertEquals("dr.martin", l.medecin());
        assertEquals("Paracétamol 500 mg × 2", l.contenu());
        assertEquals("En attente de validation", l.statut());
    }

    @Test
    void emettreSansPatientOuSansLigneAfficheUneErreur() {
        presenter.surEmettre(karim.id().toString(), "");
        ajouter("PARA", "1");
        presenter.surEmettre("", "");
        presenter.surEmettre(UUID.randomUUID().toString(), "");

        assertEquals(List.of("Ajoutez au moins un médicament à l'ordonnance", "Choisissez d'abord un patient",
                "Patient introuvable"), vue.erreurs);
    }

    @Test
    void uneAllergieBloqueLaPrescription() {
        f.composition.dossier().ajouterAllergie(karim.id(), "pénicilline", GraviteAllergie.SEVERE, "dr.martin");
        ajouter("AMOX", "1");

        presenter.surEmettre(karim.id().toString(), "je force");

        assertEquals(1, vue.erreurs.size());
        assertTrue(vue.erreurs.get(0).startsWith("Prescription bloquée : Allergie à « pénicilline »"), vue.erreurs.get(0));
        assertTrue(vue.prescriptions.isEmpty());
        assertEquals(1, vue.brouillon.size(), "Le brouillon est conservé pour être corrigé");
    }

    @Test
    void uneInteractionDemandeUneJustificationPuisPasseSiElleEstDonnee() {
        ajouter("WARF", "1");
        ajouter("ASPI", "1");

        presenter.surEmettre(karim.id().toString(), "");
        assertEquals(1, vue.justifications.size());
        assertTrue(vue.justifications.get(0).contains("Interaction possible"), vue.justifications.get(0));
        assertTrue(vue.prescriptions.isEmpty());

        presenter.surEmettre(karim.id().toString(), "Surveillance INR renforcée");

        assertEquals(1, vue.prescriptions.size());
        assertEquals("Dérogation : Surveillance INR renforcée", vue.prescriptions.get(0).detail());
    }

    @Test
    void lePharmacienValideEtLeStockBaisse() {
        ajouter("PARA", "4");
        presenter.surEmettre(karim.id().toString(), "");
        String id = vue.prescriptions.get(0).id();

        presenter.surValider(id);

        assertEquals("Validée", vue.prescriptions.get(0).statut());
        assertEquals(96, vue.stock.stream().filter(s -> s.code().equals("PARA")).findFirst().orElseThrow().quantite());
        assertTrue(vue.messages.contains("Prescription validée, stock mis à jour"));
    }

    @Test
    void unStockInsuffisantEstSignaleEtLaPrescriptionResteEnAttente() {
        ajouter("WARF", "3");
        presenter.surEmettre(karim.id().toString(), "");

        presenter.surValider(vue.prescriptions.get(0).id());

        assertTrue(vue.erreurs.get(0).startsWith("Stock insuffisant"), vue.erreurs.get(0));
        assertEquals("En attente de validation", vue.prescriptions.get(0).statut());
    }

    @Test
    void refuserExigeUnMotifEtLAffiche() {
        ajouter("PARA", "1");
        presenter.surEmettre(karim.id().toString(), "");
        String id = vue.prescriptions.get(0).id();

        presenter.surRefuser(id, " ");
        assertEquals(List.of("Le motif du refus est obligatoire"), vue.erreurs);

        presenter.surRefuser(id, "Posologie à revoir");
        assertEquals("Refusée", vue.prescriptions.get(0).statut());
        assertEquals("Motif du refus : Posologie à revoir", vue.prescriptions.get(0).detail());

        presenter.surValider(id);
        assertTrue(vue.erreurs.get(1).startsWith("Prescription déjà traitée"));
        presenter.surValider("");
        presenter.surRefuser(null, "x");
        assertEquals(4, vue.erreurs.size());
        assertEquals("Sélectionnez d'abord une prescription", vue.erreurs.get(3));
    }
}
