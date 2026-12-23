package fr.ensta.agora.equipement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.ensta.agora.commun.Montant;
import fr.ensta.agora.reseau.ConditionsEnvironnementales;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class EquipementsConsommateursTest {

    private static final double EPSILON = 1e-9;
    private static final Instant MIDI = Instant.parse("2026-01-01T12:00:00Z");
    private static final ConditionsEnvironnementales CONDITIONS =
            ConditionsEnvironnementales.neutres(MIDI);

    @Test
    void consommateurPassifConsommeSelonPuissanceFacteurEtDuree() {
        ConsommateurPassif frigo = new ConsommateurPassif("FRIGO", 1.5, 0.4);

        assertEquals(1.2, frigo.consommerEnergie(CONDITIONS, Duration.ofHours(2)), EPSILON);
        assertEquals(-1.2, frigo.bilan(CONDITIONS, Duration.ofHours(2)), EPSILON);
        assertEquals(0.4, frigo.facteurCharge(), EPSILON);
    }

    @Test
    void cycleProgrammableNeConsommeQueSurLaPartieDuPasQuiLeChevauche() {
        LaveLinge laveLinge = new LaveLinge("LL", 2.0, Duration.ofHours(1));
        laveLinge.reprogrammer(MIDI.minus(Duration.ofMinutes(30)));

        assertEquals(1.0, laveLinge.consommerEnergie(CONDITIONS, Duration.ofMinutes(30)), EPSILON);
        assertEquals(0.0, laveLinge.consommerEnergie(
                ConditionsEnvironnementales.neutres(MIDI.plus(Duration.ofMinutes(30))),
                Duration.ofMinutes(30)), EPSILON);

        laveLinge.desactiver();
        assertEquals(0.0, laveLinge.consommerEnergie(CONDITIONS, Duration.ofMinutes(30)), EPSILON);
        assertEquals(1.0, laveLinge.besoinEnergie(CONDITIONS, Duration.ofMinutes(30)), EPSILON);
        laveLinge.activer();
        assertTrue(laveLinge.estActif());
    }

    @Test
    void reprogrammationTarifaireEtFinDeCycleMettentAJourLeProgramme() {
        LaveLinge laveLinge = new LaveLinge("LL", 2.0, Duration.ofHours(1));
        laveLinge.reprogrammer(MIDI);

        assertTrue(laveLinge.reprogrammerSelonPrix(
                Montant.de(0.30), Montant.de(0.20), Duration.ofHours(2)));
        assertEquals(MIDI.plus(Duration.ofHours(2)), laveLinge.debutProgramme());
        assertFalse(laveLinge.reprogrammerSelonPrix(
                Montant.de(0.30), Montant.de(0.20), Duration.ofHours(2)));
        assertEquals(MIDI.plus(Duration.ofHours(2)), laveLinge.debutProgramme());
        assertFalse(laveLinge.reprogrammerSelonPrix(
                Montant.de(0.10), Montant.de(0.20), Duration.ofHours(2)));

        laveLinge.terminerCycle();
        assertEquals(1, laveLinge.cyclesRealises());
        assertNull(laveLinge.debutProgramme());
    }

    @Test
    void chauffeEauDejaAConsigneNeDemandePasDEnergie() {
        ChauffeEau chauffeEau = new ChauffeEau("CE", 3.0, Duration.ofHours(2), 200.0, 55.0, 55.0);
        chauffeEau.reprogrammer(MIDI);

        assertEquals(0.0, chauffeEau.energieNecessaire(), EPSILON);
        assertEquals(0.0, chauffeEau.besoinEnergie(CONDITIONS, Duration.ofHours(1)), EPSILON);
        assertEquals(0.0, chauffeEau.consommerEnergie(CONDITIONS, Duration.ofHours(1)), EPSILON);
        assertEquals(55.0, chauffeEau.temperatureActuelle(), EPSILON);
        assertEquals(55.0, chauffeEau.temperatureCible(), EPSILON);
    }

    @Test
    void chauffeEauConsommePourAtteindreLaConsigneDepuisUneTemperaturePlusBasse() {
        ChauffeEau chauffeEau = new ChauffeEau("CE", 3.0, Duration.ofHours(4), 200.0, 55.0, 15.0);
        chauffeEau.reprogrammer(MIDI);

        double energieNecessaire = 200.0 * 4.18 * (55.0 - 15.0) / 3600.0;
        assertEquals(energieNecessaire, chauffeEau.energieNecessaire(), EPSILON);
        assertEquals(energieNecessaire, chauffeEau.consommerEnergie(CONDITIONS, Duration.ofHours(4)), EPSILON);
        assertEquals(55.0, chauffeEau.temperatureActuelle(), EPSILON);
        assertEquals(0.0, chauffeEau.energieNecessaire(), EPSILON);
    }

    @Test
    void chauffeEauUtiliseUneTemperatureInitialeParDefautPlusBasseQueLaConsigne() {
        ChauffeEau chauffeEau = new ChauffeEau("CE", 3.0, Duration.ofHours(2), 200.0, 55.0);

        assertEquals(15.0, chauffeEau.temperatureActuelle(), EPSILON);
        assertTrue(chauffeEau.energieNecessaire() > 0.0);
    }
}
