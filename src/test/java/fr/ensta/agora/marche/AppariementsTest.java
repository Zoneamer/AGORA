package fr.ensta.agora.marche;

import fr.ensta.agora.commun.TypeOrdre;
import fr.ensta.agora.membre.MembreCommunaute;
import fr.ensta.agora.reseau.LigneElectrique;
import fr.ensta.agora.reseau.ZoneReseau;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static fr.ensta.agora.testutil.Doublures.T0;
import static fr.ensta.agora.testutil.Doublures.foyer;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests des outils communs aux stratégies : liaison entre deux ordres, transfert, service d'une demande. */
class AppariementsTest {

    private final ReseauDeTest sansPertes = ReseauDeTest.sansPertes();
    private final ReseauDeTest avecPertes = ReseauDeTest.avecPertes();

    // ----- liaison -----

    @Test
    @DisplayName("un membre ne peut pas échanger avec lui-même")
    void memeMembre() {
        MembreCommunaute m = avecPertes.membre("M", avecPertes.zoneA);
        assertTrue(Appariements.liaison(avecPertes.offre(m, 5), avecPertes.demande(m, 5), avecPertes.reseau).isEmpty());
    }

    @Test
    @DisplayName("la demande doit accepter le prix de l'offre : prix égal accepté, prix inférieur refusé")
    void prixLimites() {
        MembreCommunaute vendeur = avecPertes.membre("V", avecPertes.zoneA);
        MembreCommunaute acheteur = avecPertes.membre("A", avecPertes.zoneA);
        Ordre offre = avecPertes.ordre(TypeOrdre.OFFRE, vendeur, 5, 0.13);
        Ordre demandeTropBasse = avecPertes.ordre(TypeOrdre.DEMANDE, acheteur, 5, 0.12);
        Ordre demandeEgale = avecPertes.ordre(TypeOrdre.DEMANDE, acheteur, 5, 0.13);
        assertTrue(Appariements.liaison(offre, demandeTropBasse, avecPertes.reseau).isEmpty());
        assertTrue(Appariements.liaison(offre, demandeEgale, avecPertes.reseau).isPresent());
    }

    @Test
    @DisplayName("un membre sans zone ne peut échanger avec personne, qu'il vende ou qu'il achète")
    void membreSansZone() {
        MembreCommunaute sansZone = foyer("SANS-ZONE");
        MembreCommunaute rattache = avecPertes.membre("R", avecPertes.zoneA);
        assertTrue(Appariements.liaison(avecPertes.offre(sansZone, 5), avecPertes.demande(rattache, 5),
                avecPertes.reseau).isEmpty());
        assertTrue(Appariements.liaison(avecPertes.offre(rattache, 5), avecPertes.demande(sansZone, 5),
                avecPertes.reseau).isEmpty());
    }

    @Test
    @DisplayName("dans une même zone, la perte est celle de la zone et il n'y a pas de chemin")
    void memeZone() {
        MembreCommunaute vendeur = avecPertes.membre("V", avecPertes.zoneA);
        MembreCommunaute acheteur = avecPertes.membre("A", avecPertes.zoneA);
        // le réseau peut être null à l'intérieur d'une zone
        Appariements.Liaison liaison = Appariements.liaison(
                avecPertes.offre(vendeur, 5), avecPertes.demande(acheteur, 5), null).orElseThrow();
        assertEquals(0.02, liaison.tauxPerte(), 1e-12);
        assertNull(liaison.chemin());
    }

    @Test
    @DisplayName("entre deux zones reliées, la perte est celle du chemin")
    void zonesReliees() {
        MembreCommunaute vendeur = avecPertes.membre("V", avecPertes.zoneA);
        MembreCommunaute acheteur = avecPertes.membre("A", avecPertes.zoneB);
        Appariements.Liaison liaison = Appariements.liaison(
                avecPertes.offre(vendeur, 5), avecPertes.demande(acheteur, 5), avecPertes.reseau).orElseThrow();
        assertEquals(0.10, liaison.tauxPerte(), 1e-12);
        assertNotNull(liaison.chemin());
    }

    @Test
    @DisplayName("entre deux zones, sans réseau ou sans chemin, il n'y a pas de liaison")
    void zonesNonReliees() {
        MembreCommunaute vendeur = avecPertes.membre("V", avecPertes.zoneA);
        MembreCommunaute loin = avecPertes.membre("L", avecPertes.zoneIsolee);
        MembreCommunaute proche = avecPertes.membre("P", avecPertes.zoneB);
        assertTrue(Appariements.liaison(avecPertes.offre(vendeur, 5), avecPertes.demande(proche, 5), null).isEmpty());
        assertTrue(Appariements.liaison(avecPertes.offre(vendeur, 5), avecPertes.demande(loin, 5),
                avecPertes.reseau).isEmpty());
    }

