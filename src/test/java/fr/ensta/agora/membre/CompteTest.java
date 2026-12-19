package fr.ensta.agora.membre;

import static org.junit.jupiter.api.Assertions.fail;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests de Compte : solde, crédit, débit, seuil de découvert.
 * Constructeur supposé : Compte(proprietaireId, soldeInitial, seuilDecouvert).
 */
class CompteTest {

    @BeforeEach
    void preparer() {
        // TODO : créer un Compte "MEMBRE-1", solde initial 10,00 €, seuil de découvert -5,00 €.
    }

    /** WHEN solde(), THEN renvoie le solde initial. */
    @Test
    void soldeInitialEstConserve() { fail("À implémenter"); }

    /** GIVEN solde 10 €, WHEN crediter(5 €), THEN solde = 15 €. */
    @Test
    void crediterAugmenteLeSolde() { fail("À implémenter"); }

    /** GIVEN solde 10 €, WHEN debiter(4 €), THEN solde = 6 €. */
    @Test
    void debiterDiminueLeSolde() { fail("À implémenter"); }

    /** GIVEN solde 10 € et seuil -5 €, WHEN debiter(15 €), THEN solde = -5 € (limite exactement atteinte, autorisée). */
    @Test
    void debiterJusqueAuSeuilEstAutorise() { fail("À implémenter"); }

    /** GIVEN solde 10 € et seuil -5 €, WHEN debiter(15,01 €), THEN SoldeInsuffisantException. */
    @Test
    void debiterAuDessousDuSeuilEstRefuse() { fail("À implémenter"); }

    /** GIVEN un débit refusé, THEN le solde est inchangé (pas de débit partiel). */
    @Test
    void unDebitRefuseNeModifiePasLeSolde() { fail("À implémenter"); }

    /** GIVEN SoldeInsuffisantException levée, THEN elle contient l'identifiant du titulaire et le montant manquant (utile pour l'alerte). */
    @Test
    void lExceptionPorteLIdentifiantDuTitulaire() { fail("À implémenter"); }

    /** GIVEN un montant négatif, WHEN crediter ou debiter, THEN IllegalArgumentException. */
    @Test
    void montantNegatifRefuse() { fail("À implémenter"); }

    /** GIVEN un montant nul, WHEN crediter ou debiter, THEN aucun effet. */
    @Test
    void montantNulSansEffet() { fail("À implémenter"); }

    /** GIVEN un seuil de découvert positif (incohérent) ou un solde initial sous le seuil, WHEN construction, THEN IllegalArgumentException. */
    @Test
    void constructeurRefuseUnSeuilIncoherent() { fail("À implémenter"); }

    /** GIVEN plusieurs opérations successives, THEN le solde final = initial + crédits - débits (BigDecimal, pas d'erreur d'arrondi : 0,1 + 0,2 = 0,3). */
    @Test
    void pasDErreurDArrondi() { fail("À implémenter"); }
}