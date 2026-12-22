package fr.ensta.agora.equipement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.ensta.agora.reseau.ConditionsEnvironnementales;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests de PanneauSolaire : production positive selon l'ensoleillement (W/m²) et la surface,
 * convention énergie (kWh) = puissance (kW) × durée (h).
 */
class PanneauSolaireTest {

    private PanneauSolaire panneau;
    private ConditionsEnvironnementales pleinSoleil;

    @BeforeEach
    void preparer() {
        panneau = new PanneauSolaire("PV-1", 4.0, 20.0, 0.20);
        pleinSoleil = new ConditionsEnvironnementales(
                800.0, 0.0, 20.0, Instant.parse("2026-01-01T12:00:00Z"));
    }

    /** GIVEN plein soleil, WHEN bilan sur 1 h, THEN strictement positif (production = surplus). */
    @Test
    void bilanPositifEnPleinSoleil() {
        assertEquals(3.2, panneau.bilan(pleinSoleil, Duration.ofHours(1)), 1e-9);
    }

    /** GIVEN ensoleillement = 0 (nuit), WHEN bilan, THEN exactement 0. */
    @Test
    void bilanNulLaNuit() {
        ConditionsEnvironnementales nuit = new ConditionsEnvironnementales(
                0.0, 0.0, 15.0, Instant.parse("2026-01-01T23:00:00Z"));
        assertEquals(0.0, panneau.bilan(nuit, Duration.ofHours(1)));
    }

    /** GIVEN deux panneaux de même puissance nominale dont la surface est dans un rapport 1 à 2, THEN le second produit 2× plus. */
    @Test
    void bilanProportionnelALaSurface() {
        PanneauSolaire petit = new PanneauSolaire("PV-P", 4.0, 10.0, 0.20);
        PanneauSolaire grand = new PanneauSolaire("PV-G", 4.0, 20.0, 0.20);
        assertEquals(grand.bilan(pleinSoleil, Duration.ofHours(1)),
                petit.bilan(pleinSoleil, Duration.ofHours(1)) * 2.0, 1e-9);
        assertEquals(1.6, petit.bilan(pleinSoleil, Duration.ofHours(1)), 1e-9);
        assertEquals(3.2, grand.bilan(pleinSoleil, Duration.ofHours(1)), 1e-9);
    }

    /** GIVEN même panneau, WHEN bilan sur 2 h vs 1 h, THEN le double (énergie = puissance × durée). */
    @Test
    void bilanProportionnelALaDuree() {
        double uneHeure = panneau.bilan(pleinSoleil, Duration.ofHours(1));
        double deuxHeures = panneau.bilan(pleinSoleil, Duration.ofHours(2));
        assertEquals(2.0 * uneHeure, deuxHeures, 1e-9);
    }

    /** GIVEN un ensoleillement très élevé, WHEN bilan sur 2 h, THEN la production vaut exactement puissance nominale × durée. */
    @Test
    void bilanPlafonneALaPuissanceNominale() {
        ConditionsEnvironnementales tresForte =
                new ConditionsEnvironnementales(10000.0, 0.0, 25.0,
                        Instant.parse("2026-01-01T12:00:00Z"));
        assertEquals(8.0, panneau.bilan(tresForte, Duration.ofHours(2)), 1e-9);
    }

    /** GIVEN durée = 0, WHEN bilan, THEN 0. */
    @Test
    void bilanNulPourUneDureeNulle() {
        assertEquals(0.0, panneau.bilan(pleinSoleil, Duration.ZERO));
    }

    /** GIVEN surface <= 0 ou rendement hors ]0 ; 1], WHEN construction, THEN IllegalArgumentException. */
    @Test
    void constructeurRefuseDesParametresInvalides() {
        assertThrows(IllegalArgumentException.class,
                () -> new PanneauSolaire("PV", 4.0, 0.0, 0.20));
        assertThrows(IllegalArgumentException.class,
                () -> new PanneauSolaire("PV", 4.0, 20.0, 0.0));
        assertThrows(IllegalArgumentException.class,
                () -> new PanneauSolaire("PV", 4.0, 20.0, 1.1));
    }

    /** WHEN capaciteProduction(), THEN cohérente avec la puissance nominale (interface Producteur). */
    @Test
    void capaciteProductionCoherenteAvecLaPuissanceNominale() {
        assertEquals(3.2, panneau.capaciteProduction(pleinSoleil), 1e-9);
        assertEquals(panneau.bilan(pleinSoleil, Duration.ofHours(1)),
                panneau.produireEnergie(pleinSoleil, Duration.ofHours(1)), 1e-9);
    }
}