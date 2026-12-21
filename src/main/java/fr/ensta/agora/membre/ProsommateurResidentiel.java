package fr.ensta.agora.membre;

import fr.ensta.agora.commun.Montant;

/**
 * Foyer : volumes modestes et découvert faible ou nul. Le nombre d'occupants permet
 * de dimensionner le volume maximal échangé par pas.
 * Justification de la sous-classe : règles différentes d'un professionnel (seuil de découvert
 * imposé, plafond de volume proportionnel au foyer), pas un simple attribut.
 */
public class ProsommateurResidentiel extends MembreCommunaute {

    /** Volume maximal échangeable par occupant et par pas, en kWh (valeur de départ, à ajuster). */
    private static final double VOLUME_BASE_PAR_OCCUPANT_KWH = 5.0;

    private final int nombreOccupants;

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
        // Règle de la catégorie : un foyer n'a pas le droit au découvert (seuil à 0 €)
        super(id, nom, soldeInitial, Montant.zero());
        if (nombreOccupants < 1) {
            throw new IllegalArgumentException("Un foyer compte au moins 1 occupant (reçu : " + nombreOccupants + ")");
        }
        this.nombreOccupants = nombreOccupants;
    }

    /** Volume maximal par pas : valeur de base × nombreOccupants (valeur de base à décider, ex. 5 kWh). */
    @Override
    public double volumeMaxParPasKwh() {
        // Plus le foyer est grand, plus il peut échanger d'énergie sur un pas
        return VOLUME_BASE_PAR_OCCUPANT_KWH * nombreOccupants;
    }

    /** @return "Résidentiel" */
    @Override
    public String categorie() {
        return "Résidentiel";
    }

    /** @return le nombre d'occupants du foyer */
    public int nombreOccupants() {
        return nombreOccupants;
    }
}