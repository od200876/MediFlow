package mediflow.presenter;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import mediflow.application.Composition;
import mediflow.persistance.memoire.JournalAuditMemoire;
import mediflow.persistance.memoire.PatientRepositoryMemoire;
import mediflow.triage.ConstantesVitales;
import mediflow.triage.Patient;

/** Assemblage complet en mémoire, avec horloge figée, pour tester les Presenters. */
final class PresenterFixtures {

    static final Instant T0 = Instant.parse("2026-12-04T10:00:00Z");
    static final ZoneId ZONE = ZoneOffset.UTC;

    final JournalAuditMemoire journal = new JournalAuditMemoire();
    final PatientRepositoryMemoire patients = new PatientRepositoryMemoire();
    final Composition composition = new Composition(patients, journal, Clock.fixed(T0, ZONE));

    /** Patient stable (CCMU 1). */
    Patient stable(String prenom, String nom) {
        return composition.triage().enregistrer(nom, prenom, LocalDate.of(1990, 1, 1),
                new ConstantesVitales(72, 125, 98, 36.8, T0), "iao.test");
    }

    /** Patient en urgence vitale (CCMU 5). */
    Patient vital(String prenom, String nom) {
        return composition.triage().enregistrer(nom, prenom, LocalDate.of(1980, 1, 1),
                new ConstantesVitales(0, 0, 70, 35.0, T0), "iao.test");
    }
}
