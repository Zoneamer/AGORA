package fr.ensta.agora.simulation;

import fr.ensta.agora.commun.Montant;
import fr.ensta.agora.marche.Transaction;
import fr.ensta.agora.membre.MembreCommunaute;
import fr.ensta.agora.testutil.Doublures.AgoraTest;
import fr.ensta.agora.testutil.Doublures.EdfTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static fr.ensta.agora.testutil.Doublures.T0;
import static fr.ensta.agora.testutil.Doublures.assertMontant;
import static fr.ensta.agora.testutil.Doublures.foyer;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests d'IndicateursPerformance. Un petit scénario chiffré à la main : le membre I1 produit,
 * le membre I2 consomme, Agora rachète un surplus, EDF comble un déficit.
 * Prix de référence : vente 0,12 €, achat 0,14 €.
 */
class IndicateursPerformanceTest {

    private IndicateursPerformance indicateurs;
    private MembreCommunaute i1;
    private MembreCommunaute i2;
    private MembreCommunaute i3;
    private List<MembreCommunaute> membres;
    private List<Transaction> transactions;

    @BeforeEach
    void preparerScenario() {
        indicateurs = new IndicateursPerformance(Montant.de(0.12), Montant.de(0.14));
        AgoraTest agora = new AgoraTest();
        EdfTest edf = new EdfTest();
        i1 = foyer("I1");
        i2 = foyer("I2");
        i3 = foyer("I3");
        membres = List.of(i1, i2, i3);

        // Relevés du pas : I1 produit 5 et consomme 1 ; I2 consomme 4 ; I3 a un relevé périmé (1 h plus tôt)
        i1.historique().enregistrer(T0, 5, 1);
        i2.historique().enregistrer(T0, 0, 4);
        i3.historique().enregistrer(T0.minusSeconds(3600), 100, 100);

        // T1 : I1 vend 2 kWh à I2, qui en reçoit 1,9 (0,1 de pertes) : I2 paie 0,14 x 2, I1 reçoit 0,12 x 2
        Transaction t1 = new Transaction(i1, i2, null, null, 2.0, 1.9, null, T0);
        t1.executer();
        t1.enregistrerReglement(Montant.de(0.28), Montant.de(0.24));
        // T2 : Agora rachète 2 kWh de surplus à I1 (0,12 x 2)
        Transaction t2 = new Transaction(i1, agora, null, null, 2.0, 2.0, null, T0);
        t2.executer();
        t2.enregistrerReglement(Montant.zero(), Montant.de(0.24));
        // T3 : EDF fournit 2,1 kWh à I2 (0,14 x 2,1)
        Transaction t3 = new Transaction(edf, i2, null, null, 2.1, 2.1, null, T0);
        t3.executer();
        t3.enregistrerReglement(Montant.de(0.294), Montant.zero());
        // T4 : rejetée par le réseau, ne doit rien compter
        Transaction t4 = new Transaction(i1, i2, null, null, 5, 5, null, T0);
        t4.rejeterReseau();
        // T5 : exécutée mais jamais réglée : compte pour les énergies, pas pour les gains
        Transaction t5 = new Transaction(i1, i2, null, null, 1, 1, null, T0);
        t5.executer();
        transactions = List.of(t1, t2, t3, t4, t5);
    }

    @Test
    @DisplayName("des indicateurs neufs sont tous à zéro")
    void indicateursNeufs() {
        assertEquals(0.0, indicateurs.productionTotaleKwh());
        assertEquals(0.0, indicateurs.consommationTotaleKwh());
        assertEquals(0.0, indicateurs.tauxAutoconsommation());
        assertMontant(0, indicateurs.economieCommunaute());
        assertMontant(0, indicateurs.economieMembre(i1));
    }

    @Test
    @DisplayName("production et consommation viennent du relevé du pas ; un relevé périmé est ignoré")
    void productionEtConsommation() {
        indicateurs.enregistrerPas(membres, transactions, T0);
        assertEquals(5.0, indicateurs.productionTotaleKwh());
        assertEquals(5.0, indicateurs.consommationTotaleKwh());
    }

    @Test
    @DisplayName("les énergies rachetée par Agora et fournie par EDF, et les pertes, ne comptent que les transactions exécutées")
    void energiesEtPertes() {
        indicateurs.enregistrerPas(membres, transactions, T0);
        assertEquals(2.0, indicateurs.energieRacheteeParAgoraKwh(), 1e-9);
        assertEquals(2.1, indicateurs.energieFournieParEdfKwh(), 1e-9);
        assertEquals(0.1, indicateurs.pertesTotalesKwh(), 1e-9);
    }

