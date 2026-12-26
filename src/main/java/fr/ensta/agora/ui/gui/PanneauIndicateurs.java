package fr.ensta.agora.ui.gui;

import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.Instant;

/** Panneau de droite : huit cartes de chiffres clés et un graphique de l'énergie échangée à chaque pas. */
public final class PanneauIndicateurs extends VBox {

    private final Label autoconsommation = new Label();
    private final Label economie = new Label();
    private final Label marge = new Label();
    private final Label pertes = new Label();
    private final Label production = new Label();
    private final Label consommation = new Label();
    private final Label rachat = new Label();
    private final Label edf = new Label();

    private final XYChart.Series<Number, Number> serieEchange = new XYChart.Series<>();
    private final XYChart.Series<Number, Number> seriePertes = new XYChart.Series<>();
    private Instant dernierInstantTrace;

    /** Crée le panneau avec des valeurs à zéro. */
    public PanneauIndicateurs() {
        setSpacing(8);
        setPadding(new Insets(0, 8, 8, 8));

        Label titre = new Label();
        titre.textProperty().bind(I18n.lier("indic.titre"));
        titre.getStyleClass().add("titre-section");

        GridPane grille = new GridPane();
        grille.setHgap(8);
        grille.setVgap(8);
        ColumnConstraints gauche = new ColumnConstraints();
        gauche.setPercentWidth(50);
        ColumnConstraints droite = new ColumnConstraints();
        droite.setPercentWidth(50);
        grille.getColumnConstraints().addAll(gauche, droite);
        grille.add(carte("indic.autoconso", autoconsommation), 0, 0);
        grille.add(carte("indic.economie", economie), 1, 0);
        grille.add(carte("indic.marge", marge), 0, 1);
        grille.add(carte("indic.pertes", pertes), 1, 1);
        grille.add(carte("indic.production", production), 0, 2);
        grille.add(carte("indic.consommation", consommation), 1, 2);
        grille.add(carte("indic.rachat", rachat), 0, 3);
        grille.add(carte("indic.edf", edf), 1, 3);

        NumberAxis axeX = new NumberAxis();
        axeX.setForceZeroInRange(false);
        axeX.labelProperty().bind(I18n.lier("graph.axe_x"));
        NumberAxis axeY = new NumberAxis();
        axeY.labelProperty().bind(I18n.lier("graph.axe_y"));
        serieEchange.nameProperty().bind(I18n.lier("graph.echange"));
        seriePertes.nameProperty().bind(I18n.lier("graph.pertes"));
        LineChart<Number, Number> graphique = new LineChart<>(axeX, axeY);
        graphique.titleProperty().bind(I18n.lier("graph.titre"));
        graphique.setCreateSymbols(false);
        graphique.setAnimated(false);
        graphique.getData().add(serieEchange);
        graphique.getData().add(seriePertes);
        VBox.setVgrow(graphique, Priority.ALWAYS);

        getChildren().addAll(titre, grille, graphique);
        afficher(null);
    }

    /**
     * Met à jour les cartes et ajoute un point au graphique (une seule fois par pas, même si la langue change).
     *
     * @param instantane le dernier état publié, ou null pour tout mettre à zéro
     */
    public void afficher(Instantane instantane) {
        Instantane.VueIndicateurs v = instantane == null
                ? Instantane.VueIndicateurs.vide() : instantane.indicateurs();
        autoconsommation.setText(Formats.pourcent(v.autoconsommation()));
        economie.setText(Formats.euros(v.economie()));
        marge.setText(Formats.euros(v.margeAgora()));
        pertes.setText(Formats.kwh(v.pertesTotalesKwh()));
        production.setText(Formats.kwh(v.productionKwh()));
        consommation.setText(Formats.kwh(v.consommationKwh()));
        rachat.setText(Formats.kwh(v.rachatAgoraKwh()));
        edf.setText(Formats.kwh(v.fourniEdfKwh()));

        if (instantane != null && !instantane.initial() && !instantane.instant().equals(dernierInstantTrace)) {
            dernierInstantTrace = instantane.instant();
            int x = serieEchange.getData().size() + 1;
            serieEchange.getData().add(new XYChart.Data<>(x, instantane.energieEchangeeKwh()));
            seriePertes.getData().add(new XYChart.Data<>(x, instantane.pertesPasKwh()));
        }
    }

    private static Node carte(String cleTitre, Label valeur) {
        Label titre = new Label();
        titre.textProperty().bind(I18n.lier(cleTitre));
        titre.getStyleClass().add("titre-carte");
        valeur.getStyleClass().add("valeur-carte");
        VBox carte = new VBox(titre, valeur);
        carte.getStyleClass().add("carte");
        return carte;
    }
}
