package fr.ensta.agora.commun;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests de Montant : arrondi, opérations, comparaison et affichage. */
class MontantTest {

    @Test
    @DisplayName("0,1 + 0,2 vaut exactement 0,3 (ce qui est faux avec des double)")
    void additionExacte() {
        assertEquals(Montant.de(0.3), Montant.de(0.1).ajouter(Montant.de(0.2)));
        assertNotEquals(0.3, 0.1 + 0.2);
    }

    @Test
    @DisplayName("la valeur est arrondie à 4 décimales, au pair en cas d'égalité")
    void arrondi() {
        assertEquals(new BigDecimal("0.1234"), Montant.de(0.12344).valeur());
        assertEquals(new BigDecimal("0.0002"), Montant.de(0.00025).valeur());
        assertEquals(new BigDecimal("0.0004"), Montant.de(0.00035).valeur());
        assertThrows(IllegalArgumentException.class, () -> new Montant(null));
    }

    @Test
    @DisplayName("les opérations renvoient un nouveau montant et laissent l'original intact")
    void operations() {
        Montant prix = Montant.de(0.12);
        assertEquals(Montant.de(0.42), prix.multiplier(3.5));
        assertEquals(Montant.de(-0.02), prix.soustraire(Montant.de(0.14)));
        assertEquals(Montant.de(-0.12), prix.oppose());
        assertEquals(Montant.de(0.12), prix);
    }

    @Test
    @DisplayName("signe et nullité")
    void signe() {
        assertTrue(Montant.de(-1).estNegatif());
        assertFalse(Montant.zero().estNegatif());
        assertTrue(Montant.zero().estNul());
        assertFalse(Montant.de(1).estNul());
    }

    @Test
    @DisplayName("égalité par valeur, hashCode cohérent, comparaison numérique")
    void comparaison() {
        Montant un = Montant.de(1);
        Montant memeValeur = new Montant(new BigDecimal("1.00"));
        assertEquals(un, memeValeur);
        assertEquals(un.hashCode(), memeValeur.hashCode());
        assertNotEquals(un, Montant.de(2));
        assertFalse(un.equals("1"));
        assertTrue(un.compareTo(Montant.de(2)) < 0);
        assertEquals(0, un.compareTo(memeValeur));
    }

    @Test
    @DisplayName("affichage en euros avec 2 décimales et une virgule")
    void affichage() {
        assertEquals("0,14 €", Montant.de(0.14).toString());
        assertEquals("-12,50 €", Montant.de(-12.5).toString());
        assertEquals("0,00 €", Montant.de(-0.002).toString());
    }
}
