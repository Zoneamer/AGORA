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

    private String id;
    private TypeOrdre type;
    private MembreCommunaute membre;
    private double quantiteInitialeKwh;
    private double quantiteRestanteKwh;
    private Montant prixLimite;
    private Instant instant;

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
        // TODO : valider puis stocker ; quantiteRestanteKwh = quantiteKwh
    }

    /**
     * Retire une quantité de l'ordre après un appariement.
     *
     * @param kwh quantité appariée, entre 0 (exclu) et quantiteRestante()
     * @throws IllegalArgumentException si kwh est <= 0 ou supérieur à la quantité restante
     */
    public void consommer(double kwh) {
        // TODO : quantiteRestanteKwh -= kwh
    }

    /**
     * @return true si la quantité restante est nulle (à une tolérance près, ex. 1e-9 kWh,
     *         pour éviter les restes d'arrondi des double)
     */
    public boolean estSolde() {
        throw new UnsupportedOperationException();
    }

    /** @return l'identifiant de l'ordre */
    public String id() {
        throw new UnsupportedOperationException();
    }

    /** @return OFFRE ou DEMANDE */
    public TypeOrdre type() {
        throw new UnsupportedOperationException();
    }

    /** @return le membre qui a passé l'ordre */
    public MembreCommunaute membre() {
        throw new UnsupportedOperationException();
    }

    /** @return la zone du membre (déduite de membre.zone(), non stockée pour éviter une incohérence) */
    public ZoneReseau zone() {
        throw new UnsupportedOperationException();
    }

    /** @return la quantité de départ en kWh */
    public double quantiteInitialeKwh() {
        throw new UnsupportedOperationException();
    }

    /** @return la quantité pas encore appariée en kWh */
    public double quantiteRestanteKwh() {
        throw new UnsupportedOperationException();
    }

    /** @return le prix limite en €/kWh */
    public Montant prixLimite() {
        throw new UnsupportedOperationException();
    }

    /** @return l'instant du pas concerné */
    public Instant instant() {
        throw new UnsupportedOperationException();
    }
}