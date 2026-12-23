package fr.ensta.agora.reseau;

import java.time.Instant;
import java.util.Objects;

/**
 * Photographie de l'environnement d'une zone au début d'un pas. Immuable (record).
 * On la passe en paramètre aux équipements : ils ne dépendent donc pas de ZoneReseau,
 * et on peut les tester avec une météo inventée.
 *
 * @param ensoleillement rayonnement reçu en W/m², >= 0 (0 la nuit)
 * @param vitesseVent    vitesse du vent en m/s, >= 0
 * @param temperature    température extérieure en °C
 * @param instant        début du pas auquel s'appliquent ces conditions (UTC)
 */
public record ConditionsEnvironnementales(double ensoleillement, double vitesseVent,
                                          double temperature, Instant instant) {

    /**
     * Constructeur compact : valide les valeurs.
     *
     * @throws IllegalArgumentException si ensoleillement ou vitesseVent est négatif
     * @throws NullPointerException     si instant est null
     */
    public ConditionsEnvironnementales {
        if (!Double.isFinite(ensoleillement) || ensoleillement < 0.0) {
            throw new IllegalArgumentException("L'ensoleillement doit être fini et positif ou nul.");
        }
        if (!Double.isFinite(vitesseVent) || vitesseVent < 0.0) {
            throw new IllegalArgumentException("La vitesse du vent doit être finie et positive ou nulle.");
        }
        if (!Double.isFinite(temperature)) {
            throw new IllegalArgumentException("La température doit être finie.");
        }
        Objects.requireNonNull(instant, "L'instant ne peut pas être null.");
    }

    /**
     * Fabrique pratique pour les tests : ni soleil ni vent, 15 °C.
     *
     * @param instant instant voulu
     * @return des conditions neutres à cet instant
     */
    public static ConditionsEnvironnementales neutres(Instant instant) {
        return new ConditionsEnvironnementales(0.0, 0.0, 15.0, instant);
    }
}