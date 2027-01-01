package fr.ensta.agora.ui.gui;

import fr.ensta.agora.commun.Montant;
import javafx.application.Platform;
import javafx.scene.chart.LineChart;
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
import static org.junit.jupiter.api.Assertions.assertTrue;

class PanneauIndicateursTest {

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
    void metAJourCartesEtDedupliqueLeGraphique() throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                PanneauIndicateurs panneau = new PanneauIndicateurs();
                LineChart<Number, Number> chart = (LineChart<Number, Number>) panneau.getChildren().get(2);

                // Etat null et état initial : aucun point ajouté
                panneau.afficher(null);
                assertEquals(0, chart.getData().get(0).getData().size());

                Instantane initial = new Instantane(-1, T0, HEURE, List.of(), List.of(), List.of(),
                        List.of(), List.of(), List.of(), Instantane.VueIndicateurs.vide(), 0, 0);
                panneau.afficher(initial);
                assertEquals(0, chart.getData().get(0).getData().size());

                // Pas 1 -> 1 point
                Instantane pas1 = new Instantane(
                        1, T0, HEURE, List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                        new Instantane.VueIndicateurs(0.75, Montant.de(1.2), Montant.de(0.4), 5, 4, 0.2, 1, 0.5),
                        3.5, 0.2
                );
                panneau.afficher(pas1);
                assertEquals(1, chart.getData().get(0).getData().size());

                // Même instant (ex: changement de langue) -> ne duplique pas
                I18n.definirLocale(Locale.ENGLISH);
                panneau.afficher(pas1);
                assertEquals(1, chart.getData().get(0).getData().size());

                // Pas 2 (nouvel instant) -> 2e point
                Instantane pas2 = new Instantane(
                        2, T0.plusSeconds(3600), HEURE, List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                        new Instantane.VueIndicateurs(0.80, Montant.de(2.0), Montant.de(0.7), 10, 8, 0.4, 2, 1.0),
                        4.0, 0.2
                );
                panneau.afficher(pas2);
                assertEquals(2, chart.getData().get(0).getData().size());
                assertEquals(2, chart.getData().get(1).getData().size());
            } finally {
                latch.countDown();
            }
        });
        assertTrue(latch.await(5, TimeUnit.SECONDS));
    }
}
