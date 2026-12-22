package fr.ensta.agora.equipement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.ensta.agora.reseau.ConditionsEnvironnementales;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class EolienneTest {

    private static final double EPSILON = 1e-9;
    private static final Instant INSTANT = Instant.parse("2026-01-01T12:00:00Z");

    @Test
    void respecteLesVitessesDeDemarrageEtDeCoupure() {
        Eolienne eolienne = new Eolienne("EOL-1", 100.0, 3.0, 12.0, 25.0);

        assertEquals(0.0, eolienne.capaciteProduction(conditionsAvecVent(2.9)), EPSILON);
        assertEquals(50.0, eolienne.capaciteProduction(conditionsAvecVent(7.5)), EPSILON);
        assertEquals(100.0, eolienne.capaciteProduction(conditionsAvecVent(12.0)), EPSILON);
        assertEquals(100.0, eolienne.capaciteProduction(conditionsAvecVent(25.0)), EPSILON);
        assertEquals(0.0, eolienne.capaciteProduction(conditionsAvecVent(25.1)), EPSILON);
    }

    @Test
    void energieProduiteEstLaPuissanceDisponibleFoisLaDuree() {
        Eolienne eolienne = new Eolienne("EOL-1", 100.0, 3.0, 12.0, 25.0);
        ConditionsEnvironnementales conditions = conditionsAvecVent(12.0);

        assertEquals(200.0, eolienne.produireEnergie(conditions, Duration.ofHours(2)), EPSILON);
        assertEquals(eolienne.produireEnergie(conditions, Duration.ofHours(1)),
                eolienne.bilan(conditions, Duration.ofHours(1)), EPSILON);
    }

    @Test
    void constructeurRefuseDesVitessesNonCroissantes() {
        assertThrows(IllegalArgumentException.class,
                () -> new Eolienne("EOL", 100.0, 3.0, 3.0, 25.0));
        assertThrows(IllegalArgumentException.class,
                () -> new Eolienne("EOL", 100.0, 3.0, 12.0, 12.0));
    }

    private ConditionsEnvironnementales conditionsAvecVent(double vitesse) {
        return new ConditionsEnvironnementales(0.0, vitesse, 15.0, INSTANT);
    }
}