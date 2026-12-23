package fr.ensta.agora.equipement;

/**
 * Batterie fixe d'un foyer ou d'une entreprise. Toujours disponible.
 * Se dégrade avec les cycles : sa capacité utile diminue progressivement.
 */
public class BatterieDomestique extends EquipementStockage {

    private double cyclesEquivalents;
    private int cyclesMax; // nombre de cycles avant que la capacité tombe à la valeur de fin de vie

    /**
     * @param id               identifiant unique
     * @param puissanceMax     puissance de charge et décharge en kW
     * @param capaciteKwh      capacité neuve en kWh
     * @param niveauInitialKwh énergie stockée au départ
     * @param rendement        rendement de charge ou de décharge, entre 0 et 1
     * @param cyclesMax        durée de vie en cycles complets, strictement positive
     * @throws IllegalArgumentException si un paramètre est invalide
     */
    public BatterieDomestique(String id, double puissanceMax, double capaciteKwh,
                              double niveauInitialKwh, double rendement, int cyclesMax) {
        super(id, puissanceMax, capaciteKwh, niveauInitialKwh, rendement);
        if (cyclesMax <= 0) {
            throw new IllegalArgumentException("Le nombre de cycles avant fin de vie doit être positif.");
        }
        this.cyclesMax = cyclesMax;
        this.cyclesEquivalents = 0.0;
    }

    /**
     * Surcharge : en plus de la charge, ajoute à cyclesEquivalents la fraction de cycle
     * correspondant à l'énergie stockée (énergie / capacité neuve).
     */
    @Override
    public double stocker(double kwh, java.time.Duration duree) {
        double energieAcceptee = super.stocker(kwh, duree);
        cyclesEquivalents += energieAcceptee * rendement() / super.capaciteStockage();
        bornerStockParCapacite();
        return energieAcceptee;
    }

    /** Surcharge : la capacité utile diminue avec l'usure (capacité neuve × etatSante()). */
    @Override
    public double capaciteStockage() {
        return super.capaciteStockage() * etatSante();
    }

    /**
     * État de santé de la batterie : décroît linéairement de 1 à 0,8 sur cyclesMax
     * cycles équivalents, puis reste à 0,8.
     *
     * @return un coefficient entre 0 et 1
     */
    public double etatSante() {
        double fractionVie = Math.min(1.0, cyclesEquivalents / cyclesMax);
        return 1.0 - 0.2 * fractionVie;
    }

    /** @return le nombre de cycles complets équivalents effectués */
    public double cyclesEquivalents() {
        return cyclesEquivalents;
    }
}
