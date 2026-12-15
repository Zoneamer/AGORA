package fr.ensta.agora.contrat;

import fr.ensta.agora.commun.Montant;
import fr.ensta.agora.commun.TypeOrdre;

import java.time.Instant;

/**
 * Règle qui donne les prix d'un contrat à un instant donné (patron Stratégie).
 * Deux prix, toujours en €/kWh :
 * - prixVente : ce qu'Agora paie au membre quand il vend de l'énergie ;
 * - prixAchat : ce que le membre paie à Agora quand il achète de l'énergie.
 * Règle métier : prixAchat(t) >= prixVente(t), sinon Agora perd de l'argent sur chaque échange.
 * L'écart est la marge d'Agora (maintenance).
 */
public interface StrategieTarification {

    /**
     * @param instant instant simulé du pas
     * @return le prix auquel Agora paie le membre pour 1 kWh vendu
     */
    Montant prixVente(Instant instant);

    /**
     * @param instant instant simulé du pas
     * @return le prix que le membre paie à Agora pour 1 kWh acheté
     */
    Montant prixAchat(Instant instant);

    /**
     * Crochet appelé par AgoraEnergie une fois par pas, APRÈS la collecte des bilans
     * et AVANT la génération des ordres, pour que la stratégie adapte ses prix à l'équilibre
     * du moment. Par défaut ne fait rien (PrixFixe n'a pas besoin de le redéfinir).
     *
     * @param offreTotaleKwh   somme des surplus de toute la communauté pour ce pas
     * @param demandeTotaleKwh somme des déficits de toute la communauté pour ce pas
     * @param instant          instant simulé du pas
     */
    default void actualiserMarche(double offreTotaleKwh, double demandeTotaleKwh, Instant instant) {
        // par défaut : rien à faire
    }

    /**
     * Crochet appelé par AgoraEnergie pour chaque offre manuelle déposée par un membre
     * (voir Negociable.proposerOffre). Utile pour les tarifications par enchère.
     * Par défaut ne fait rien.
     *
     * @param type  OFFRE (vente) ou DEMANDE (achat)
     * @param prix  le prix limite proposé par le membre
     */
    default void enregistrerPropositionManuelle(TypeOrdre type, Montant prix) {
        // par défaut : rien à faire
    }
}