package fr.ensta.agora.marche;

import fr.ensta.agora.commun.Montant;
import fr.ensta.agora.commun.TypeOrdre;
import fr.ensta.agora.membre.ProsommateurResidentiel;
import fr.ensta.agora.testutil.Doublures.EdfTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static fr.ensta.agora.testutil.Doublures.T0;
import static fr.ensta.agora.testutil.Doublures.assertMontant;
import static fr.ensta.agora.testutil.Doublures.foyer;
import static fr.ensta.agora.testutil.Doublures.ordre;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests de Transaction : validation à la création, cycle de vie du statut, règlement unique. */
class TransactionTest {

    private ProsommateurResidentiel vendeur;
    private ProsommateurResidentiel acheteur;
    private Transaction transaction;

    @BeforeEach
    void creerTransaction() {
        vendeur = foyer("VENDEUR");
        acheteur = foyer("ACHETEUR");
        transaction = new Transaction(vendeur, acheteur, null, null, 10.0, 9.5, null, T0);
    }

    private Transaction simple(double injectee, double livree) {
        return new Transaction(vendeur, acheteur, null, null, injectee, livree, null, T0);
    }

    // ----- Création -----

    @Test
    @DisplayName("une transaction neuve est PROPOSEE et expose tous ses attributs")
    void transactionNeuve() {
        Ordre offre = ordre(TypeOrdre.OFFRE, vendeur, 10);
        Ordre demande = ordre(TypeOrdre.DEMANDE, acheteur, 9.5);
        Transaction complete = new Transaction(vendeur, acheteur, offre, demande, 10.0, 9.5, null, T0);
        assertEquals(StatutTransaction.PROPOSEE, complete.statut());
        assertSame(vendeur, complete.vendeur());
        assertSame(acheteur, complete.acheteur());
        assertSame(offre, complete.ordreOffre());
        assertSame(demande, complete.ordreDemande());
        assertEquals(10.0, complete.quantiteInjectee());
        assertEquals(9.5, complete.quantiteLivree());
        assertNull(complete.chemin());
        assertEquals(T0, complete.instant());
        assertNull(complete.montantPaye());
        assertNull(complete.montantRecu());
    }

    @Test
    @DisplayName("les pertes sont la différence entre l'injecté et le livré")
    void pertes() {
        assertEquals(0.5, transaction.pertes(), 1e-9);
        assertEquals(0.0, simple(3, 3).pertes());
        assertEquals(2.0, simple(2, 0).pertes()); // pertes totales : rien n'arrive
    }

    @Test
    @DisplayName("les identifiants ont le format TX-nnnnnn et sont uniques")
    void identifiants() {
        assertTrue(transaction.id().matches("TX-\\d{6}"));
        assertFalse(transaction.id().equals(simple(1, 1).id()));
    }

    @Test
    @DisplayName("EDF peut être vendeur sans ordre de vente")
    void edfVendeur() {
        Transaction deEdf = new Transaction(new EdfTest(), acheteur, null, null, 2, 2, null, T0);
        assertNull(deEdf.ordreOffre());
        assertEquals("EDF", deEdf.vendeur().identifiant());
    }

    @Test
    @DisplayName("le constructeur refuse un vendeur ou un acheteur absent, ou identique")
    void constructeurRefuseLesParties() {
        assertThrows(IllegalArgumentException.class, () -> new Transaction(null, acheteur, null, null, 1, 1, null, T0));
        assertThrows(IllegalArgumentException.class, () -> new Transaction(vendeur, null, null, null, 1, 1, null, T0));
        assertThrows(IllegalArgumentException.class, () -> new Transaction(vendeur, vendeur, null, null, 1, 1, null, T0));
        // deux objets distincts mais de même identifiant : c'est la même contrepartie
        ProsommateurResidentiel jumeau = foyer("VENDEUR");
        assertThrows(IllegalArgumentException.class, () -> new Transaction(vendeur, jumeau, null, null, 1, 1, null, T0));
    }

    @Test
    @DisplayName("le constructeur refuse un instant absent")
    void constructeurRefuseUnInstantAbsent() {
        assertThrows(IllegalArgumentException.class, () -> new Transaction(vendeur, acheteur, null, null, 1, 1, null, null));
    }

    @Test
    @DisplayName("le constructeur refuse les quantités invalides")
    void constructeurRefuseLesQuantites() {
        assertThrows(IllegalArgumentException.class, () -> simple(0, 0));
        assertThrows(IllegalArgumentException.class, () -> simple(-1, 0));
        assertThrows(IllegalArgumentException.class, () -> simple(Double.NaN, 1));
        assertThrows(IllegalArgumentException.class, () -> simple(1, 1.1));    // livré > injecté
        assertThrows(IllegalArgumentException.class, () -> simple(1, -0.1));
        assertThrows(IllegalArgumentException.class, () -> simple(1, Double.NaN));
    }

