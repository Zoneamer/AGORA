package fr.ensta.agora.reseau;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FournisseursMeteoTest {

    @TempDir
    Path dossier;

    @Test
    void meteoSimuleeEstDeterministeEtRespecteLesBornesPhysiques() {
        ZoneReseau zone = new ZoneReseau("A", 10, 0);
        Instant midi = Instant.parse("2026-06-01T12:00:00Z");
        MeteoSimulee meteo = new MeteoSimulee(42, 900, 5, 18);

        ConditionsEnvironnementales premiere = meteo.conditionsPour(zone, midi);
        assertEquals(premiere, meteo.conditionsPour(zone, midi));
        assertTrue(premiere.ensoleillement() >= 0 && premiere.ensoleillement() <= 900);
        assertTrue(premiere.vitesseVent() >= 0);
        assertEquals(midi, premiere.instant());
        assertEquals(0, meteo.conditionsPour(zone,
                Instant.parse("2026-06-01T00:00:00Z")).ensoleillement());
        assertThrows(IllegalArgumentException.class, () -> new MeteoSimulee(1, 0, 5, 18));
        assertThrows(IllegalArgumentException.class, () -> new MeteoSimulee(1, 900, -1, 18));
        assertThrows(IllegalArgumentException.class, () -> new MeteoSimulee(1, 900, 5, Double.NaN));
    }

    @Test
    void meteoSimuleeVarieSelonZoneOuInstant() {
        MeteoSimulee meteo = new MeteoSimulee(42, 900, 5, 18);
        ZoneReseau zoneA = new ZoneReseau("A", 10, 0);
        ZoneReseau zoneB = new ZoneReseau("B", 10, 0);
        Instant midi = Instant.parse("2026-06-01T12:00:00Z");
        assertNotEquals(meteo.conditionsPour(zoneA, midi),
                meteo.conditionsPour(zoneB, midi));
        assertNotEquals(meteo.conditionsPour(zoneA, midi),
                meteo.conditionsPour(zoneA, midi.plusSeconds(60)));
    }

    @Test
    void meteoFichierLitLeReleveExactOuLeDernierAntecedent() throws IOException {
        Path csv = dossier.resolve("meteo.csv");
        Files.writeString(csv, "A,2026-01-01T10:00:00Z,100,2,12\n"
                + "A,2026-01-01T12:00:00Z,500,4,18\n"
                + "B,2026-01-01T11:00:00Z,0,3,9\n");
        MeteoFichier meteo = new MeteoFichier(csv);
        ZoneReseau zone = new ZoneReseau("A", 10, 0);

        assertEquals(100, meteo.conditionsPour(zone,
                Instant.parse("2026-01-01T11:00:00Z")).ensoleillement());
        assertEquals(500, meteo.conditionsPour(zone,
                Instant.parse("2026-01-01T12:00:00Z")).ensoleillement());
        assertEquals(18, meteo.conditionsPour(zone,
                Instant.parse("2026-01-01T13:00:00Z")).temperature());
        assertThrows(IllegalStateException.class, () -> meteo.conditionsPour(zone,
                Instant.parse("2026-01-01T09:00:00Z")));
        assertThrows(IllegalStateException.class, () -> meteo.conditionsPour(
                new ZoneReseau("C", 10, 0), Instant.parse("2026-01-01T13:00:00Z")));
    }

    @Test
    void meteoFichierSignaleLeNumeroDesLignesInvalides() throws IOException {
        Path csv = dossier.resolve("invalide.csv");
        Files.writeString(csv, "# relevés\nA,instant-invalide,100,2,12\n");

        IllegalArgumentException erreur = assertThrows(IllegalArgumentException.class,
                () -> new MeteoFichier(csv));
        assertTrue(erreur.getMessage().contains("Ligne 2"));
    }
}
