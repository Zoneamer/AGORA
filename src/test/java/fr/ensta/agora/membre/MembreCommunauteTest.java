
package fr.ensta.agora.membre;

import fr.ensta.agora.commun.Montant;
import fr.ensta.agora.commun.Offre;
import fr.ensta.agora.commun.TypeOrdre;
import fr.ensta.agora.exception.OffreInvalideException;
import fr.ensta.agora.exception.SoldeInsuffisantException;
import fr.ensta.agora.testutil.Doublures.BatterieTest;
import fr.ensta.agora.testutil.Doublures.EquipementFixe;
import fr.ensta.agora.testutil.Doublures.ProducteurFixe;
import fr.ensta.agora.testutil.Doublures.ZoneTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static fr.ensta.agora.testutil.Doublures.HEURE;
import static fr.ensta.agora.testutil.Doublures.assertMontant;
import static fr.ensta.agora.testutil.Doublures.contrat;
import static fr.ensta.agora.testutil.Doublures.foyer;
import static fr.ensta.agora.testutil.Doublures.meteo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests de MembreCommunaute, à travers ProsommateurResidentiel (la classe mère est abstraite).
 * Les équipements sont des doublures au bilan connu : on teste le membre, pas les équipements.
 */
class MembreCommunauteTest {

    private ProsommateurResidentiel membre; // 2 occupants : volume maximal 10 kWh par pas

    @BeforeEach
    void creerMembre() {
        membre = foyer("M1");
    }

    // ----- Identité, compte -----

    @Test
    @DisplayName("un membre expose son identifiant, son nom, son solde et un affichage lisible")
    void identite() {
        assertEquals("M1", membre.identifiant());
        assertEquals("Foyer M1", membre.nom());
        assertMontant(10, membre.solde());
        assertEquals("M1 - Foyer M1 (Résidentiel)", membre.toString());
        assertEquals(0, membre.historique().taille());
    }

    @Test
    @DisplayName("le constructeur refuse un identifiant ou un nom vide")
    void constructeurRefuseIdentiteVide() {
        assertThrows(IllegalArgumentException.class, () -> new ProsommateurResidentiel(null, "x", Montant.zero(), 1));
        assertThrows(IllegalArgumentException.class, () -> new ProsommateurResidentiel(" ", "x", Montant.zero(), 1));
        assertThrows(IllegalArgumentException.class, () -> new ProsommateurResidentiel("x", null, Montant.zero(), 1));
        assertThrows(IllegalArgumentException.class, () -> new ProsommateurResidentiel("x", " ", Montant.zero(), 1));
    }

    @Test
    @DisplayName("créditer et débiter sont délégués au compte")
    void creditEtDebit() throws SoldeInsuffisantException {
        membre.crediter(Montant.de(5));
        assertMontant(15, membre.solde());
        membre.debiter(Montant.de(15));
        assertMontant(0, membre.solde());
    }

    @Test
    @DisplayName("un foyer n'a pas de découvert : il ne peut pas débiter plus que son solde")
    void pasDeDecouvert() {
        assertThrows(SoldeInsuffisantException.class, () -> membre.debiter(Montant.de(10.5)));
        assertMontant(10, membre.solde());
    }

    // ----- Équipements -----

    @Test
    @DisplayName("ajouter range les équipements standard puis les stockages, et equipements() les liste")
    void ajouterEtListerLesEquipements() {
        membre.ajouterEquipement(new EquipementFixe("CONSO", -2));
        membre.ajouterEquipement(new BatterieTest("BAT", 1));
        membre.ajouterEquipement(new ProducteurFixe("PV", 5));
        assertEquals(3, membre.equipements().size());
        // les standards d'abord, les stockages en dernier
        assertEquals("CONSO", membre.equipements().get(0).id());
        assertEquals("PV", membre.equipements().get(1).id());
        assertEquals("BAT", membre.equipements().get(2).id());
    }

    @Test
    @DisplayName("ajouter refuse un équipement absent ou dont l'identifiant existe déjà, stockage compris")
    void ajouterRefuseLesEquipementsInvalides() {
        membre.ajouterEquipement(new EquipementFixe("A", 1));
        membre.ajouterEquipement(new BatterieTest("B", 1));
        assertThrows(IllegalArgumentException.class, () -> membre.ajouterEquipement(null));
        assertThrows(IllegalArgumentException.class, () -> membre.ajouterEquipement(new EquipementFixe("A", 2)));
        assertThrows(IllegalArgumentException.class, () -> membre.ajouterEquipement(new EquipementFixe("B", 2)));
        assertThrows(IllegalArgumentException.class, () -> membre.ajouterEquipement(new BatterieTest("A", 1)));
        assertEquals(2, membre.equipements().size());
    }

