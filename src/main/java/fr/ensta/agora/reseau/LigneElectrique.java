package fr.ensta.agora.reseau;

import fr.ensta.agora.exception.CapaciteReseauDepasseeException;

import java.time.Duration;

/**
 * Câble (EDF) qui relie deux zones : une arête du graphe, non orientée.
 * Elle perd une part de l'énergie qui la traverse (selon sa longueur) et ne peut en faire passer
 * qu'une quantité limitée par pas. Ce n'est pas une entité qui produit ou consomme.
 * Modèle de pertes retenu pour démarrer : proportionnel à la longueur (simple, à discuter vs quadratique).
 * La capacité est donnée en kW ; sur un pas, énergie maximale = capaciteKw × durée en heures.
 */
public class LigneElectrique {

    private String id;
    private ZoneReseau zoneA;
    private ZoneReseau zoneB;
    private double longueurKm;
    private double capaciteKw;
    private double pertesParKm; // part perdue par km, ex. 0,002 = 0,2 % par km
    private double fluxPasKwh;  // énergie déjà acceptée pendant le pas courant

    /**
     * @param id          identifiant unique (ex. "LIGNE-A-B")
     * @param zoneA       une extrémité
     * @param zoneB       l'autre extrémité, différente de zoneA
     * @param longueurKm  longueur en km, strictement positive
     * @param capaciteKw  puissance maximale transportable, strictement positive
     * @param pertesParKm part perdue par km, entre 0 (inclus) et 1 (exclu)
     * @throws IllegalArgumentException si un paramètre est invalide ou si zoneA == zoneB
     */
    public LigneElectrique(String id, ZoneReseau zoneA, ZoneReseau zoneB, double longueurKm,
                           double capaciteKw, double pertesParKm) {
        // TODO : valider puis stocker ; fluxPasKwh = 0
    }

    /**
     * Part de l'énergie perdue sur cette ligne : min(1, pertesParKm × longueurKm).
     *
     * @return un taux entre 0 et 1
     */
    public double tauxPerte() {
        throw new UnsupportedOperationException();
    }

    /**
     * @param kwhInjectes énergie injectée à l'entrée de la ligne
     * @return l'énergie perdue en kWh : kwhInjectes × tauxPerte()
     */
    public double pertes(double kwhInjectes) {
        throw new UnsupportedOperationException();
    }

    /**
     * Test sans effet de bord : la ligne peut-elle encore faire passer ce flux sur le pas ?
     * Compare fluxPasKwh + kwh à capaciteKw × durée en heures.
     *
     * @param kwh   énergie qu'on voudrait faire passer
     * @param duree durée du pas
     * @throws CapaciteReseauDepasseeException si la capacité serait dépassée
     */
    public void verifierCapacite(double kwh, Duration duree) throws CapaciteReseauDepasseeException {
        throw new UnsupportedOperationException();
    }

    /**
     * Vérifie puis enregistre un flux : l'énergie est ajoutée à fluxPasKwh.
     *
     * @param kwh   énergie qui traverse la ligne
     * @param duree durée du pas
     * @throws CapaciteReseauDepasseeException si la capacité serait dépassée (rien n'est enregistré)
     */
    public void accepter(double kwh, Duration duree) throws CapaciteReseauDepasseeException {
        throw new UnsupportedOperationException();
    }

    /**
     * @param duree durée du pas
     * @return ce que la ligne peut encore faire passer sur ce pas, en kWh, >= 0
     */
    public double capaciteResiduelleKwh(Duration duree) {
        throw new UnsupportedOperationException();
    }

    /** Remet fluxPasKwh à 0 ; appelé au début de chaque pas (via ReseauElectrique.reinitialiserPas). */
    public void reinitialiserPas() {
        // TODO
    }

    /**
     * @param zone l'une des deux extrémités
     * @return l'autre extrémité
     * @throws IllegalArgumentException si zone n'est pas une extrémité de cette ligne
     */
    public ZoneReseau autreExtremite(ZoneReseau zone) {
        throw new UnsupportedOperationException();
    }

    /** @return l'identifiant de la ligne */
    public String id() {
        throw new UnsupportedOperationException();
    }

    /** @return la première extrémité */
    public ZoneReseau zoneA() {
        throw new UnsupportedOperationException();
    }

    /** @return la seconde extrémité */
    public ZoneReseau zoneB() {
        throw new UnsupportedOperationException();
    }

    /** @return la longueur en km */
    public double longueurKm() {
        throw new UnsupportedOperationException();
    }

    /** @return la puissance maximale en kW */
    public double capaciteKw() {
        throw new UnsupportedOperationException();
    }

    /** @return l'énergie déjà acceptée pendant le pas courant, en kWh */
    public double fluxPasKwh() {
        throw new UnsupportedOperationException();
    }
}