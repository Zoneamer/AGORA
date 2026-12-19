package fr.ensta.agora.equipement;

import fr.ensta.agora.reseau.ConditionsEnvironnementales;

import java.time.Duration;

/**
 * Chauffe-eau électrique : cycle de chauffe qui remonte la température du ballon vers la cible.
 * L'énergie nécessaire dépend de l'écart de température et du volume (stockage thermique :
 * il peut donc absorber un surplus solaire en milieu de journée).
 */
public class ChauffeEau extends ApplianceProgrammable {

    private double capaciteLitres;
    private double temperatureCible;    // °C
    private double temperatureActuelle; // °C

    /**
     * @param id                identifiant unique
     * @param puissanceNominale puissance de la résistance en kW
     * @param dureeCycle        durée maximale d'un cycle de chauffe
     * @param capaciteLitres    volume du ballon, strictement positif
     * @param temperatureCible  température de consigne en °C
     * @throws IllegalArgumentException si un paramètre est invalide
     */
    public ChauffeEau(String id, double puissanceNominale, Duration dureeCycle,
                      double capaciteLitres, double temperatureCible) {
        super(id, puissanceNominale, dureeCycle);
        // TODO : valider puis stocker ; temperatureActuelle = temperatureCible au départ
    }

    /**
     * Surcharge : limite la consommation à l'énergie réellement nécessaire pour atteindre la cible
     * (on ne chauffe pas un ballon déjà chaud), et met à jour temperatureActuelle.
     */
    @Override
    public double consommerEnergie(ConditionsEnvironnementales conditions, Duration duree) {
        throw new UnsupportedOperationException();
    }

    /** Surcharge : même plafond, sans modifier l'état ni tenir compte de actif. */
    @Override
    public double besoinEnergie(ConditionsEnvironnementales conditions, Duration duree) {
        throw new UnsupportedOperationException();
    }

    /**
     * Énergie nécessaire pour passer de temperatureActuelle à temperatureCible :
     * capacité en litres × 4,18 kJ/(kg·K) × écart / 3600 (conversion en kWh).
     *
     * @return l'énergie en kWh, >= 0
     */
    public double energieNecessaire() {
        throw new UnsupportedOperationException();
    }

    /** @return la température actuelle du ballon en °C */
    public double temperatureActuelle() {
        throw new UnsupportedOperationException();
    }

    /** @return la température de consigne en °C */
    public double temperatureCible() {
        throw new UnsupportedOperationException();
    }
}