    @Test
    @DisplayName("un chemin qui perdrait toute l'énergie n'est pas une liaison")
    void cheminTotalementPerdant() {
        ZoneReseau noire = new ZoneReseau("NOIRE", 1000.0, 0.0);
        avecPertes.reseau.ajouterZone(noire);
        avecPertes.reseau.ajouterLigne(new LigneElectrique("L-NOIRE", avecPertes.zoneA, noire, 2.0, 1000.0, 0.5));
        MembreCommunaute vendeur = avecPertes.membre("V", avecPertes.zoneA);
        MembreCommunaute acheteur = avecPertes.membre("A", noire);
        assertTrue(Appariements.liaison(avecPertes.offre(vendeur, 5), avecPertes.demande(acheteur, 5),
                avecPertes.reseau).isEmpty());
    }

    // ----- transferer -----

    private Appariements.Liaison liaison(ReseauDeTest r, Ordre offre, Ordre demande) {
        return Appariements.liaison(offre, demande, r.reseau).orElseThrow();
    }

    @Test
    @DisplayName("sans perte, on transfère la quantité demandée et les deux ordres sont consommés")
    void transfererSansPertes() {
        MembreCommunaute vendeur = sansPertes.membre("V", sansPertes.zoneA);
        MembreCommunaute acheteur = sansPertes.membre("A", sansPertes.zoneA);
        Ordre offre = sansPertes.offre(vendeur, 10);
        Ordre demande = sansPertes.demande(acheteur, 4);
        Transaction t = Appariements.transferer(offre, demande, 4, liaison(sansPertes, offre, demande), T0);
        assertEquals(4.0, t.quantiteInjectee(), 1e-9);
        assertEquals(4.0, t.quantiteLivree(), 1e-9);
        assertEquals(StatutTransaction.PROPOSEE, t.statut());
        assertSame(vendeur, t.vendeur());
        assertSame(acheteur, t.acheteur());
        assertSame(offre, t.ordreOffre());
        assertSame(demande, t.ordreDemande());
        assertNull(t.chemin());
        assertEquals(T0, t.instant());
        assertEquals(6.0, offre.quantiteRestanteKwh(), 1e-9);
        assertTrue(demande.estSolde());
    }

    @Test
    @DisplayName("avec des pertes, l'offre injecte plus que la demande ne reçoit : la demande est en kWh livrés")
    void transfererAvecPertes() {
        MembreCommunaute vendeur = avecPertes.membre("V", avecPertes.zoneA);
        MembreCommunaute acheteur = avecPertes.membre("A", avecPertes.zoneB);
        Ordre offre = avecPertes.offre(vendeur, 20);
        Ordre demande = avecPertes.demande(acheteur, 9);
        Transaction t = Appariements.transferer(offre, demande, 9, liaison(avecPertes, offre, demande), T0);
        assertEquals(10.0, t.quantiteInjectee(), 1e-9); // 9 / (1 - 0,10)
        assertEquals(9.0, t.quantiteLivree(), 1e-9);
        assertEquals(1.0, t.pertes(), 1e-9);
        assertNotNull(t.chemin()); // inter-zones : le chemin est conservé dans la transaction
        assertEquals(10.0, offre.quantiteRestanteKwh(), 1e-9);
        assertTrue(demande.estSolde());
    }

    @Test
    @DisplayName("si l'offre est trop petite, elle est vidée et la demande n'est servie que partiellement")
    void transfererLimiteParLOffre() {
        MembreCommunaute vendeur = avecPertes.membre("V", avecPertes.zoneA);
        MembreCommunaute acheteur = avecPertes.membre("A", avecPertes.zoneB);
        Ordre offre = avecPertes.offre(vendeur, 5);
        Ordre demande = avecPertes.demande(acheteur, 10);
        Transaction t = Appariements.transferer(offre, demande, 10, liaison(avecPertes, offre, demande), T0);
        assertEquals(5.0, t.quantiteInjectee(), 1e-9);
        assertEquals(4.5, t.quantiteLivree(), 1e-9); // 5 x (1 - 0,10)
        assertTrue(offre.estSolde());
        assertEquals(5.5, demande.quantiteRestanteKwh(), 1e-9);
    }

