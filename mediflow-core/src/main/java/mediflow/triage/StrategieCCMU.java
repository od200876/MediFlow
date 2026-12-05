package mediflow.triage;

/**
 * Stratégie de gravité fondée sur les constantes vitales.
 *
 * <p>Règle pédagogique simplifiée, à valider avec le Product Owner : le vrai classement CCMU
 * repose aussi sur le jugement clinique. Les seuils sont regroupés ici pour être facilement ajustés.
 */
public class StrategieCCMU implements StrategieGravite {

    @Override
    public NiveauCCMU evaluer(ConstantesVitales c) {
        if (c.frequenceCardiaque() == 0 || c.saturationO2() < 85 || c.tensionSystolique() < 70) {
            return NiveauCCMU.CCMU_5;
        }
        if (c.saturationO2() < 90 || c.tensionSystolique() < 90
                || c.frequenceCardiaque() > 140 || c.frequenceCardiaque() < 40) {
            return NiveauCCMU.CCMU_4;
        }
        if (c.saturationO2() < 94 || c.frequenceCardiaque() > 120
                || c.temperature() >= 40.0 || c.temperature() < 35.0) {
            return NiveauCCMU.CCMU_3;
        }
        if (c.frequenceCardiaque() > 100 || c.temperature() >= 38.5 || c.tensionSystolique() > 180) {
            return NiveauCCMU.CCMU_2;
        }
        return NiveauCCMU.CCMU_1;
    }
}
