package fr.ensta.agora.marche;

import static org.junit.jupiter.api.Assertions.fail;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests de Transaction : statut initial, transitions autorisées et interdites
 * (PROPOSEE, ACCEPTEE, EXECUTEE, ANNULEE, REJETEE_RESEAU), calcul des pertes, validation.
 */
class TransactionTest {

    @BeforeEach
    void preparer() {
        // TODO : créer deux Contrepartie factices (vendeur, acheteur) et une Transaction
        //        (10 kWh injectés, 9,5 kWh livrés, prix 0,13 €/kWh).
    }

    /** WHEN on crée une transaction, THEN son statut est PROPOSEE. */
    @Test
    void statutInitialPropose() { fail("À implémenter"); }

    /** GIVEN PROPOSEE, WHEN accepter puis executer, THEN statuts successifs ACCEPTEE puis EXECUTEE. */
    @Test
    void cheminNominalProposeeAccepteeExecutee() { fail("À implémenter"); }

    /** GIVEN PROPOSEE, WHEN annuler, THEN ANNULEE. */
    @Test
    void annulerDepuisPropose() { fail("À implémenter"); }

    /** GIVEN PROPOSEE, WHEN rejeterReseau, THEN REJETEE_RESEAU. */
    @Test
    void rejeterReseauDepuisPropose() { fail("À implémenter"); }

    /** GIVEN EXECUTEE, WHEN annuler, THEN IllegalStateException et statut inchangé (on n'annule pas un échange réalisé). */
    @Test
    void annulerUneTransactionExecuteeEstInterdit() { fail("À implémenter"); }

    /** GIVEN ANNULEE, WHEN executer, THEN IllegalStateException. */
    @Test
    void executerUneTransactionAnnuleeEstInterdit() { fail("À implémenter"); }

    /** GIVEN REJETEE_RESEAU, WHEN executer, THEN IllegalStateException. */
    @Test
    void executerUneTransactionRejeteeEstInterdit() { fail("À implémenter"); }

    /** GIVEN 10 kWh injectés et 9,5 kWh livrés, WHEN pertes(), THEN 0,5 kWh. */
    @Test
    void pertesEgalInjecteMoinsLivre() { fail("À implémenter"); }

    /** GIVEN quantiteLivree > quantiteInjectee, WHEN construction, THEN IllegalArgumentException (impossible physiquement). */
    @Test
    void constructeurRefuseLivreSuperieurAInjecte() { fail("À implémenter"); }

    /** GIVEN quantité négative ou nulle, WHEN construction, THEN IllegalArgumentException. */
    @Test
    void constructeurRefuseUneQuantiteInvalide() { fail("À implémenter"); }

    /** GIVEN vendeur == acheteur, WHEN construction, THEN IllegalArgumentException. */
    @Test
    void constructeurRefuseVendeurEgalAcheteur() { fail("À implémenter"); }

    /** GIVEN transaction de réseau sans pertes (même zone), THEN pertes() = 0 et injecté == livré. */
    @Test
    void pasDePertesDansUneMemeZone() { fail("À implémenter"); }
}