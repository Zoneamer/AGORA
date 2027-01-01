package fr.ensta.agora.marche;

import fr.ensta.agora.commun.TypeOrdre;
import fr.ensta.agora.membre.MembreCommunaute;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static fr.ensta.agora.marche.ReseauDeTest.livre;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests de Proportionnelle : chacun reçoit la même fraction de ce qu'il a demandé. */
class ProportionnelleTest {

    private final Proportionnelle strategie = new Proportionnelle();
    private final ReseauDeTest sansPertes = ReseauDeTest.sansPertes();
    private final ReseauDeTest avecPertes = ReseauDeTest.avecPertes();

    @Test
    @DisplayName("la stratégie a un nom lisible")
    void nom() {
        assertEquals("Proportionnelle", strategie.nom());
    }

    @Test
    @DisplayName("sans offre ou sans demande, il n'y a aucune transaction")
    void listesVides() {
        MembreCommunaute m = sansPertes.membre("M", sansPertes.zoneA);
        assertTrue(strategie.repartir(List.of(), List.of(sansPertes.demande(m, 5)), sansPertes.reseau).isEmpty());
        assertTrue(strategie.repartir(List.of(sansPertes.offre(m, 5)), List.of(), sansPertes.reseau).isEmpty());
    }

    @Test
    @DisplayName("si l'offre couvre toute la demande, chacun est servi entièrement")
    void offreSuffisante() {
        MembreCommunaute vendeur = sansPertes.membre("V", sansPertes.zoneA);
        MembreCommunaute a1 = sansPertes.membre("A1", sansPertes.zoneA);
        MembreCommunaute a2 = sansPertes.membre("A2", sansPertes.zoneA);
        Ordre offre = sansPertes.offre(vendeur, 10);
        List<Transaction> resultat = strategie.repartir(List.of(offre),
                List.of(sansPertes.demande(a1, 3), sansPertes.demande(a2, 2)), sansPertes.reseau);
        assertEquals(3.0, livre(resultat, a1), 1e-9);
        assertEquals(2.0, livre(resultat, a2), 1e-9);
        assertEquals(5.0, offre.quantiteRestanteKwh(), 1e-9);
    }

    @Test
    @DisplayName("si l'offre est insuffisante, chacun reçoit la même fraction de sa demande")
    void offreInsuffisante() {
        MembreCommunaute vendeur = sansPertes.membre("V", sansPertes.zoneA);
        MembreCommunaute petit = sansPertes.membre("PETIT", sansPertes.zoneA);
        MembreCommunaute gros = sansPertes.membre("GROS", sansPertes.zoneA);
        Ordre offre = sansPertes.offre(vendeur, 6);
        // demande totale 12 pour 6 disponibles : fraction 50 %
        List<Transaction> resultat = strategie.repartir(List.of(offre),
                List.of(sansPertes.demande(petit, 4), sansPertes.demande(gros, 8)), sansPertes.reseau);
        assertEquals(2.0, livre(resultat, petit), 1e-9);
        assertEquals(4.0, livre(resultat, gros), 1e-9);
        assertTrue(offre.estSolde());
    }

    @Test
    @DisplayName("les pertes réduisent l'énergie disponible : la fraction est calculée sur l'énergie livrable")
    void avecPertes() {
        MembreCommunaute vendeur = avecPertes.membre("V", avecPertes.zoneA);
        MembreCommunaute a1 = avecPertes.membre("A1", avecPertes.zoneA);
        MembreCommunaute a2 = avecPertes.membre("A2", avecPertes.zoneA);
        // 10 kWh injectés = 9,8 livrables (2 % de perte) pour 20 demandés
        List<Transaction> resultat = strategie.repartir(List.of(avecPertes.offre(vendeur, 10)),
                List.of(avecPertes.demande(a1, 10), avecPertes.demande(a2, 10)), avecPertes.reseau);
        assertEquals(4.9, livre(resultat, a1), 1e-6);
        assertEquals(4.9, livre(resultat, a2), 1e-6);
    }

    @Test
    @DisplayName("une demande que personne ne peut servir (zone non reliée) ne diminue pas la part des autres")
    void demandeInatteignable() {
        MembreCommunaute vendeur = sansPertes.membre("V", sansPertes.zoneA);
        MembreCommunaute acheteur = sansPertes.membre("A", sansPertes.zoneA);
        MembreCommunaute isole = sansPertes.membre("ISOLE", sansPertes.zoneIsolee);
        Ordre offre = sansPertes.offre(vendeur, 10);
        List<Transaction> resultat = strategie.repartir(List.of(offre),
                List.of(sansPertes.demande(acheteur, 5), sansPertes.demande(isole, 100)), sansPertes.reseau);
        // sans correction : fraction = 10 / 105, et l'acheteur ne recevrait que 0,48 kWh sur 5
        assertEquals(5.0, livre(resultat, acheteur), 1e-9);
        assertEquals(0.0, livre(resultat, isole));
    }

    @Test
    @DisplayName("une demande dont le prix est refusé par l'offre est ignorée du partage")
    void demandeAuPrixRefuse() {
        MembreCommunaute vendeur = sansPertes.membre("V", sansPertes.zoneA);
        MembreCommunaute acheteur = sansPertes.membre("A", sansPertes.zoneA);
        MembreCommunaute radin = sansPertes.membre("RADIN", sansPertes.zoneA);
        List<Transaction> resultat = strategie.repartir(List.of(sansPertes.offre(vendeur, 10)),
                List.of(sansPertes.demande(acheteur, 5), sansPertes.ordre(TypeOrdre.DEMANDE, radin, 100, 0.01)),
                sansPertes.reseau);
        assertEquals(5.0, livre(resultat, acheteur), 1e-9);
    }
}
