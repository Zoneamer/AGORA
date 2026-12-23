package fr.ensta.agora.exception;

import java.util.Objects;

/**
 * Un flux d'énergie dépasse la capacité d'un transformateur (ZoneReseau) ou d'une ligne
 * (LigneElectrique, Chemin). Levée par ZoneReseau.verifierCapacite et LigneElectrique.accepter.
 * AgoraEnergie l'attrape, passe la Transaction à REJETEE_RESEAU et signale une alerte SURCHARGE.
 */
public class CapaciteReseauDepasseeException extends AgoraException {

    private final String element;
    private final double fluxKwh;
    private final double capaciteKwh;

    /**
     * @param element     identifiant de l'élément saturé (ex. "ZONE-3" ou "LIGNE-A-B")
     * @param fluxKwh     énergie qu'on a voulu faire passer sur le pas, en kWh
     * @param capaciteKwh énergie maximale que l'élément peut faire passer sur le pas, en kWh
     */
    public CapaciteReseauDepasseeException(String element, double fluxKwh, double capaciteKwh) {
        super("Capacité réseau dépassée pour " + Objects.requireNonNull(element, "L'élément ne peut pas être null.")
                + " : flux demandé " + fluxKwh + " kWh, capacité " + capaciteKwh + " kWh.");
        this.element = element;
        this.fluxKwh = fluxKwh;
        this.capaciteKwh = capaciteKwh;
    }

    /** @return l'identifiant de l'élément saturé */
    public String element() {
        return element;
    }

    /** @return le flux demandé en kWh */
    public double fluxKwh() {
        return fluxKwh;
    }

    /** @return la capacité de l'élément en kWh */
    public double capaciteKwh() {
        return capaciteKwh;
    }

    /**
     * Utile pour une exécution partielle : ce qui pouvait encore passer.
     *
     * @return l'excédent de flux à ne pas faire passer (fluxKwh - capaciteKwh)
     */
    public double depassementKwh() {
        return fluxKwh - capaciteKwh;
    }
}