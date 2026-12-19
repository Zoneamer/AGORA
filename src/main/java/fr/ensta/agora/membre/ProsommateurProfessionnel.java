package fr.ensta.agora.membre;

import fr.ensta.agora.commun.Montant;

/**
 * Entreprise ou copropriété : gros volumes, découvert négocié (facturation à terme).
 * Contrairement au foyer, son volume maximal et son seuil sont fixés par contrat.
 */
public class ProsommateurProfessionnel extends MembreCommunaute {

    private String secteurActivite;
    private double volumeMaxKwh;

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
        super(id, nom, soldeInitial, seuilDecouvert);
        // TODO : valider puis stocker
    }

    /** @return le volume maximal fixé à la construction */
    @Override
    public double volumeMaxParPasKwh() {
        throw new UnsupportedOperationException();
    }

    /** @return "Professionnel" */
    @Override
    public String categorie() {
        throw new UnsupportedOperationException();
    }

    /** @return le secteur d'activité */
    public String secteurActivite() {
        throw new UnsupportedOperationException();
    }
}