    @Test
    @DisplayName("la cible limite aussi le transfert, même si la demande attend davantage")
    void transfererLimiteParLaCible() {
        MembreCommunaute vendeur = sansPertes.membre("V", sansPertes.zoneA);
        MembreCommunaute acheteur = sansPertes.membre("A", sansPertes.zoneA);
        Ordre offre = sansPertes.offre(vendeur, 10);
        Ordre demande = sansPertes.demande(acheteur, 8);
        Transaction t = Appariements.transferer(offre, demande, 2, liaison(sansPertes, offre, demande), T0);
        assertEquals(2.0, t.quantiteLivree(), 1e-9);
        assertEquals(6.0, demande.quantiteRestanteKwh(), 1e-9);
    }

    @Test
    @DisplayName("une quantité négligeable ne donne aucune transaction et ne modifie aucun ordre")
    void transfererQuantiteNegligeable() {
        MembreCommunaute vendeur = sansPertes.membre("V", sansPertes.zoneA);
        MembreCommunaute acheteur = sansPertes.membre("A", sansPertes.zoneA);
        Ordre offre = sansPertes.offre(vendeur, 10);
        Ordre demande = sansPertes.demande(acheteur, 8);
        assertNull(Appariements.transferer(offre, demande, 1e-12, liaison(sansPertes, offre, demande), T0));
        assertEquals(10.0, offre.quantiteRestanteKwh());
        assertEquals(8.0, demande.quantiteRestanteKwh());
    }

    // ----- offreLivrable -----

    @Test
    @DisplayName("sans demande compatible, une offre ne livre rien")
    void offreLivrableSansDemande() {
        MembreCommunaute vendeur = avecPertes.membre("V", avecPertes.zoneA);
        MembreCommunaute loin = avecPertes.membre("L", avecPertes.zoneIsolee);
        List<Ordre> offres = List.of(avecPertes.offre(vendeur, 10));
        assertEquals(0.0, Appariements.offreLivrable(offres, List.of(avecPertes.demande(loin, 5)), avecPertes.reseau));
        assertEquals(0.0, Appariements.offreLivrable(offres, List.of(), avecPertes.reseau));
    }

    @Test
    @DisplayName("l'offre livrable tient compte de la perte moyenne vers les demandes compatibles")
    void offreLivrableAvecPerteMoyenne() {
        MembreCommunaute vendeur = avecPertes.membre("V", avecPertes.zoneA);
        MembreCommunaute voisin = avecPertes.membre("N", avecPertes.zoneA);   // perte 2 %
        MembreCommunaute distant = avecPertes.membre("D", avecPertes.zoneB);  // perte 10 %
        MembreCommunaute loin = avecPertes.membre("L", avecPertes.zoneIsolee); // ignoré : non relié
        List<Ordre> offres = List.of(avecPertes.offre(vendeur, 10));
        List<Ordre> demandes = List.of(avecPertes.demande(voisin, 3), avecPertes.demande(distant, 3),
                avecPertes.demande(loin, 3));
        // 10 x (1 - (0,02 + 0,10) / 2) = 9,4
        assertEquals(9.4, Appariements.offreLivrable(offres, demandes, avecPertes.reseau), 1e-9);
    }

    @Test
    @DisplayName("l'offre livrable additionne toutes les offres")
    void offreLivrableSommeDesOffres() {
        MembreCommunaute v1 = avecPertes.membre("V1", avecPertes.zoneA);
        MembreCommunaute v2 = avecPertes.membre("V2", avecPertes.zoneA);
        MembreCommunaute acheteur = avecPertes.membre("A", avecPertes.zoneA);
        List<Ordre> offres = List.of(avecPertes.offre(v1, 10), avecPertes.offre(v2, 5));
        assertEquals(15 * 0.98, Appariements.offreLivrable(offres, List.of(avecPertes.demande(acheteur, 3)),
                avecPertes.reseau), 1e-9);
    }

    // ----- servir -----

    @Test
    @DisplayName("servir prélève sur les offres dans l'ordre de la liste jusqu'à satisfaire la demande")
    void servirSurPlusieursOffres() {
        MembreCommunaute v1 = sansPertes.membre("V1", sansPertes.zoneA);
        MembreCommunaute v2 = sansPertes.membre("V2", sansPertes.zoneA);
        MembreCommunaute acheteur = sansPertes.membre("A", sansPertes.zoneA);
        Ordre o1 = sansPertes.offre(v1, 5);
        Ordre o2 = sansPertes.offre(v2, 5);
        Ordre demande = sansPertes.demande(acheteur, 8);
        List<Transaction> resultat = new ArrayList<>();
        Appariements.servir(demande, 8, List.of(o1, o2), sansPertes.reseau, resultat);
        assertEquals(2, resultat.size());
        assertEquals(5.0, resultat.get(0).quantiteLivree(), 1e-9);
        assertEquals(3.0, resultat.get(1).quantiteLivree(), 1e-9);
        assertTrue(o1.estSolde());
        assertEquals(2.0, o2.quantiteRestanteKwh(), 1e-9);
        assertTrue(demande.estSolde());
    }

