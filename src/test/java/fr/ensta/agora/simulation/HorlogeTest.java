package fr.ensta.agora.simulation;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static fr.ensta.agora.testutil.Doublures.T0;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests d'Horloge : un temps simulé qui avance par pas et qu'on peut remettre à zéro. */
class HorlogeTest {

    @Test
    @DisplayName("une horloge neuve est au début, avant le premier pas")
    void horlogeNeuve() {
        Horloge horloge = new Horloge(T0, Duration.ofMinutes(30));
        assertEquals(T0, horloge.instantCourant());
        assertEquals(T0, horloge.debut());
        assertEquals(Duration.ofMinutes(30), horloge.pas());
        assertEquals(0, horloge.numeroPas());
    }

    @Test
    @DisplayName("avancer ajoute un pas à l'instant courant et compte un pas terminé")
    void avancer() {
        Horloge horloge = new Horloge(T0, Duration.ofMinutes(30));
        horloge.avancer();
        horloge.avancer();
        assertEquals(T0.plusSeconds(3600), horloge.instantCourant());
        assertEquals(2, horloge.numeroPas());
        assertEquals(T0, horloge.debut()); // le début ne bouge jamais
    }

    @Test
    @DisplayName("réinitialiser revient au début")
    void reinitialiser() {
        Horloge horloge = new Horloge(T0, Duration.ofHours(1));
        horloge.avancer();
        horloge.reinitialiser();
        assertEquals(T0, horloge.instantCourant());
        assertEquals(0, horloge.numeroPas());
    }

    @Test
    @DisplayName("les fabriques donnent un pas d'une heure ou de 24 heures")
    void fabriques() {
        assertEquals(Duration.ofHours(1), Horloge.horaire(T0).pas());
        assertEquals(Duration.ofHours(24), Horloge.journaliere(T0).pas());
        assertEquals(T0, Horloge.horaire(T0).instantCourant());
    }

    @Test
    @DisplayName("le constructeur refuse un départ ou un pas absent, nul ou négatif")
    void constructeurRefuseLesParametresInvalides() {
        assertThrows(IllegalArgumentException.class, () -> new Horloge(null, Duration.ofHours(1)));
        assertThrows(IllegalArgumentException.class, () -> new Horloge(T0, null));
        assertThrows(IllegalArgumentException.class, () -> new Horloge(T0, Duration.ZERO));
        assertThrows(IllegalArgumentException.class, () -> new Horloge(T0, Duration.ofHours(-1)));
    }
}
