package mediflow.presenter;

/** Prescription affichée dans la liste de la pharmacie. */
public record LignePharmacie(String id, String patient, String medecin, String contenu, String statut, String detail) {
}
