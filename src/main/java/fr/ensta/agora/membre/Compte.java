package fr.ensta.agora.membre;

import fr.ensta.agora.commun.Montant;
import fr.ensta.agora.exception.SoldeInsuffisantException;

/**
 * Compte d'argent d'un membre (ou du compte de maintenance d'Agora).
 * Seule classe qui décide si un solde est acceptable : Montant accepte les négatifs,
 * Compte refuse de descendre sous le seuil de découvert autorisé.
 * Extrait de MembreCommunaute pour respecter le principe de responsabilité unique (SRP).
 */
public class Compte {

    private String proprietaireId;
    private Montant solde;
    private Montant seuilDecouvert; // solde minimal autorisé : négatif ou nul (ex. -50 €)

    /**
     * Crée un compte.
     *
     * @param proprietaireId identifiant du titulaire (sert aux messages d'erreur, ex. "MEMBRE-12")
     * @param soldeInitial   solde de départ, supérieur ou égal à seuilDecouvert
     * @param seuilDecouvert solde minimal autorisé, négatif ou nul (0 = aucun découvert)
     * @throws IllegalArgumentException si un paramètre est null, si seuilDecouvert est positif
     *         ou si soldeInitial est sous le seuil
     */
    public Compte(String proprietaireId, Montant soldeInitial, Montant seuilDecouvert) {
        // TODO : valider puis stocker
    }

    /**
     * Ajoute de l'argent (vendeur payé, remboursement...).
     *
     * @param montant somme à ajouter, positive ou nulle
     * @throws IllegalArgumentException si montant est négatif
     */
    public void crediter(Montant montant) {
        // TODO : solde = solde + montant
    }

    /**
     * Retire de l'argent (acheteur qui paie). Refuse l'opération sans rien modifier
     * si le solde passait sous le seuil de découvert.
     *
     * @param montant somme à retirer, positive ou nulle
     * @throws SoldeInsuffisantException si solde - montant < seuilDecouvert
     * @throws IllegalArgumentException  si montant est négatif
     */
    public void debiter(Montant montant) throws SoldeInsuffisantException {
        // TODO : vérifier puis solde = solde - montant
    }

    /**
     * Test sans effet de bord, pour vérifier avant d'agir.
     *
     * @param montant somme qu'on voudrait débiter
     * @return true si debiter(montant) réussirait
     */
    public boolean peutDebiter(Montant montant) {
        throw new UnsupportedOperationException();
    }

    /** @return le solde actuel (peut être négatif, dans la limite du seuil) */
    public Montant solde() {
        throw new UnsupportedOperationException();
    }

    /** @return le solde minimal autorisé */
    public Montant seuilDecouvert() {
        throw new UnsupportedOperationException();
    }

    /** @return ce qu'on peut encore dépenser : solde - seuilDecouvert */
    public Montant soldeDisponible() {
        throw new UnsupportedOperationException();
    }
}