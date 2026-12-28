package mediflow.presenter;

/** Ligne du planning des blocs, prête à afficher. */
public record LigneIntervention(
        String id,
        String patient,
        String acte,
        String urgence,
        String etat,
        String salle,
        String chirurgien,
        String anesthesiste,
        String horaire) {
}
