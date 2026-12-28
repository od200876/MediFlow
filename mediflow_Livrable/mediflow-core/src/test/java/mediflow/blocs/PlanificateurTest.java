package mediflow.blocs;

import static mediflow.blocs.BlocsFixtures.T0;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class PlanificateurTest {

    private final Planificateur planificateur = new Planificateur(BlocsFixtures.ressourcesStandard());

    private static Reservation reservation(String salle, String chirurgien, String anesthesiste, int debutMin, int finMin) {
        return new Reservation(salle, chirurgien, anesthesiste,
                new Creneau(T0.plusSeconds(debutMin * 60L), T0.plusSeconds(finMin * 60L)));
    }

    @Test
    void sansReservationLePremierCreneauEstImmediatEtUtiliseLesPremieresRessources() {
        Reservation r = planificateur.trouverCreneau(Duration.ofMinutes(60), T0, List.of()).orElseThrow();

        assertEquals(T0, r.creneau().debut());
        assertEquals(T0.plusSeconds(3600), r.creneau().fin());
        assertEquals("S1", r.salleId());
        assertEquals("C1", r.chirurgienId());
        assertEquals("A1", r.anesthesisteId());
    }

    @Test
    void lesRessourcesDejaPriseSontEvitees() {
        List<Reservation> occupees = List.of(reservation("S1", "C1", "A1", 0, 60));

        Reservation r = planificateur.trouverCreneau(Duration.ofMinutes(30), T0, occupees).orElseThrow();

        assertEquals(T0, r.creneau().debut());
        assertEquals("S2", r.salleId());
        assertEquals("C2", r.chirurgienId());
        assertEquals("A2", r.anesthesisteId());
    }

    @Test
    void siToutEstPrisLeCreneauEstDecaleJusquALaPremiereLiberation() {
        List<Reservation> occupees = List.of(
                reservation("S1", "C1", "A1", 0, 60),
                reservation("S2", "C2", "A2", 0, 45));

        Reservation r = planificateur.trouverCreneau(Duration.ofMinutes(30), T0, occupees).orElseThrow();

        assertEquals(T0.plusSeconds(45 * 60L), r.creneau().debut());
        assertEquals("S2", r.salleId());
    }

    @Test
    void uneSalleLibreNeSuffitPasSiLePersonnelEstOccupe() {
        // Deux salles mais un seul chirurgien et un seul anesthésiste.
        Planificateur reduit = new Planificateur(new mediflow.persistance.memoire.RessourcesBlocMemoire(
                List.of(new Salle("S1", "Bloc A"), new Salle("S2", "Bloc B")),
                List.of(new Chirurgien("C1", "Dr Haddad", "Viscérale")),
                List.of(new Anesthesiste("A1", "Dr Kaci"))));
        List<Reservation> occupees = List.of(reservation("S1", "C1", "A1", 0, 60));

        Reservation r = reduit.trouverCreneau(Duration.ofMinutes(30), T0, occupees).orElseThrow();

        assertEquals(T0.plusSeconds(3600), r.creneau().debut());
    }

    @Test
    void laRechercheBorneeNeTrouveRienSiToutEstOccupeDansLaFenetre() {
        List<Reservation> occupees = List.of(
                reservation("S1", "C1", "A1", 0, 60),
                reservation("S2", "C2", "A2", 0, 60));

        Optional<Reservation> r = planificateur.trouverReservation(Duration.ofMinutes(30), T0,
                T0.plusSeconds(15 * 60L), Duration.ofMinutes(5), occupees);

        assertTrue(r.isEmpty());
    }

    @Test
    void detecterLesConflitsNommeLaSalleLeChirurgienEtLAnesthesiste() {
        List<Reservation> occupees = List.of(reservation("S1", "C1", "A1", 0, 60));
        Reservation candidate = reservation("S1", "C1", "A1", 30, 90);

        List<String> conflits = planificateur.detecterConflits(candidate, occupees);

        assertEquals(3, conflits.size());
        assertTrue(conflits.get(0).contains("Bloc A"));
        assertTrue(conflits.get(1).contains("Dr Haddad"));
        assertTrue(conflits.get(2).contains("Dr Kaci"));
    }

    @Test
    void desCreneauxQuiSeTouchentNeSontPasEnConflit() {
        List<Reservation> occupees = List.of(reservation("S1", "C1", "A1", 0, 60));
        assertTrue(planificateur.detecterConflits(reservation("S1", "C1", "A1", 60, 120), occupees).isEmpty());
    }

    @Test
    void conflitsEntreDetecteLesChevauchementsDansUnEnsemble() {
        List<Reservation> ok = List.of(reservation("S1", "C1", "A1", 0, 60), reservation("S2", "C2", "A2", 0, 60));
        List<Reservation> ko = List.of(reservation("S1", "C1", "A1", 0, 60), reservation("S2", "C1", "A2", 30, 90));

        assertTrue(planificateur.conflitsEntre(ok).isEmpty());
        assertEquals(1, planificateur.conflitsEntre(ko).size());
    }

    @Test
    void lesNomsInconnusSontRemplacesParLIdentifiant() {
        assertEquals("S9", planificateur.nomSalle("S9"));
        assertEquals("C9", planificateur.nomChirurgien("C9"));
        assertEquals("A9", planificateur.nomAnesthesiste("A9"));
        assertEquals("Bloc B", planificateur.nomSalle("S2"));
    }
}
