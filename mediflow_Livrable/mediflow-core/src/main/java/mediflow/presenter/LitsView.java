package mediflow.presenter;

import java.util.List;

/** Vue passive de l'écran des lits et de la logistique. */
public interface LitsView {
    void afficherPatients(List<Choix> patients);

    void afficherTypes(List<Choix> types);

    void afficherLits(List<LigneLit> lits);

    void afficherTaches(List<LigneTache> taches);

    void afficherIsolement(String statut);

    void afficherMessage(String message);

    void afficherErreur(String message);
}
