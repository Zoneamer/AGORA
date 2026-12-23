package fr.ensta.agora.equipement;

import fr.ensta.agora.reseau.ConditionsEnvironnementales;

import java.time.Duration;
import java.util.Objects;

/**
 * Racine de la hiérarchie : tout appareil, producteur ou consommateur, appartenant à un membre.
 * Sa seule obligation vis-à-vis du reste du système est de savoir calculer un bilan signé
 * sur un pas de temps. MembreCommunaute n'a donc qu'à additionner les bilans de ses équipements,
 * sans tester le type de chacun (polymorphisme).
 * Convention de signe du projet : bilan = production - consommation, positif = surplus.
 */
public abstract class Equipement {

    private String id;
    private double puissanceNominale; // en kW

    /**
     * Crée un équipement.
     *
     * @param id                identifiant unique (ex. "PV-01")
     * @param puissanceNominale puissance nominale en kW, strictement positive
     * @throws IllegalArgumentException si id est vide ou si la puissance est <= 0
     */
    protected Equipement(String id, double puissanceNominale) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("L'identifiant ne peut pas être vide.");
        }
        if (!Double.isFinite(puissanceNominale) || puissanceNominale <= 0.0) {
            throw new IllegalArgumentException("La puissance nominale doit être strictement positive.");
        }
        this.id = id;
        this.puissanceNominale = puissanceNominale;
    }

    /**
     * Contribution de cet équipement au bilan du membre pour ce pas.
     * Positif pour une production, négatif pour une consommation.
     *
     * @param conditions conditions de la zone au début du pas
     * @param duree      durée du pas
     * @return le bilan signé en kWh
     */
    public abstract double bilan(ConditionsEnvironnementales conditions, Duration duree);

    /** @return l'identifiant de l'équipement */
    public String id() {
        return id;
    }

    /** @return la puissance nominale en kW */
    public double puissanceNominale() {
        return puissanceNominale;
    }

    /**
     * Convertit une durée en heures, pour appliquer énergie (kWh) = puissance (kW) × durée (h).
     * Méthode utilitaire pour les sous-classes.
     *
     * @param duree durée du pas
     * @return la durée en heures (ex. 30 minutes donne 0.5)
     */
    protected static double enHeures(Duration duree) {
        Objects.requireNonNull(duree, "La durée ne peut pas être null.");
        if (duree.isNegative()) {
            throw new IllegalArgumentException("La durée ne peut pas être négative.");
        }
        return duree.getSeconds() / 3600.0 + duree.getNano() / 3_600_000_000_000.0;
    }
}