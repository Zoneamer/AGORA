package fr.ensta.agora.membre;

import fr.ensta.agora.commun.Montant;

/**
 * Entreprise ou copropriété : gros volumes, découvert négocié (facturation à terme).
 * Contrairement au foyer, son volume maximal et son seuil sont fixés par contrat.
 */
public class ProsommateurProfessionnel extends MembreCommunaute {

    private final String secteurActivite;
    private final double volumeMaxKwh;

    /**
     * @param id              identifiant unique
     * @param nom             raison sociale
     * @param soldeInitial    solde de départ
     * @param seuilDecouvert  découvert autorisé, négatif ou nul, négocié avec Agora
     * @param volumeMaxKwh    volume maximal par pas, strictement positif
     * @param secteurActivite secteur (ex. "industrie", "tertiaire")
     * @throws IllegalArgumentException si volumeMaxKwh <= 0 ou si secteurActivite est vide
     */
    public ProsommateurProfessionnel(String id, String nom, Montant soldeInitial, Montant seuilDecouvert,
                                     double volumeMaxKwh, String secteurActivite) {
        // Contrairement au foyer, le seuil de découvert est une donnée négociée : on le reçoit.
        // La validation du solde et du seuil est faite par Compte, via la classe mère.
        super(id, nom, soldeInitial, seuilDecouvert);
        // « !(x > 0) » refuse aussi NaN, ce que « x <= 0 » laisserait passer
        if (!(volumeMaxKwh > 0)) {
            throw new IllegalArgumentException("Le volume maximal doit être strictement positif (reçu : "
                    + volumeMaxKwh + ")");
        }
        if (secteurActivite == null || secteurActivite.isBlank()) {
            throw new IllegalArgumentException("Le secteur d'activité est obligatoire");
        }
        this.volumeMaxKwh = volumeMaxKwh;
        this.secteurActivite = secteurActivite;
    }

    /** @return le volume maximal fixé à la construction */
    @Override
    public double volumeMaxParPasKwh() {
        return volumeMaxKwh;
    }

    /** @return "Professionnel" */
    @Override
    public String categorie() {
        return "Professionnel";
    }

    /** @return le secteur d'activité */
    public String secteurActivite() {
        return secteurActivite;
    }
}