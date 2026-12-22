package fr.ensta.agora.reseau;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests de ReseauElectrique : graphe de zones et de lignes, recherche de chemin
 * (Optional vide si non reliées, chemin vide pour une même zone), réinitialisation du pas.
 */
class ReseauElectriqueTest {

    private ReseauElectrique reseau;
    private ZoneReseau zoneA;
    private ZoneReseau zoneB;
    private ZoneReseau zoneC;
    private ZoneReseau zoneD;
    private LigneElectrique ligneAB;
    private LigneElectrique ligneBC;

    @BeforeEach
    void preparer() {
        reseau = new ReseauElectrique();
        zoneA = new ZoneReseau("A", 10.0, 0.0);
        zoneB = new ZoneReseau("B", 10.0, 0.0);
        zoneC = new ZoneReseau("C", 10.0, 0.0);
        zoneD = new ZoneReseau("D", 10.0, 0.0);
        for (ZoneReseau zone : new ZoneReseau[]{zoneA, zoneB, zoneC, zoneD}) {
            reseau.ajouterZone(zone);
        }
        ligneAB = new LigneElectrique("AB", zoneA, zoneB, 10.0, 10.0, 0.01);
        ligneBC = new LigneElectrique("BC", zoneB, zoneC, 10.0, 10.0, 0.02);
        reseau.ajouterLigne(ligneAB);
        reseau.ajouterLigne(ligneBC);
    }

    // ----- Construction du graphe -----

    /** GIVEN ajouterZone(A), THEN zones() contient A. */
    @Test
    void ajouterZone() {
        ReseauElectrique nouveau = new ReseauElectrique();
        nouveau.ajouterZone(zoneA);
        assertTrue(nouveau.zones().contains(zoneA));
    }

    /** GIVEN deux zones de même identifiant, WHEN ajouterZone, THEN refus. */
    @Test
    void ajouterZoneEnDoublonRefuse() {
        assertThrows(IllegalArgumentException.class,
                () -> reseau.ajouterZone(new ZoneReseau("A", 10.0, 0.0)));
    }

    /** GIVEN relier(A, B, ligne), THEN A et B sont voisines. */
    @Test
    void relierDeuxZones() {
        assertTrue(reseau.zones().containsAll(java.util.List.of(zoneA, zoneB)));
        assertTrue(reseau.lignes().contains(ligneAB));
    }

    /** GIVEN relier une zone absente du réseau, THEN IllegalArgumentException. */
    @Test
    void relierUneZoneInconnueEstRefuse() {
        ZoneReseau inconnue = new ZoneReseau("X", 10.0, 0.0);
        assertThrows(IllegalArgumentException.class,
                () -> reseau.ajouterLigne(
                        new LigneElectrique("AX", zoneA, inconnue, 10.0, 10.0, 0.01)));
    }

    /** GIVEN les mêmes zones reliées par deux lignes d'identifiants distincts, THEN les deux arêtes sont conservées. */
    @Test
    void relierDeuxFoisLesMemesZones() {
        LigneElectrique ligneParallele =
                new LigneElectrique("AB-2", zoneA, zoneB, 10.0, 10.0, 0.01);

        reseau.ajouterLigne(ligneParallele);

        assertTrue(reseau.lignes().contains(ligneAB));
        assertTrue(reseau.lignes().contains(ligneParallele));
    }

    @Test
    void identifiantDeLigneEnDoublonRefuse() {
        assertThrows(IllegalArgumentException.class,
                () -> reseau.ajouterLigne(
                        new LigneElectrique("AB", zoneA, zoneC, 10.0, 10.0, 0.01)));
    }

    // ----- Chemins -----

    /** GIVEN A-B reliées, WHEN cheminEntre(A, B), THEN un Chemin d'une seule ligne. */
    @Test
    void cheminDirect() {
        Chemin chemin = reseau.cheminEntre(zoneA, zoneB).orElseThrow();
        assertEquals(java.util.List.of(ligneAB), chemin.lignes());
    }

    /** GIVEN A-B-C (schéma x → y → z), WHEN cheminEntre(A, C), THEN un chemin de deux lignes, dans l'ordre A-B puis B-C. */
    @Test
    void cheminAPlusieursLignes() {
        Chemin chemin = reseau.cheminEntre(zoneA, zoneC).orElseThrow();
        assertEquals(java.util.List.of(ligneAB, ligneBC), chemin.lignes());
    }

    /** GIVEN cheminEntre(A, A), THEN un Optional contenant un chemin VIDE (zéro ligne, zéro perte). */
    @Test
    void cheminVersSoiMemeEstVide() {
        Chemin chemin = reseau.cheminEntre(zoneA, zoneA).orElseThrow();
        assertTrue(chemin.estVide());
        assertEquals(0.0, chemin.pertes(100.0), 1e-9);
    }

    /** GIVEN D non reliée au reste, WHEN cheminEntre(A, D), THEN Optional.empty(). */
    @Test
    void zonesNonReliees() {
        assertTrue(reseau.cheminEntre(zoneA, zoneD).isEmpty());
    }

    /** GIVEN une zone absente du réseau, WHEN cheminEntre, THEN IllegalArgumentException (et non Optional vide : c'est une erreur d'appel). */
    @Test
    void cheminAvecUneZoneInconnue() {
        assertThrows(IllegalArgumentException.class,
                () -> reseau.cheminEntre(zoneA, new ZoneReseau("X", 10.0, 0.0)));
    }

