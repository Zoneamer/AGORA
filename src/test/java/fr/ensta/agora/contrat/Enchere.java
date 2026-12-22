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

    private final Montant plancher;
    private final Montant plafond;
    private final Montant margeAgora;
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
        if (plancher == null || plafond == null || margeAgora == null) {
            throw new IllegalArgumentException("Le plancher, le plafond et la marge sont obligatoires");
        }
        if (plancher.estNegatif() || margeAgora.estNegatif() || plancher.compareTo(plafond) > 0) {
            throw new IllegalArgumentException("Il faut 0 <= plancher <= plafond et une marge positive ou nulle");
        }
        this.plancher = plancher;
        this.plafond = plafond;
        this.margeAgora = margeAgora;
    }

    /**
     * Met à jour la meilleure offre (si type = OFFRE, on garde le prix le plus bas)
     * ou la meilleure demande (si type = DEMANDE, on garde le prix le plus haut).
     */
    @Override
    public void enregistrerPropositionManuelle(TypeOrdre type, Montant prix) {
        if (type == TypeOrdre.OFFRE) {
            if (meilleureVente == null || prix.compareTo(meilleureVente) < 0) {
                meilleureVente = prix;
            }
        } else if (meilleurAchat == null || prix.compareTo(meilleurAchat) > 0) {
            meilleurAchat = prix;
        }
    }

    /**
     * Fin d'un pas : repart d'un tableau d'enchères vide pour le pas suivant
     * (les propositions ne se reportent pas d'un pas sur l'autre).
     */
    @Override
    public void actualiserMarche(double offreTotaleKwh, double demandeTotaleKwh, Instant instant) {
        meilleureVente = null;
        meilleurAchat = null;
    }

    /**
     * @return le milieu entre meilleureVente et meilleurAchat (ou plancher si pas d'enchère),
     *         borné entre plancher et plafond ; un côté sans proposition vaut plancher ou plafond
     */
    @Override
    public Montant prixVente(Instant instant) {
        if (aucuneProposition()) {
            return plancher;
        }
        // Si un seul côté a proposé, l'autre est remplacé par sa valeur par défaut
        Montant vente = (meilleureVente != null) ? meilleureVente : plancher;
        Montant achat = (meilleurAchat != null) ? meilleurAchat : plafond;
        Montant milieu = vente.ajouter(achat).multiplier(0.5);
        // Une proposition extravagante ne doit pas faire sortir le prix de [plancher, plafond]
        if (milieu.compareTo(plancher) < 0) {
            return plancher;
        }
        return (milieu.compareTo(plafond) > 0) ? plafond : milieu;
    }

    /**
     * @return prixVente(instant) + margeAgora, borné par le plafond (ou le plafond si pas d'enchère)
     */
    @Override
    public Montant prixAchat(Instant instant) {
        if (aucuneProposition()) {
            return plafond;
        }
        Montant prix = prixVente(instant).ajouter(margeAgora);
        return (prix.compareTo(plafond) > 0) ? plafond : prix;
    }

    /** @return true si aucun membre n'a fait de proposition dans ce pas */
    private boolean aucuneProposition() {
        return meilleureVente == null && meilleurAchat == null;
    }
}
