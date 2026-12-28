package mediflow.ui;

import static mediflow.ui.FxUtil.surFx;

import java.util.List;
import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import mediflow.presenter.IndicateursAffiches;
import mediflow.presenter.TableauBordPresenter;
import mediflow.presenter.TableauBordView;

/** Tableau de bord : indicateurs, répartition par gravité, centre d'alertes et simulation de crise. */
public class EcranTableauBord implements TableauBordView {

    private final PanneauAlertes alertes;
    private TableauBordPresenter presenter;

    private final Label patients = Ui.texte("0", "kpi-valeur");
    private final Label urgences = Ui.texte("0", "kpi-valeur-critique");
    private final Label occupation = Ui.texte("0 %", "kpi-valeur");
    private final Label detailBlocs = Ui.texte("", "kpi-detail");
    private final Label litsLibres = Ui.texte("0", "kpi-valeur");
    private final Label detailLits = Ui.texte("", "kpi-detail");
    private final Label[] valeursNiveaux = new Label[5];
    private final ProgressBar[] barresNiveaux = new ProgressBar[5];
    private final Label enAttente = Ui.texte("0", "puce-valeur");
    private final Label taches = Ui.texte("0", "puce-valeur");
    private final Label prescriptions = Ui.texte("0", "puce-valeur");
    private final Label nonEvalues = Ui.texte("0", "puce-valeur");
    private final ListView<String> compteRendu = new ListView<>();
    private final Label erreur = Ui.message();

    public EcranTableauBord(PanneauAlertes alertes) {
        this.alertes = alertes;
    }

    public void lier(TableauBordPresenter presenter) {
        this.presenter = presenter;
    }

    public Node racine() {
        Node actions = Ui.ligne(10,
                Ui.bouton("Lancer la simulation de crise", "bouton-primaire", () -> presenter.surLancerScenario()),
                Ui.bouton("Actualiser", "bouton-secondaire", () -> presenter.surRafraichir()));

        HBox kpis = new HBox(16,
                kpi("Patients pris en charge", patients, Ui.texte("", "kpi-detail")),
                kpi("Urgences vitales (CCMU 5)", urgences, Ui.texte("Priorité absolue", "kpi-detail")),
                kpi("Occupation des blocs", occupation, detailBlocs),
                kpi("Lits libres", litsLibres, detailLits));

        VBox repartition = new VBox(10);
        for (int i = 0; i < 5; i++) {
            ProgressBar barre = new ProgressBar(0);
            barre.getStyleClass().add("barre-ccmu-" + (i + 1));
            barre.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(barre, Priority.ALWAYS);
            Label valeur = Ui.texte("0", "etiquette");
            valeur.setMinWidth(28);
            valeur.setAlignment(Pos.CENTER_RIGHT);
            valeursNiveaux[i] = valeur;
            barresNiveaux[i] = barre;
            Label niveau = Ui.texte("CCMU " + (i + 1), "etiquette");
            niveau.setMinWidth(60);
            repartition.getChildren().add(Ui.ligne(10, niveau, barre, valeur));
        }
        VBox carteRepartition = Ui.carte("Répartition des patients par gravité", repartition,
                Ui.texte("Les niveaux sont calculés automatiquement à partir des constantes vitales.", "texte-secondaire"));

        HBox activite = new HBox(10,
                puce("Interventions en attente", enAttente), puce("Tâches à faire", taches),
                puce("Ordonnances à valider", prescriptions), puce("Patients non évalués", nonEvalues));
        VBox carteActivite = Ui.carte("Activité en cours", activite);

        VBox gauche = new VBox(16, carteRepartition, carteActivite);
        Node carteAlertes = alertes.racine();
        HBox.setHgrow(gauche, Priority.ALWAYS);
        HBox.setHgrow(carteAlertes, Priority.ALWAYS);
        gauche.setMaxWidth(Double.MAX_VALUE);
        gauche.setPrefWidth(480);
        ((VBox) carteAlertes).setPrefWidth(480);
        HBox milieu = new HBox(16, gauche, carteAlertes);

        compteRendu.setPrefHeight(300);
        compteRendu.setPlaceholder(new Label("Lancez la simulation pour voir le déroulé étape par étape"));
        VBox carteScenario = Ui.carte("Simulation de crise : compte rendu", erreur, compteRendu);

        return Ui.page("Tableau de bord", "Vue d'ensemble de l'activité des urgences, des blocs et des lits",
                actions, kpis, milieu, carteScenario);
    }

    private static VBox kpi(String libelle, Label valeur, Label detail) {
        detail.setWrapText(true);
        VBox carte = Ui.carte(null, Ui.texte(libelle, "kpi-libelle"), valeur, detail);
        carte.setSpacing(4);
        HBox.setHgrow(carte, Priority.ALWAYS);
        carte.setMaxWidth(Double.MAX_VALUE);
        carte.setPrefWidth(220);
        return carte;
    }

    private static VBox puce(String libelle, Label valeur) {
        Label legende = Ui.texte(libelle, "puce-libelle");
        legende.setWrapText(true);
        VBox puce = new VBox(2, valeur, legende);
        puce.getStyleClass().add("puce-compteur");
        HBox.setHgrow(puce, Priority.ALWAYS);
        puce.setMaxWidth(Double.MAX_VALUE);
        puce.setPrefWidth(130);
        return puce;
    }

    @Override
    public void afficherIndicateurs(IndicateursAffiches i) {
        surFx(() -> {
            Ui.masquer(erreur);
            patients.setText(String.valueOf(i.totalPatients()));
            urgences.setText(String.valueOf(i.urgencesVitales()));
            occupation.setText(i.tauxOccupationBlocs() + " %");
            detailBlocs.setText(i.detailBlocs());
            int totalLits = i.litsLibres() + i.litsOccupes() + i.litsADesinfecter();
            litsLibres.setText(String.valueOf(i.litsLibres()));
            detailLits.setText("sur " + totalLits + " : " + i.litsOccupes() + " occupé(s), "
                    + i.litsADesinfecter() + " à désinfecter, " + i.litsDedies() + " en isolement");
            int maxNiveau = Math.max(1, i.patientsParNiveau().stream().mapToInt(Integer::intValue).max().orElse(1));
            for (int n = 0; n < 5; n++) {
                int valeur = i.patientsParNiveau().get(n);
                valeursNiveaux[n].setText(String.valueOf(valeur));
                barresNiveaux[n].setProgress(valeur == 0 ? 0 : Math.max(0.04, (double) valeur / maxNiveau));
            }
            enAttente.setText(String.valueOf(i.interventionsEnAttente()));
            taches.setText(String.valueOf(i.tachesAFaire()));
            prescriptions.setText(String.valueOf(i.prescriptionsEnAttente()));
            nonEvalues.setText(String.valueOf(i.patientsNonEvalues()));
        });
    }

    @Override
    public void afficherCompteRendu(List<String> lignes) {
        surFx(() -> {
            Ui.masquer(erreur);
            compteRendu.setItems(FXCollections.observableArrayList(lignes));
        });
    }

    @Override
    public void afficherErreur(String message) {
        surFx(() -> Ui.erreur(erreur, message));
    }
}
