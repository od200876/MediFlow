package mediflow.soins;

import java.util.List;

/** Le stock de la pharmacie ne couvre pas la prescription. */
public class StockInsuffisantException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    private final transient List<String> manquants;

    public StockInsuffisantException(List<String> manquants) {
        super("Stock insuffisant : " + String.join(", ", manquants));
        this.manquants = List.copyOf(manquants);
    }

    public List<String> manquants() {
        return manquants;
    }
}
