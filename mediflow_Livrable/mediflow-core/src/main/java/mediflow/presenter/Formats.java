package mediflow.presenter;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/** Mises en forme et lectures de saisie communes aux Presenters. */
final class Formats {

    private Formats() {
    }

    static String heure(Instant instant, ZoneId zone) {
        return DateTimeFormatter.ofPattern("HH:mm").withZone(zone).format(instant);
    }

    static String dateHeure(Instant instant, ZoneId zone) {
        return DateTimeFormatter.ofPattern("dd/MM HH:mm").withZone(zone).format(instant);
    }

    static String dateHeureComplete(Instant instant, ZoneId zone) {
        return DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(zone).format(instant);
    }

    static String horaire(Instant debut, Instant fin, ZoneId zone) {
        if (debut == null || fin == null) {
            return "—";
        }
        return dateHeure(debut, zone) + " – " + heure(fin, zone);
    }

    /** Lit un identifiant ; {@code consigne} est le message affiché si la saisie est vide ou invalide. */
    static UUID uuid(String texte, String consigne) {
        try {
            return UUID.fromString(texte == null ? "" : texte.trim());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(consigne);
        }
    }

    static int entier(String libelle, String texte) {
        try {
            return Integer.parseInt(texte == null ? "" : texte.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(libelle + " : nombre entier attendu");
        }
    }
}
