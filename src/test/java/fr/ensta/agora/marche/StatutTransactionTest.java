package fr.ensta.agora.marche;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static fr.ensta.agora.marche.StatutTransaction.ACCEPTEE;
import static fr.ensta.agora.marche.StatutTransaction.ANNULEE;
import static fr.ensta.agora.marche.StatutTransaction.EXECUTEE;
import static fr.ensta.agora.marche.StatutTransaction.PROPOSEE;
import static fr.ensta.agora.marche.StatutTransaction.REJETEE_RESEAU;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests de la table des transitions : on vérifie les 25 combinaisons départ → arrivée. */
class StatutTransactionTest {

    @Test
    @DisplayName("toutes les transitions autorisées et interdites, une par une")
    void tableDesTransitions() {
        // Lignes = état de départ, colonnes = état visé, dans l'ordre de l'enum :
        // PROPOSEE, ACCEPTEE, EXECUTEE, ANNULEE, REJETEE_RESEAU
        boolean[][] autorise = {
                /* PROPOSEE       */ {false, true, true, true, true},
                /* ACCEPTEE       */ {false, false, true, true, true},
                /* EXECUTEE       */ {false, false, false, false, false},
                /* ANNULEE        */ {false, false, false, false, false},
                /* REJETEE_RESEAU */ {false, false, false, false, false}};
        StatutTransaction[] statuts = StatutTransaction.values();
        assertEquals(5, statuts.length);
        for (int depart = 0; depart < statuts.length; depart++) {
            for (int arrivee = 0; arrivee < statuts.length; arrivee++) {
                assertEquals(autorise[depart][arrivee], statuts[depart].peutPasserA(statuts[arrivee]),
                        statuts[depart] + " -> " + statuts[arrivee]);
            }
        }
    }

    @Test
    @DisplayName("une cible absente n'est jamais autorisée")
    void cibleAbsente() {
        for (StatutTransaction statut : StatutTransaction.values()) {
            assertFalse(statut.peutPasserA(null));
        }
    }

    @Test
    @DisplayName("seuls EXECUTEE, ANNULEE et REJETEE_RESEAU sont terminaux")
    void etatsTerminaux() {
        assertFalse(PROPOSEE.estTerminal());
        assertFalse(ACCEPTEE.estTerminal());
        assertTrue(EXECUTEE.estTerminal());
        assertTrue(ANNULEE.estTerminal());
        assertTrue(REJETEE_RESEAU.estTerminal());
    }
}