    @Test
    @DisplayName("les ordres doivent correspondre aux parties : sens et propriétaire")
    void constructeurVerifieLaCoherenceDesOrdres() {
        Ordre venteDuVendeur = ordre(TypeOrdre.OFFRE, vendeur, 5);
        Ordre achatDeLAcheteur = ordre(TypeOrdre.DEMANDE, acheteur, 5);
        // ordre de vente qui n'est pas du vendeur, ou qui est de mauvais sens
        assertThrows(IllegalArgumentException.class, () -> new Transaction(vendeur, acheteur,
                ordre(TypeOrdre.OFFRE, acheteur, 5), null, 1, 1, null, T0));
        assertThrows(IllegalArgumentException.class, () -> new Transaction(vendeur, acheteur,
                ordre(TypeOrdre.DEMANDE, vendeur, 5), null, 1, 1, null, T0));
        // ordre d'achat qui n'est pas de l'acheteur, ou de mauvais sens
        assertThrows(IllegalArgumentException.class, () -> new Transaction(vendeur, acheteur,
                null, ordre(TypeOrdre.DEMANDE, vendeur, 5), 1, 1, null, T0));
        assertThrows(IllegalArgumentException.class, () -> new Transaction(vendeur, acheteur,
                null, ordre(TypeOrdre.OFFRE, acheteur, 5), 1, 1, null, T0));
        // et les deux bons ordres sont acceptés
        assertEquals(StatutTransaction.PROPOSEE,
                new Transaction(vendeur, acheteur, venteDuVendeur, achatDeLAcheteur, 1, 1, null, T0).statut());
    }

    // ----- Cycle de vie -----

    @Test
    @DisplayName("PROPOSEE peut être acceptée puis exécutée")
    void accepterPuisExecuter() {
        transaction.accepter();
        assertEquals(StatutTransaction.ACCEPTEE, transaction.statut());
        transaction.executer();
        assertEquals(StatutTransaction.EXECUTEE, transaction.statut());
    }

    @Test
    @DisplayName("PROPOSEE peut être exécutée directement (appariement automatique)")
    void executerDirectement() {
        transaction.executer();
        assertEquals(StatutTransaction.EXECUTEE, transaction.statut());
    }

    @Test
    @DisplayName("une transaction peut être annulée ou rejetée par le réseau avant exécution")
    void annulerOuRejeter() {
        transaction.annuler();
        assertEquals(StatutTransaction.ANNULEE, transaction.statut());
        Transaction autre = simple(1, 1);
        autre.rejeterReseau();
        assertEquals(StatutTransaction.REJETEE_RESEAU, autre.statut());
    }

    @Test
    @DisplayName("les transitions interdites lèvent IllegalStateException et ne changent rien")
    void transitionsInterdites() {
        transaction.accepter();
        assertThrows(IllegalStateException.class, transaction::accepter);
        assertEquals(StatutTransaction.ACCEPTEE, transaction.statut());
        transaction.executer();
        assertThrows(IllegalStateException.class, transaction::executer);
        assertThrows(IllegalStateException.class, transaction::annuler);
        assertThrows(IllegalStateException.class, transaction::rejeterReseau);
        assertEquals(StatutTransaction.EXECUTEE, transaction.statut());

        Transaction rejetee = simple(1, 1);
        rejetee.rejeterReseau();
        assertThrows(IllegalStateException.class, rejetee::executer);
    }

    // ----- Règlement -----

    @Test
    @DisplayName("le règlement n'est enregistré que sur une transaction exécutée, et une seule fois")
    void reglement() {
        assertThrows(IllegalStateException.class, () -> transaction.enregistrerReglement(Montant.de(1), Montant.de(1)));
        transaction.executer();
        assertThrows(IllegalArgumentException.class, () -> transaction.enregistrerReglement(null, Montant.de(1)));
        assertThrows(IllegalArgumentException.class, () -> transaction.enregistrerReglement(Montant.de(1), null));
        transaction.enregistrerReglement(Montant.de(1.4), Montant.de(1.2));
        assertMontant(1.4, transaction.montantPaye());
        assertMontant(1.2, transaction.montantRecu());
        assertThrows(IllegalStateException.class, () -> transaction.enregistrerReglement(Montant.de(1), Montant.de(1)));
        assertMontant(1.4, transaction.montantPaye()); // le second appel n'a rien écrasé
    }

    // ----- Affichage -----

    @Test
    @DisplayName("toString donne l'identifiant, le statut, les parties et les quantités avec virgule décimale")
    void affichage() {
        String texte = transaction.toString();
        assertTrue(texte.contains(transaction.id()));
        assertTrue(texte.contains("[PROPOSEE]"));
        assertTrue(texte.contains("VENDEUR -> ACHETEUR"));
        assertTrue(texte.contains("10,00 kWh injectés"));
        assertTrue(texte.contains("9,50 kWh livrés"));
    }
}