package fr.ensta.agora.membre;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Journal des productions et consommations d'un membre, un relevé par pas de temps.
 * Sert aux indicateurs (autoconsommation, économies) et à l'affichage.
 * Extrait de MembreCommunaute (SRP).
 */
public class Historique {

    /**
     * Un relevé : ce qu'un membre a produit et consommé pendant un pas.
     *
     * @param instant         début du pas
     * @param productionKwh   énergie produite, >= 0
     * @param consommationKwh énergie consommée, >= 0
     */
    public record Releve(Instant instant, double productionKwh, double consommationKwh) {

        /** @return productionKwh - consommationKwh (positif = surplus) */
        public double bilan() {
            throw new UnsupportedOperationException();
        }
    }

    private List<Releve> releves;

    /** Crée un historique vide. */
    public Historique() {
        // TODO : initialiser la liste
    }

    /**
     * Ajoute le relevé d'un pas (appelé par MembreCommunaute.bilanNet).
     *
     * @param instant         début du pas
     * @param productionKwh   énergie produite, >= 0
     * @param consommationKwh énergie consommée, >= 0
     * @throws IllegalArgumentException si une valeur est négative ou si instant est null
     */
    public void enregistrer(Instant instant, double productionKwh, double consommationKwh) {
        // TODO
    }

    /** @return une vue non modifiable de tous les relevés, du plus ancien au plus récent */
    public List<Releve> releves() {
        throw new UnsupportedOperationException();
    }

    /** @return le dernier relevé, ou Optional.empty() si l'historique est vide */
    public Optional<Releve> dernier() {
        throw new UnsupportedOperationException();
    }

    /**
     * @param debut début de la période (inclus)
     * @param fin   fin de la période (exclue)
     * @return les relevés dont l'instant est dans [debut, fin[
     */
    public List<Releve> entre(Instant debut, Instant fin) {
        throw new UnsupportedOperationException();
    }

    /** @return la somme des productions de tous les relevés, en kWh */
    public double productionTotaleKwh() {
        throw new UnsupportedOperationException();
    }

    /** @return la somme des consommations de tous les relevés, en kWh */
    public double consommationTotaleKwh() {
        throw new UnsupportedOperationException();
    }

    /** @return le nombre de relevés enregistrés */
    public int taille() {
        throw new UnsupportedOperationException();
    }
}