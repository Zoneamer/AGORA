package fr.ensta.agora.equipement;

import fr.ensta.agora.reseau.ConditionsEnvironnementales;

import java.time.Duration;

/**
 * Éolienne : la production suit une courbe de puissance en fonction de la vitesse du vent.
 * - sous vitesseDemarrage : 0 ;
 * - entre vitesseDemarrage et vitesseNominale : croissance (cubique ou linéaire, à décider) ;
 * - entre vitesseNominale et vitesseCoupure : puissance nominale ;
 * - au-dessus de vitesseCoupure : 0 (arrêt de sécurité).
 */
public class Eolienne extends EquipementProducteur {

    private double vitesseDemarrage; // m/s
    private double vitesseNominale;  // m/s
    private double vitesseCoupure;   // m/s

    /**
     * @param id                identifiant unique
     * @param puissanceNominale puissance nominale en kW
     * @param vitesseDemarrage  vent minimal pour produire, en m/s
     * @param vitesseNominale   vent à partir duquel la puissance nominale est atteinte
     * @param vitesseCoupure    vent maximal supporté
     * @throws IllegalArgumentException si les vitesses ne sont pas strictement croissantes
     */
    public Eolienne(String id, double puissanceNominale, double vitesseDemarrage,
                    double vitesseNominale, double vitesseCoupure) {
        super(id, puissanceNominale);
        // TODO : valider puis stocker
    }

    /** Production sur le pas : capaciteProduction(conditions) × durée en heures. */
    @Override
    public double produireEnergie(ConditionsEnvironnementales conditions, Duration duree) {
        throw new UnsupportedOperationException();
    }

    /** Puissance instantanée selon la courbe de puissance (en kW). */
    @Override
    public double capaciteProduction(ConditionsEnvironnementales conditions) {
        throw new UnsupportedOperationException();
    }
}