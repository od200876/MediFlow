package mediflow.soins;

import static mediflow.soins.SoinsFixtures.AMOXICILLINE;
import static mediflow.soins.SoinsFixtures.ASPIRINE;
import static mediflow.soins.SoinsFixtures.PARACETAMOL;
import static mediflow.soins.SoinsFixtures.WARFARINE;
import static mediflow.soins.SoinsFixtures.ligne;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;
import mediflow.triage.Patient;
import org.junit.jupiter.api.Test;

class VerificateursTest {

    private static Patient patient(String... allergies) {
        Patient p = new Patient(UUID.randomUUID(), "Meziane", "Lina", null);
        for (String a : allergies) {
            p.ajouterAllergie(new Allergie(a, GraviteAllergie.SEVERE));
        }
        return p;
    }

    @Test
    void sansAllergieAucuneAlerte() {
        assertTrue(new VerificateurAllergies().verifier(patient(), List.of(ligne(AMOXICILLINE, 1))).isEmpty());
    }

    @Test
    void uneAllergieALaFamilleBloqueLeMedicamentQuiLaContient() {
        List<AlerteMedicale> alertes =
                new VerificateurAllergies().verifier(patient("Pénicilline"), List.of(ligne(AMOXICILLINE, 1)));

        assertEquals(1, alertes.size());
        assertEquals(NiveauAlerte.BLOQUANTE, alertes.get(0).niveau());
        assertTrue(alertes.get(0).message().contains("Amoxicilline 1 g"), alertes.get(0).message());
    }

    @Test
    void laComparaisonIgnoreLaCasseEtLesAccents() {
        assertEquals(1, new VerificateurAllergies()
                .verifier(patient("PENICILLINE"), List.of(ligne(AMOXICILLINE, 1))).size());
        assertEquals(1, new VerificateurAllergies()
                .verifier(patient("paracetamol"), List.of(ligne(PARACETAMOL, 1))).size());
    }

    @Test
    void lesAllergiesSansRapportNeBloquentPas() {
        assertTrue(new VerificateurAllergies().verifier(patient("latex"), List.of(ligne(PARACETAMOL, 1))).isEmpty());
    }

    @Test
    void deuxAllergiesCorrespondantAuMemeMedicamentDonnentDeuxAlertes() {
        List<AlerteMedicale> alertes = new VerificateurAllergies()
                .verifier(patient("pénicilline", "amoxicilline"), List.of(ligne(AMOXICILLINE, 1)));
        assertEquals(2, alertes.size());
    }

    @Test
    void uneInteractionConnueDonneUnAvertissement() {
        VerificateurInteractions v = new VerificateurInteractions(List.of(List.of("warfarine", "aspirine")));

        List<AlerteMedicale> alertes = v.verifier(patient(), List.of(ligne(WARFARINE, 1), ligne(ASPIRINE, 1)));

        assertEquals(1, alertes.size());
        assertEquals(NiveauAlerte.AVERTISSEMENT, alertes.get(0).niveau());
        assertTrue(alertes.get(0).message().contains("warfarine"));
    }

    @Test
    void uneSeuleSubstanceDeLaPaireNeDeclenchePasLAvertissement() {
        VerificateurInteractions v = new VerificateurInteractions(List.of(List.of("warfarine", "aspirine")));
        assertTrue(v.verifier(patient(), List.of(ligne(WARFARINE, 1), ligne(PARACETAMOL, 1))).isEmpty());
    }

    @Test
    void leVerificateurCompositeRegroupeToutesLesAlertes() {
        List<AlerteMedicale> alertes = SoinsFixtures.verificateur().verifier(patient("pénicilline"),
                List.of(ligne(AMOXICILLINE, 1), ligne(WARFARINE, 1), ligne(ASPIRINE, 1)));

        assertEquals(2, alertes.size());
        assertEquals(NiveauAlerte.BLOQUANTE, alertes.get(0).niveau());
        assertEquals(NiveauAlerte.AVERTISSEMENT, alertes.get(1).niveau());
    }
}
