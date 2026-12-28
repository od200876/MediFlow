package mediflow.presenter;

import java.util.List;

/** Vue passive du tableau de bord. */
public interface TableauBordView {
    void afficherIndicateurs(IndicateursAffiches indicateurs);

    void afficherCompteRendu(List<String> lignes);

    void afficherErreur(String message);
}
