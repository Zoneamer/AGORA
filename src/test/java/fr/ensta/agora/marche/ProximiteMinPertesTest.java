package fr.ensta.agora.marche;

import fr.ensta.agora.commun.TypeOrdre;
import fr.ensta.agora.membre.MembreCommunaute;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static fr.ensta.agora.marche.ReseauDeTest.injecte;
import static fr.ensta.agora.marche.ReseauDeTest.livre;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests de ProximiteMinPertes : on apparie d'abord les couples dont le chemin perd le moins d'énergie. */
class ProximiteMinPertesTest {

    private final ProximiteMinPertes strategie = new ProximiteMinPertes();
    private final ReseauDeTest r = ReseauDeTest.avecPertes();

    @Test
    @DisplayName("la stratégie a un nom lisible")
    void nom() {
        assertEquals("Proximité / min pertes", strategie.nom());
    }

    @Test
    @DisplayName("sans offre ou sans demande, il n'y a aucune transaction")
    void listesVides() {
        MembreCommunaute m = r.membre("M", r.zoneA);
        assertTrue(strategie.repartir(List.of(), List.of(r.demande(m, 5)), r.reseau).isEmpty());
        assertTrue(strategie.repartir(List.of(r.offre(m, 5)), List.of(), r.reseau).isEmpty());
    }

    @Test
    @DisplayName("une même zone est servie avant une zone éloignée, car elle perd moins")
    void lesPlusProchesDAbord() {
        MembreCommunaute vendeur = r.membre("V", r.zoneA);
        MembreCommunaute voisin = r.membre("VOISIN", r.zoneA);   // perte 2 %
        MembreCommunaute distant = r.membre("DISTANT", r.zoneB); // perte 10 %
        Ordre offre = r.offre(vendeur, 10);
        // la demande lointaine est listée en premier : l'ordre de la liste ne doit pas décider
        List<Transaction> resultat = strategie.repartir(List.of(offre),
                List.of(r.demande(distant, 4), r.demande(voisin, 3)), r.reseau);
        assertEquals(2, resultat.size());
        assertSame(voisin, resultat.get(0).acheteur());
        assertSame(distant, resultat.get(1).acheteur());
        assertEquals(3.0, livre(resultat, voisin), 1e-9);
        assertEquals(4.0, livre(resultat, distant), 1e-9);
        assertEquals(3.0 / 0.98 + 4.0 / 0.90, injecte(resultat, vendeur), 1e-9);
    }

    @Test
    @DisplayName("une demande est servie par l'offre qui perd le moins, l'autre offre reste intacte")
    void choixDeLOffre() {
        MembreCommunaute loin = r.membre("LOIN", r.zoneB);
        MembreCommunaute proche = r.membre("PROCHE", r.zoneA);
        MembreCommunaute acheteur = r.membre("A", r.zoneA);
        Ordre offreLoin = r.offre(loin, 5);
        Ordre offreProche = r.offre(proche, 5);
        List<Transaction> resultat = strategie.repartir(List.of(offreLoin, offreProche),
                List.of(r.demande(acheteur, 4)), r.reseau);
        assertEquals(1, resultat.size());
        assertSame(proche, resultat.get(0).vendeur());
        assertEquals(5.0, offreLoin.quantiteRestanteKwh());
    }

    @Test
    @DisplayName("quand une offre est épuisée, ses autres couples sont ignorés ; la demande suivante n'est pas servie")
    void offreEpuisee() {
        MembreCommunaute vendeur = r.membre("V", r.zoneA);
        MembreCommunaute a1 = r.membre("A1", r.zoneA);
        MembreCommunaute a2 = r.membre("A2", r.zoneA);
        Ordre offre = r.offre(vendeur, 3);
        List<Transaction> resultat = strategie.repartir(List.of(offre),
                List.of(r.demande(a1, 10), r.demande(a2, 10)), r.reseau);
        assertEquals(1, resultat.size());
        assertTrue(offre.estSolde());
        assertEquals(0.0, livre(resultat, a2));
    }

    @Test
    @DisplayName("quand une demande est satisfaite, les autres offres ne lui sont plus affectées")
    void demandeSatisfaite() {
        MembreCommunaute v1 = r.membre("V1", r.zoneA);
        MembreCommunaute v2 = r.membre("V2", r.zoneA);
        MembreCommunaute acheteur = r.membre("A", r.zoneA);
        Ordre o1 = r.offre(v1, 10);
        Ordre o2 = r.offre(v2, 10);
        List<Transaction> resultat = strategie.repartir(List.of(o1, o2), List.of(r.demande(acheteur, 3)), r.reseau);
        assertEquals(1, resultat.size());
        assertEquals(10.0, o2.quantiteRestanteKwh());
    }

    @Test
    @DisplayName("à pertes égales, l'offre listée en premier est servie en premier")
    void egaliteDePertes() {
        MembreCommunaute v1 = r.membre("V1", r.zoneA);
        MembreCommunaute v2 = r.membre("V2", r.zoneA);
        MembreCommunaute acheteur = r.membre("A", r.zoneA);
        List<Transaction> resultat = strategie.repartir(List.of(r.offre(v1, 2), r.offre(v2, 2)),
                List.of(r.demande(acheteur, 3)), r.reseau);
        assertEquals(2, resultat.size());
        assertSame(v1, resultat.get(0).vendeur());
        assertSame(v2, resultat.get(1).vendeur());
    }

    @Test
    @DisplayName("les couples incompatibles (prix, zone non reliée, même membre) ne donnent rien")
    void couplesIncompatibles() {
        MembreCommunaute vendeur = r.membre("V", r.zoneA);
        MembreCommunaute isole = r.membre("ISOLE", r.zoneIsolee);
        MembreCommunaute radin = r.membre("RADIN", r.zoneA);
        Ordre offre = r.offre(vendeur, 5);
        List<Transaction> resultat = strategie.repartir(List.of(offre), List.of(
                r.demande(isole, 5),                                     // zone non reliée
                r.ordre(TypeOrdre.DEMANDE, radin, 5, 0.05),               // prix trop bas
                r.demande(vendeur, 5)), r.reseau);                        // lui-même
        assertTrue(resultat.isEmpty());
        assertEquals(5.0, offre.quantiteRestanteKwh());
    }
}
