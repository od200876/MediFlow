package mediflow.alertes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class BusAlertesTest {

    private static Evenement evenement(TypeEvenement type) {
        return new Evenement(type, Instant.parse("2026-12-04T10:00:00Z"), Map.of());
    }

    @Test
    void unAbonneRecoitLesEvenementsDeSonType() {
        BusAlertes bus = new BusAlertes();
        Abonne abonne = mock(Abonne.class);
        bus.abonner(TypeEvenement.URGENCE_VITALE, abonne);

        Evenement e = evenement(TypeEvenement.URGENCE_VITALE);
        bus.publier(e);

        verify(abonne).notifier(e);
    }

    @Test
    void unAbonneNeRecoitPasLesAutresTypes() {
        BusAlertes bus = new BusAlertes();
        Abonne abonne = mock(Abonne.class);
        bus.abonner(TypeEvenement.URGENCE_VITALE, abonne);

        bus.publier(evenement(TypeEvenement.CONFLIT_RESSOURCES));

        verify(abonne, never()).notifier(any());
    }

    @Test
    void plusieursAbonnesSontTousNotifies() {
        BusAlertes bus = new BusAlertes();
        List<Evenement> recus = new ArrayList<>();
        bus.abonner(TypeEvenement.PREEMPTION_EFFECTUEE, recus::add);
        bus.abonner(TypeEvenement.PREEMPTION_EFFECTUEE, recus::add);

        bus.publier(evenement(TypeEvenement.PREEMPTION_EFFECTUEE));

        assertEquals(2, recus.size());
    }

    @Test
    void publierSansAbonneNeFaitRien() {
        new BusAlertes().publier(evenement(TypeEvenement.ALLERGIE_DETECTEE));
    }

    @Test
    void lesArgumentsNullsSontRefuses() {
        BusAlertes bus = new BusAlertes();
        assertThrows(NullPointerException.class, () -> bus.abonner(null, e -> { }));
        assertThrows(NullPointerException.class, () -> bus.abonner(TypeEvenement.URGENCE_VITALE, null));
        assertThrows(NullPointerException.class, () -> bus.publier(null));
    }

    @Test
    void unEvenementSansDonneesAUneMapVide() {
        Evenement e = new Evenement(TypeEvenement.URGENCE_VITALE, Instant.now(), null);
        assertEquals(Map.of(), e.donnees());
    }

    @Test
    void unEvenementExigeUnTypeEtUnHorodatage() {
        assertThrows(NullPointerException.class, () -> new Evenement(null, Instant.now(), Map.of()));
        assertThrows(NullPointerException.class,
                () -> new Evenement(TypeEvenement.URGENCE_VITALE, null, Map.of()));
    }
}
