package mediflow.pilotage;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.EnumMap;
import java.util.Map;
import mediflow.triage.NiveauCCMU;
import org.junit.jupiter.api.Test;

class IndicateursTest {

    private static Indicateurs avec(int sallesTotal, int sallesOccupees, Map<NiveauCCMU, Integer> niveaux) {
        return new Indicateurs(0, niveaux, 0, sallesTotal, sallesOccupees, 0, 0, 0, 0, 0, 0, 0);
    }

    @Test
    void leTauxDOccupationEstUnPourcentageArrondi() {
        assertEquals(50, avec(2, 1, new EnumMap<>(NiveauCCMU.class)).tauxOccupationBlocs());
        assertEquals(33, avec(3, 1, new EnumMap<>(NiveauCCMU.class)).tauxOccupationBlocs());
        assertEquals(100, avec(2, 2, new EnumMap<>(NiveauCCMU.class)).tauxOccupationBlocs());
        assertEquals(0, avec(0, 0, new EnumMap<>(NiveauCCMU.class)).tauxOccupationBlocs());
    }

    @Test
    void lesUrgencesVitalesSontLesPatientsDeNiveau5() {
        Map<NiveauCCMU, Integer> niveaux = new EnumMap<>(NiveauCCMU.class);
        assertEquals(0, avec(1, 0, niveaux).urgencesVitales());
        niveaux.put(NiveauCCMU.CCMU_5, 3);
        assertEquals(3, avec(1, 0, niveaux).urgencesVitales());
    }
}
