package mediflow.triage;

/** Niveaux de gravité CCMU, du moins grave (1) au plus grave (5). */
public enum NiveauCCMU {
    CCMU_1, CCMU_2, CCMU_3, CCMU_4, CCMU_5;

    /** Une urgence vitale correspond au niveau 5. */
    public boolean estVitale() {
        return this == CCMU_5;
    }

    /** Valeur numérique du niveau, de 1 à 5 (utilisée pour le stockage). */
    public int valeur() {
        return ordinal() + 1;
    }

    /** Retrouve le niveau à partir de sa valeur numérique, de 1 à 5. */
    public static NiveauCCMU depuisValeur(int valeur) {
        if (valeur < 1 || valeur > 5) {
            throw new IllegalArgumentException("Niveau CCMU hors limites (1 à 5) : " + valeur);
        }
        return values()[valeur - 1];
    }
}
