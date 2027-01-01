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
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static fr.ensta.agora.testutil.Doublures.T0;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PresentateurSimulationTest {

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

    private static PresentateurSimulation creerPresentateur(GestionnaireCommunaute gestionnaire,
                                                            ReseauElectrique reseau,
                                                            AgoraEnergie agora) {
        return new PresentateurSimulation(gestionnaire, reseau, agora);
    }

    @Test
    void cycleUnPasDemarrerArreterEtFermer() throws Exception {
        ReseauElectrique reseau = new ReseauElectrique();
        AgoraEnergie agora = new AgoraEnergie("AGORA", reseau, new ReseauExterne("EDF"),
                new MarcheEnergie(new ProximiteMinPertes()));
        GestionnaireCommunaute gestionnaire = new GestionnaireCommunaute(
                agora, reseau, new MeteoTest(), Horloge.horaire(T0),
                new IndicateursPerformance(Montant.de(0.12), Montant.de(0.14))
        );

        PresentateurSimulation p = creerPresentateur(gestionnaire, reseau, agora);
        assertNull(p.instantane());
        assertFalse(p.enMarcheProperty().get());

        p.initialiser();
        assertNotNull(p.instantane());
        assertTrue(p.instantane().initial());

        // Clamp négatif -> 0 ms
        p.definirDelaiMs(-100);

        CountDownLatch pasRecu = new CountDownLatch(1);
        p.instantaneProperty().addListener((obs, ancien, nouveau) -> {
            if (nouveau != null && !nouveau.initial()) {
                pasRecu.countDown();
            }
        });

        p.unPas();
        assertTrue(pasRecu.await(5, TimeUnit.SECONDS));
        assertEquals(1, p.instantane().numeroPas());

        // Mode continu
        p.definirDelaiMs(10);
        p.demarrer();
        assertTrue(p.enMarcheProperty().get());
        p.demarrer(); // garde : déjà en marche
        p.unPas();    // garde : ignoré si en marche

        Thread.sleep(60);
        p.arreter();
        assertFalse(p.enMarcheProperty().get());
        p.fermer();
    }

    @Test
    void signaleLesErreursDeSimulation() throws Exception {
        ReseauElectrique reseau = new ReseauElectrique();
        AgoraEnergie agora = new AgoraEnergie("AGORA", reseau, new ReseauExterne("EDF"),
                new MarcheEnergie(new ProximiteMinPertes()));
        AtomicBoolean doitEchouer = new AtomicBoolean(true);

        GestionnaireCommunaute gestionnaireFautif = new GestionnaireCommunaute(
                agora, reseau, new MeteoTest(), Horloge.horaire(T0),
                new IndicateursPerformance(Montant.de(0.12), Montant.de(0.14))
        ) {
            @Override
            public fr.ensta.agora.simulation.ResultatPas executerPas() {
                if (doitEchouer.get()) {
                    throw new IllegalStateException("Panne simulée");
                }
                return super.executerPas();
            }
        };

        PresentateurSimulation p = creerPresentateur(gestionnaireFautif, reseau, agora);
        AtomicReference<Throwable> erreurUnPas = new AtomicReference<>();
        CountDownLatch latchUnPas = new CountDownLatch(1);
        p.surErreur(err -> {
            erreurUnPas.set(err);
            latchUnPas.countDown();
        });

        p.unPas();
        assertTrue(latchUnPas.await(5, TimeUnit.SECONDS));
        assertEquals("Panne simulée", erreurUnPas.get().getMessage());

        // Erreur dans la boucle continue -> arrêt automatique + signalement
        CountDownLatch latchBoucle = new CountDownLatch(1);
        p.surErreur(err -> latchBoucle.countDown());
        p.demarrer();
        assertTrue(latchBoucle.await(5, TimeUnit.SECONDS));
        Thread.sleep(50);
        assertFalse(p.enMarcheProperty().get());
        p.fermer();
    }
}
