package fr.ensta.agora.contrat;

import fr.ensta.agora.commun.Montant;
import fr.ensta.agora.commun.TypeOrdre;

import java.time.Instant;

/**
 * Tarification « enchère au meilleur prix » : le prix du pas résulte des propositions
 * manuelles des membres dans ce pas.
 * - Meilleure offre de vente = le prix de vente le plus bas proposé.
 * - Meilleure demande d'achat = le prix d'achat le plus haut proposé.
 * Le prix de vente retenu est le milieu entre ces deux meilleures propositions.
 * Sans proposition, la stratégie retombe sur le plancher (vente) et le plafond (achat).
 * Le prix d'achat vaut le prix de vente + la marge d'Agora.
 */
public class Enchere implements StrategieTarification {

    private Montant plancher;
    private Montant plafond;
    private Montant margeAgora;
    private Montant meilleureVente; // plus bas prix de vente proposé dans ce pas, null si aucun
    private Montant meilleurAchat;  // plus haut prix d'achat proposé dans ce pas, null si aucun

    /**
     * Crée une tarification par enchère.
     *
     * @param plancher   prix de vente minimal par défaut
     * @param plafond    prix d'achat maximal par défaut
     * @param margeAgora écart ajouté au prix de vente pour obtenir le prix d'achat
     * @throws IllegalArgumentException si plancher > plafond ou si un montant est négatif
     */
    public Enchere(Montant plancher, Montant plafond, Montant margeAgora) {
        // TODO : valider puis stocker
    }

    /**
     * Met à jour la meilleure offre (si type = OFFRE, on garde le prix le plus bas)
     * ou la meilleure demande (si type = DEMANDE, on garde le prix le plus haut).
     */
    @Override
    public void enregistrerPropositionManuelle(TypeOrdre type, Montant prix) {
        // TODO : mettre à jour meilleureVente ou meilleurAchat
    }

    /**
     * Fin d'un pas : repart d'un ttableau d'enchères vide pour le pas suivant
     * (les propositions ne se reportent pas d'un pas sur l'autre).
     */
    @Override
    public void actualiserMarche(double offreTotaleKwh, double demandeTotaleKwh, Instant instant) {
        // TODO : réinitialiser meilleureVente et meilleurAchat
    }

    /**
     * @return le milieu entre meilleureVente et meilleurAchat (ou plancher si pas d'enchère)
     */
    @Override
    public Montant prixVente(Instant instant) {
        throw new UnsupportedOperationException();
    }

    /**
     * @return prixVente(instant) + margeAgora, borné par le plafond
     */
    @Override
    public Montant prixAchat(Instant instant) {
        throw new UnsupportedOperationException();
    }
}