package mediflow.presenter;

import java.util.List;

/** Dossier prêt à afficher : uniquement du texte, aucune logique côté vue. */
public record DossierPatient(
        String identifiant,
        String identite,
        String dateNaissance,
        String niveau,
        List<String> allergies,
        List<String> constantes) {
}
