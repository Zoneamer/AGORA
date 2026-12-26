package fr.ensta.agora.ui.gui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.util.StringConverter;

import java.util.Locale;

/**
 * Barre du haut : boutons de pilotage, vitesse, date simulée et choix de la langue.
 * Elle ne contient aucune logique métier : elle appelle le {@link PresentateurSimulation}.
 */
public final class BarreCommandes extends HBox {

    private final Label horloge = new Label();

    /**
     * @param presentateur le présentateur à piloter
     */
    public BarreCommandes(PresentateurSimulation presentateur) {
        setSpacing(10);
        setPadding(new Insets(8, 12, 8, 12));
        setAlignment(Pos.CENTER_LEFT);
        getStyleClass().add("barre");

        Button unPas = new Button();
        unPas.textProperty().bind(I18n.lier("barre.un_pas"));
        unPas.setOnAction(e -> presentateur.unPas());
        unPas.disableProperty().bind(presentateur.enMarcheProperty());

        Button lancer = new Button();
        lancer.textProperty().bind(I18n.lier("barre.lancer"));
        lancer.setOnAction(e -> presentateur.demarrer());
        lancer.disableProperty().bind(presentateur.enMarcheProperty());

        Button pause = new Button();
        pause.textProperty().bind(I18n.lier("barre.pause"));
        pause.setOnAction(e -> presentateur.arreter());
        pause.disableProperty().bind(presentateur.enMarcheProperty().not());

        Label etiquetteVitesse = new Label();
        etiquetteVitesse.textProperty().bind(I18n.lier("barre.vitesse"));
        Slider vitesse = new Slider(1, 10, 4);
        vitesse.setPrefWidth(120);
        vitesse.valueProperty().addListener((o, ancien, nouveau) -> presentateur.definirDelaiMs(delai(nouveau.doubleValue())));
        presentateur.definirDelaiMs(delai(vitesse.getValue()));

        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);

        ComboBox<Locale> langue = new ComboBox<>();
        langue.getItems().addAll(Locale.FRENCH, Locale.ENGLISH);
        langue.setValue(I18n.locale());
        langue.setConverter(new StringConverter<>() {
            @Override
            public String toString(Locale locale) {
                return locale == null ? "" : "fr".equals(locale.getLanguage()) ? "Français" : "English";
            }

            @Override
            public Locale fromString(String texte) {
                return null;
            }
        });
        langue.valueProperty().addListener((o, ancien, nouveau) -> {
            if (nouveau != null) {
                I18n.definirLocale(nouveau);
            }
        });

        getChildren().addAll(unPas, lancer, pause, etiquetteVitesse, vitesse, espace, horloge, langue);
    }

    /**
     * Met à jour l'affichage du numéro de pas et de la date simulée.
     *
     * @param instantane le dernier état publié
     */
    public void afficher(Instantane instantane) {
        if (instantane.initial()) {
            horloge.setText(I18n.t("barre.pret", Formats.instant(instantane.instant())));
        } else {
            horloge.setText(I18n.t("barre.horloge", instantane.numeroPas(), Formats.instant(instantane.instant())));
        }
    }

    /** Curseur 1 (lent, 1000 ms) à 10 (rapide, 100 ms). */
    private static int delai(double valeurCurseur) {
        return (int) (1100 - 100 * valeurCurseur);
    }
}
