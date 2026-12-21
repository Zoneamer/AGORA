package fr.ensta.agora.ui.gui;

import fr.ensta.agora.agora.AgoraEnergie;
import fr.ensta.agora.reseau.ReseauElectrique;
import fr.ensta.agora.simulation.GestionnaireCommunaute;
import javafx.application.Application;
import javafx.geometry.Orientation;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.SplitPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.util.function.Consumer;

/**
 * Fenêtre principale JavaFX : assemble la barre de commandes, la vue du réseau, les indicateurs et les tableaux.
 * <p>
 * Elle ne contient aucune logique métier ni aucun calcul : le {@link PresentateurSimulation} exécute la simulation
 * et publie des {@link Instantane} ; cette classe se contente de les distribuer aux panneaux.
 * JavaFX instancie lui-même cette classe avec un constructeur sans argument : les objets du domaine
 * sont donc passés par {@link #lancer(GestionnaireCommunaute, ReseauElectrique, AgoraEnergie, String[])}.
 */
public class FenetrePrincipaleFX extends Application {

    private static GestionnaireCommunaute gestionnaireCourant;
    private static ReseauElectrique reseauCourant;
    private static AgoraEnergie agoraCourante;

    private PresentateurSimulation presentateur;

    /**
     * Ouvre la fenêtre (bloque jusqu'à sa fermeture).
     *
     * @param gestionnaire le chef d'orchestre de la simulation
     * @param reseau       le réseau de la communauté
     * @param agora        l'opérateur
     * @param args         les arguments de la ligne de commande
     */
    public static void lancer(GestionnaireCommunaute gestionnaire, ReseauElectrique reseau,
                              AgoraEnergie agora, String[] args) {
        gestionnaireCourant = gestionnaire;
        reseauCourant = reseau;
        agoraCourante = agora;
        Application.launch(FenetrePrincipaleFX.class, args);
    }

    @Override
    public void start(Stage fenetre) {
        presentateur = new PresentateurSimulation(gestionnaireCourant, reseauCourant, agoraCourante);

        BarreCommandes barre = new BarreCommandes(presentateur);
        VueReseau vueReseau = new VueReseau();
        PanneauIndicateurs indicateurs = new PanneauIndicateurs();
        PanneauMarche marche = new PanneauMarche();

        Label titreReseau = new Label();
        titreReseau.textProperty().bind(I18n.lier("reseau.titre"));
        titreReseau.getStyleClass().add("titre-section");
        Label legende = new Label();
        legende.textProperty().bind(I18n.lier("reseau.legende"));
        legende.getStyleClass().add("legende");
        legende.setWrapText(true);
        VBox.setVgrow(vueReseau, Priority.ALWAYS);
        VBox zoneReseau = new VBox(titreReseau, vueReseau, legende);

        SplitPane haut = new SplitPane(zoneReseau, indicateurs);
        haut.setDividerPositions(0.62);
        SplitPane principal = new SplitPane(haut, marche);
        principal.setOrientation(Orientation.VERTICAL);
        principal.setDividerPositions(0.64);

        BorderPane racine = new BorderPane();
        racine.setTop(barre);
        racine.setCenter(principal);

        Consumer<Instantane> distribuer = i -> {
            barre.afficher(i);
            vueReseau.afficher(i);
            indicateurs.afficher(i);
            marche.afficher(i);
        };
        presentateur.instantaneProperty().addListener((o, ancien, nouveau) -> {
            if (nouveau != null) {
                distribuer.accept(nouveau);
            }
        });
        I18n.localeProperty().addListener((o, ancien, nouveau) -> {
            Instantane courant = presentateur.instantane();
            if (courant != null) {
                distribuer.accept(courant);
            }
        });
        presentateur.surErreur(this::afficherErreur);

        Scene scene = new Scene(racine, 1280, 780);
        scene.getStylesheets().add(getClass().getResource("/css/agora.css").toExternalForm());
        fenetre.titleProperty().bind(I18n.lier("app.titre"));
        fenetre.setScene(scene);
        fenetre.show();

        try {
            presentateur.initialiser();
        } catch (RuntimeException e) {
            afficherErreur(e);
        }
    }

    @Override
    public void stop() {
        if (presentateur != null) {
            presentateur.fermer();
        }
    }

    private void afficherErreur(Throwable erreur) {
        erreur.printStackTrace();
        Alert alerte = new Alert(Alert.AlertType.ERROR);
        alerte.setTitle(I18n.t("erreur.titre"));
        alerte.setHeaderText(I18n.t("erreur.entete"));
        alerte.setContentText(erreur.getClass().getSimpleName() + " : " + erreur.getMessage());
        alerte.show();
    }
}
