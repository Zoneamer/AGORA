package fr.ensta.agora.equipement;

import fr.ensta.agora.reseau.ConditionsEnvironnementales;

import java.time.Duration;

/**
 * Comportement d'un équipement qui soutire de l'énergie (appareils, mais aussi
 * batterie ou véhicule V2G quand ils se chargent).
 * Deux notions distinctes : ce que l'appareil consomme réellement sur le pas
 * (consommerEnergie) et ce dont il aurait besoin s'il était libre de fonctionner (besoinEnergie).
 */
public interface Consommateur {

    /**
     * Énergie réellement consommée pendant le pas, compte tenu de l'état de l'appareil
     * (éteint, en cycle, désactivé...).
     *
     * @param conditions conditions de la zone au début du pas (contient l'instant)
     * @param duree      durée du pas
     * @return l'énergie consommée en kWh, toujours >= 0
     */
    double consommerEnergie(ConditionsEnvironnementales conditions, Duration duree);

    /**
     * Énergie dont l'appareil a besoin sur ce pas s'il n'est pas décalé ni bridé.
     * Sert à décider d'un report (pilotage) avant d'acheter de l'énergie.
     *
     * @param conditions conditions de la zone
     * @param duree      durée du pas
     * @return le besoin en kWh, >= 0
     */
    double besoinEnergie(ConditionsEnvironnementales conditions, Duration duree);
}