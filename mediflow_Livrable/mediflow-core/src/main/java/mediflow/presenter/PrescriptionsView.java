package mediflow.presenter;

import java.util.List;

/** Vue passive de l'écran des prescriptions (médecin) et de la pharmacie. */
public interface PrescriptionsView {
    void afficherPatients(List<Choix> patients);

    void afficherMedicaments(List<Choix> medicaments);

    void afficherBrouillon(List<String> lignes);

    void afficherPrescriptions(List<LignePharmacie> prescriptions);

    void afficherStock(List<LigneStock> stock);

    void afficherMessage(String message);

    /** Des avertissements sont levés : le médecin doit saisir une justification pour passer outre. */
    void demanderJustification(String avertissements);

    void afficherErreur(String message);
}
