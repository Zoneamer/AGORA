package fr.ensta.agora.ui.gui;

import fr.ensta.agora.commun.Montant;
import javafx.application.Platform;
import javafx.scene.Scene;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static fr.ensta.agora.testutil.Doublures.HEURE;
import static fr.ensta.agora.testutil.Doublures.T0;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VueReseauTest {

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
    void dessineTousLesCasDeZonesLignesEtMembres() throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                VueReseau vue = new VueReseau();
                new Scene(vue, 800, 600);

                // Trop petit -> aucun dessin
                vue.resize(40, 40);
                vue.afficher(null);
                assertEquals(0, vue.getChildren().size());

                // Taille normale mais vide / null
                vue.resize(800, 600);
                vue.afficher(null);
                assertEquals(1, vue.getChildren().size());

                Instantane vide = new Instantane(0, T0, HEURE, List.of(), List.of(), List.of(),
                        List.of(), List.of(), List.of(), Instantane.VueIndicateurs.vide(), 0, 0);
                vue.afficher(vide);
                assertEquals(1, vue.getChildren().size());

                // 1 zone (branche nbZones == 1)
                Instantane uneZone = new Instantane(
                        1, T0, HEURE,
                        List.of(new Instantane.VueZone("Z1", 100, 0.0)),
                        List.of(),
                        List.of(new Instantane.VueMembre("M1", "Neutre", "Résidentiel", "Z1", 0.0, Montant.de(0))),
                        List.of(), List.of(), List.of(), Instantane.VueIndicateurs.vide(), 0, 0
                );
                vue.afficher(uneZone);
                assertTrue(vue.getChildren().size() > 1);

                // 2 zones + 3 lignes (verte < 0.6, orange 0.6..0.9, rouge >= 0.9) + ligne inconnue
                Instantane deuxZones = new Instantane(
                        2, T0, HEURE,
                        List.of(
                                new Instantane.VueZone("Z1", 100, 5.0),   // > SEUIL_BILAN (vert)
                                new Instantane.VueZone("Z2", 100, -5.0)   // < -SEUIL_BILAN (orange)
                        ),
                        List.of(
                                new Instantane.VueLigne("L1", "Z1", "Z2", 5, 2, 10),   // 0.2 -> vert
                                new Instantane.VueLigne("L2", "Z1", "Z2", 5, 7, 10),   // 0.7 -> orange
                                new Instantane.VueLigne("L3", "Z1", "Z2", 5, 9.5, 10), // 0.95 -> rouge
                                new Instantane.VueLigne("L4", "Z1", "INCONNUE", 5, 1, 10) // ignorée
                        ),
                        List.of(
                                new Instantane.VueMembre("M1", "Vendeur", "Résidentiel", "Z1", 5.0, Montant.de(10)),
                                new Instantane.VueMembre("M2", "Acheteur", "Professionnel", "Z2", -5.0, Montant.de(2)),
                                new Instantane.VueMembre("M3", "Neutre", "Résidentiel", "Z2", 0.0, Montant.de(0))
                        ),
                        List.of(), List.of(), List.of(), Instantane.VueIndicateurs.vide(), 0, 0
                );
                vue.afficher(deuxZones);
                assertTrue(vue.getChildren().size() > 10);

                // 3 zones (branche depart = -Math.PI / 2)
                Instantane troisZones = new Instantane(
                        3, T0, HEURE,
                        List.of(
                                new Instantane.VueZone("Z1", 100, 1.0),
                                new Instantane.VueZone("Z2", 100, -1.0),
                                new Instantane.VueZone("Z3", 100, 0.0)
                        ),
                        List.of(), List.of(), List.of(), List.of(), List.of(),
                        Instantane.VueIndicateurs.vide(), 0, 0
                );
                vue.afficher(troisZones);
                assertTrue(vue.getChildren().size() >= 9);
            } finally {
                latch.countDown();
            }
        });
        assertTrue(latch.await(5, TimeUnit.SECONDS));
    }
}
