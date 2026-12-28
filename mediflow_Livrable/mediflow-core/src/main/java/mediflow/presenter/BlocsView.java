package mediflow.presenter;

import java.util.List;

/** Vue passive de l'écran des blocs opératoires. */
public interface BlocsView {
    void afficherPatients(List<Choix> patients);

    void afficherPlanning(List<LigneIntervention> lignes);

    void afficherMessage(String message);

    void afficherErreur(String message);
}
