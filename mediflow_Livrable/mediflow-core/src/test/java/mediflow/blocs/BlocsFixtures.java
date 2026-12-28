package mediflow.blocs;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import mediflow.persistance.memoire.PatientRepositoryMemoire;
import mediflow.persistance.memoire.RessourcesBlocMemoire;
import mediflow.triage.NiveauCCMU;
import mediflow.triage.Patient;

/** Données communes aux tests des blocs. */
final class BlocsFixtures {

    static final Instant T0 = Instant.parse("2026-12-04T10:00:00Z");
    static final Clock HORLOGE = Clock.fixed(T0, ZoneOffset.UTC);

    private BlocsFixtures() {
    }

    /** Deux salles, deux chirurgiens, deux anesthésistes. */
    static RessourcesBlocMemoire ressourcesStandard() {
        return new RessourcesBlocMemoire(
                List.of(new Salle("S1", "Bloc A"), new Salle("S2", "Bloc B")),
                List.of(new Chirurgien("C1", "Dr Haddad", "Viscérale"), new Chirurgien("C2", "Dr Benali", "Orthopédie")),
                List.of(new Anesthesiste("A1", "Dr Kaci"), new Anesthesiste("A2", "Dr Amrani")));
    }

    /** Une seule salle : sert à provoquer des préemptions en cascade. */
    static RessourcesBlocMemoire ressourcesUneSalle() {
        return new RessourcesBlocMemoire(
                List.of(new Salle("S1", "Bloc A")),
                List.of(new Chirurgien("C1", "Dr Haddad", "Viscérale"), new Chirurgien("C2", "Dr Benali", "Orthopédie")),
                List.of(new Anesthesiste("A1", "Dr Kaci"), new Anesthesiste("A2", "Dr Amrani")));
    }

    static Patient patient(PatientRepositoryMemoire depot, String prenom, String nom, NiveauCCMU niveau) {
        Patient p = new Patient(UUID.randomUUID(), nom, prenom, null);
        p.definirNiveau(niveau);
        depot.sauvegarder(p);
        return p;
    }
}
