package fr.ensta.agora.reseau;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.ensta.agora.exception.CapaciteReseauDepasseeException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CheminTest {

    private static final double EPSILON = 1e-9;
    private ZoneReseau zoneA;
    private ZoneReseau zoneB;
    private ZoneReseau zoneC;
    private LigneElectrique ligneAB;
    private LigneElectrique ligneBC;

    @BeforeEach
    void preparer() {
        zoneA = new ZoneReseau("A", 10.0, 0.0);
        zoneB = new ZoneReseau("B", 10.0, 0.0);
        zoneC = new ZoneReseau("C", 10.0, 0.0);
        ligneAB = new LigneElectrique("AB", zoneA, zoneB, 5.0, 100.0, 0.01);
        ligneBC = new LigneElectrique("BC", zoneB, zoneC, 5.0, 100.0, 0.01);
    }

    @Test
    void lesPertesDeChaqueLigneSeComposent() {
        Chemin chemin = new Chemin(zoneA, zoneC, List.of(ligneAB, ligneBC));

        assertEquals(0.0975, chemin.tauxPerte(), EPSILON);
        assertEquals(9.75, chemin.pertes(100.0), EPSILON);
        assertEquals(90.25, chemin.energieLivree(100.0), EPSILON);
        assertEquals(100.0, chemin.energieAInjecter(90.25), EPSILON);
    }

    @Test
    void laCapaciteAvalEstConvertieEnEnergieInjectableAuDepart()
            throws CapaciteReseauDepasseeException {
        LigneElectrique premiere = new LigneElectrique("AB", zoneA, zoneB, 10.0, 200.0, 0.01);
        LigneElectrique seconde = new LigneElectrique("BC", zoneB, zoneC, 1.0, 100.0, 0.0);
        seconde.accepter(55.0, Duration.ofHours(1));
        Chemin chemin = new Chemin(zoneA, zoneC, List.of(premiere, seconde));

        assertEquals(50.0, chemin.capaciteResiduelleKwh(Duration.ofHours(1)), EPSILON);
    }

    @Test
    void unCheminVideRepresenteLaMemeZone() {
        Chemin chemin = new Chemin(zoneA, zoneA, List.of());

        assertTrue(chemin.estVide());
        assertEquals(0.0, chemin.tauxPerte(), EPSILON);
        assertEquals(0.0, chemin.pertes(10.0), EPSILON);
        assertEquals(10.0, chemin.energieLivree(10.0), EPSILON);
        assertTrue(Double.isInfinite(chemin.capaciteResiduelleKwh(Duration.ofHours(1))));
    }

    @Test
    void constructeurValideLaContinuiteEtCopieLaListe() {
        ArrayList<LigneElectrique> lignes = new ArrayList<>(List.of(ligneAB, ligneBC));
        Chemin chemin = new Chemin(zoneA, zoneC, lignes);
        lignes.clear();

        assertEquals(List.of(ligneAB, ligneBC), chemin.lignes());
        assertThrows(UnsupportedOperationException.class, () -> chemin.lignes().clear());
        assertThrows(IllegalArgumentException.class,
                () -> new Chemin(zoneA, zoneC, List.of(ligneBC)));
        assertThrows(IllegalArgumentException.class,
                () -> new Chemin(zoneA, zoneC, List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new Chemin(zoneA, zoneC, null));
    }

    @Test
    void accepterEnregistreLesFluxApresPriseEnCompteDesPertes()
            throws CapaciteReseauDepasseeException {
        Chemin chemin = new Chemin(zoneA, zoneC, List.of(ligneAB, ligneBC));

        chemin.verifierCapacite(10.0, Duration.ofHours(1));
        assertEquals(0.0, ligneAB.fluxPasKwh(), EPSILON);
        assertEquals(0.0, ligneBC.fluxPasKwh(), EPSILON);
        chemin.accepter(10.0, Duration.ofHours(1));

        assertEquals(10.0, ligneAB.fluxPasKwh(), EPSILON);
        assertEquals(9.5, ligneBC.fluxPasKwh(), EPSILON);
    }

    @Test
    void accepterEstToutOuRienSiUneLigneEnAvalEstSaturee()
            throws CapaciteReseauDepasseeException {
        ligneBC.accepter(95.0, Duration.ofHours(1));
        Chemin chemin = new Chemin(zoneA, zoneC, List.of(ligneAB, ligneBC));

        assertThrows(CapaciteReseauDepasseeException.class,
                () -> chemin.accepter(10.0, Duration.ofHours(1)));

        assertEquals(0.0, ligneAB.fluxPasKwh(), EPSILON);
        assertEquals(95.0, ligneBC.fluxPasKwh(), EPSILON);
    }

    @Test
    void accesAuxExtremitesEtTestDuCheminVide() {
        Chemin chemin = new Chemin(zoneA, zoneC, List.of(ligneAB, ligneBC));

        assertEquals(zoneA, chemin.depart());
        assertEquals(zoneC, chemin.arrivee());
        assertFalse(chemin.estVide());
    }
}