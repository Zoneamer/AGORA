package fr.ensta.agora.ui.gui;

import javafx.beans.binding.Bindings;
import javafx.beans.binding.StringBinding;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;

import java.util.Locale;
import java.util.MissingResourceException;
import java.util.ResourceBundle;

/**
 * Internationalisation de l'interface (français et anglais).
 * <p>
 * La langue courante est une propriété observable : un texte obtenu par {@link #lier(String, Object...)}
 * se met à jour tout seul quand l'utilisateur change de langue, sans reconstruire la fenêtre.
 * Les textes sont dans {@code src/main/resources/i18n/messages_fr.properties} et {@code messages_en.properties}.
 */
public final class I18n {

    private static final String BUNDLE = "i18n.messages";
    private static final ObjectProperty<Locale> LOCALE = new SimpleObjectProperty<>(Locale.FRENCH);

    private I18n() {
    }

    /** @return la propriété observable de la langue courante */
    public static ObjectProperty<Locale> localeProperty() {
        return LOCALE;
    }

    /** @return la langue courante */
    public static Locale locale() {
        return LOCALE.get();
    }

    /**
     * Change la langue de l'interface.
     *
     * @param locale la nouvelle langue (Locale.FRENCH ou Locale.ENGLISH)
     */
    public static void definirLocale(Locale locale) {
        LOCALE.set(locale);
    }

    /**
     * Donne le texte associé à une clé dans la langue courante.
     * Si des arguments sont fournis, le texte est un modèle {@link String#format} (%s, %d, %.1f).
     *
     * @param cle  la clé du fichier de messages
     * @param args les valeurs à insérer (facultatif)
     * @return le texte, ou "!cle!" si la clé n'existe pas (pour repérer l'oubli sans planter)
     */
    public static String t(String cle, Object... args) {
        String modele;
        try {
            modele = ResourceBundle.getBundle(BUNDLE, locale()).getString(cle);
        } catch (MissingResourceException e) {
            return "!" + cle + "!";
        }
        return args.length == 0 ? modele : String.format(locale(), modele, args);
    }

    /**
     * Crée un texte observable qui suit la langue courante, à lier à un composant :
     * {@code bouton.textProperty().bind(I18n.lier("barre.pause"))}.
     *
     * @param cle  la clé du fichier de messages
     * @param args les valeurs à insérer (facultatif)
     * @return une liaison de chaîne
     */
    public static StringBinding lier(String cle, Object... args) {
        return Bindings.createStringBinding(() -> t(cle, args), LOCALE);
    }
}
