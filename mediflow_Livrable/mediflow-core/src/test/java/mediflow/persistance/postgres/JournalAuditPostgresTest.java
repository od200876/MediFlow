package mediflow.persistance.postgres;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import mediflow.alertes.BusAlertes;
import mediflow.audit.EntreeAudit;
import mediflow.triage.ConstantesVitales;
import mediflow.triage.NiveauCCMU;
import mediflow.triage.Patient;
import mediflow.triage.ServiceTriage;
import mediflow.triage.StrategieCCMU;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JournalAuditPostgresTest {

    private static final Instant T0 = Instant.parse("2026-12-04T10:00:00Z");

    private JournalAuditPostgres journal;

    @BeforeEach
    void preparer() throws Exception {
        assumeTrue(BaseDeTest.disponible(), "Base mediflow_test non disponible : test ignoré");
        BaseDeTest.reinitialiser();
        journal = new JournalAuditPostgres(BaseDeTest.source());
    }

    @Test
    void lesEntreesSontRelueDansLOrdre() {
        EntreeAudit a = new EntreeAudit("dr.martin", "ACTION_A", "objet-1", T0);
        EntreeAudit b = new EntreeAudit("dr.martin", "ACTION_B", "objet-2", T0.plusSeconds(5));
        journal.enregistrer(a);
        journal.enregistrer(b);

        assertEquals(List.of(a, b), journal.consulter());
    }

    @Test
    void labaseRefuseToutEModificationOuSuppressionDuJournal() throws SQLException {
        journal.enregistrer(new EntreeAudit("dr.martin", "ACTION_A", "objet-1", T0));

        try (Connection c = BaseDeTest.source().getConnection(); Statement s = c.createStatement()) {
            assertThrows(SQLException.class, () -> s.execute("UPDATE journal_audit SET acteur = 'pirate'"));
            assertThrows(SQLException.class, () -> s.execute("DELETE FROM journal_audit"));
            assertThrows(SQLException.class, () -> s.execute("TRUNCATE journal_audit"));
        }
        assertEquals("dr.martin", journal.consulter().get(0).acteur());
    }

    @Test
    void unTriageDeBoutEnBoutLaisseSesTracesEnBase() {
        BusAlertes bus = new BusAlertes();
        PatientRepositoryPostgres depot = new PatientRepositoryPostgres(BaseDeTest.source());
        ServiceTriage service = new ServiceTriage(new StrategieCCMU(), depot, bus, journal,
                Clock.fixed(T0, ZoneOffset.UTC));
        List<String> alertes = new java.util.ArrayList<>();
        bus.abonner(mediflow.alertes.TypeEvenement.URGENCE_VITALE, e -> alertes.add(e.type().name()));

        Patient p = service.enregistrer("Traoré", "Moussa", LocalDate.of(1980, 1, 2),
                new ConstantesVitales(0, 0, 70, 35.0, T0), "iao.sara");

        assertEquals(NiveauCCMU.CCMU_5, depot.trouverParId(p.id()).orElseThrow().niveau().orElseThrow());
        assertEquals(List.of("PATIENT_ENREGISTRE", "TRIAGE_EVALUATION"),
                journal.consulter().stream().map(EntreeAudit::action).toList());
        assertEquals(List.of("URGENCE_VITALE"), alertes);
    }

    @Test
    void lesArgumentsNullsSontRefuses() {
        assertThrows(NullPointerException.class, () -> journal.enregistrer(null));
        assertThrows(NullPointerException.class, () -> new JournalAuditPostgres(null));
        assertTrue(journal.consulter().isEmpty());
    }
}
