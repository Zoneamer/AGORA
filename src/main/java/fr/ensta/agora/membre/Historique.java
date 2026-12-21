package fr.ensta.agora.membre;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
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
     * Record = objet immuable : une fois enregistré, un relevé ne peut plus être modifié.
     *
     * @param instant         début du pas
     * @param productionKwh   énergie produite, >= 0
     * @param consommationKwh énergie consommée, >= 0
     */
    public record Releve(Instant instant, double productionKwh, double consommationKwh) {

        /** @return productionKwh - consommationKwh (positif = surplus) */
        public double bilan() {
            return productionKwh - consommationKwh;
        }
    }

    // Les relevés sont ajoutés dans l'ordre chronologique : le plus ancien en premier
    private final List<Releve> releves;

    /** Crée un historique vide. */
    public Historique() {
        this.releves = new ArrayList<>();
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
        if (instant == null) {
            throw new IllegalArgumentException("L'instant du relevé est obligatoire");
        }
        // La forme « !(x >= 0) » refuse aussi NaN, ce que « x < 0 » laisserait passer
        if (!(productionKwh >= 0) || !(consommationKwh >= 0)) {
            throw new IllegalArgumentException("Production et consommation doivent être >= 0 (reçu : "
                    + productionKwh + " et " + consommationKwh + ")");
        }
        releves.add(new Releve(instant, productionKwh, consommationKwh));
    }

    /** @return une vue non modifiable de tous les relevés, du plus ancien au plus récent */
    public List<Releve> releves() {
        // Vue en lecture seule : l'appelant ne peut pas modifier notre liste interne (encapsulation)
        return Collections.unmodifiableList(releves);
    }

    /** @return le dernier relevé, ou Optional.empty() si l'historique est vide */
    public Optional<Releve> dernier() {
        if (releves.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(releves.get(releves.size() - 1));
    }

    /**
     * @param debut début de la période (inclus)
     * @param fin   fin de la période (exclue)
     * @return les relevés dont l'instant est dans [debut, fin[
     * @throws IllegalArgumentException si une borne est null ou si debut est après fin
     */
    public List<Releve> entre(Instant debut, Instant fin) {
        if (debut == null || fin == null) {
            throw new IllegalArgumentException("Les bornes de la période sont obligatoires");
        }
        if (debut.isAfter(fin)) {
            throw new IllegalArgumentException("Le début de la période est après sa fin");
        }
        // « pas avant debut » = debut inclus ; « avant fin » = fin exclue
        return releves.stream()
                .filter(r -> !r.instant().isBefore(debut) && r.instant().isBefore(fin))
                .toList();
    }

    /** @return la somme des productions de tous les relevés, en kWh */
    public double productionTotaleKwh() {
        return releves.stream().mapToDouble(Releve::productionKwh).sum();
    }

    /** @return la somme des consommations de tous les relevés, en kWh */
    public double consommationTotaleKwh() {
        return releves.stream().mapToDouble(Releve::consommationKwh).sum();
    }

    /** @return le nombre de relevés enregistrés */
    public int taille() {
        return releves.size();
    }
}