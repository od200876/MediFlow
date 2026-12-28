package mediflow.presenter;

/** Vue passive de l'écran du dossier médical. */
public interface DossierView {
    void afficherDossier(DossierPatient dossier);

    void afficherErreur(String message);
}
