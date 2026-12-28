package mediflow.presenter;

import java.time.Clock;
import java.util.Objects;
import mediflow.alertes.BusAlertes;
import mediflow.alertes.Evenement;
import mediflow.alertes.TypeEvenement;

/** Presenter du centre d'alertes : traduit chaque événement du bus en alerte lisible. */
public class AlertesPresenter {

    private final AlertesView vue;
    private final BusAlertes bus;
    private final Clock horloge;

    public AlertesPresenter(AlertesView vue, BusAlertes bus, Clock horloge) {
        this.vue = Objects.requireNonNull(vue, "vue");
        this.bus = Objects.requireNonNull(bus, "bus");
        this.horloge = Objects.requireNonNull(horloge, "horloge");
    }

    /** Abonne le Presenter à tous les types d'événements (patron Observer). */
    public void demarrer() {
        for (TypeEvenement type : TypeEvenement.values()) {
            bus.abonner(type, this::surEvenement);
        }
    }

    private void surEvenement(Evenement e) {
        String heure = Formats.heure(e.horodatage(), horloge.getZone());
        Object message = e.donnees().getOrDefault("message", "");
        switch (e.type()) {
            case URGENCE_VITALE -> vue.ajouterAlerte(new LigneAlerte("CRITIQUE", heure,
                    "Urgence vitale : " + e.donnees().getOrDefault("identite", "patient inconnu")));
            case ALLERGIE_DETECTEE -> vue.ajouterAlerte(new LigneAlerte("CRITIQUE", heure, message.toString()));
            case CONFLIT_RESSOURCES, PREEMPTION_EFFECTUEE ->
                    vue.ajouterAlerte(new LigneAlerte("ATTENTION", heure, message.toString()));
            case ISOLEMENT_ACTIVE -> vue.ajouterAlerte(new LigneAlerte("ATTENTION", heure, message.toString()));
            case INTERVENTION_TERMINEE -> vue.ajouterAlerte(new LigneAlerte("INFO", heure, message.toString()));
        }
    }
}
