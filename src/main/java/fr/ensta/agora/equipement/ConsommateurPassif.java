package fr.ensta.agora.equipement;

import fr.ensta.agora.reseau.ConditionsEnvironnementales;

import java.time.Duration;
import java.util.Objects;

/**
 * Appareil dont la consommation est continue et non décalable (réfrigérateur, éclairage, veilles).
 * Pas pilotable : il consomme à chaque pas, quel que soit le prix.
 */
public class ConsommateurPassif extends EquipementConsommateur {

    private double facteurCharge; // part moyenne de la puissance nominale réellement appelée (0 à 1)

    /**
     * @param id                identifiant unique
     * @param puissanceNominale puissance maximale en kW
     * @param facteurCharge     part moyenne de la puissance appelée, entre 0 (exclu) et 1
     *                          (ex. 0,3 pour un frigo qui tourne 30 % du temps)
     * @throws IllegalArgumentException si facteurCharge est hors de ]0 ; 1]
     */
    public ConsommateurPassif(String id, double puissanceNominale, double facteurCharge) {
        super(id, puissanceNominale);
        if (!Double.isFinite(facteurCharge) || facteurCharge <= 0.0 || facteurCharge > 1.0) {
            throw new IllegalArgumentException("Le facteur de charge doit être compris dans ]0 ; 1].");
        }
        this.facteurCharge = facteurCharge;
    }

    /** Consommation du pas : puissanceNominale × facteurCharge × durée en heures. */
    @Override
    public double consommerEnergie(ConditionsEnvironnementales conditions, Duration duree) {
        Objects.requireNonNull(conditions, "Les conditions ne peuvent pas être null.");
        return puissanceNominale() * facteurCharge * enHeures(duree);
    }

    /** Pour un appareil passif, le besoin est identique à la consommation (rien à reporter). */
    @Override
    public double besoinEnergie(ConditionsEnvironnementales conditions, Duration duree) {
        return consommerEnergie(conditions, duree);
    }

    /** @return la part moyenne de la puissance appelée */
    public double facteurCharge() {
        return facteurCharge;
    }
}