    @Test
    @DisplayName("retirerEquipement retire un équipement standard ou un stockage, et signale un inconnu")
    void retirerEquipement() {
        membre.ajouterEquipement(new EquipementFixe("A", 1));
        membre.ajouterEquipement(new BatterieTest("B", 1));
        assertTrue(membre.retirerEquipement("A"));
        assertTrue(membre.retirerEquipement("B"));
        assertFalse(membre.retirerEquipement("A"));
        assertFalse(membre.retirerEquipement("inconnu"));
        assertTrue(membre.equipements().isEmpty());
    }

    @Test
    @DisplayName("la liste des équipements est en lecture seule")
    void equipementsEnLectureSeule() {
        assertThrows(UnsupportedOperationException.class, () -> membre.equipements().clear());
    }

    // ----- Bilan net -----

    @Test
    @DisplayName("sans équipement le bilan est nul, et le pas est quand même noté dans l'historique")
    void bilanSansEquipement() {
        assertEquals(0.0, membre.bilanNet(meteo(), HEURE));
        assertEquals(1, membre.historique().taille());
    }

    @Test
    @DisplayName("le bilan additionne productions et consommations, et l'historique les note séparément")
    void bilanAdditionneLesEquipements() {
        membre.ajouterEquipement(new ProducteurFixe("PV", 5));
        membre.ajouterEquipement(new EquipementFixe("CONSO", -2));
        assertEquals(3.0, membre.bilanNet(meteo(), HEURE));
        Historique.Releve releve = membre.historique().dernier().orElseThrow();
        assertEquals(5.0, releve.productionKwh());
        assertEquals(2.0, releve.consommationKwh());
        assertEquals(meteo().instant(), releve.instant());
    }

    @Test
    @DisplayName("un déficit donne un bilan négatif")
    void bilanDeficit() {
        membre.ajouterEquipement(new EquipementFixe("CONSO", -4));
        assertEquals(-4.0, membre.bilanNet(meteo(), HEURE));
    }

    @Test
    @DisplayName("la batterie absorbe du surplus, mais l'historique ignore ses échanges internes")
    void batterieAbsorbeLeSurplus() {
        BatterieTest batterie = new BatterieTest("BAT", 1);
        membre.ajouterEquipement(new ProducteurFixe("PV", 5));
        membre.ajouterEquipement(new EquipementFixe("CONSO", -2));
        membre.ajouterEquipement(batterie);
        assertEquals(2.0, membre.bilanNet(meteo(), HEURE)); // surplus de 3 kWh, 1 kWh stocké
        assertEquals(1, batterie.appels);
        assertEquals(5.0, membre.historique().dernier().orElseThrow().productionKwh());
    }

    @Test
    @DisplayName("plusieurs batteries se passent le bilan restant, la première étant prioritaire")
    void plusieursBatteries() {
        BatterieTest premiere = new BatterieTest("B1", 1);
        BatterieTest seconde = new BatterieTest("B2", 1);
        membre.ajouterEquipement(new ProducteurFixe("PV", 3));
        membre.ajouterEquipement(premiere);
        membre.ajouterEquipement(seconde);
        assertEquals(1.0, membre.bilanNet(meteo(), HEURE)); // 3 - 1 - 1
        assertEquals(1, premiere.appels);
        assertEquals(1, seconde.appels);
    }

    @Test
    @DisplayName("bilanNet refuse des conditions ou une durée absentes")
    void bilanRefuseLesParametresAbsents() {
        assertThrows(IllegalArgumentException.class, () -> membre.bilanNet(null, HEURE));
        assertThrows(IllegalArgumentException.class, () -> membre.bilanNet(meteo(), null));
        assertEquals(0, membre.historique().taille());
    }

    // ----- Offres manuelles -----

    @Test
    @DisplayName("proposer une offre la met en attente ; vider la liste la supprime")
    void proposerEtVider() throws Exception {
        membre.ajouterEquipement(new ProducteurFixe("PV", 5));
        membre.setContrat(contrat(membre));
        Offre vente = new Offre(TypeOrdre.OFFRE, 3, Montant.de(0.12));
        membre.proposerOffre(vente);
        assertEquals(1, membre.offresEnAttente().size());
        assertSame(vente, membre.offresEnAttente().get(0));
        membre.viderOffresEnAttente();
        assertTrue(membre.offresEnAttente().isEmpty());
    }

    @Test
    @DisplayName("la liste des offres en attente est une copie : la vider pendant un parcours est sans danger")
    void offresEnAttenteEstUneCopie() throws Exception {
        membre.setContrat(contrat(membre));
        membre.proposerOffre(new Offre(TypeOrdre.DEMANDE, 1, Montant.de(0.14)));
        for (Offre offre : membre.offresEnAttente()) {
            membre.viderOffresEnAttente(); // ne doit pas provoquer de ConcurrentModificationException
            assertEquals(TypeOrdre.DEMANDE, offre.type());
        }
        assertThrows(UnsupportedOperationException.class, () -> membre.offresEnAttente().clear());
    }