    /** GIVEN deux chemins possibles, WHEN cheminEntre, THEN le chemin ayant le moins de pertes est retenu. */
    @Test
    void choixEntreDeuxCheminsPossibles() {
        ZoneReseau zoneE = new ZoneReseau("E", 10.0, 0.0);
        reseau.ajouterZone(zoneE);
        LigneElectrique ligneAE = new LigneElectrique("AE", zoneA, zoneE, 10.0, 10.0, 0.001);
        LigneElectrique ligneEC = new LigneElectrique("EC", zoneE, zoneC, 10.0, 10.0, 0.001);
        reseau.ajouterLigne(ligneAE);
        reseau.ajouterLigne(ligneEC);
        Chemin chemin = reseau.cheminEntre(zoneA, zoneC).orElseThrow();
        assertEquals(java.util.List.of(ligneAE, ligneEC), chemin.lignes());
        assertEquals(1.0 - 0.99 * 0.99, chemin.tauxPerte(), 1e-9);
    }

    /** GIVEN un graphe avec un cycle A-B-C-A, WHEN cheminEntre, THEN pas de boucle infinie. */
    @Test
    void ungraphAvecCycleNeBoucleJamais() {
        reseau.ajouterLigne(
                new LigneElectrique("CA", zoneC, zoneA, 10.0, 10.0, 0.01));
        Chemin chemin = reseau.cheminEntre(zoneA, zoneC).orElseThrow();
        assertFalse(chemin.estVide());
    }

    /** GIVEN cheminEntre(A, C) puis cheminEntre(C, A), THEN mêmes lignes (le graphe est non orienté). */
    @Test
    void cheminSymetrique() {
        Chemin aller = reseau.cheminEntre(zoneA, zoneC).orElseThrow();
        Chemin retour = reseau.cheminEntre(zoneC, zoneA).orElseThrow();
        assertEquals(java.util.List.of(ligneBC, ligneAB), retour.lignes());
        assertEquals(aller.lignes().size(), retour.lignes().size());
    }

    // ----- Pertes et capacité sur chemin -----

    /** GIVEN le chemin A → C avec pertes de 10 % puis 20 %, WHEN on injecte 100 kWh, THEN 28 kWh sont perdus. */
    @Test
    void pertesCumuleesDelegueAuChemin() {
        Chemin chemin = reseau.cheminEntre(zoneA, zoneC).orElseThrow();
        assertEquals(28.0, reseau.pertesCumulees(chemin, 100.0), 1e-9);
    }

    /** GIVEN deux lignes de capacité résiduelle 10 kWh, THEN au plus 10 kWh sont injectables au départ. */
    @Test
    void capaciteResiduelleDelegueAuChemin() {
        Chemin chemin = reseau.cheminEntre(zoneA, zoneC).orElseThrow();
        assertEquals(10.0, reseau.capaciteResiduelle(chemin, Duration.ofHours(1)), 1e-9);
    }

    // ----- Pas de temps -----

    /** GIVEN des flux acceptés sur des zones et des lignes, WHEN reinitialiserPas, THEN toutes les zones ET toutes les lignes sont remises à zéro. */
    @Test
    void reinitialiserPasPropageAToutLeReseau() throws fr.ensta.agora.exception.CapaciteReseauDepasseeException {
        ligneAB.accepter(5.0, Duration.ofHours(1));
        ligneBC.accepter(4.0, Duration.ofHours(1));
        zoneA.accepterFlux(5.0, Duration.ofHours(1));
        zoneB.accepterFlux(4.0, Duration.ofHours(1));
        zoneC.accepterFlux(3.0, Duration.ofHours(1));
        zoneD.accepterFlux(2.0, Duration.ofHours(1));
        reseau.reinitialiserPas();
        assertEquals(0.0, ligneAB.fluxPasKwh(), 1e-9);
        assertEquals(0.0, ligneBC.fluxPasKwh(), 1e-9);
        assertEquals(0.0, zoneA.fluxPasKwh(), 1e-9);
        assertEquals(0.0, zoneB.fluxPasKwh(), 1e-9);
        assertEquals(0.0, zoneC.fluxPasKwh(), 1e-9);
        assertEquals(0.0, zoneD.fluxPasKwh(), 1e-9);
    }

    /** WHEN on modifie la liste renvoyée par zones(), THEN le réseau est protégé. */
    @Test
    void zonesProtegees() {
        assertThrows(UnsupportedOperationException.class, () -> reseau.zones().clear());
    }

    @Test
    void lignesProtegees() {
        assertThrows(UnsupportedOperationException.class, () -> reseau.lignes().clear());
    }

    @Test
    void rechercheUneZoneParIdentifiant() {
        assertEquals(zoneA, reseau.zone("A").orElseThrow());
        assertTrue(reseau.zone("inconnue").isEmpty());
    }

    @Test
    void detecteLaConnexiteDuGraphe() {
        assertFalse(reseau.estConnexe());

        reseau.ajouterLigne(new LigneElectrique("CD", zoneC, zoneD, 10.0, 10.0, 0.01));

        assertTrue(reseau.estConnexe());
    }
}