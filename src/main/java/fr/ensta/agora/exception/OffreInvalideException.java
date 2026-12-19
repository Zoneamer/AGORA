package fr.ensta.agora.exception;

/**
 * Une offre ou un ordre est incohérent : type absent, quantité <= 0, prix négatif,
 * vente supérieure à ce que le membre peut produire, ordre déjà présent dans le carnet...
 * Levée par le constructeur d'Offre, par Negociable.proposerOffre et par MarcheEnergie.publier.
 */
public class OffreInvalideException extends AgoraException {

    /**
     * @param message raison précise du refus (ex. "quantité négative : -3.0 kWh")
     */
    public OffreInvalideException(String message) {
        super(message);
    }
}