    @Test
    @DisplayName("une offre est refusée : absente, sans contrat, trop grosse, en doublon")
    void proposerRefuseLesOffresInvalides() throws Exception {
        assertThrows(OffreInvalideException.class, () -> membre.proposerOffre(null));
        Offre achat = new Offre(TypeOrdre.DEMANDE, 1, Montant.de(0.14));
        // sans contrat : refusé
        assertThrows(OffreInvalideException.class, () -> membre.proposerOffre(achat));
        membre.setContrat(contrat(membre));
        // au-dessus du volume maximal du foyer (10 kWh)
        assertThrows(OffreInvalideException.class,
                () -> membre.proposerOffre(new Offre(TypeOrdre.DEMANDE, 10.01, Montant.de(0.14))));
        // pile le volume maximal : accepté
        membre.proposerOffre(new Offre(TypeOrdre.DEMANDE, 10, Montant.de(0.14)));
        // la même offre deux fois : refusée
        membre.proposerOffre(achat);
        assertThrows(OffreInvalideException.class, () -> membre.proposerOffre(achat));
        assertEquals(2, membre.offresEnAttente().size());
    }

    @Test
    @DisplayName("vendre exige un équipement qui produit (producteur ou batterie) ; acheter, non")
    void vendreExigeUnProducteur() throws Exception {
        membre.setContrat(contrat(membre));
        Offre vente = new Offre(TypeOrdre.OFFRE, 1, Montant.de(0.12));
        Offre achat = new Offre(TypeOrdre.DEMANDE, 1, Montant.de(0.14));

        membre.ajouterEquipement(new EquipementFixe("CONSO", -1));       // consommateur seulement
        assertThrows(OffreInvalideException.class, () -> membre.proposerOffre(vente));
        membre.proposerOffre(achat);                                     // un achat reste possible

        ProsommateurResidentiel avecBatterie = foyer("M2");
        avecBatterie.setContrat(contrat(avecBatterie));
        avecBatterie.ajouterEquipement(new BatterieTest("BAT", 1));
        avecBatterie.proposerOffre(new Offre(TypeOrdre.OFFRE, 1, Montant.de(0.12)));
        assertEquals(1, avecBatterie.offresEnAttente().size());

        ProsommateurResidentiel avecPanneau = foyer("M3");
        avecPanneau.setContrat(contrat(avecPanneau));
        avecPanneau.ajouterEquipement(new ProducteurFixe("PV", 2));
        avecPanneau.proposerOffre(new Offre(TypeOrdre.OFFRE, 1, Montant.de(0.12)));
        assertEquals(1, avecPanneau.offresEnAttente().size());
    }

    @Test
    @DisplayName("retirerOffre supprime une offre en attente ; sans effet si elle n'y est pas")
    void retirerOffre() throws Exception {
        membre.setContrat(contrat(membre));
        Offre achat = new Offre(TypeOrdre.DEMANDE, 1, Montant.de(0.14));
        membre.proposerOffre(achat);
        membre.retirerOffre(achat);
        assertTrue(membre.offresEnAttente().isEmpty());
        membre.retirerOffre(achat); // déjà retirée : sans effet
        assertThrows(IllegalArgumentException.class, () -> membre.retirerOffre(null));
    }

    @Test
    @DisplayName("accepterOffre mémorise l'accord une seule fois et refuse une offre absente")
    void accepterOffre() throws Exception {
        Offre proposition = new Offre(TypeOrdre.DEMANDE, 1, Montant.de(0.14));
        membre.accepterOffre(proposition);
        membre.accepterOffre(proposition);
        assertEquals(1, membre.offresAcceptees().size());
        assertThrows(IllegalArgumentException.class, () -> membre.accepterOffre(null));
        assertThrows(UnsupportedOperationException.class, () -> membre.offresAcceptees().clear());
    }

    // ----- Contrat et zone -----

    @Test
    @DisplayName("setContrat rattache le contrat du membre, et refuse un contrat absent ou celui d'un autre")
    void contratDuMembre() {
        assertNull(membre.contrat());
        assertThrows(IllegalArgumentException.class, () -> membre.setContrat(null));
        assertThrows(IllegalArgumentException.class, () -> membre.setContrat(contrat(foyer("AUTRE"))));
        var contrat = contrat(membre);
        membre.setContrat(contrat);
        assertSame(contrat, membre.contrat());
    }

    @Test
    @DisplayName("la zone se définit, et peut être retirée avec null")
    void zone() {
        assertNull(membre.zone());
        ZoneTest zone = new ZoneTest("Z1");
        membre.definirZone(zone);
        assertSame(zone, membre.zone());
        membre.definirZone(null);
        assertNull(membre.zone());
    }
}


