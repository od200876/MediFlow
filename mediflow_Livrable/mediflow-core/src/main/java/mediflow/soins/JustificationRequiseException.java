package mediflow.soins;

import java.util.List;
import java.util.stream.Collectors;

/** La prescription comporte des avertissements : une justification est obligatoire pour passer outre. */
public class JustificationRequiseException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    private final transient List<AlerteMedicale> alertes;

    public JustificationRequiseException(List<AlerteMedicale> alertes) {
        super(alertes.stream().map(AlerteMedicale::message).collect(Collectors.joining(" ; ")));
        this.alertes = List.copyOf(alertes);
    }

    public List<AlerteMedicale> alertes() {
        return alertes;
    }
}
