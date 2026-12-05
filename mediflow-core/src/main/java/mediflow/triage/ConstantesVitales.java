package mediflow.triage;

import java.time.Instant;
import java.util.Objects;

/** Constantes vitales relevées à un instant donné, avec contrôle de plausibilité. */
public record ConstantesVitales(
        int frequenceCardiaque,
        int tensionSystolique,
        int saturationO2,
        double temperature,
        Instant horodatage) {

    public ConstantesVitales {
        if (frequenceCardiaque < 0 || frequenceCardiaque > 300) {
            throw new IllegalArgumentException("Fréquence cardiaque hors limites (0 à 300)");
        }
        if (tensionSystolique < 0 || tensionSystolique > 300) {
            throw new IllegalArgumentException("Tension systolique hors limites (0 à 300)");
        }
        if (saturationO2 < 0 || saturationO2 > 100) {
            throw new IllegalArgumentException("Saturation en oxygène hors limites (0 à 100)");
        }
        if (temperature < 25.0 || temperature > 45.0) {
            throw new IllegalArgumentException("Température hors limites (25 à 45)");
        }
        Objects.requireNonNull(horodatage, "horodatage");
    }
}
