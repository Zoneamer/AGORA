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
        if (!Double.isFinite(surfaceM2) || surfaceM2 <= 0.0) {
            throw new IllegalArgumentException("La surface doit être strictement positive.");
        }
        if (!Double.isFinite(rendement) || rendement <= 0.0 || rendement > 1.0) {
            throw new IllegalArgumentException("Le rendement doit être compris dans ]0 ; 1].");
        }
        this.surfaceM2 = surfaceM2;
        this.rendement = rendement;
    }

    /**
     * Production sur le pas : ensoleillement × surface × rendement × durée,
     * plafonnée à puissanceNominale × durée. Hypothèse : ensoleillement en W/m²
     * (à aligner avec ConditionsEnvironnementales).
     */
    @Override
    public double produireEnergie(ConditionsEnvironnementales conditions, Duration duree) {
        return capaciteProduction(conditions) * enHeures(duree);
    }

    /**
     * Puissance instantanée disponible dans ces conditions : ensoleillement × surface × rendement,
     * plafonnée à la puissance nominale (en kW).
     */
    @Override
    public double capaciteProduction(ConditionsEnvironnementales conditions) {
        if (conditions == null) {
            throw new NullPointerException("Les conditions ne peuvent pas être null.");
        }
        double puissanceDisponible = conditions.ensoleillement() * surfaceM2 * rendement / 1000.0;
        return Math.min(puissanceNominale(), puissanceDisponible);
    }

    /** @return la surface en m² */
    public double surfaceM2() {
        return surfaceM2;
    }

    /** @return le rendement entre 0 et 1 */
    public double rendement() {
        return rendement;
    }
}