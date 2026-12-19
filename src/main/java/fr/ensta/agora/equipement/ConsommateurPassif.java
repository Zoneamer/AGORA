package fr.ensta.agora.equipement;

import fr.ensta.agora.reseau.ConditionsEnvironnementales;

import java.time.Duration;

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
        // TODO : valider puis stocker
    }

    /** Consommation du pas : puissanceNominale × facteurCharge × durée en heures. */
    @Override
    public double consommerEnergie(ConditionsEnvironnementales conditions, Duration duree) {
        throw new UnsupportedOperationException();
    }

    /** Pour un appareil passif, le besoin est identique à la consommation (rien à reporter). */
    @Override
    public double besoinEnergie(ConditionsEnvironnementales conditions, Duration duree) {
        throw new UnsupportedOperationException();
    }

    /** @return la part moyenne de la puissance appelée */
    public double facteurCharge() {
        throw new UnsupportedOperationException();
    }
}