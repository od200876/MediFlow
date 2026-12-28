package mediflow.soins;

import java.util.List;

/** Médicament du catalogue, avec les substances actives (et familles) qu'il contient. */
public record Medicament(String code, String nom, List<String> substances) {

    public Medicament {
        if (code == null || code.isBlank() || nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("Le code et le nom du médicament sont obligatoires");
        }
        if (substances == null || substances.isEmpty()) {
            throw new IllegalArgumentException("Un médicament contient au moins une substance");
        }
        substances = List.copyOf(substances);
    }
}