    @Test
    @DisplayName("l'autoconsommation est la part de production qui n'a pas été revendue à Agora")
    void autoconsommation() {
        indicateurs.enregistrerPas(membres, transactions, T0);
        assertEquals(0.6, indicateurs.tauxAutoconsommation(), 1e-9); // 1 - 2/5
    }

    @Test
    @DisplayName("l'autoconsommation est bornée à 0 si Agora rachète plus que la production mesurée")
    void autoconsommationBornee() throws Exception {
        MembreCommunaute vendeur = foyer("V");
        vendeur.historique().enregistrer(T0, 1, 0);
        Transaction gros = new Transaction(vendeur, new AgoraTest(), null, null, 50, 50, null, T0);
        gros.executer();
        indicateurs.enregistrerPas(List.of(vendeur), List.of(gros), T0);
        assertEquals(0.0, indicateurs.tauxAutoconsommation());
    }

    @Test
    @DisplayName("sans production, l'autoconsommation vaut 0")
    void autoconsommationSansProduction() {
        indicateurs.enregistrerPas(List.of(), List.of(), T0);
        assertEquals(0.0, indicateurs.tauxAutoconsommation());
    }

    @Test
    @DisplayName("un vendeur payé au tarif de référence ne gagne ni ne perd par rapport au scénario sans communauté")
    void economieDuVendeur() {
        indicateurs.enregistrerPas(membres, transactions, T0);
        assertMontant(0, indicateurs.economieMembre(i1));
    }

    @Test
    @DisplayName("un acheteur facturé sur l'énergie injectée paie ses pertes : économie négative")
    void economieDeLAcheteur() {
        indicateurs.enregistrerPas(membres, transactions, T0);
        assertMontant(-0.014, indicateurs.economieMembre(i2)); // 0,14 x 0,1 kWh de pertes
        assertMontant(-0.014, indicateurs.economieCommunaute());
    }

    @Test
    @DisplayName("un membre sans transaction a une économie nulle")
    void economieMembreInconnu() {
        indicateurs.enregistrerPas(membres, transactions, T0);
        assertMontant(0, indicateurs.economieMembre(i3));
    }

    @Test
    @DisplayName("les cumuls s'additionnent d'un pas à l'autre")
    void cumuls() {
        indicateurs.enregistrerPas(membres, transactions, T0);
        indicateurs.enregistrerPas(membres, transactions, T0);
        assertEquals(10.0, indicateurs.productionTotaleKwh());
        assertEquals(4.0, indicateurs.energieRacheteeParAgoraKwh(), 1e-9);
        assertMontant(-0.028, indicateurs.economieCommunaute());
    }

    @Test
    @DisplayName("réinitialiser remet tous les cumuls à zéro")
    void reinitialiser() {
        indicateurs.enregistrerPas(membres, transactions, T0);
        indicateurs.reinitialiser();
        assertEquals(0.0, indicateurs.productionTotaleKwh());
        assertEquals(0.0, indicateurs.consommationTotaleKwh());
        assertEquals(0.0, indicateurs.energieRacheteeParAgoraKwh());
        assertEquals(0.0, indicateurs.energieFournieParEdfKwh());
        assertEquals(0.0, indicateurs.pertesTotalesKwh());
        assertMontant(0, indicateurs.economieCommunaute());
        assertMontant(0, indicateurs.economieMembre(i2));
    }

    @Test
    @DisplayName("les paramètres invalides sont refusés")
    void validation() {
        assertThrows(IllegalArgumentException.class, () -> new IndicateursPerformance(null, Montant.de(1)));
        assertThrows(IllegalArgumentException.class, () -> new IndicateursPerformance(Montant.de(1), null));
        assertThrows(IllegalArgumentException.class, () -> new IndicateursPerformance(Montant.de(-1), Montant.de(1)));
        assertThrows(IllegalArgumentException.class, () -> new IndicateursPerformance(Montant.de(1), Montant.de(-1)));
        assertThrows(IllegalArgumentException.class, () -> indicateurs.enregistrerPas(null, transactions, T0));
        assertThrows(IllegalArgumentException.class, () -> indicateurs.enregistrerPas(membres, null, T0));
        assertThrows(IllegalArgumentException.class, () -> indicateurs.enregistrerPas(membres, transactions, null));
        assertThrows(IllegalArgumentException.class, () -> indicateurs.economieMembre(null));
    }
}
