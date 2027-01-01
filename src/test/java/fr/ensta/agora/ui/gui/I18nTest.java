package fr.ensta.agora.ui.gui;

import javafx.beans.binding.StringBinding;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests de l'internationalisation. Aucune fenêtre n'est nécessaire : les propriétés observables de JavaFX
 * fonctionnent sans démarrer l'interface graphique.
 */
class I18nTest {

    @AfterEach
    void restaurerLaLangue() {
        I18n.definirLocale(Locale.FRENCH); // état global : remis à zéro après chaque test
    }

    @Test
    @DisplayName("la langue par défaut est le français")
    void langueParDefaut() {
        assertEquals(Locale.FRENCH, I18n.locale());
        assertEquals("Pause", I18n.t("barre.pause"));
        assertEquals("Un pas", I18n.t("barre.un_pas"));
    }

    @Test
    @DisplayName("changer de langue change les textes")
    void changerDeLangue() {
        I18n.definirLocale(Locale.ENGLISH);
        assertEquals(Locale.ENGLISH, I18n.locale());
        assertEquals("One step", I18n.t("barre.un_pas"));
    }

    @Test
    @DisplayName("un texte avec des arguments est un modèle String.format")
    void textesAvecArguments() {
        assertEquals("Pas 3 — 12:00", I18n.t("barre.horloge", 3, "12:00"));
        I18n.definirLocale(Locale.ENGLISH);
        assertEquals("Step 3 — 12:00", I18n.t("barre.horloge", 3, "12:00"));
    }

    @Test
    @DisplayName("une clé inconnue donne !clé! au lieu de faire planter l'interface")
    void cleInconnue() {
        assertEquals("!cle.inexistante!", I18n.t("cle.inexistante"));
        assertEquals("!cle.inexistante!", I18n.t("cle.inexistante", 1, 2));
    }

    @Test
    @DisplayName("la propriété de langue est observable")
    void proprieteObservable() {
        List<Locale> changements = new ArrayList<>();
        I18n.localeProperty().addListener((obs, ancienne, nouvelle) -> changements.add(nouvelle));
        I18n.definirLocale(Locale.ENGLISH);
        assertEquals(List.of(Locale.ENGLISH), changements);
    }

    @Test
    @DisplayName("un texte lié se met à jour tout seul quand la langue change")
    void texteLie() {
        StringBinding texte = I18n.lier("barre.un_pas");
        assertEquals("Un pas", texte.get());
        I18n.definirLocale(Locale.ENGLISH);
        assertEquals("One step", texte.get());
        StringBinding avecArguments = I18n.lier("barre.horloge", 7, "x");
        assertEquals("Step 7 — x", avecArguments.get());
        I18n.definirLocale(Locale.FRENCH);
        assertEquals("Pas 7 — x", avecArguments.get());
    }

    @Test
    @DisplayName("les fichiers français et anglais ont exactement les mêmes clés")
    void memesClesEnFrancaisEtEnAnglais() {
        Set<String> francais = ResourceBundle.getBundle("i18n.messages", Locale.FRENCH).keySet();
        Set<String> anglais = ResourceBundle.getBundle("i18n.messages", Locale.ENGLISH).keySet();
        assertEquals(francais, anglais);
        assertTrue(francais.size() > 50);
    }

    @Test
    @DisplayName("aucun texte anglais n'est vide ni identique à une clé manquante, et le titre diffère du français")
    void textesAnglaisCorrects() {
        ResourceBundle anglais = ResourceBundle.getBundle("i18n.messages", Locale.ENGLISH);
        for (String cle : anglais.keySet()) {
            assertTrue(!anglais.getString(cle).isBlank(), "texte anglais vide pour " + cle);
        }
        assertNotEquals(I18n.t("app.titre"), anglais.getString("app.titre"));
    }
}
