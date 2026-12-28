package mediflow.triage;

/** Patron Strategy : algorithme de calcul de la gravité, interchangeable. */
public interface StrategieGravite {
    NiveauCCMU evaluer(ConstantesVitales constantes);
}
