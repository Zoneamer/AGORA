package fr.ensta.agora.exception;

/**
 * Un flux d'énergie dépasse la capacité d'un transformateur (ZoneReseau) ou d'une ligne
 * (LigneElectrique, Chemin). Levée par ZoneReseau.verifierCapacite et LigneElectrique.accepter.
 * AgoraEnergie l'attrape, passe la Transaction à REJETEE_RESEAU et signale une alerte SURCHARGE.
 */
public class CapaciteReseauDepasseeException extends AgoraException {

    private String element;
    private double fluxKwh;
    private double capaciteKwh;

    /**
     * @param element     identifiant de l'élément saturé (ex. "ZONE-3" ou "LIGNE-A-B")
     * @param fluxKwh     énergie qu'on a voulu faire passer sur le pas, en kWh
     * @param capaciteKwh énergie maximale que l'élément peut faire passer sur le pas, en kWh
     */
    public CapaciteReseauDepasseeException(String element, double fluxKwh, double capaciteKwh) {
        super("");
        // TODO : construire le vrai message et stocker les champs
    }

    /** @return l'identifiant de l'élément saturé */
    public String element() {
        throw new UnsupportedOperationException();
    }

    /** @return le flux demandé en kWh */
    public double fluxKwh() {
        throw new UnsupportedOperationException();
    }

    /** @return la capacité de l'élément en kWh */
    public double capaciteKwh() {
        throw new UnsupportedOperationException();
    }

    /**
     * Utile pour une exécution partielle : ce qui pouvait encore passer.
     *
     * @return l'excédent de flux à ne pas faire passer (fluxKwh - capaciteKwh)
     */
    public double depassementKwh() {
        throw new UnsupportedOperationException();
    }
}