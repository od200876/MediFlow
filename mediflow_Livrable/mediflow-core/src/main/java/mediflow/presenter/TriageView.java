package mediflow.presenter;

import mediflow.triage.NiveauCCMU;

/** Vue passive de l'écran de triage : elle affiche ce que le Presenter lui demande, sans logique. */
public interface TriageView {
    void afficherNiveau(String identifiant, String identite, NiveauCCMU niveau);

    void afficherAlerteVitale(String identite);

    void afficherErreur(String message);
}
