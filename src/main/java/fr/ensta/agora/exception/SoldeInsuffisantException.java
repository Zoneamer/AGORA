package fr.ensta.agora.exception;

import fr.ensta.agora.commun.Montant;

/**
 * Un débit ferait passer un compte sous son seuil de découvert autorisé.
 * Levée par Compte.debiter (et donc par Contrepartie.debiter et AgoraEnergie.facturer).
 * Garde les chiffres pour que l'appelant puisse afficher ou journaliser le détail.
 */
public class SoldeInsuffisantException extends AgoraException {

    private String idContrepartie;
    private Montant soldeActuel;
    private Montant montantDemande;
    private Montant seuilDecouvert;

    /**
     * Construit le message à partir des quatre valeurs.
     *
     * @param idContrepartie identifiant du compte concerné (ex. "MEMBRE-12")
     * @param soldeActuel    solde avant le débit
     * @param montantDemande somme qu'on voulait débiter
     * @param seuilDecouvert solde minimal autorisé (négatif ou nul)
     */
    public SoldeInsuffisantException(String idContrepartie, Montant soldeActuel,
                                     Montant montantDemande, Montant seuilDecouvert) {
        super("");
        // TODO : construire le vrai message (super n'accepte qu'un texte déjà prêt) et stocker les champs
    }

    /** @return l'identifiant du compte concerné */
    public String idContrepartie() {
        throw new UnsupportedOperationException();
    }

    /** @return le solde avant le débit refusé */
    public Montant soldeActuel() {
        throw new UnsupportedOperationException();
    }

    /** @return la somme qu'on a tenté de débiter */
    public Montant montantDemande() {
        throw new UnsupportedOperationException();
    }

    /** @return le seuil de découvert autorisé */
    public Montant seuilDecouvert() {
        throw new UnsupportedOperationException();
    }
}