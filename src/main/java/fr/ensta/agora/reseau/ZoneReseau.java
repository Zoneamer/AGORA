package fr.ensta.agora.reseau;

import fr.ensta.agora.exception.CapaciteReseauDepasseeException;
import fr.ensta.agora.membre.MembreCommunaute;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Un pylône avec son transformateur : un nœud du réseau. Il regroupe les membres qui y sont
 * reliés, porte la météo locale et limite l'énergie qui peut transiter dans la zone.
 * C'est l'unité du premier niveau d'équilibrage (intra-zone).
 * Pertes locales : on les modélise par un taux unique pour la zone (distance moyenne membre-pylône),
 * plus simple que de situer chaque membre (la classe Localisation du premier schéma est abandonnée).
 * La capacité du transformateur est donnée en kW ; sur un pas, énergie maximale = capaciteKw × durée en heures.
 */
public class ZoneReseau {

    private final String id;
    private final double capaciteTransformateurKw;
    private final double tauxPerteLocal;
    private final List<MembreCommunaute> membres;
    private ConditionsEnvironnementales conditions;
    private double fluxPasKwh; // énergie déjà acceptée pendant le pas courant

    /**
     * @param id                       identifiant unique (ex. "ZONE-A")
     * @param capaciteTransformateurKw puissance maximale du transformateur, strictement positive
     * @param tauxPerteLocal           part d'énergie perdue localement, entre 0 (inclus) et 1 (exclu)
     * @throws IllegalArgumentException si un paramètre est invalide
     */
    public ZoneReseau(String id, double capaciteTransformateurKw, double tauxPerteLocal) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("L'identifiant de la zone est obligatoire.");
        }
        if (!Double.isFinite(capaciteTransformateurKw) || capaciteTransformateurKw <= 0.0) {
            throw new IllegalArgumentException("La capacité du transformateur doit être finie et strictement positive.");
        }
        if (!Double.isFinite(tauxPerteLocal) || tauxPerteLocal < 0.0 || tauxPerteLocal >= 1.0) {
            throw new IllegalArgumentException("Le taux de perte local doit être dans [0, 1[.");
        }
        this.id = id;
        this.capaciteTransformateurKw = capaciteTransformateurKw;
        this.tauxPerteLocal = tauxPerteLocal;
        this.membres = new ArrayList<>();
    }

    /**
     * Rattache un membre à cette zone et appelle membre.definirZone(this).
     *
     * @param membre le membre à ajouter
     * @throws IllegalArgumentException si membre est null ou appartient déjà à une zone
     */
    public void ajouterMembre(MembreCommunaute membre) {
        if (membre == null) {
            throw new IllegalArgumentException("Le membre à ajouter est absent.");
        }
        if (membres.contains(membre) || membre.zone() != null) {
            throw new IllegalArgumentException("Un membre ne peut appartenir qu'à une seule zone.");
        }
        membres.add(membre);
        membre.definirZone(this);
    }

    /**
     * @param membre le membre à retirer
     * @return true si le membre appartenait à la zone
     */
    public boolean retirerMembre(MembreCommunaute membre) {
        if (!membres.remove(membre)) {
            return false;
        }
        if (membre.zone() == this) {
            membre.definirZone(null);
        }
        return true;
    }

    /** @return une vue non modifiable des membres de la zone */
    public List<MembreCommunaute> membres() {
        return Collections.unmodifiableList(membres);
    }

    /**
     * Somme des bilans nets de tous les membres de la zone.
     * Comme MembreCommunaute.bilanNet modifie l'état des batteries, n'appelez pas cette méthode
     * en plus de AgoraEnergie.collecterBilans sur le même pas : utilisez l'une ou l'autre.
     *
     * @param conditions météo de la zone au début du pas
     * @param duree      durée du pas
     * @return le solde de la zone en kWh (positif = surplus)
     */
    public double bilanZone(ConditionsEnvironnementales conditions, Duration duree) {
        if (conditions == null || duree == null) {
            throw new IllegalArgumentException("Les conditions et la durée sont obligatoires.");
        }
        double bilan = 0.0;
        for (MembreCommunaute membre : membres) {
            bilan += membre.bilanNet(conditions, duree);
        }
        return bilan;
    }

    /**
     * Pertes dans la zone pour un échange entre deux de ses membres.
     *
     * @param kwhInjectes énergie injectée par le vendeur
     * @return l'énergie perdue en kWh : kwhInjectes × tauxPerteLocal
     */
    public double pertesLocales(double kwhInjectes) {
        verifierEnergie(kwhInjectes);
        return kwhInjectes * tauxPerteLocal;
    }

    /**
     * Test sans effet de bord : le transformateur peut-il encore faire passer ce flux ?
     * Compare fluxPasKwh + kwh à capaciteTransformateurKw × durée en heures.
     *
     * @param kwh   énergie qu'on voudrait faire transiter
     * @param duree durée du pas
     * @throws CapaciteReseauDepasseeException si la capacité serait dépassée
     */
    public void verifierCapacite(double kwh, Duration duree) throws CapaciteReseauDepasseeException {
        verifierEnergie(kwh);
        double capaciteKwh = capaciteTransformateurKw * heures(duree);
        double fluxDemande = fluxPasKwh + kwh;
        if (fluxDemande > capaciteKwh) {
            throw new CapaciteReseauDepasseeException(id, fluxDemande, capaciteKwh);
        }
    }

    /**
     * Vérifie puis enregistre un flux dans le transformateur.
     *
     * @param kwh   énergie qui transite
     * @param duree durée du pas
     * @throws CapaciteReseauDepasseeException si la capacité serait dépassée (rien n'est enregistré)
     */
    public void accepterFlux(double kwh, Duration duree) throws CapaciteReseauDepasseeException {
        verifierCapacite(kwh, duree);
        fluxPasKwh += kwh;
    }

    /** Remet fluxPasKwh à 0 ; appelé au début de chaque pas (via ReseauElectrique.reinitialiserPas). */
    public void reinitialiserPas() {
        fluxPasKwh = 0.0;
    }

    /**
     * Mémorise la météo du pas. Appelée par GestionnaireCommunaute avant chaque pas
     * (avec FournisseurMeteo.conditionsPour). AgoraEnergie la relit avec conditions().
     *
     * @param conditions les conditions du pas
     */
    public void mettreAJourConditions(ConditionsEnvironnementales conditions) {
        if (conditions == null) {
            throw new IllegalArgumentException("Les conditions environnementales sont absentes.");
        }
        this.conditions = conditions;
    }

    /** @return les conditions du pas courant, ou null avant le premier pas */
    public ConditionsEnvironnementales conditions() {
        return conditions;
    }

    /** @return l'identifiant de la zone */
    public String id() {
        return id;
    }

    /** @return la puissance maximale du transformateur en kW */
    public double capaciteTransformateurKw() {
        return capaciteTransformateurKw;
    }

    /** @return le taux de perte local entre 0 et 1 */
    public double tauxPerteLocal() {
        return tauxPerteLocal;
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