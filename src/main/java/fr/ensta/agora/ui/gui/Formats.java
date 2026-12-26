package fr.ensta.agora.ui.gui;

import fr.ensta.agora.commun.Montant;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/** Mise en forme des énergies, pourcentages, montants et dates selon la langue courante. */
final class Formats {

    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneOffset.UTC);

    private static final DateTimeFormatter DATE_COURTE =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneOffset.UTC);

    private Formats() {
    }

    /** @return une énergie en kWh avec 2 décimales */
    static String kwh(double valeur) {
        return String.format(I18n.locale(), "%.2f kWh", valeur);
    }

    /** @return une énergie en kWh avec son signe (+ surplus, - déficit) */
    static String kwhSigne(double valeur) {
        return String.format(I18n.locale(), "%+.2f kWh", valeur);
    }

    /** @return un ratio (0 à 1) en pourcentage */
    static String pourcent(double ratio) {
        return String.format(I18n.locale(), "%.1f %%", ratio * 100);
    }

    /** @return un montant en euros, ou un tiret si le montant est absent */
    static String euros(Montant montant) {
        if (montant == null) {
            return "-";
        }
        return String.format(I18n.locale(), "%.2f €", montant.valeur().doubleValue());
    }

    /** @return une date simulée, toujours en UTC, ou un tiret si absente */
    static String instant(Instant instant) {
        return instant == null ? "-" : DATE.format(instant) + " UTC";
    }

    /** @return une date simulée sans suffixe, pour les tableaux où la place manque */
    static String instantCourt(Instant instant) {
        return instant == null ? "-" : DATE_COURTE.format(instant);
    }
}
