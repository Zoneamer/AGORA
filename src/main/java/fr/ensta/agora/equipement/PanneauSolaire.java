package fr.ensta.agora.equipement;

import fr.ensta.agora.reseau.ConditionsEnvironnementales;

import java.time.Duration;

/**
 * Panneau photovoltaïque : la production dépend de l'ensoleillement de la zone,
 * de la surface et du rendement. Nulle la nuit.
 */
public class PanneauSolaire extends EquipementProducteur {

    private double surfaceM2;
    private double rendement; // entre 0 et 1 (ex. 0,20)

    /**
     * @param id               identifiant unique
     * @param puissanceCrete   puissance crête en kW (plafond de production)
     * @param surfaceM2        surface des panneaux en m², strictement positive
     * @param rendement        rendement de conversion entre 0 (exclu) et 1
     * @throws IllegalArgumentException si un paramètre est hors des bornes
     */
    public PanneauSolaire(String id, double puissanceCrete, double surfaceM2, double rendement) {
        super(id, puissanceCrete);
        // TODO : valider puis stocker surfaceM2 et rendement
    }

    /**
     * Production sur le pas : ensoleillement × surface × rendement × durée,
     * plafonnée à puissanceNominale × durée. Hypothèse : ensoleillement en W/m²
     * (à aligner avec ConditionsEnvironnementales).
     */
    @Override
    public double produireEnergie(ConditionsEnvironnementales conditions, Duration duree) {
        throw new UnsupportedOperationException();
    }

    /**
     * Puissance instantanée disponible dans ces conditions : ensoleillement × surface × rendement,
     * plafonnée à la puissance nominale (en kW).
     */
    @Override
    public double capaciteProduction(ConditionsEnvironnementales conditions) {
        throw new UnsupportedOperationException();
    }

    /** @return la surface en m² */
    public double surfaceM2() {
        throw new UnsupportedOperationException();
    }

    /** @return le rendement entre 0 et 1 */
    public double rendement() {
        throw new UnsupportedOperationException();
    }
}