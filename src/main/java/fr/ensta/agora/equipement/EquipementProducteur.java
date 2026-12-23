package fr.ensta.agora.equipement;

import fr.ensta.agora.reseau.ConditionsEnvironnementales;

import java.time.Duration;
import java.util.Objects;

/**
 * Branche « produit » : équipements dont le rôle est uniquement de fournir de l'énergie.
 * Fixe une fois pour toutes la façon de calculer le bilan à partir de produireEnergie.
 */
public abstract class EquipementProducteur extends Equipement implements Producteur {

    /**
     * @param id                identifiant unique
     * @param puissanceNominale puissance crête en kW
     */
    protected EquipementProducteur(String id, double puissanceNominale) {
        super(id, puissanceNominale);
    }

    /**
     * Le bilan d'un producteur est sa production : toujours >= 0.
     *
     * @return produireEnergie(conditions, duree)
     */
    @Override
    public double bilan(ConditionsEnvironnementales conditions, Duration duree) {
        return produireEnergie(Objects.requireNonNull(conditions, "Les conditions ne peuvent pas être null."), duree);
    }
}