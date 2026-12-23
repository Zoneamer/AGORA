package fr.ensta.agora.equipement;

import fr.ensta.agora.reseau.ConditionsEnvironnementales;

import java.time.Duration;

/**
 * Chauffe-eau électrique : cycle de chauffe qui remonte la température du ballon vers la cible.
 * L'énergie nécessaire dépend de l'écart de température et du volume (stockage thermique :
 * il peut donc absorber un surplus solaire en milieu de journée).
 */
public class ChauffeEau extends ApplianceProgrammable {

    private static final double TEMPERATURE_INITIALE_PAR_DEFAUT = 15.0;

    private final double capaciteLitres;
    private final double temperatureCible;    // °C
    private double temperatureActuelle; // °C

    /**
     * Construit un chauffe-eau dont la température initiale est de 15 °C.
     *
     * @param id                identifiant unique
     * @param puissanceNominale puissance de la résistance en kW
     * @param dureeCycle        durée maximale d'un cycle de chauffe
     * @param capaciteLitres    volume du ballon, strictement positif
     * @param temperatureCible  température de consigne en °C
     * @throws IllegalArgumentException si un paramètre est invalide
     */
    public ChauffeEau(String id, double puissanceNominale, Duration dureeCycle,
                      double capaciteLitres, double temperatureCible) {
        this(id, puissanceNominale, dureeCycle, capaciteLitres, temperatureCible,
                TEMPERATURE_INITIALE_PAR_DEFAUT);
    }

    /**
     * @param id                  identifiant unique
     * @param puissanceNominale   puissance de la résistance en kW
     * @param dureeCycle          durée maximale d'un cycle de chauffe
     * @param capaciteLitres      volume du ballon, strictement positif
     * @param temperatureCible    température de consigne en °C
     * @param temperatureInitiale température du ballon au départ, en °C
     * @throws IllegalArgumentException si un paramètre est invalide
     */
    public ChauffeEau(String id, double puissanceNominale, Duration dureeCycle,
                      double capaciteLitres, double temperatureCible, double temperatureInitiale) {
        super(id, puissanceNominale, dureeCycle);
        if (!Double.isFinite(capaciteLitres) || capaciteLitres <= 0.0) {
            throw new IllegalArgumentException("La capacité du ballon doit être strictement positive.");
        }
        if (!Double.isFinite(temperatureCible) || temperatureCible <= 0.0) {
            throw new IllegalArgumentException("La température cible doit être strictement positive.");
        }
        if (!Double.isFinite(temperatureInitiale) || temperatureInitiale < 0.0) {
            throw new IllegalArgumentException("La température initiale doit être finie et positive ou nulle.");
        }
        this.capaciteLitres = capaciteLitres;
        this.temperatureCible = temperatureCible;
        this.temperatureActuelle = temperatureInitiale;
    }

    /**
     * Surcharge : limite la consommation à l'énergie réellement nécessaire pour atteindre la cible
     * (on ne chauffe pas un ballon déjà chaud), et met à jour temperatureActuelle.
     */
    @Override
    public double consommerEnergie(ConditionsEnvironnementales conditions, Duration duree) {
        double energieConsommee = Math.min(super.consommerEnergie(conditions, duree), energieNecessaire());
        temperatureActuelle = Math.min(temperatureCible,
                temperatureActuelle + energieConsommee * 3600.0 / (capaciteLitres * 4.18));
        return energieConsommee;
    }

    /** Surcharge : même plafond, sans modifier l'état ni tenir compte d'actif. */
    @Override
    public double besoinEnergie(ConditionsEnvironnementales conditions, Duration duree) {
        return Math.min(super.besoinEnergie(conditions, duree), energieNecessaire());
    }

    /**
     * Énergie nécessaire pour passer de temperatureActuelle à temperatureCible :
     * capacité en litres × 4,18 kJ/(kg·K) × écart / 3600 (conversion en kWh).
     *
     * @return l'énergie en kWh, >= 0
     */
    public double energieNecessaire() {
        return Math.max(0.0, capaciteLitres * 4.18 * (temperatureCible - temperatureActuelle) / 3600.0);
    }

    /** @return la température actuelle du ballon en °C */
    public double temperatureActuelle() {
        return temperatureActuelle;
    }

    /** @return la température de consigne en °C */
    public double temperatureCible() {
        return temperatureCible;
    }
}