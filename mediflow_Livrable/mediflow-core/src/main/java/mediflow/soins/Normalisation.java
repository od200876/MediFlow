package mediflow.soins;

import java.text.Normalizer;
import java.util.Locale;

/** Comparaison de noms de substances sans tenir compte de la casse ni des accents. */
final class Normalisation {

    private Normalisation() {
    }

    static String cle(String texte) {
        if (texte == null) {
            return "";
        }
        return Normalizer.normalize(texte.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
    }
}
