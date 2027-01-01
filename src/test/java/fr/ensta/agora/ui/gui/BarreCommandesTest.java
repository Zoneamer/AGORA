package fr.ensta.agora.ui.gui;

import fr.ensta.agora.agora.AgoraEnergie;
import fr.ensta.agora.commun.Montant;
import fr.ensta.agora.marche.MarcheEnergie;
import fr.ensta.agora.marche.ProximiteMinPertes;
import fr.ensta.agora.reseau.ReseauElectrique;
import fr.ensta.agora.reseau.ReseauExterne;
import fr.ensta.agora.simulation.GestionnaireCommunaute;
import fr.ensta.agora.simulation.Horloge;
import fr.ensta.agora.simulation.IndicateursPerformance;
import fr.ensta.agora.testutil.Doublures.MeteoTest;
import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static fr.ensta.agora.testutil.Doublures.HEURE;
import static fr.ensta.agora.testutil.Doublures.T0;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BarreCommandesTest {

    @BeforeAll
    static void demarrerToolkit() throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        try {
            Platform.startup(latch::countDown);
        } catch (IllegalStateException dejaDemarre) {
            latch.countDown();
        }
        assertTrue(latch.await(5, TimeUnit.SECONDS));
    }

    @AfterEach
    void restaurerLangue() {
        I18n.definirLocale(Locale.FRENCH);
    }

    @Test
    @SuppressWarnings("unchecked")
    void piloteLesBoutonsVitesseLangueEtHorloge() throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                ReseauElectrique reseau = new ReseauElectrique();
                AgoraEnergie agora = new AgoraEnergie("AGORA", reseau, new ReseauExterne("EDF"),
                        new MarcheEnergie(new ProximiteMinPertes()));
                GestionnaireCommunaute gestionnaire = new GestionnaireCommunaute(
                        agora, reseau, new MeteoTest(), Horloge.horaire(T0),
                        new IndicateursPerformance(Montant.de(0.12), Montant.de(0.14))
                );
                PresentateurSimulation p = new PresentateurSimulation(gestionnaire, reseau, agora);
                BarreCommandes barre = new BarreCommandes(p);

                Button unPas = (Button) barre.getChildren().get(0);
                Button lancer = (Button) barre.getChildren().get(1);
                Button pause = (Button) barre.getChildren().get(2);
                Slider vitesse = (Slider) barre.getChildren().get(4);
                Label horloge = (Label) barre.getChildren().get(6);
                ComboBox<Locale> langue = (ComboBox<Locale>) barre.getChildren().get(7);

                // StringConverter (fr, en, null, fromString)
                assertEquals("Français", langue.getConverter().toString(Locale.FRENCH));
                assertEquals("English", langue.getConverter().toString(Locale.ENGLISH));
                assertEquals("", langue.getConverter().toString(null));
                assertNull(langue.getConverter().fromString("Français"));

                // Changement de vitesse et de langue
                vitesse.setValue(8);
                langue.setValue(Locale.ENGLISH);
                assertEquals(Locale.ENGLISH, I18n.locale());
                langue.setValue(null); // garde null
                assertEquals(Locale.ENGLISH, I18n.locale());

                // Affichage initial puis pas > 0
                Instantane init = Instantane.initial(gestionnaire, reseau);
                barre.afficher(init);
                assertTrue(horloge.getText().contains("2026-06-01"));

                Instantane pas1 = new Instantane(1, T0, HEURE, List.of(), List.of(), List.of(),
                        List.of(), List.of(), List.of(), Instantane.VueIndicateurs.vide(), 0, 0);
                barre.afficher(pas1);
                assertTrue(horloge.getText().contains("1"));

                // Boutons : lancer / pause / unPas
                assertFalse(unPas.isDisable());
                assertTrue(pause.isDisable());
                lancer.fire();
                assertTrue(p.enMarcheProperty().get());
                pause.fire();
                assertFalse(p.enMarcheProperty().get());
                unPas.fire();
                p.fermer();
            } finally {
                latch.countDown();
            }
        });
        assertTrue(latch.await(5, TimeUnit.SECONDS));
    }
}
