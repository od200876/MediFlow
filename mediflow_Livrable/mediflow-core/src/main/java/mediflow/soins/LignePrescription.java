package mediflow.soins;

import java.util.Objects;

/** Une ligne d'ordonnance : un médicament, une quantité (unités à délivrer) et sa posologie. */
public record LignePrescription(Medicament medicament, int quantite, String posologie, String voie, int dureeJours) {

    public LignePrescription {
        Objects.requireNonNull(medicament, "medicament");
        if (quantite <= 0) {
            throw new IllegalArgumentException("La quantité doit être strictement positive");
        }
        if (posologie == null || posologie.isBlank()) {
            throw new IllegalArgumentException("La posologie est obligatoire");
        }
        if (voie == null || voie.isBlank()) {
            throw new IllegalArgumentException("La voie d'administration est obligatoire");
        }
        if (dureeJours <= 0) {
            throw new IllegalArgumentException("La durée du traitement doit être strictement positive");
        }
        posologie = posologie.trim();
        voie = voie.trim();
    }
}
