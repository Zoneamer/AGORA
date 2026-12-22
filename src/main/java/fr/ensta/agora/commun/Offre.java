package fr.ensta.agora.commun;

import fr.ensta.agora.exception.OffreInvalideException;

/**
 * Ce qu'un membre propose au marché : acheter ou vendre une quantité à un prix limite.
 * Objet immuable. Ce n'est pas un Ordre : l'Ordre (paquet marche) est la ligne
 * du carnet créée par Agora à partir d'une Offre ou d'un bilan.
 */
public class Offre {

    private final TypeOrdre type;
    private final double quantiteKwh;
    private final Montant prixLimite;

    /**
     * Crée une offre et vérifie qu'elle est valide.
     *
     * @param type        OFFRE (vendre) ou DEMANDE (acheter)
     * @param quantiteKwh énergie concernée, strictement positive
     * @param prixLimite  prix minimum accepté (vente) ou maximum accepté (achat), en €/kWh
     * @throws OffreInvalideException si le type est null, la quantité ≤ 0 ou le prix négatif
     */
    public Offre(TypeOrdre type, double quantiteKwh, Montant prixLimite) throws OffreInvalideException {
        if (type == null) {
            throw new OffreInvalideException("Le sens de l'offre (vente ou achat) est obligatoire");
        }
        // « !(x > 0) » refuse aussi NaN
        if (!(quantiteKwh > 0) || Double.isInfinite(quantiteKwh)) {
            throw new OffreInvalideException("La quantité doit être strictement positive (reçu : "
                    + quantiteKwh + " kWh)");
        }
        if (prixLimite == null || prixLimite.estNegatif()) {
            throw new OffreInvalideException("Le prix limite est absent ou négatif : " + prixLimite);
        }
        this.type = type;
        this.quantiteKwh = quantiteKwh;
        this.prixLimite = prixLimite;
    }

    /** @return le sens de l'offre (vente ou achat) */
    public TypeOrdre type() {
        return type;
    }

    /** @return la quantité d'énergie en kWh */
    public double quantiteKwh() {
        return quantiteKwh;
    }

    /** @return le prix limite en €/kWh */
    public Montant prixLimite() {
        return prixLimite;
    }
}