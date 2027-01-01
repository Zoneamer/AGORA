package fr.ensta.agora.marche;

import fr.ensta.agora.membre.MembreCommunaute;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static fr.ensta.agora.marche.ReseauDeTest.livre;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests d'Equitable : parts égales, plafonnées à la demande, le reste étant redistribué. */
class EquitableTest {

    private final Equitable strategie = new Equitable();
    private final ReseauDeTest sansPertes = ReseauDeTest.sansPertes();

    @Test
    @DisplayName("la stratégie a un nom lisible")
    void nom() {
        assertEquals("Équitable", strategie.nom());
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
        List<Transaction> resultat = strategie.repartir(List.of(sansPertes.offre(vendeur, 10)),
                List.of(sansPertes.demande(a1, 3), sansPertes.demande(a2, 4)), sansPertes.reseau);
        assertEquals(3.0, livre(resultat, a1), 1e-9);
        assertEquals(4.0, livre(resultat, a2), 1e-9);
    }

    @Test
    @DisplayName("si l'offre est insuffisante, chacun reçoit la même quantité, quelle que soit sa demande")
    void partsEgales() {
        MembreCommunaute vendeur = sansPertes.membre("V", sansPertes.zoneA);
        MembreCommunaute a1 = sansPertes.membre("A1", sansPertes.zoneA);
        MembreCommunaute a2 = sansPertes.membre("A2", sansPertes.zoneA);
        List<Transaction> resultat = strategie.repartir(List.of(sansPertes.offre(vendeur, 6)),
                List.of(sansPertes.demande(a1, 10), sansPertes.demande(a2, 20)), sansPertes.reseau);
        assertEquals(3.0, livre(resultat, a1), 1e-9);
        assertEquals(3.0, livre(resultat, a2), 1e-9);
    }

    @Test
    @DisplayName("ce qu'un petit acheteur n'utilise pas est redistribué aux autres")
    void redistributionDuReste() {
        MembreCommunaute vendeur = sansPertes.membre("V", sansPertes.zoneA);
        MembreCommunaute petit = sansPertes.membre("PETIT", sansPertes.zoneA);
        MembreCommunaute gros1 = sansPertes.membre("GROS1", sansPertes.zoneA);
        MembreCommunaute gros2 = sansPertes.membre("GROS2", sansPertes.zoneA);
        // 10 kWh : le petit (2) est plafonné ; les 8 restants sont partagés : 4 et 4
        List<Transaction> resultat = strategie.repartir(List.of(sansPertes.offre(vendeur, 10)),
                List.of(sansPertes.demande(gros1, 20), sansPertes.demande(petit, 2), sansPertes.demande(gros2, 20)),
                sansPertes.reseau);
        assertEquals(2.0, livre(resultat, petit), 1e-9);
        assertEquals(4.0, livre(resultat, gros1), 1e-9);
        assertEquals(4.0, livre(resultat, gros2), 1e-9);
    }

    @Test
    @DisplayName("des demandes que personne ne peut servir ne diminuent pas la part des autres")
    void demandesInatteignables() {
        MembreCommunaute vendeur = sansPertes.membre("V", sansPertes.zoneA);
        MembreCommunaute acheteur = sansPertes.membre("A", sansPertes.zoneA);
        MembreCommunaute i1 = sansPertes.membre("I1", sansPertes.zoneIsolee);
        MembreCommunaute i2 = sansPertes.membre("I2", sansPertes.zoneIsolee);
        MembreCommunaute i3 = sansPertes.membre("I3", sansPertes.zoneIsolee);
        List<Transaction> resultat = strategie.repartir(List.of(sansPertes.offre(vendeur, 10)),
                List.of(sansPertes.demande(acheteur, 5), sansPertes.demande(i1, 100),
                        sansPertes.demande(i2, 100), sansPertes.demande(i3, 100)), sansPertes.reseau);
        // sans correction : 10 / 4 demandes = 2,5 kWh seulement pour l'acheteur, sur 5 demandés
        assertEquals(5.0, livre(resultat, acheteur), 1e-9);
        assertTrue(resultat.stream().noneMatch(t -> t.acheteur() == i1 || t.acheteur() == i2 || t.acheteur() == i3));
    }

    @Test
    @DisplayName("quand aucune demande n'est servable, il n'y a aucune transaction")
    void aucuneDemandeServable() {
        MembreCommunaute vendeur = sansPertes.membre("V", sansPertes.zoneA);
        MembreCommunaute isole = sansPertes.membre("ISOLE", sansPertes.zoneIsolee);
        assertTrue(strategie.repartir(List.of(sansPertes.offre(vendeur, 10)),
                List.of(sansPertes.demande(isole, 5)), sansPertes.reseau).isEmpty());
    }
}
