package fr.ensta.agora.contrat;

import fr.ensta.agora.commun.Montant;
import fr.ensta.agora.exception.ContratExpireException;
import fr.ensta.agora.marche.Transaction;
import fr.ensta.agora.membre.MembreCommunaute;
import fr.ensta.agora.membre.ProsommateurResidentiel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests de Contrat : validité temporelle, délégation des prix à la stratégie, facturation d'une Transaction.
 * Valeurs de référence : PrixFixe.standard() = 0,12 € vente / 0,14 € achat.
 */
class ContratTest {

    // Période de test : début inclus, fin exclue
    private static final Instant DEBUT = Instant.parse("2027-01-01T00:00:00Z");
    private static final Instant FIN = Instant.parse("2027-12-31T00:00:00Z");

    private MembreCommunaute membre;
    private MembreCommunaute autre;
    private StrategieTarification tarif;
    private Contrat contrat;

    @BeforeEach
    void preparer() {
        membre = foyer("M1");
        autre = foyer("M2");
        tarif = PrixFixe.standard();
        contrat = new Contrat("CTR-1", membre, DEBUT, FIN, tarif);
    }

    private static MembreCommunaute foyer(String id) {
        return new ProsommateurResidentiel(id, "Foyer " + id, Montant.de(20), 2);
    }

    /** Échange de 10 kWh injectés pour 9,5 kWh livrés. */
    private static Transaction echange(MembreCommunaute vendeur, MembreCommunaute acheteur, Instant instant) {
        return new Transaction(vendeur, acheteur, null, null, 10, 9.5, null, instant);
    }

    /** Un contrat incomplet est refusé, un contrat complet rend ce qu'on lui a donné. */
    @Test
    void constructeurValideEtStocke() {
        assertThrows(IllegalArgumentException.class, () -> new Contrat(" ", membre, DEBUT, FIN, tarif));
        assertThrows(IllegalArgumentException.class, () -> new Contrat("C", null, DEBUT, FIN, tarif));
        assertThrows(IllegalArgumentException.class, () -> new Contrat("C", membre, DEBUT, FIN, null));
        assertEquals("CTR-1", contrat.id());
        assertSame(membre, contrat.membre());
        assertEquals(DEBUT, contrat.dateDebut());
    }

    /** GIVEN dateFin <= dateDebut, WHEN on construit le contrat, THEN IllegalArgumentException. */
    @Test
    void constructeurRefuseDateFinNonPosterieure() {
        assertThrows(IllegalArgumentException.class, () -> new Contrat("C", membre, DEBUT, DEBUT, tarif));
        assertThrows(IllegalArgumentException.class, () -> new Contrat("C", membre, FIN, DEBUT, tarif));
    }

    /** GIVEN instant == dateDebut, WHEN estValide, THEN true (borne de début incluse). */
    @Test
    void estValideAuDebutInclus() {
        assertTrue(contrat.estValide(DEBUT));
    }

    /** GIVEN instant == dateFin - 1 seconde, WHEN estValide, THEN true. */
    @Test
    void estValideJusteAvantLaFin() {
        assertTrue(contrat.estValide(FIN.minusSeconds(1)));
    }

    /** GIVEN instant == dateFin, WHEN estValide, THEN false (borne de fin exclue). */
    @Test
    void estInvalideALaFinExclue() {
        assertFalse(contrat.estValide(FIN));
    }

    /** GIVEN instant avant dateDebut, WHEN estValide, THEN false. */
    @Test
    void estInvalideAvantLeDebut() {
        assertFalse(contrat.estValide(DEBUT.minusSeconds(1)));
    }

    /** GIVEN instant hors période, WHEN verifierValidite, THEN ContratExpireException. */
    @Test
    void verifierValiditeLeveExceptionSiExpire() {
        assertThrows(ContratExpireException.class, () -> contrat.verifierValidite(FIN));
    }

