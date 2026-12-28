package mediflow.alertes;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Bus d'événements (sujet du patron Observer). Sûr vis-à-vis des accès concurrents. */
public class BusAlertes {

    private final Map<TypeEvenement, List<Abonne>> abonnes = new EnumMap<>(TypeEvenement.class);

    public synchronized void abonner(TypeEvenement type, Abonne abonne) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(abonne, "abonne");
        abonnes.computeIfAbsent(type, t -> new ArrayList<>()).add(abonne);
    }

    public void publier(Evenement evenement) {
        Objects.requireNonNull(evenement, "evenement");
        List<Abonne> destinataires;
        synchronized (this) {
            destinataires = new ArrayList<>(abonnes.getOrDefault(evenement.type(), List.of()));
        }
        destinataires.forEach(a -> a.notifier(evenement));
    }
}
