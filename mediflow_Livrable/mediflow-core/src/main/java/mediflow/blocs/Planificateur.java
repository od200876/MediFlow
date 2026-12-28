package mediflow.blocs;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

/**
 * Recherche de créneaux et détection de conflits.
 * Règles : une salle, un chirurgien et un anesthésiste ne peuvent pas être réservés deux fois sur des créneaux qui se chevauchent.
 */
public class Planificateur {

    public static final Duration PAS_STANDARD = Duration.ofMinutes(15);
    public static final Duration HORIZON = Duration.ofDays(7);

    private final RessourcesBloc ressources;

    public Planificateur(RessourcesBloc ressources) {
        this.ressources = Objects.requireNonNull(ressources, "ressources");
    }

    /** Premier créneau libre dont le début est dans [premierDebut, dernierDebut], testé de {@code pas} en {@code pas}. */
    public Optional<Reservation> trouverReservation(Duration duree, Instant premierDebut, Instant dernierDebut,
                                                    Duration pas, Collection<Reservation> occupees) {
        for (Instant debut = premierDebut; !debut.isAfter(dernierDebut); debut = debut.plus(pas)) {
            Creneau creneau = new Creneau(debut, debut.plus(duree));
            Optional<String> salle = premierLibre(ressources.salles().stream().map(Salle::id).toList(),
                    occupees, creneau, Reservation::salleId);
            Optional<String> chirurgien = premierLibre(ressources.chirurgiens().stream().map(Chirurgien::id).toList(),
                    occupees, creneau, Reservation::chirurgienId);
            Optional<String> anesthesiste = premierLibre(
                    ressources.anesthesistes().stream().map(Anesthesiste::id).toList(),
                    occupees, creneau, Reservation::anesthesisteId);
            if (salle.isPresent() && chirurgien.isPresent() && anesthesiste.isPresent()) {
                return Optional.of(new Reservation(salle.get(), chirurgien.get(), anesthesiste.get(), creneau));
            }
        }
        return Optional.empty();
    }

    /** Premier créneau libre à partir d'un instant, dans l'horizon de recherche standard. */
    public Optional<Reservation> trouverCreneau(Duration duree, Instant apartirDe, Collection<Reservation> occupees) {
        return trouverReservation(duree, apartirDe, apartirDe.plus(HORIZON), PAS_STANDARD, occupees);
    }

    /** Conflits entre une réservation candidate et les réservations existantes (vide si aucun). */
    public List<String> detecterConflits(Reservation candidate, Collection<Reservation> occupees) {
        List<String> conflits = new ArrayList<>();
        for (Reservation r : occupees) {
            if (!r.creneau().chevauche(candidate.creneau())) {
                continue;
            }
            if (r.salleId().equals(candidate.salleId())) {
                conflits.add("Salle « " + nomSalle(r.salleId()) + " » déjà réservée sur ce créneau");
            }
            if (r.chirurgienId().equals(candidate.chirurgienId())) {
                conflits.add("Chirurgien « " + nomChirurgien(r.chirurgienId()) + " » déjà affecté sur ce créneau");
            }
            if (r.anesthesisteId().equals(candidate.anesthesisteId())) {
                conflits.add("Anesthésiste « " + nomAnesthesiste(r.anesthesisteId()) + " » déjà affecté sur ce créneau");
            }
        }
        return conflits;
    }

    /** Conflits au sein d'un ensemble de réservations (contrôle d'invariant : doit toujours être vide). */
    public List<String> conflitsEntre(List<Reservation> reservations) {
        List<String> conflits = new ArrayList<>();
        for (int i = 0; i < reservations.size(); i++) {
            conflits.addAll(detecterConflits(reservations.get(i), reservations.subList(i + 1, reservations.size())));
        }
        return conflits;
    }

    public String nomSalle(String id) {
        return ressources.salles().stream().filter(s -> s.id().equals(id)).map(Salle::nom).findFirst().orElse(id);
    }

    public String nomChirurgien(String id) {
        return ressources.chirurgiens().stream().filter(c -> c.id().equals(id)).map(Chirurgien::nom)
                .findFirst().orElse(id);
    }

    public String nomAnesthesiste(String id) {
        return ressources.anesthesistes().stream().filter(a -> a.id().equals(id)).map(Anesthesiste::nom)
                .findFirst().orElse(id);
    }

    private static Optional<String> premierLibre(List<String> ids, Collection<Reservation> occupees, Creneau creneau,
                                                 Function<Reservation, String> cle) {
        return ids.stream()
                .filter(id -> occupees.stream()
                        .noneMatch(r -> cle.apply(r).equals(id) && r.creneau().chevauche(creneau)))
                .findFirst();
    }
}
