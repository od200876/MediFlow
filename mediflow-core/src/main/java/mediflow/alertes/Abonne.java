package mediflow.alertes;

/** Patron Observer : un abonné reçoit les événements auxquels il s'est inscrit. */
@FunctionalInterface
public interface Abonne {
    void notifier(Evenement evenement);
}
