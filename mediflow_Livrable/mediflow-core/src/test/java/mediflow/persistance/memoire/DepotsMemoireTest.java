package mediflow.persistance.memoire;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.UUID;
import mediflow.audit.EntreeAudit;
import mediflow.triage.Patient;
import org.junit.jupiter.api.Test;

class DepotsMemoireTest {

    @Test
    void ondepotRetrouveUnPatientSauvegarde() {
        PatientRepositoryMemoire depot = new PatientRepositoryMemoire();
        Patient p = new Patient(UUID.randomUUID(), "Diallo", "Amina", null);

        depot.sauvegarder(p);

        assertSame(p, depot.trouverParId(p.id()).orElseThrow());
        assertEquals(1, depot.lister().size());
        assertTrue(depot.trouverParId(UUID.randomUUID()).isEmpty());
    }

    @Test
    void sauvegarderDeuxFoisLeMemePatientNeLeDupliquePas() {
        PatientRepositoryMemoire depot = new PatientRepositoryMemoire();
        Patient p = new Patient(UUID.randomUUID(), "Diallo", "Amina", null);
        depot.sauvegarder(p);
        depot.sauvegarder(p);
        assertEquals(1, depot.lister().size());
        assertThrows(NullPointerException.class, () -> depot.sauvegarder(null));
    }

    @Test
    void leJournalConserveLOrdreDesEntreesEtNeSeModifiePasDeLExterieur() {
        JournalAuditMemoire journal = new JournalAuditMemoire();
        EntreeAudit a = new EntreeAudit("u", "ACTION_A", "o", Instant.EPOCH);
        EntreeAudit b = new EntreeAudit("u", "ACTION_B", "o", Instant.EPOCH);
        journal.enregistrer(a);
        journal.enregistrer(b);

        assertEquals(java.util.List.of(a, b), journal.consulter());
        assertThrows(UnsupportedOperationException.class, () -> journal.consulter().clear());
        assertThrows(NullPointerException.class, () -> journal.enregistrer(null));
    }
}
