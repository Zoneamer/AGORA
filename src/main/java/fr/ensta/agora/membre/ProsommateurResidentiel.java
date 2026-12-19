package fr.ensta.agora.membre;

import fr.ensta.agora.commun.Montant;

/**
 * Foyer : volumes modestes et découvert faible ou nul. Le nombre d'occupants permet
 * de dimensionner le volume maximal échangé par pas.
 * Justification de la sous-classe : règles différentes d'un professionnel (seuil de découvert
 * imposé, plafond de volume proportionnel au foyer), pas un simple attribut.
 */
public class ProsommateurResidentiel extends MembreCommunaute {

    private int nombreOccupants;

    /**
     * Crée un foyer. Le seuil de découvert est imposé par la catégorie (ex. 0 € : pas de découvert),
     * choisi dans le constructeur via super(...).
     *
     * @param id              identifiant unique
     * @param nom             nom du foyer
     * @param soldeInitial    solde de départ
     * @param nombreOccupants nombre de personnes, au moins 1
     * @throws IllegalArgumentException si nombreOccupants < 1
     */
    public ProsommateurResidentiel(String id, String nom, Montant soldeInitial, int nombreOccupants) {
        super(id, nom, soldeInitial, Montant.zero());
        // TODO : valider puis stocker nombreOccupants
    }

    /** Volume maximal par pas : valeur de base × nombreOccupants (valeur de base à décider, ex. 5 kWh). */
    @Override
    public double volumeMaxParPasKwh() {
        throw new UnsupportedOperationException();
    }

    /** @return "Résidentiel" */
    @Override
    public String categorie() {
        throw new UnsupportedOperationException();
    }

    /** @return le nombre d'occupants du foyer */
    public int nombreOccupants() {
        throw new UnsupportedOperationException();
    }
}