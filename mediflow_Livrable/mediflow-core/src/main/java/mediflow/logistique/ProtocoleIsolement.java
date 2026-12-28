package mediflow.logistique;

import java.time.Instant;

/** Protocole d'isolement épidémique actif (US23) : des lits sont dédiés aux patients contagieux. */
public record ProtocoleIsolement(String pathogene, Instant activeLe, int litsDedies) {
}
