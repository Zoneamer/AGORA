package fr.ensta.agora.reseau;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.ensta.agora.exception.CapaciteReseauDepasseeException;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LigneElectriqueTest {

    private static final double EPSILON = 1e-9;
    private ZoneReseau zoneA;
    private ZoneReseau zoneB;

    @BeforeEach
    void preparer() {
        zoneA = new ZoneReseau("A", 10.0, 0.0);
        zoneB = new ZoneReseau("B", 10.0, 0.0);
    }

    @Test
    void pertesSontProportionnellesALaLongueurEtPlafonnees() {
        LigneElectrique ligne = new LigneElectrique("AB", zoneA, zoneB, 12.0, 10.0, 0.002);
        LigneElectrique ligneTresPerdante =
                new LigneElectrique("AB-2", zoneA, zoneB, 20.0, 10.0, 0.1);

        assertEquals(0.024, ligne.tauxPerte(), EPSILON);
        assertEquals(2.4, ligne.pertes(100.0), EPSILON);
        assertEquals(1.0, ligneTresPerdante.tauxPerte(), EPSILON);
    }

    @Test
    void capaciteDependDeLaDureeEtLesFluxSeCumulent() throws CapaciteReseauDepasseeException {
        LigneElectrique ligne = new LigneElectrique("AB", zoneA, zoneB, 1.0, 10.0, 0.0);

        ligne.accepter(4.0, Duration.ofHours(2));
        assertEquals(16.0, ligne.capaciteResiduelleKwh(Duration.ofHours(2)), EPSILON);
        ligne.accepter(16.0, Duration.ofHours(2));
        assertEquals(20.0, ligne.fluxPasKwh(), EPSILON);
    }

    @Test
    void depassementNeModifiePasLeFluxEtLaVerificationEstSansEffetDeBord()
            throws CapaciteReseauDepasseeException {
        LigneElectrique ligne = new LigneElectrique("AB", zoneA, zoneB, 1.0, 10.0, 0.0);
        ligne.accepter(5.0, Duration.ofHours(1));

        ligne.verifierCapacite(5.0, Duration.ofHours(1));
        assertEquals(5.0, ligne.fluxPasKwh(), EPSILON);
        assertThrows(CapaciteReseauDepasseeException.class,
                () -> ligne.accepter(6.0, Duration.ofHours(1)));
        assertEquals(5.0, ligne.fluxPasKwh(), EPSILON);
    }

    @Test
    void reinitialiserPasLibereLaCapacite() throws CapaciteReseauDepasseeException {
        LigneElectrique ligne = new LigneElectrique("AB", zoneA, zoneB, 1.0, 10.0, 0.0);
        ligne.accepter(10.0, Duration.ofHours(1));

        ligne.reinitialiserPas();

        assertEquals(0.0, ligne.fluxPasKwh(), EPSILON);
        assertEquals(10.0, ligne.capaciteResiduelleKwh(Duration.ofHours(1)), EPSILON);
    }

    @Test
    void extremiteOpposeeEstRetourneeEtUneZoneEtrangereEstRefusee() {
        LigneElectrique ligne = new LigneElectrique("AB", zoneA, zoneB, 1.0, 10.0, 0.0);

        assertEquals(zoneB, ligne.autreExtremite(zoneA));
        assertEquals(zoneA, ligne.autreExtremite(zoneB));
        assertThrows(IllegalArgumentException.class,
                () -> ligne.autreExtremite(new ZoneReseau("C", 10.0, 0.0)));
    }

    @Test
    void constructeurRefuseLesParametresInvalides() {
        assertThrows(IllegalArgumentException.class,
                () -> new LigneElectrique("AB", zoneA, zoneA, 1.0, 10.0, 0.0));
        assertThrows(IllegalArgumentException.class,
                () -> new LigneElectrique("AB", zoneA, zoneB, 0.0, 10.0, 0.0));
        assertThrows(IllegalArgumentException.class,
                () -> new LigneElectrique("AB", zoneA, zoneB, 1.0, 0.0, 0.0));
        assertThrows(IllegalArgumentException.class,
                () -> new LigneElectrique("AB", zoneA, zoneB, 1.0, 10.0, 1.0));
    }
}