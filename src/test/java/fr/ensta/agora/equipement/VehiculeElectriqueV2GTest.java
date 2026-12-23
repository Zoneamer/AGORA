package fr.ensta.agora.equipement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.ensta.agora.reseau.ConditionsEnvironnementales;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;

class VehiculeElectriqueV2GTest {

    private static final double EPSILON = 1e-9;

    @Test
    void branchementGereUnePlageQuiTraverseMinuitEnUtc() {
        VehiculeElectriqueV2G vehicule = vehicule(8.0, 3.0);

        assertTrue(vehicule.estBranche(Instant.parse("2026-01-01T22:00:00Z")));
        assertTrue(vehicule.estBranche(Instant.parse("2026-01-02T05:59:00Z")));
        assertFalse(vehicule.estBranche(Instant.parse("2026-01-02T06:00:00Z")));
        assertFalse(vehicule.estBranche(Instant.parse("2026-01-01T12:00:00Z")));
    }

    @Test
    void dechargeRespecteLaReserveEtLAutorisationV2G() {
        VehiculeElectriqueV2G vehicule = vehicule(8.0, 3.0);

        assertEquals(5.0, vehicule.destocker(10.0, Duration.ofHours(3)), EPSILON);
        assertEquals(3.0, vehicule.niveauStock(), EPSILON);
        assertEquals(0.0, vehicule.energieAvantDepart(), EPSILON);

        vehicule.stocker(2.0, Duration.ofHours(1));
        vehicule.desactiver();
        assertFalse(vehicule.estActif());
        assertEquals(0.0, vehicule.destocker(1.0, Duration.ofHours(1)), EPSILON);
        vehicule.activer();
        assertTrue(vehicule.estActif());
    }

    @Test
    void chargeAttendLeDebutProgrammeEtRespecteLesLimitesDuPas() {
        VehiculeElectriqueV2G vehicule = vehicule(0.0, 0.0);
        Instant debutCharge = Instant.parse("2026-01-01T22:00:00Z");
        vehicule.reprogrammer(debutCharge);

        ConditionsEnvironnementales avant = ConditionsEnvironnementales.neutres(debutCharge.minusSeconds(1));
        assertEquals(3.0, vehicule.arbitrer(3.0, avant, Duration.ofHours(1)), EPSILON);
        assertEquals(0.0, vehicule.niveauStock(), EPSILON);

        ConditionsEnvironnementales pendant = ConditionsEnvironnementales.neutres(debutCharge);
        assertEquals(1.0, vehicule.arbitrer(3.0, pendant, Duration.ofHours(1)), EPSILON);
        assertEquals(2.0, vehicule.niveauStock(), EPSILON);
    }

    @Test
    void arbitrageLimiteLaChargeEtLaDechargeAuTempsRestantAvantLeDepart() {
        Instant depart = Instant.parse("2026-01-02T06:00:00Z");
        VehiculeElectriqueV2G charge = vehicule(0.0, 0.0);
        ConditionsEnvironnementales conditions = ConditionsEnvironnementales.neutres(
                depart.minus(Duration.ofMinutes(30)));

        assertEquals(2.0, charge.arbitrer(3.0, conditions, Duration.ofHours(1)), EPSILON);
        assertEquals(1.0, charge.niveauStock(), EPSILON);
        assertEquals(1.0, charge.consommerEnergie(conditions, Duration.ofHours(1)), EPSILON);

        VehiculeElectriqueV2G decharge = vehicule(8.0, 3.0);
        assertEquals(-2.0, decharge.arbitrer(-3.0, conditions, Duration.ofHours(1)), EPSILON);
        assertEquals(7.0, decharge.niveauStock(), EPSILON);
    }

    private VehiculeElectriqueV2G vehicule(double niveau, double reserve) {
        return new VehiculeElectriqueV2G("VE", 2.0, 10.0, niveau, 1.0,
                LocalTime.of(22, 0), LocalTime.of(6, 0), reserve);
    }
}
