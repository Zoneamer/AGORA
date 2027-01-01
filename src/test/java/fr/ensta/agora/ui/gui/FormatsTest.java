package fr.ensta.agora.ui.gui;

import fr.ensta.agora.commun.Montant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Locale;

import static fr.ensta.agora.testutil.Doublures.T0;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Tests des formats d'affichage : virgule en français, point en anglais, dates toujours en UTC. */
class FormatsTest {

    @AfterEach
    void restaurerLaLangue() {
        I18n.definirLocale(Locale.FRENCH); // l'état de I18n est global : on le remet à zéro après chaque test
    }

    @Test
    @DisplayName("en français, les nombres ont une virgule décimale")
    void formatsFrancais() {
        I18n.definirLocale(Locale.FRENCH);
        assertEquals("1,50 kWh", Formats.kwh(1.5));
        assertEquals("+1,50 kWh", Formats.kwhSigne(1.5));
        assertEquals("-1,50 kWh", Formats.kwhSigne(-1.5));
        assertEquals("12,5 %", Formats.pourcent(0.125));
        assertEquals("12,34 €", Formats.euros(Montant.de(12.34)));
    }

    @Test
    @DisplayName("en anglais, les nombres ont un point décimal")
    void formatsAnglais() {
        I18n.definirLocale(Locale.ENGLISH);
        assertEquals("1.50 kWh", Formats.kwh(1.5));
        assertEquals("+1.50 kWh", Formats.kwhSigne(1.5));
        assertEquals("12.5 %", Formats.pourcent(0.125));
        assertEquals("12.34 €", Formats.euros(Montant.de(12.34)));
    }

    @Test
    @DisplayName("un montant absent s'affiche par un tiret")
    void montantAbsent() {
        assertEquals("-", Formats.euros(null));
    }

    @Test
    @DisplayName("les dates sont affichées en UTC, avec ou sans suffixe")
    void dates() {
        assertEquals("2026-06-01 00:00 UTC", Formats.instant(T0));
        assertEquals("2026-06-01 00:00", Formats.instantCourt(T0));
        assertEquals("2026-06-01 13:30 UTC", Formats.instant(T0.plusSeconds(13 * 3600 + 1800)));
    }

    @Test
    @DisplayName("une date absente s'affiche par un tiret")
    void dateAbsente() {
        assertEquals("-", Formats.instant(null));
        assertEquals("-", Formats.instantCourt(null));
    }
}
