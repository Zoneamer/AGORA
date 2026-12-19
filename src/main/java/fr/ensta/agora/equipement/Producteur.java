package fr.ensta.agora.equipement;

import fr.ensta.agora.reseau.ConditionsEnvironnementales;

import java.time.Duration;

/**
 * Comportement d'un équipement qui peut injecter de l'énergie (panneau, éolienne,
 * mais aussi batterie ou véhicule V2G quand ils se déchargent).
 * Convention d'unités : puissance en kW, énergie en kWh, avec énergie = puissance × durée du pas.
 */
public interface Producteur {

    /**
     * Énergie réellement produite pendant le pas, selon la météo de la zone.
     *
     * @param conditions météo de la zone au début du pas (contient l'instant)
     * @param duree      durée du pas (heure ou jour)
     * @return l'énergie produite en kWh, toujours >= 0
     */
    double produireEnergie(ConditionsEnvironnementales conditions, Duration duree);

    /**
     * Puissance maximale que l'équipement pourrait fournir dans ces conditions
     * (sert à valider qu'une offre de vente n'excède pas ce que le membre peut produire).
     *
     * @param conditions météo de la zone
     * @return la puissance disponible en kW, >= 0
     */
    double capaciteProduction(ConditionsEnvironnementales conditions);
}