    @Test
    @DisplayName("servir s'arrête dès que la cible est atteinte : les offres suivantes restent intactes")
    void servirSArreteQuandServi() {
        MembreCommunaute v1 = sansPertes.membre("V1", sansPertes.zoneA);
        MembreCommunaute v2 = sansPertes.membre("V2", sansPertes.zoneA);
        MembreCommunaute acheteur = sansPertes.membre("A", sansPertes.zoneA);
        Ordre o1 = sansPertes.offre(v1, 5);
        Ordre o2 = sansPertes.offre(v2, 5);
        Ordre demande = sansPertes.demande(acheteur, 8);
        List<Transaction> resultat = new ArrayList<>();
        Appariements.servir(demande, 3, List.of(o1, o2), sansPertes.reseau, resultat);
        assertEquals(1, resultat.size());
        assertEquals(5.0, demande.quantiteRestanteKwh(), 1e-9);
        assertEquals(5.0, o2.quantiteRestanteKwh());
    }

    @Test
    @DisplayName("servir ignore les offres soldées et les offres incompatibles")
    void servirIgnoreLesOffresInutilisables() {
        MembreCommunaute soldeeV = sansPertes.membre("V1", sansPertes.zoneA);
        MembreCommunaute isoleV = sansPertes.membre("V2", sansPertes.zoneIsolee);
        MembreCommunaute bonV = sansPertes.membre("V3", sansPertes.zoneA);
        MembreCommunaute acheteur = sansPertes.membre("A", sansPertes.zoneA);
        Ordre soldee = sansPertes.offre(soldeeV, 5);
        soldee.consommer(5);
        Ordre isolee = sansPertes.offre(isoleV, 5);
        Ordre bonne = sansPertes.offre(bonV, 5);
        Ordre demande = sansPertes.demande(acheteur, 4);
        List<Transaction> resultat = new ArrayList<>();
        Appariements.servir(demande, 4, List.of(soldee, isolee, bonne), sansPertes.reseau, resultat);
        assertEquals(1, resultat.size());
        assertSame(bonV, resultat.get(0).vendeur());
        assertEquals(5.0, isolee.quantiteRestanteKwh());
    }

    @Test
    @DisplayName("servir avec une offre insuffisante sert une partie seulement")
    void servirPartiellement() {
        MembreCommunaute vendeur = sansPertes.membre("V", sansPertes.zoneA);
        MembreCommunaute acheteur = sansPertes.membre("A", sansPertes.zoneA);
        Ordre offre = sansPertes.offre(vendeur, 2);
        Ordre demande = sansPertes.demande(acheteur, 6);
        List<Transaction> resultat = new ArrayList<>();
        Appariements.servir(demande, 6, List.of(offre), sansPertes.reseau, resultat);
        assertEquals(1, resultat.size());
        assertEquals(4.0, demande.quantiteRestanteKwh(), 1e-9);
    }

    // ----- demandesServables -----

    @Test
    @DisplayName("une demande est servable s'il existe au moins une offre non soldée avec laquelle elle peut s'échanger")
    void demandesServables() {
        MembreCommunaute vendeur = avecPertes.membre("V", avecPertes.zoneA);
        MembreCommunaute proche = avecPertes.membre("P", avecPertes.zoneB);
        MembreCommunaute loin = avecPertes.membre("L", avecPertes.zoneIsolee);
        Ordre offre = avecPertes.offre(vendeur, 10);
        Ordre demandeProche = avecPertes.demande(proche, 3);
        Ordre demandeLoin = avecPertes.demande(loin, 3);
        Ordre demandeTropBasse = avecPertes.ordre(TypeOrdre.DEMANDE, proche, 3, 0.05);
        assertEquals(List.of(demandeProche), Appariements.demandesServables(
                List.of(offre), List.of(demandeProche, demandeLoin, demandeTropBasse), avecPertes.reseau));
        // une offre soldée ne rend aucune demande servable
        offre.consommer(10);
        assertTrue(Appariements.demandesServables(List.of(offre), List.of(demandeProche), avecPertes.reseau).isEmpty());
    }
}
