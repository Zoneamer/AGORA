package fr.ensta.agora.membre;

import fr.ensta.agora.commun.Montant;
import fr.ensta.agora.exception.SoldeInsuffisantException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static fr.ensta.agora.testutil.Doublures.assertMontant;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests de Compte : un solde ne descend jamais sous le seuil de découvert. */
class CompteTest {

    private Compte compte;

    @BeforeEach
    void creerCompte() {
        // solde 10 €, découvert autorisé jusqu'à -5 €
        compte = new Compte("M1", Montant.de(10), Montant.de(-5));
    }

    @Test
    @DisplayName("un compte neuf expose son solde, son seuil et ce qu'il reste à dépenser")
    void compteNeuf() {
        assertMontant(10, compte.solde());
        assertMontant(-5, compte.seuilDecouvert());
        assertMontant(15, compte.soldeDisponible());
    }

    @Test
    @DisplayName("le constructeur refuse les paramètres invalides")
    void constructeurRefuseLesParametresInvalides() {
        assertThrows(IllegalArgumentException.class, () -> new Compte(null, Montant.de(1), Montant.zero()));
        assertThrows(IllegalArgumentException.class, () -> new Compte("  ", Montant.de(1), Montant.zero()));
        assertThrows(IllegalArgumentException.class, () -> new Compte("x", null, Montant.zero()));
        assertThrows(IllegalArgumentException.class, () -> new Compte("x", Montant.de(1), null));
        // un seuil de découvert est un minimum : il ne peut pas être positif
        assertThrows(IllegalArgumentException.class, () -> new Compte("x", Montant.de(1), Montant.de(1)));
        // on n'ouvre pas un compte déjà sous son seuil
        assertThrows(IllegalArgumentException.class, () -> new Compte("x", Montant.de(-10), Montant.de(-5)));
    }

    @Test
    @DisplayName("un seuil nul (aucun découvert) est accepté")
    void seuilNulAccepte() {
        Compte sansDecouvert = new Compte("x", Montant.zero(), Montant.zero());
        assertMontant(0, sansDecouvert.soldeDisponible());
    }

    @Test
    @DisplayName("créditer ajoute au solde")
    void crediter() {
        compte.crediter(Montant.de(5));
        assertMontant(15, compte.solde());
    }

    @Test
    @DisplayName("créditer refuse un montant absent ou négatif")
    void crediterRefuseLesMontantsInvalides() {
        assertThrows(IllegalArgumentException.class, () -> compte.crediter(null));
        assertThrows(IllegalArgumentException.class, () -> compte.crediter(Montant.de(-1)));
        assertMontant(10, compte.solde());
    }

    @Test
    @DisplayName("débiter retire du solde, jusqu'au seuil exact inclus")
    void debiterJusquAuSeuil() throws SoldeInsuffisantException {
        compte.debiter(Montant.de(4));
        assertMontant(6, compte.solde());
        compte.debiter(Montant.de(11)); // 6 - 11 = -5 : pile le seuil
        assertMontant(-5, compte.solde());
    }

    @Test
    @DisplayName("débiter sous le seuil est refusé et laisse le compte intact")
    void debiterSousLeSeuil() throws SoldeInsuffisantException {
        compte.debiter(Montant.de(15)); // solde -5 : seuil atteint
        assertThrows(SoldeInsuffisantException.class, () -> compte.debiter(Montant.de(0.01)));
        assertMontant(-5, compte.solde());
    }

    @Test
    @DisplayName("débiter refuse un montant absent ou négatif")
    void debiterRefuseLesMontantsInvalides() {
        assertThrows(IllegalArgumentException.class, () -> compte.debiter(null));
        assertThrows(IllegalArgumentException.class, () -> compte.debiter(Montant.de(-1)));
        assertMontant(10, compte.solde());
    }

    @Test
    @DisplayName("peutDebiter prédit le résultat de debiter sans rien modifier")
    void peutDebiter() {
        assertTrue(compte.peutDebiter(Montant.zero()));
        assertTrue(compte.peutDebiter(Montant.de(15)));   // pile le seuil
        assertFalse(compte.peutDebiter(Montant.de(15.01)));
        assertFalse(compte.peutDebiter(Montant.de(-1)));  // debiter lèverait IllegalArgumentException
        assertFalse(compte.peutDebiter(null));
        assertMontant(10, compte.solde());
    }
}
