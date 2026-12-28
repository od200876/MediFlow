package mediflow.blocs;

import static mediflow.blocs.BlocsFixtures.T0;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import mediflow.triage.NiveauCCMU;
import org.junit.jupiter.api.Test;

class InterventionChirurgicaleTest {

    private static InterventionChirurgicale intervention(NiveauCCMU urgence, int minutesApresT0) {
        return new InterventionChirurgicale(UUID.randomUUID(), UUID.randomUUID(), "Appendicectomie",
                Duration.ofMinutes(60), urgence, T0.plusSeconds(minutesApresT0 * 60L));
    }

    private static Reservation reservation(int minutes) {
        return new Reservation("S1", "C1", "A1", new Creneau(T0, T0.plusSeconds(minutes * 60L)));
    }

    @Test
    void uneInterventionNeuveEstDemandeeEtSansReservation() {
        InterventionChirurgicale i = intervention(NiveauCCMU.CCMU_2, 0);

        assertSame(EtatDemandee.INSTANCE, i.etat());
        assertTrue(i.reservation().isEmpty());
        assertFalse(i.estActive());
        assertTrue(i.etat().enAttenteDePlanification());
    }

    @Test
    void leCycleDeVieCompletEstAutorise() {
        InterventionChirurgicale i = intervention(NiveauCCMU.CCMU_2, 0);

        i.planifier(reservation(60));
        assertEquals("Planifiée", i.etat().nom());
        assertTrue(i.estActive());

        i.demarrer();
        assertEquals("En cours", i.etat().nom());
        assertTrue(i.estActive());

        i.terminer();
        assertEquals("Terminée", i.etat().nom());
        assertFalse(i.estActive());

        i.cloturer();
        assertEquals("Clôturée", i.etat().nom());
    }

    @Test
    void preempterLibereLesRessourcesEtPermetDeReplanifier() {
        InterventionChirurgicale i = intervention(NiveauCCMU.CCMU_1, 0);
        i.planifier(reservation(60));

        i.preempter();

        assertEquals("Préemptée", i.etat().nom());
        assertTrue(i.reservation().isEmpty());
        assertFalse(i.estActive());
        assertTrue(i.etat().enAttenteDePlanification());

        i.planifier(reservation(60));
        assertEquals("Planifiée", i.etat().nom());
    }

    @Test
    void uneInterventionEnCoursNEstPasPreemptable() {
        InterventionChirurgicale i = intervention(NiveauCCMU.CCMU_1, 0);
        i.planifier(reservation(60));
        assertTrue(i.etat().preemptable());

        i.demarrer();

        assertFalse(i.etat().preemptable());
        assertThrows(TransitionInterditeException.class, i::preempter);
        assertEquals("En cours", i.etat().nom());
    }

    @Test
    void annulerEstPossibleAvantLeDemarrageSeulement() {
        InterventionChirurgicale demandee = intervention(NiveauCCMU.CCMU_1, 0);
        demandee.annuler();
        assertEquals("Annulée", demandee.etat().nom());

        InterventionChirurgicale planifiee = intervention(NiveauCCMU.CCMU_1, 0);
        planifiee.planifier(reservation(60));
        planifiee.annuler();
        assertEquals("Annulée", planifiee.etat().nom());

        InterventionChirurgicale enCours = intervention(NiveauCCMU.CCMU_1, 0);
        enCours.planifier(reservation(60));
        enCours.demarrer();
        assertThrows(TransitionInterditeException.class, enCours::annuler);
    }

    @Test
    void lesTransitionsInterditesLeventUneExceptionExplicite() {
        InterventionChirurgicale i = intervention(NiveauCCMU.CCMU_1, 0);

        TransitionInterditeException e = assertThrows(TransitionInterditeException.class, i::demarrer);
        assertEquals("Action impossible : « démarrer » depuis l'état « Demandée »", e.getMessage());
        assertThrows(TransitionInterditeException.class, i::terminer);
        assertThrows(TransitionInterditeException.class, i::cloturer);
        assertThrows(TransitionInterditeException.class, i::preempter);

        i.annuler();
        assertThrows(TransitionInterditeException.class, () -> i.planifier(reservation(60)));
        assertThrows(TransitionInterditeException.class, i::annuler);
        assertInstanceOf(IllegalStateException.class, e);
    }

    @Test
    void uneTransitionRefuseeNeModifiePasLIntervention() {
        InterventionChirurgicale i = intervention(NiveauCCMU.CCMU_1, 0);
        i.annuler();

        assertThrows(TransitionInterditeException.class, () -> i.planifier(reservation(60)));

        assertEquals("Annulée", i.etat().nom());
        assertTrue(i.reservation().isEmpty());
    }

    @Test
    void lesEtatsTerminauxNAutorisentAucuneAction() {
        InterventionChirurgicale cloturee = intervention(NiveauCCMU.CCMU_1, 0);
        cloturee.planifier(reservation(60));
        cloturee.demarrer();
        cloturee.terminer();
        cloturee.cloturer();
        assertThrows(TransitionInterditeException.class, cloturee::annuler);
        assertThrows(TransitionInterditeException.class, cloturee::terminer);
        assertFalse(cloturee.etat().occupeLesRessources());
    }

    @Test
    void leCreneauReserveNePeutPasEtrePlusCourtQueLIntervention() {
        InterventionChirurgicale i = intervention(NiveauCCMU.CCMU_1, 0);
        assertThrows(IllegalArgumentException.class, () -> i.planifier(reservation(30)));
        assertSame(EtatDemandee.INSTANCE, i.etat());
        assertThrows(NullPointerException.class, () -> i.planifier(null));
    }

    @Test
    void lesParametresInvalidesSontRefuses() {
        UUID id = UUID.randomUUID();
        assertThrows(IllegalArgumentException.class,
                () -> new InterventionChirurgicale(id, id, " ", Duration.ofMinutes(5), NiveauCCMU.CCMU_1, T0));
        assertThrows(IllegalArgumentException.class,
                () -> new InterventionChirurgicale(id, id, "Acte", Duration.ZERO, NiveauCCMU.CCMU_1, T0));
        assertThrows(IllegalArgumentException.class,
                () -> new InterventionChirurgicale(id, id, "Acte", Duration.ofMinutes(-5), NiveauCCMU.CCMU_1, T0));
        assertThrows(NullPointerException.class,
                () -> new InterventionChirurgicale(id, id, "Acte", null, NiveauCCMU.CCMU_1, T0));
        assertThrows(NullPointerException.class,
                () -> new InterventionChirurgicale(null, id, "Acte", Duration.ofMinutes(5), NiveauCCMU.CCMU_1, T0));
    }

    @Test
    void lOrdreDePrioriteMetLesPlusUrgentesEnPremierPuisLesPlusAnciennes() {
        InterventionChirurgicale basseAncienne = intervention(NiveauCCMU.CCMU_1, 0);
        InterventionChirurgicale basseRecente = intervention(NiveauCCMU.CCMU_1, 10);
        InterventionChirurgicale haute = intervention(NiveauCCMU.CCMU_4, 20);
        List<InterventionChirurgicale> liste = new ArrayList<>(List.of(basseRecente, haute, basseAncienne));

        liste.sort(InterventionChirurgicale.PAR_PRIORITE);

        assertEquals(List.of(haute, basseAncienne, basseRecente), liste);
    }
}
