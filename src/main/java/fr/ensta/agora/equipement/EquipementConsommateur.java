package fr.ensta.agora.equipement;

import fr.ensta.agora.reseau.ConditionsEnvironnementales;

import java.time.Duration;
import java.util.Objects;

/**
 * Branche « consomme » : équipements qui ne font que soutirer de l'énergie.
 * Fixe le calcul du bilan à partir de consommerEnergie.
 */
public abstract class EquipementConsommateur extends Equipement implements Consommateur {

    /**
     * @param id                identifiant unique
     * @param puissanceNominale puissance appelée en kW
     */
    protected EquipementConsommateur(String id, double puissanceNominale) {
        super(id, puissanceNominale);
    }

    /**
     * Le bilan d'un consommateur est l'opposé de sa consommation : toujours <= 0.
     *
     * @return -consommerEnergie(conditions, duree)
     */
    @Override
    public double bilan(ConditionsEnvironnementales conditions, Duration duree) {
        return -consommerEnergie(Objects.requireNonNull(conditions, "Les conditions ne peuvent pas être null."), duree);
    }
}