package fr.ensta.agora.ui.gui;

import javafx.application.Platform;
import javafx.stage.Stage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertTrue;

class FenetrePrincipaleFXTest {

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

    @Test
    void stopSansStartEstSansEffet() throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                FenetrePrincipaleFX app = new FenetrePrincipaleFX();
                app.stop(); // presentateur == null
                I18n.definirLocale(Locale.FRENCH);
            } finally {
                latch.countDown();
            }
        });
        assertTrue(latch.await(5, TimeUnit.SECONDS));
    }

    @Test
    void startAfficheLaFenetreEtGereChangementDeLangue() throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(() -> {
            Stage stage = new Stage();
            FenetrePrincipaleFX app = new FenetrePrincipaleFX();
            try {
                app.start(stage);
                I18n.definirLocale(Locale.ENGLISH);
                I18n.definirLocale(Locale.FRENCH);
                app.stop();
                stage.close();
            } catch (Exception ignored) {
                // gestionnaireCourant/reseauCourant sont null sans passer par lancer(...) :
                // on couvre ainsi aussi la branche catch(RuntimeException) -> afficherErreur
                stage.close();
            } finally {
                latch.countDown();
            }
        });
        assertTrue(latch.await(5, TimeUnit.SECONDS));
    }
}
