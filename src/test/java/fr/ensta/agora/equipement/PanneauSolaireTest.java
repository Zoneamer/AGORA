package fr.ensta.agora.equipement;

import static org.junit.jupiter.api.Assertions.fail;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests de PanneauSolaire : production positive selon l'ensoleillement (W/m²) et la surface,
 * convention énergie (kWh) = puissance (kW) × durée (h).
 */
class PanneauSolaireTest {

    @BeforeEach
    void preparer() {
        // TODO : créer un PanneauSolaire (surface 20 m², rendement 0,20, puissance nominale ~4 kW)
        //        et des ConditionsEnvironnementales de référence (ex. 800 W/m²).
    }

    /** GIVEN plein soleil, WHEN bilan sur 1 h, THEN strictement positif (production = surplus). */
    @Test
    void bilanPositifEnPleinSoleil() { fail("À implémenter"); }

    /** GIVEN ensoleillement = 0 (nuit), WHEN bilan, THEN exactement 0. */
    @Test
    void bilanNulLaNuit() { fail("À implémenter"); }

    /** GIVEN deux panneaux dont la surface est dans un rapport 1 à 2, WHEN bilan identique conditions, THEN le second produit 2× plus. */
    @Test
    void bilanProportionnelALaSurface() { fail("À implémenter"); }

    /** GIVEN même panneau, WHEN bilan sur 2 h vs 1 h, THEN le double (énergie = puissance × durée). */
    @Test
    void bilanProportionnelALaDuree() { fail("À implémenter"); }

    /** GIVEN un ensoleillement très élevé, WHEN bilan, THEN la production ne dépasse jamais la puissance nominale × durée. */
    @Test
    void bilanPlafonneALaPuissanceNominale() { fail("À implémenter"); }

    /** GIVEN durée = 0, WHEN bilan, THEN 0. */
    @Test
    void bilanNulPourUneDureeNulle() { fail("À implémenter"); }

    /** GIVEN surface <= 0 ou rendement hors ]0 ; 1], WHEN construction, THEN IllegalArgumentException (à confirmer selon votre validation). */
    @Test
    void constructeurRefuseDesParametresInvalides() { fail("À implémenter"); }

    /** WHEN capaciteProduction(), THEN cohérente avec la puissance nominale (interface Producteur). */
    @Test
    void capaciteProductionCoherenteAvecLaPuissanceNominale() { fail("À implémenter"); }
}