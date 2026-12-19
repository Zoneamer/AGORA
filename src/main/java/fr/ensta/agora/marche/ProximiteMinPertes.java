package fr.ensta.agora.marche;

import fr.ensta.agora.reseau.ReseauElectrique;

import java.util.List;

/**
 * Privilégie les échanges qui perdent le moins d'énergie : on apparie d'abord les couples
 * offre/demande dont le chemin a les pertes cumulées les plus faibles (zones proches),
 * puis on passe aux plus lointains, jusqu'à épuisement des offres ou des demandes.
 * Algorithme glouton : simple, mais pas toujours globalement optimal (à signaler en soutenance).
 */
public class ProximiteMinPertes implements StrategieRepartition {

    /** Aucun paramètre : la stratégie n'a pas d'état. */
    public ProximiteMinPertes() {
        // rien à initialiser
    }

    /**
     * Construit tous les couples compatibles (prix), les trie par pertes croissantes
     * (pertes d'un chemin pour 1 kWh), puis apparie chaque couple dans l'ordre en transférant
     * le maximum possible. En cas d'égalité de pertes, départage par l'instant de l'ordre.
     */
    @Override
    public List<Transaction> repartir(List<Ordre> offres, List<Ordre> demandes, ReseauElectrique reseau) {
        throw new UnsupportedOperationException();
    }

    /** @return "Proximité / min pertes" */
    @Override
    public String nom() {
        throw new UnsupportedOperationException();
    }

    /**
     * Calcule la part d'énergie perdue (0 à 1) entre les zones de deux ordres.
     * Vaut la perte locale de la zone si c'est la même, ou la perte du Chemin sinon.
     *
     * @param offre   l'ordre de vente
     * @param demande l'ordre d'achat
     * @param reseau  le graphe (peut être null si même zone)
     * @return le taux de perte entre 0 et 1
     */
    private double tauxPerte(Ordre offre, Ordre demande, ReseauElectrique reseau) {
        throw new UnsupportedOperationException();
    }
}