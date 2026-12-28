package mediflow.soins;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Catalogue des médicaments prescriptibles. */
public class CatalogueMedicaments {

    private final List<Medicament> medicaments;

    public CatalogueMedicaments(List<Medicament> medicaments) {
        this.medicaments = medicaments.stream().sorted(Comparator.comparing(Medicament::nom)).toList();
    }

    public List<Medicament> tous() {
        return medicaments;
    }

    public Optional<Medicament> parCode(String code) {
        return medicaments.stream().filter(m -> m.code().equals(code)).findFirst();
    }
}
