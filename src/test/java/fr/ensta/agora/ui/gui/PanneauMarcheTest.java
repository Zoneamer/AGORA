package fr.ensta.agora.ui.gui;

import fr.ensta.agora.commun.Montant;
import fr.ensta.agora.commun.TypeOrdre;
import fr.ensta.agora.marche.StatutTransaction;
import fr.ensta.agora.simulation.TypeAlerte;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.TableView;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static fr.ensta.agora.testutil.Doublures.HEURE;
import static fr.ensta.agora.testutil.Doublures.T0;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PanneauMarcheTest {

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
    @SuppressWarnings("unchecked")
    void remplitLesQuatreTableauxEtInverseTransactionsEtAlertes() throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                PanneauMarche panneau = new PanneauMarche();
                new Scene(panneau, 900, 400);

                Instantane.VueTransaction t1 = new Instantane.VueTransaction(
                        "T1", T0, "M1", "M2", 2.0, 1.9, 0.1,
                        StatutTransaction.EXECUTEE, Montant.de(0.3), Montant.de(0.2));
                Instantane.VueTransaction t2 = new Instantane.VueTransaction(
                        "T2", T0, "M1", "M2", 3.0, 0.0, 0.0,
                        StatutTransaction.REJETEE_RESEAU, Montant.de(0), Montant.de(0));
                Instantane.VueTransaction t3 = new Instantane.VueTransaction(
                        "T3", T0, "M1", "M2", 1.0, 0.0, 0.0,
                        StatutTransaction.ANNULEE, Montant.de(0), Montant.de(0));

                TypeOrdre typeOrdre = TypeOrdre.values()[0];
                Instantane.VueOrdre o1 = new Instantane.VueOrdre(
                        "O1", typeOrdre, "M1", "Z1", 2.0, 0.0, Montant.de(0.12));

                Instantane.VueAlerte a1 = new Instantane.VueAlerte(
                        TypeAlerte.SURCHARGE, "Z1", T0, "Surcharge");
                Instantane.VueAlerte a2 = new Instantane.VueAlerte(
                        TypeAlerte.CONTRAT_DEFAUT, "Z1", T0, "Contrat manquant");

                Instantane.VueMembre m1 = new Instantane.VueMembre(
                        "M1", "Alice", "Résidentiel", "Z1", 2.0, Montant.de(15));

                Instantane photo = new Instantane(
                        1, T0, HEURE, List.of(), List.of(), List.of(m1),
                        List.of(t1, t2, t3), List.of(o1), List.of(a1, a2),
                        Instantane.VueIndicateurs.vide(), 1.9, 0.1
                );

                panneau.afficher(photo);

                TableView<Instantane.VueTransaction> tableTx =
                        (TableView<Instantane.VueTransaction>) panneau.getTabs().get(0).getContent();
                TableView<Instantane.VueOrdre> tableOrdres =
                        (TableView<Instantane.VueOrdre>) panneau.getTabs().get(1).getContent();
                TableView<Instantane.VueAlerte> tableAlertes =
                        (TableView<Instantane.VueAlerte>) panneau.getTabs().get(2).getContent();
                TableView<Instantane.VueMembre> tableMembres =
                        (TableView<Instantane.VueMembre>) panneau.getTabs().get(3).getContent();

                // Inversion chronologique
                assertEquals("T3", tableTx.getItems().get(0).id());
                assertEquals("T1", tableTx.getItems().get(2).id());
                assertEquals(1, tableOrdres.getItems().size());
                assertEquals(TypeAlerte.CONTRAT_DEFAUT, tableAlertes.getItems().get(0).type());
                assertEquals(1, tableMembres.getItems().size());

                // Force l'évaluation des cellValueFactory et rowFactory
                tableTx.getColumns().forEach(col -> assertTrue(col.getCellData(0) != null));
                tableOrdres.getColumns().forEach(col -> assertTrue(col.getCellData(0) != null));
                tableAlertes.getColumns().forEach(col -> assertTrue(col.getCellData(0) != null));
                tableMembres.getColumns().forEach(col -> assertTrue(col.getCellData(0) != null));
                assertEquals(4, panneau.getTabs().size());
            } finally {
                latch.countDown();
            }
        });
        assertTrue(latch.await(5, TimeUnit.SECONDS));
    }
}
