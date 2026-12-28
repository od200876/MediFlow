package mediflow.logistique;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import mediflow.alertes.BusAlertes;
import mediflow.alertes.Evenement;
import mediflow.alertes.TypeEvenement;
import mediflow.audit.EntreeAudit;
import mediflow.persistance.memoire.JournalAuditMemoire;
import mediflow.persistance.memoire.LitRepositoryMemoire;
import mediflow.persistance.memoire.PatientRepositoryMemoire;
import mediflow.persistance.memoire.TacheLogistiqueRepositoryMemoire;
import mediflow.triage.Patient;
import mediflow.triage.PatientIntrouvableException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LogistiqueTest {

    private static final Instant T0 = Instant.parse("2026-12-04T10:00:00Z");
    private static final Clock HORLOGE = Clock.fixed(T0, ZoneOffset.UTC);

    private LitRepositoryMemoire lits;
    private TacheLogistiqueRepositoryMemoire taches;
    private PatientRepositoryMemoire patients;
    private JournalAuditMemoire journal;
    private BusAlertes bus;
    private List<Evenement> evenements;
    private ServiceLits serviceLits;
    private ServiceTaches serviceTaches;
    private ServiceIsolement isolement;
    private Patient amina;
    private Patient moussa;

    @BeforeEach
    void preparer() {
        lits = new LitRepositoryMemoire();
        lits.sauvegarder(new Lit("R1", "Réa 1", TypeLit.REANIMATION));
        lits.sauvegarder(new Lit("R2", "Réa 2", TypeLit.REANIMATION));
        lits.sauvegarder(new Lit("C1", "Chirurgie 1", TypeLit.CHIRURGIE));
        taches = new TacheLogistiqueRepositoryMemoire();
        patients = new PatientRepositoryMemoire();
        journal = new JournalAuditMemoire();
        bus = new BusAlertes();
        evenements = new ArrayList<>();
        bus.abonner(TypeEvenement.ISOLEMENT_ACTIVE, evenements::add);
        serviceLits = new ServiceLits(lits, taches, patients, journal, HORLOGE);
        serviceTaches = new ServiceTaches(taches, lits, journal, HORLOGE);
        isolement = new ServiceIsolement(lits, bus, journal, HORLOGE);
        amina = new Patient(UUID.randomUUID(), "Diallo", "Amina", null);
        moussa = new Patient(UUID.randomUUID(), "Traoré", "Moussa", null);
        patients.sauvegarder(amina);
        patients.sauvegarder(moussa);
    }

    private List<String> actions() {
        return journal.consulter().stream().map(EntreeAudit::action).toList();
    }

    // ---------- Lit

    @Test
    void unLitSuitLeCycleLibreOccupeADesinfecterLibre() {
        Lit lit = new Lit("L1", "Lit 1", TypeLit.CHIRURGIE);
        assertEquals(EtatLit.LIBRE, lit.etat());
        assertEquals("Libre", lit.etat().libelle());

        lit.attribuer(amina.id());
        assertEquals(EtatLit.OCCUPE, lit.etat());
        assertEquals(amina.id(), lit.patientId().orElseThrow());

        lit.liberer();
        assertEquals(EtatLit.A_DESINFECTER, lit.etat());
        assertTrue(lit.patientId().isEmpty());

        lit.marquerDesinfecte();
        assertEquals(EtatLit.LIBRE, lit.etat());
    }

    @Test
    void lesTransitionsInvalidesDUnLitSontRefusees() {
        Lit lit = new Lit("L1", "Lit 1", TypeLit.CHIRURGIE);
        assertThrows(IllegalStateException.class, lit::liberer);
        assertThrows(IllegalStateException.class, lit::marquerDesinfecte);
        lit.attribuer(amina.id());
        assertThrows(IllegalStateException.class, () -> lit.attribuer(moussa.id()));
        assertThrows(IllegalStateException.class, lit::marquerDesinfecte);
        assertThrows(NullPointerException.class, () -> new Lit("L2", "Lit 2", TypeLit.CHIRURGIE).attribuer(null));
        assertThrows(IllegalArgumentException.class, () -> new Lit(" ", "Lit", TypeLit.CHIRURGIE));
        assertThrows(NullPointerException.class, () -> new Lit("L3", "Lit 3", null));
    }

    @Test
    void lesLibellesDesEnumerationsSontEnFrancais() {
        assertEquals("Réanimation", TypeLit.REANIMATION.libelle());
        assertEquals("À désinfecter", EtatLit.A_DESINFECTER.libelle());
        assertEquals("En cours", StatutTache.EN_COURS.libelle());
    }

    // ---------- Attribution

    @Test
    void attribuerUnLitChoisitLePremierLibreDuTypeEtDemandeLeBrancardage() {
        Lit lit = serviceLits.attribuerLit(amina.id(), TypeLit.REANIMATION, false, "regul.lit");

        assertEquals("R1", lit.id());
        assertEquals(EtatLit.OCCUPE, lit.etat());
        assertEquals(1, serviceTaches.lister().size());
        TacheLogistique tache = serviceTaches.lister().get(0);
        assertEquals("Brancardage", tache.categorie());
        assertEquals(StatutTache.A_FAIRE, tache.statut());
        assertTrue(tache.libelle().contains("Réa 1"));
        assertEquals(List.of("LIT_ATTRIBUE"), actions());
    }

    @Test
    void ledeuxiemePatientReçoitLeLitSuivant() {
        serviceLits.attribuerLit(amina.id(), TypeLit.REANIMATION, false, "regul.lit");
        Lit second = serviceLits.attribuerLit(moussa.id(), TypeLit.REANIMATION, false, "regul.lit");
        assertEquals("R2", second.id());
    }

    @Test
    void sansLitLibreDuTypeUneExceptionExpliciteEstLevee() {
        AucunLitDisponibleException e = assertThrows(AucunLitDisponibleException.class,
                () -> serviceLits.attribuerLit(amina.id(), TypeLit.MEDECINE_INTERNE, false, "regul.lit"));
        assertTrue(e.getMessage().contains("Médecine interne"), e.getMessage());
    }

    @Test
    void unPatientNePeutPasOccuperDeuxLitsNiUnPatientInconnuEtreAttribue() {
        serviceLits.attribuerLit(amina.id(), TypeLit.REANIMATION, false, "regul.lit");

        assertThrows(IllegalStateException.class,
                () -> serviceLits.attribuerLit(amina.id(), TypeLit.CHIRURGIE, false, "regul.lit"));
        assertThrows(PatientIntrouvableException.class,
                () -> serviceLits.attribuerLit(UUID.randomUUID(), TypeLit.CHIRURGIE, false, "regul.lit"));
    }

    @Test
    void libererUnLitDemandeSaDesinfectionPuisLeLitRedevientLibre() {
        Lit lit = serviceLits.attribuerLit(amina.id(), TypeLit.CHIRURGIE, false, "regul.lit");

        serviceLits.liberer(lit.id(), "regul.lit");

        assertEquals(EtatLit.A_DESINFECTER, lit.etat());
        TacheLogistique desinfection = serviceTaches.lister().get(1);
        assertEquals("Désinfection", desinfection.categorie());
        assertThrows(IllegalStateException.class, () -> serviceTaches.terminer(desinfection.id(), "agent.entretien"));

        serviceTaches.prendreEnCharge(desinfection.id(), "agent.entretien");
        assertEquals(EtatLit.A_DESINFECTER, lit.etat());
        serviceTaches.terminer(desinfection.id(), "agent.entretien");

        assertEquals(EtatLit.LIBRE, lit.etat());
        assertEquals(StatutTache.TERMINEE, desinfection.statut());
        assertEquals(List.of("LIT_ATTRIBUE", "LIT_LIBERE", "TACHE_PRISE_EN_CHARGE", "TACHE_TERMINEE"), actions());
        assertThrows(IllegalArgumentException.class, () -> serviceLits.liberer("inconnu", "regul.lit"));
    }

    // ---------- Tâches

    @Test
    void uneTacheSuitLeCycleAFaireEnCoursTerminee() {
        serviceLits.attribuerLit(amina.id(), TypeLit.REANIMATION, false, "regul.lit");
        TacheLogistique brancardage = serviceTaches.lister().get(0);

        serviceTaches.prendreEnCharge(brancardage.id(), "brancardier.yacine");
        assertEquals(StatutTache.EN_COURS, brancardage.statut());
        assertThrows(IllegalStateException.class, () -> serviceTaches.prendreEnCharge(brancardage.id(), "autre"));

        serviceTaches.terminer(brancardage.id(), "brancardier.yacine");
        assertEquals(StatutTache.TERMINEE, brancardage.statut());
        assertThrows(IllegalArgumentException.class, () -> serviceTaches.terminer(UUID.randomUUID(), "x"));
    }

    @Test
    void uneInterventionTermineeCreeUneDesinfectionDeSalle() {
        Evenement fin = new Evenement(TypeEvenement.INTERVENTION_TERMINEE, T0, Map.of("salle", "Bloc A"));

        serviceTaches.surInterventionTerminee(fin);
        serviceTaches.surInterventionTerminee(new Evenement(TypeEvenement.INTERVENTION_TERMINEE, T0, Map.of()));

        assertEquals(1, serviceTaches.lister().size());
        DemandeDesinfection d = (DemandeDesinfection) serviceTaches.lister().get(0);
        assertEquals("Bloc A", d.cible());
        assertTrue(d.litId().isEmpty());
        assertEquals("TACHE_CREEE", journal.consulter().get(0).action());
        assertEquals("système", journal.consulter().get(0).acteur());

        serviceTaches.prendreEnCharge(d.id(), "agent");
        serviceTaches.terminer(d.id(), "agent");
        assertEquals(StatutTache.TERMINEE, d.statut());
    }

    // ---------- Isolement

    @Test
    void activerLIsolementDedieDesLitsLibresEtLesExclutDesAutresPatients() {
        ProtocoleIsolement p = isolement.activer(" Grippe aviaire ", 1, "hygiene.rachid");

        assertEquals("Grippe aviaire", p.pathogene());
        assertEquals(1, p.litsDedies());
        assertTrue(lits.trouverParId("R1").orElseThrow().dedieIsolement());
        assertTrue(isolement.protocoleActif().isPresent());
        assertEquals(1, evenements.size());
        assertTrue(((String) evenements.get(0).donnees().get("message")).contains("Grippe aviaire"));

        // Un patient ordinaire ne reçoit pas le lit dédié ; il reçoit le suivant.
        assertEquals("R2", serviceLits.attribuerLit(amina.id(), TypeLit.REANIMATION, false, "regul.lit").id());
        // Un patient contagieux reçoit le lit dédié.
        assertEquals("R1", serviceLits.attribuerLit(moussa.id(), TypeLit.REANIMATION, true, "regul.lit").id());
    }

    @Test
    void sansLitDedieUnPatientContagieuxNEstPasPlace() {
        assertThrows(AucunLitDisponibleException.class,
                () -> serviceLits.attribuerLit(amina.id(), TypeLit.REANIMATION, true, "regul.lit"));
    }

    @Test
    void lIsolementNeDedieQueLesLitsLibresEtPasPlusQueDemande() {
        serviceLits.attribuerLit(amina.id(), TypeLit.REANIMATION, false, "regul.lit"); // R1 occupé

        ProtocoleIsolement p = isolement.activer("Rougeole", 10, "hygiene.rachid");

        assertEquals(2, p.litsDedies(), "Seuls R2 et C1 étaient libres");
        assertFalse(lits.trouverParId("R1").orElseThrow().dedieIsolement());
    }

    @Test
    void desactiverRendLesLitsEtOnNePeutPasActiverDeuxFois() {
        isolement.activer("Rougeole", 2, "hygiene.rachid");
        assertThrows(IllegalStateException.class, () -> isolement.activer("Autre", 1, "hygiene.rachid"));

        isolement.desactiver("hygiene.rachid");

        assertTrue(isolement.protocoleActif().isEmpty());
        assertTrue(lits.lister().stream().noneMatch(Lit::dedieIsolement));
        assertThrows(IllegalStateException.class, () -> isolement.desactiver("hygiene.rachid"));
        assertEquals(List.of("ISOLEMENT_ACTIVE", "ISOLEMENT_DESACTIVE"), actions());
    }

    @Test
    void lesParametresDeLIsolementSontControles() {
        assertThrows(IllegalArgumentException.class, () -> isolement.activer(" ", 1, "x"));
        assertThrows(IllegalArgumentException.class, () -> isolement.activer("Rougeole", 0, "x"));
        for (Lit l : lits.lister()) {
            l.attribuer(UUID.randomUUID());
        }
        assertThrows(AucunLitDisponibleException.class, () -> isolement.activer("Rougeole", 1, "x"));
        assertTrue(isolement.protocoleActif().isEmpty());
    }
}
