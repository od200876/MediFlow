package mediflow.presenter;

/** Données brutes saisies à l'écran (texte). Le Presenter se charge de les contrôler et de les convertir. */
public record SaisieTriage(
        String nom,
        String prenom,
        String dateNaissance,
        String frequenceCardiaque,
        String tensionSystolique,
        String saturationO2,
        String temperature) {
}
