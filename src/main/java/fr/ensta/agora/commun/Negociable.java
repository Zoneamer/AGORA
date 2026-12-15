package fr.ensta.agora.commun;

import fr.ensta.agora.exception.OffreInvalideException;

/**
 * Comportement d'un acteur qui peut négocier manuellement sur le marché
 * (en plus de la génération automatique d'ordres par Agora).
 * Implémentée par MembreCommunaute. Le membre ne parle jamais directement
 * au marché : il stocke l'offre en attente et Agora la récupère au prochain pas.
 */
public interface Negociable {

    /**
     * Le membre dépose une offre (vente ou achat) qu'il souhaite voir traitée.
     * L'offre est validée puis mise en attente ; Agora la convertit en Ordre
     * au prochain pas de simulation.
     *
     * @param offre l'offre à proposer
     * @throws OffreInvalideException si l'offre est incohérente pour ce membre
     *         (ex. vendre plus que ce qu'il peut produire)
     */
    void proposerOffre(Offre offre) throws OffreInvalideException;

    /**
     * Le membre accepte une proposition qu'Agora lui a faite
     * (la Transaction passe de PROPOSEE à ACCEPTEE).
     *
     * @param offre la proposition acceptée
     */
    void accepterOffre(Offre offre);

    /**
     * Le membre retire une offre qu'il avait déposée et qui n'est pas encore appariée.
     *
     * @param offre l'offre à retirer
     */
    void retirerOffre(Offre offre);
}