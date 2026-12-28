package mediflow.soins;

import static mediflow.soins.SoinsFixtures.AMOXICILLINE;
import static mediflow.soins.SoinsFixtures.HORLOGE;
import static mediflow.soins.SoinsFixtures.PARACETAMOL;
import static mediflow.soins.SoinsFixtures.ligne;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ModeleSoinsTest {

    private static Prescription prescription() {
        return new Prescription(UUID.randomUUID(), UUID.randomUUID(), "dr.martin", List.of(ligne(PARACETAMOL, 2)),
                null, HORLOGE.instant());
    }

    @Test
    void unMedicamentExigeCodeNomEtSubstances() {
        assertThrows(IllegalArgumentException.class, () -> new Medicament(" ", "Nom", List.of("x")));
        assertThrows(IllegalArgumentException.class, () -> new Medicament("C", null, List.of("x")));
        assertThrows(IllegalArgumentException.class, () -> new Medicament("C", "Nom", List.of()));
        assertThrows(IllegalArgumentException.class, () -> new Medicament("C", "Nom", null));
    }

    @Test
    void uneLigneDePrescriptionExigeDesValeursValides() {
        assertThrows(NullPointerException.class, () -> new LignePrescription(null, 1, "p", "v", 1));
        assertThrows(IllegalArgumentException.class, () -> new LignePrescription(PARACETAMOL, 0, "p", "v", 1));
        assertThrows(IllegalArgumentException.class, () -> new LignePrescription(PARACETAMOL, 1, " ", "v", 1));
        assertThrows(IllegalArgumentException.class, () -> new LignePrescription(PARACETAMOL, 1, "p", null, 1));
        assertThrows(IllegalArgumentException.class, () -> new LignePrescription(PARACETAMOL, 1, "p", "v", 0));
        assertEquals("orale", new LignePrescription(PARACETAMOL, 1, "p", " orale ", 1).voie());
    }

    @Test
    void leCatalogueEstTrieParNomEtRetrouveParCode() {
        CatalogueMedicaments c = SoinsFixtures.catalogue();

        assertEquals("Amoxicilline 1 g", c.tous().get(0).nom());
        assertEquals(AMOXICILLINE, c.parCode("AMOX").orElseThrow());
        assertTrue(c.parCode("INCONNU").isEmpty());
    }

    @Test
    void uneNouvellePrescriptionEstEnAttenteDeValidation() {
        Prescription p = prescription();

        assertEquals(StatutPrescription.EN_ATTENTE_VALIDATION, p.statut());
        assertEquals("En attente de validation", p.statut().libelle());
        assertTrue(p.traiteePar().isEmpty());
        assertTrue(p.justification().isEmpty());
    }

    @Test
    void unePrescriptionValideeNeChangePlus() {
        Prescription p = prescription();

        p.valider("pharma.nadia");

        assertEquals(StatutPrescription.VALIDEE, p.statut());
        assertEquals("pharma.nadia", p.traiteePar().orElseThrow());
        assertThrows(IllegalStateException.class, () -> p.valider("autre"));
        assertThrows(IllegalStateException.class, () -> p.refuser("autre", "motif"));
    }

    @Test
    void refuserExigeUnMotifEtFigeLaPrescription() {
        Prescription p = prescription();
        assertThrows(IllegalArgumentException.class, () -> p.refuser("pharma.nadia", " "));
        assertEquals(StatutPrescription.EN_ATTENTE_VALIDATION, p.statut());

        p.refuser("pharma.nadia", " Stock épuisé ");

        assertEquals(StatutPrescription.REFUSEE, p.statut());
        assertEquals("Stock épuisé", p.motifRefus().orElseThrow());
        assertThrows(IllegalStateException.class, () -> p.valider("pharma.nadia"));
    }

    @Test
    void uneJustificationVideEstIgnoree() {
        Prescription p = new Prescription(UUID.randomUUID(), UUID.randomUUID(), "dr.martin",
                List.of(ligne(PARACETAMOL, 1)), "  ", HORLOGE.instant());
        assertTrue(p.justification().isEmpty());
        Prescription q = new Prescription(UUID.randomUUID(), UUID.randomUUID(), "dr.martin",
                List.of(ligne(PARACETAMOL, 1)), " urgence ", HORLOGE.instant());
        assertEquals("urgence", q.justification().orElseThrow());
    }

    @Test
    void unePrescriptionExigeMedecinEtAuMoinsUneLigne() {
        UUID id = UUID.randomUUID();
        assertThrows(IllegalArgumentException.class,
                () -> new Prescription(id, id, " ", List.of(ligne(PARACETAMOL, 1)), null, HORLOGE.instant()));
        assertThrows(IllegalArgumentException.class,
                () -> new Prescription(id, id, "dr", List.of(), null, HORLOGE.instant()));
        assertThrows(IllegalArgumentException.class,
                () -> new Prescription(id, id, "dr", null, null, HORLOGE.instant()));
    }
}
