package mediflow.triage;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Instant;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class StrategieCCMUTest {

    private final StrategieGravite strategie = new StrategieCCMU();

    @ParameterizedTest(name = "fc={0} ta={1} spo2={2} t={3} donne {4}")
    @CsvSource({
        "70, 120, 98, 37.0, CCMU_1",
        "110, 120, 98, 37.0, CCMU_2",
        "80, 120, 98, 38.7, CCMU_2",
        "80, 185, 98, 37.0, CCMU_2",
        "125, 120, 98, 37.0, CCMU_3",
        "80, 120, 92, 37.0, CCMU_3",
        "80, 120, 98, 40.2, CCMU_3",
        "80, 120, 98, 34.5, CCMU_3",
        "80, 85, 98, 37.0, CCMU_4",
        "80, 120, 88, 37.0, CCMU_4",
        "145, 120, 98, 37.0, CCMU_4",
        "35, 120, 98, 37.0, CCMU_4",
        "80, 65, 98, 37.0, CCMU_5",
        "80, 120, 80, 37.0, CCMU_5",
        "0, 0, 0, 36.0, CCMU_5"
    })
    void evalueLeNiveauSelonLesConstantes(int fc, int ta, int spo2, double temperature, NiveauCCMU attendu) {
        ConstantesVitales c = new ConstantesVitales(fc, ta, spo2, temperature, Instant.EPOCH);
        assertEquals(attendu, strategie.evaluer(c));
    }
}
