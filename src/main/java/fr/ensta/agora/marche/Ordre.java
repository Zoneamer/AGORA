package fr.ensta.agora.marche;

import fr.ensta.agora.commun.Montant;
import fr.ensta.agora.commun.TypeOrdre;
import fr.ensta.agora.membre.MembreCommunaute;
import fr.ensta.agora.reseau.ZoneReseau;

import java.time.Instant;

/**
 * Une ligne du carnet d'ordres : un membre veut vendre (OFFRE) ou acheter (DEMANDE) une
 * quantité d'énergie à un prix limite, pour un pas donné. Créé par AgoraEnergie à partir d'un
 * bilan ou d'une Offre manuelle. Différence avec Offre (paquet commun) : l'Offre est la
 * demande brute du membre, l'Ordre est son entrée dans le carnet, avec un identifiant,
 * un horodatage et une quantité restante qui diminue à chaque appariement.
 *
 * Convention d'unités (important pour les pertes) :
 *  - une OFFRE est exprimée en kWh INJECTÉS par le vendeur ;
 *  - une DEMANDE est exprimée en kWh LIVRÉS à l'acheteur (ce dont il a besoin).
 */
public class Ordre {

    /**
     * Seuil en dessous duquel une quantité est considérée comme nulle. Les calculs en double
     * laissent des restes d'arrondi (ex. 0,1 + 0,2 - 0,3 ≠ 0) : sans tolérance, un ordre
     * « soldé » resterait à 1e-17 kWh et serait réapparié indéfiniment.
     */
    public static final double TOLERANCE_KWH = 1e-9;

    // Tout ce qui décrit l'ordre est fixé à la création : seule la quantité restante évolue
    private final String id;
    private final TypeOrdre type;
    private final MembreCommunaute membre;
    private final double quantiteInitialeKwh;
    private final Montant prixLimite;
    private final Instant instant;
    private double quantiteRestanteKwh;

    /**
     * Crée un ordre dont la quantité restante est égale à la quantité initiale.
     *
     * @param id         identifiant unique (ex. "ORD-0042")
     * @param type       OFFRE ou DEMANDE
     * @param membre     le membre qui vend ou achète
     * @param quantiteKwh quantité initiale, strictement positive
     * @param prixLimite prix minimal accepté (offre) ou maximal accepté (demande), en €/kWh
     * @param instant    instant simulé du pas pour lequel l'ordre est valable
     * @throws IllegalArgumentException si un paramètre est null ou si la quantité est <= 0
     */
    public Ordre(String id, TypeOrdre type, MembreCommunaute membre, double quantiteKwh,
                 Montant prixLimite, Instant instant) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("L'identifiant de l'ordre est obligatoire");
        }
        if (type == null || membre == null || prixLimite == null || instant == null) {
            throw new IllegalArgumentException("Type, membre, prix limite et instant sont obligatoires");
        }
        // « !(x > 0) » refuse aussi NaN, ce que « x <= 0 » laisserait passer
        if (!(quantiteKwh > 0)) {
            throw new IllegalArgumentException("La quantité d'un ordre doit être strictement positive (reçu : "
                    + quantiteKwh + ")");
        }
        if (prixLimite.estNegatif()) {
            throw new IllegalArgumentException("Le prix limite ne peut pas être négatif : " + prixLimite);
        }
        this.id = id;
        this.type = type;
        this.membre = membre;
        this.quantiteInitialeKwh = quantiteKwh;
        this.quantiteRestanteKwh = quantiteKwh; // rien n'est encore apparié
        this.prixLimite = prixLimite;
        this.instant = instant;
    }

    /**
     * Retire une quantité de l'ordre après un appariement.
     *
     * @param kwh quantité appariée, entre 0 (exclu) et quantiteRestante()
     * @throws IllegalArgumentException si kwh est <= 0 ou supérieur à la quantité restante
     */
    public void consommer(double kwh) {
        if (!(kwh > 0)) {
            throw new IllegalArgumentException("La quantité à consommer doit être strictement positive (reçu : "
                    + kwh + ")");
        }
        // On tolère un dépassement de l'ordre de l'arrondi, jamais davantage
        if (kwh > quantiteRestanteKwh + TOLERANCE_KWH) {
            throw new IllegalArgumentException("Impossible de consommer " + kwh + " kWh : il ne reste que "
                    + quantiteRestanteKwh + " kWh sur l'ordre " + id);
        }
        // max(0, ...) évite un reste négatif minuscule dû à l'arrondi
        quantiteRestanteKwh = Math.max(0.0, quantiteRestanteKwh - kwh);
    }

    /**
     * Opération inverse de consommer : remet dans l'ordre une quantité qui avait été appariée
     * mais dont la transaction n'a finalement pas eu lieu (rejet par le réseau, annulation).
     * L'énergie redevient disponible pour le niveau suivant (rachat par Agora, comblement par EDF).
     * Les transactions ne l'appellent PAS toutes seules : c'est à celui qui rejette ou annule
     * (AgoraEnergie) de restituer, pour que la remise dans le carnet reste un acte explicite.
     *
     * @param kwh quantité à remettre, strictement positive
     * @throws IllegalArgumentException si kwh est <= 0 ou si la quantité restante dépasserait
     *         la quantité initiale (on remet plus que ce qui avait été consommé)
     */
    public void restituer(double kwh) {
        if (!(kwh > 0)) {
            throw new IllegalArgumentException("La quantité à restituer doit être strictement positive (reçu : "
                    + kwh + ")");
        }
        if (quantiteRestanteKwh + kwh > quantiteInitialeKwh + TOLERANCE_KWH) {
            throw new IllegalArgumentException("Impossible de restituer " + kwh + " kWh sur l'ordre " + id
                    + " : cela dépasserait sa quantité initiale (" + quantiteInitialeKwh + " kWh)");
        }
        // min(...) ramène à la quantité initiale si l'arrondi a fait dépasser de très peu
        quantiteRestanteKwh = Math.min(quantiteInitialeKwh, quantiteRestanteKwh + kwh);
    }

    /**
     * @return true si la quantité restante est nulle (à une tolérance près, ex. 1e-9 kWh,
     *         pour éviter les restes d'arrondi des double)
     */
    public boolean estSolde() {
        return quantiteRestanteKwh <= TOLERANCE_KWH;
    }

    /** @return l'identifiant de l'ordre */
    public String id() {
        return id;
    }

    /** @return OFFRE ou DEMANDE */
    public TypeOrdre type() {
        return type;
    }

    /** @return le membre qui a passé l'ordre */
    public MembreCommunaute membre() {
        return membre;
    }

    /** @return la zone du membre (déduite de membre.zone(), non stockée pour éviter une incohérence) */
    public ZoneReseau zone() {
        // Si le membre change de zone, l'ordre le suit : une seule source de vérité
        return membre.zone();
    }

    /** @return la quantité de départ en kWh */
    public double quantiteInitialeKwh() {
        return quantiteInitialeKwh;
    }

    /** @return la quantité pas encore appariée en kWh */
    public double quantiteRestanteKwh() {
        return quantiteRestanteKwh;
    }

    /** @return le prix limite en €/kWh */
    public Montant prixLimite() {
        return prixLimite;
    }

    /** @return l'instant du pas concerné */
    public Instant instant() {
        return instant;
    }

    /** Affichage lisible pour la CLI et les logs, ex. « ORD-0042 [OFFRE] M1 : 3.5/5.0 kWh restants ». */
    @Override
    public String toString() {
        return id + " [" + type + "] " + membre.identifiant() + " : "
                + quantiteRestanteKwh + "/" + quantiteInitialeKwh + " kWh restants";
    }
}