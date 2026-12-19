package fr.ensta.agora.equipement;

import fr.ensta.agora.reseau.ConditionsEnvironnementales;

import java.time.Duration;
import java.time.Instant;

/**
 * Branche « stocke » : équipements qui se chargent et se déchargent (batterie, véhicule V2G).
 * Étend directement Equipement (pas EquipementProducteur ni EquipementConsommateur) car
 * l'équipement est tantôt producteur, tantôt consommateur. Implémente donc les trois interfaces.
 * Choix de conception : le stockage intervient AVANT la création des ordres. Le membre calcule
 * d'abord le bilan de ses autres équipements, puis appelle arbitrer(), qui stocke le surplus ou
 * comble le déficit, et ne laisse au marché que le bilan résiduel.
 */
public abstract class EquipementStockage extends Equipement
        implements Producteur, Consommateur, Stockable {

    private double capaciteKwh;
    private double niveauKwh;
    private double rendement; // rendement de charge ou de décharge, entre 0 et 1 (ex. 0,95)

    /**
     * @param id                identifiant unique
     * @param puissanceMax      puissance maximale de charge et de décharge en kW
     * @param capaciteKwh       capacité utile en kWh, strictement positive
     * @param niveauInitialKwh  énergie stockée au départ, entre 0 et capaciteKwh
     * @param rendement         rendement d'une charge ou d'une décharge, entre 0 (exclu) et 1
     * @throws IllegalArgumentException si un paramètre est hors des bornes
     */
    protected EquipementStockage(String id, double puissanceMax, double capaciteKwh,
                                 double niveauInitialKwh, double rendement) {
        super(id, puissanceMax);
        // TODO : valider puis stocker
    }

    /**
     * Point d'entrée du stockage dans un pas : face au bilan des autres équipements du membre,
     * décide de charger (surplus), de décharger (déficit) ou de ne rien faire, dans la limite
     * de la puissance, de la capacité et de la disponibilité.
     *
     * @param bilanAutresKwh bilan du membre hors stockage (positif = surplus)
     * @param conditions     conditions de la zone au début du pas
     * @param duree          durée du pas
     * @return le bilan résiduel après action du stockage, à transmettre au marché
     */
    public double arbitrer(double bilanAutresKwh, ConditionsEnvironnementales conditions, Duration duree) {
        throw new UnsupportedOperationException();
    }

    /**
     * Indique si l'équipement peut échanger de l'énergie à cet instant.
     * Toujours vrai pour une batterie fixe ; le véhicule V2G le redéfinit (absent = indisponible).
     *
     * @param instant instant du pas
     * @return true si on peut charger ou décharger
     */
    public boolean estDisponible(Instant instant) {
        throw new UnsupportedOperationException();
    }

    /**
     * Pour un stockage, le bilan « passif » est nul : l'échange réel passe par arbitrer().
     * (Peut inclure plus tard une légère autodécharge, donc un bilan négatif.)
     */
    @Override
    public double bilan(ConditionsEnvironnementales conditions, Duration duree) {
        throw new UnsupportedOperationException();
    }

    /**
     * Quantité maximale injectable sur ce pas (min entre niveau × rendement et puissance × durée).
     * Lecture seule : ne modifie pas le niveau. Pour décharger vraiment, utiliser destocker().
     */
    @Override
    public double produireEnergie(ConditionsEnvironnementales conditions, Duration duree) {
        throw new UnsupportedOperationException();
    }

    /** @return la puissance de décharge maximale en kW (0 si indisponible ou vide) */
    @Override
    public double capaciteProduction(ConditionsEnvironnementales conditions) {
        throw new UnsupportedOperationException();
    }

    /**
     * Quantité maximale absorbable sur ce pas (min entre place restante et puissance × durée).
     * Lecture seule : pour charger vraiment, utiliser stocker().
     */
    @Override
    public double consommerEnergie(ConditionsEnvironnementales conditions, Duration duree) {
        throw new UnsupportedOperationException();
    }

    /** Même valeur que consommerEnergie : le besoin est ce qu'il reste à remplir. */
    @Override
    public double besoinEnergie(ConditionsEnvironnementales conditions, Duration duree) {
        throw new UnsupportedOperationException();
    }

    /**
     * Ajoute de l'énergie au stock, en appliquant le rendement de charge.
     * Plafonné par la place restante et par puissance × durée.
     */
    @Override
    public double stocker(double kwh, Duration duree) {
        throw new UnsupportedOperationException();
    }

    /**
     * Retire de l'énergie du stock, en appliquant le rendement de décharge.
     * Plafonné par le niveau disponible et par puissance × durée.
     */
    @Override
    public double destocker(double kwh, Duration duree) {
        throw new UnsupportedOperationException();
    }

    /** @return le niveau de charge actuel en kWh */
    @Override
    public double niveauStock() {
        throw new UnsupportedOperationException();
    }

    /** @return la capacité utile en kWh (une sous-classe peut la réduire, ex. usure) */
    @Override
    public double capaciteStockage() {
        throw new UnsupportedOperationException();
    }

    /** @return niveauStock() / capaciteStockage(), entre 0 et 1 */
    @Override
    public double etatDeCharge() {
        throw new UnsupportedOperationException();
    }

    /** @return le rendement de charge ou de décharge */
    public double rendement() {
        throw new UnsupportedOperationException();
    }
}