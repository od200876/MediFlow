package mediflow.soins;

import java.util.List;
import java.util.stream.Collectors;

/** La prescription est bloquée par au moins une alerte bloquante (allergie). */
public class PrescriptionBloqueeException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    private final transient List<AlerteMedicale> alertes;

    public PrescriptionBloqueeException(List<AlerteMedicale> alertes) {
        super(alertes.stream().map(AlerteMedicale::message).collect(Collectors.joining(" ; ")));
        this.alertes = List.copyOf(alertes);
    }

    public List<AlerteMedicale> alertes() {
        return alertes;
    }
}
