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

    private final String id;
    private final ZoneReseau zoneA;
    private final ZoneReseau zoneB;
    private final double longueurKm;
    private final double capaciteKw;
    private final double pertesParKm; // part perdue par km, ex. 0,002 = 0,2 % par km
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
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("L'identifiant de la ligne est obligatoire.");
        }
        if (zoneA == null || zoneB == null) {
            throw new IllegalArgumentException("Les deux zones de la ligne sont obligatoires.");
        }
        if (zoneA == zoneB) {
            throw new IllegalArgumentException("Une ligne doit relier deux zones différentes.");
        }
        if (!Double.isFinite(longueurKm) || longueurKm <= 0.0) {
            throw new IllegalArgumentException("La longueur doit être finie et strictement positive.");
        }
        if (!Double.isFinite(capaciteKw) || capaciteKw <= 0.0) {
            throw new IllegalArgumentException("La capacité doit être finie et strictement positive.");
        }
        if (!Double.isFinite(pertesParKm) || pertesParKm < 0.0 || pertesParKm >= 1.0) {
            throw new IllegalArgumentException("Les pertes par kilomètre doivent être dans [0, 1[.");
        }
        this.id = id;
        this.zoneA = zoneA;
        this.zoneB = zoneB;
        this.longueurKm = longueurKm;
        this.capaciteKw = capaciteKw;
        this.pertesParKm = pertesParKm;
    }

    /**
     * Part de l'énergie perdue sur cette ligne : min(1, pertesParKm × longueurKm).
     *
     * @return un taux entre 0 et 1
     */
    public double tauxPerte() {
        return Math.min(1.0, pertesParKm * longueurKm);
    }

    /**
     * @param kwhInjectes énergie injectée à l'entrée de la ligne
     * @return l'énergie perdue en kWh : kwhInjectes × tauxPerte()
     */
    public double pertes(double kwhInjectes) {
        verifierEnergie(kwhInjectes);
        return kwhInjectes * tauxPerte();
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
        verifierEnergie(kwh);
        double capaciteKwh = capaciteKw * heures(duree);
        double fluxDemande = fluxPasKwh + kwh;
        if (fluxDemande > capaciteKwh) {
            throw new CapaciteReseauDepasseeException(id, fluxDemande, capaciteKwh);
        }
    }

    /**
     * Vérifie puis enregistre un flux : l'énergie est ajoutée à fluxPasKwh.
     *
     * @param kwh   énergie qui traverse la ligne
     * @param duree durée du pas
     * @throws CapaciteReseauDepasseeException si la capacité serait dépassée (rien n'est enregistré)
     */
    public void accepter(double kwh, Duration duree) throws CapaciteReseauDepasseeException {
        verifierCapacite(kwh, duree);
        fluxPasKwh += kwh;
    }

    /**
     * @param duree durée du pas
     * @return ce que la ligne peut encore faire passer sur ce pas, en kWh, >= 0
     */
    public double capaciteResiduelleKwh(Duration duree) {
        return Math.max(0.0, capaciteKw * heures(duree) - fluxPasKwh);
    }

    /** Remet fluxPasKwh à 0 ; appelé au début de chaque pas (via ReseauElectrique.reinitialiserPas). */
    public void reinitialiserPas() {
        fluxPasKwh = 0.0;
    }

    /**
     * @param zone l'une des deux extrémités
     * @return l'autre extrémité
     * @throws IllegalArgumentException si zone n'est pas une extrémité de cette ligne
     */
    public ZoneReseau autreExtremite(ZoneReseau zone) {
        if (zone == zoneA) {
            return zoneB;
        }
        if (zone == zoneB) {
            return zoneA;
        }
        throw new IllegalArgumentException("La zone n'est pas une extrémité de cette ligne.");
    }

    /** @return l'identifiant de la ligne */
    public String id() {
        return id;
    }

    /** @return la première extrémité */
    public ZoneReseau zoneA() {
        return zoneA;
    }

    /** @return la seconde extrémité */
    public ZoneReseau zoneB() {
        return zoneB;
    }

    /** @return la longueur en km */
    public double longueurKm() {
        return longueurKm;
    }

    /** @return la puissance maximale en kW */
    public double capaciteKw() {
        return capaciteKw;
    }

    /** @return l'énergie déjà acceptée pendant le pas courant, en kWh */
    public double fluxPasKwh() {
        return fluxPasKwh;
    }

    private static void verifierEnergie(double kwh) {
        if (!Double.isFinite(kwh) || kwh < 0.0) {
            throw new IllegalArgumentException("L'énergie doit être finie et positive ou nulle.");
        }
    }

    private static double heures(Duration duree) {
        if (duree == null || duree.isZero() || duree.isNegative()) {
            throw new IllegalArgumentException("La durée doit être strictement positive.");
        }
        return duree.getSeconds() / 3600.0 + duree.getNano() / 3_600_000_000_000.0;
    }
}