    /** GIVEN instant dans la période, WHEN verifierValidite, THEN aucune exception. */
    @Test
    void verifierValiditeNeLevePasSiValide() {
        assertDoesNotThrow(() -> contrat.verifierValidite(DEBUT));
    }

    /** GIVEN PrixFixe.standard(), WHEN prixVente à un instant valide, THEN 0,12 €. */
    @Test
    void prixVenteDelegueALaStrategie() throws ContratExpireException {
        assertEquals(Montant.de(0.12), contrat.prixVente(DEBUT));
    }

    /** GIVEN PrixFixe.standard(), WHEN prixAchat à un instant valide, THEN 0,14 €. */
    @Test
    void prixAchatDelegueALaStrategie() throws ContratExpireException {
        assertEquals(Montant.de(0.14), contrat.prixAchat(DEBUT));
    }

    /** GIVEN contrat expiré, WHEN prixVente ou prixAchat, THEN ContratExpireException (jamais de prix hors contrat). */
    @Test
    void prixLeveExceptionSiExpire() {
        assertThrows(ContratExpireException.class, () -> contrat.prixVente(FIN));
        assertThrows(ContratExpireException.class, () -> contrat.prixAchat(FIN));
    }

    /**
     * GIVEN le membre est ACHETEUR d'une transaction (10 kWh injectés, 9,5 kWh livrés),
     * WHEN facturer, THEN 10 × 0,14 = 1,40 € : les pertes en ligne sont à sa charge (et non 9,5 × 0,14).
     */
    @Test
    void facturerAcheteurPaieLaQuantiteInjectee() throws ContratExpireException {
        assertEquals(Montant.de(1.40), contrat.facturer(echange(autre, membre, DEBUT)));
    }

    /** GIVEN le membre est VENDEUR (10 kWh injectés), WHEN facturer, THEN 10 × 0,12 = 1,20 €. */
    @Test
    void facturerVendeurRecoitLaQuantiteInjectee() throws ContratExpireException {
        assertEquals(Montant.de(1.20), contrat.facturer(echange(membre, autre, DEBUT)));
    }

    /** GIVEN le membre n'est ni vendeur ni acheteur de la transaction, WHEN facturer, THEN IllegalArgumentException. */
    @Test
    void facturerRefuseUneTransactionEtrangere() {
        Transaction etrangere = echange(autre, foyer("M3"), DEBUT);
        assertThrows(IllegalArgumentException.class, () -> contrat.facturer(etrangere));
    }

    /** GIVEN transaction datée hors validité du contrat, WHEN facturer, THEN ContratExpireException. */
    @Test
    void facturerLeveExceptionSiContratExpireALInstantDeLaTransaction() {
        Transaction tardive = echange(membre, autre, FIN);
        assertThrows(ContratExpireException.class, () -> contrat.facturer(tardive));
    }

    /** GIVEN nouvelle date postérieure à dateFin, WHEN prolonger, THEN dateFin mise à jour et instant précédemment invalide devient valide. */
    @Test
    void prolongerAccepteUneDatePosterieure() {
        Instant nouvelleFin = FIN.plusSeconds(3600);
        contrat.prolonger(nouvelleFin);
        assertEquals(nouvelleFin, contrat.dateFin());
        assertTrue(contrat.estValide(FIN));
    }

    /** GIVEN nouvelle date antérieure ou égale à dateFin, WHEN prolonger, THEN IllegalArgumentException et dateFin inchangée. */
    @Test
    void prolongerRefuseUneDateNonPosterieure() {
        assertThrows(IllegalArgumentException.class, () -> contrat.prolonger(FIN));
        assertThrows(IllegalArgumentException.class, () -> contrat.prolonger(DEBUT));
        assertEquals(FIN, contrat.dateFin());
    }

    /** WHEN tarif(), THEN renvoie exactement la stratégie passée à la construction (même référence). */
    @Test
    void tarifRenvoieLaStrategieDeLaConstruction() {
        assertSame(tarif, contrat.tarif());
    }
}