package fr.ensta.agora.reseau;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.ensta.agora.commun.Montant;
import org.junit.jupiter.api.Test;

class ReseauExterneTest {

    @Test
    void initialiseSonIdentifiantEtUnSoldeNul() {
        ReseauExterne reseau = new ReseauExterne("EDF");

        assertEquals("EDF", reseau.identifiant());
        assertEquals(Montant.zero(), reseau.encaisse());
        assertTrue(reseau.peutFournir(-1));
        assertTrue(reseau.peutFournir(Double.POSITIVE_INFINITY));
    }

    @Test
    void crediteEtDebiteLeCumulSansRefuserUnSoldeNegatif() {
        ReseauExterne reseau = new ReseauExterne("EDF");
        reseau.crediter(Montant.de(12.50));
        reseau.debiter(Montant.de(20));

        assertEquals(Montant.de(-7.50), reseau.encaisse());
    }

    @Test
    void refuseUnIdentifiantVide() {
        assertThrows(IllegalArgumentException.class, () -> new ReseauExterne(" "));
        assertThrows(IllegalArgumentException.class, () -> new ReseauExterne(null));
    }
}
