package fr.ensta.agora.marche;

import fr.ensta.agora.reseau.ReseauElectrique;

import java.util.List;

/**
 * Règle qui décide QUI est servi par QUI et en quelle quantité (patron Stratégie).
 * Ne s'occupe ni des prix (StrategieTarification) ni de la vérification de capacité (AgoraEnergie).
 * C'est la « fonction d'optimisation » du sujet : on change d'algorithme sans toucher au marché.
 * Utilisée à deux niveaux par MarcheEnergie : sur les ordres d'une seule zone (niveau 1), puis
 * sur les ordres restants de toutes les zones (niveau 2).
 */
public interface StrategieRepartition {

    /**
     * Apparie des offres avec des demandes.
     * Pour chaque couple retenu, la stratégie :
     *  1. calcule l'énergie injectée et celle livrée (pertes du chemin ou de la zone) ;
     *  2. appelle ordre.consommer(...) sur les deux ordres (offre en kWh injectés,
     *     demande en kWh livrés) ;
     *  3. crée une Transaction PROPOSEE.
     * Ne fait rien pour un couple dont les prix limites sont incompatibles
     * (prix limite de la demande < prix limite de l'offre).
     * Ne modifie pas les listes reçues, seulement les quantités restantes des Ordre.
     *
     * @param offres   ordres de vente encore non soldés
     * @param demandes ordres d'achat encore non soldés
     * @param reseau   le graphe des zones et lignes, pour trouver les chemins et pertes.
     *                 Peut être null au niveau 1 : toutes les parties sont dans la même zone.
     * @return les transactions proposées, éventuellement vide
     */
    List<Transaction> repartir(List<Ordre> offres, List<Ordre> demandes, ReseauElectrique reseau);

    /**
     * @return le nom de la stratégie pour l'affichage (ex. "Proximité / min pertes")
     */
    String nom();
}