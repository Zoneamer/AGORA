package fr.ensta.agora.exception;

import fr.ensta.agora.commun.Montant;

import java.util.Objects;

/**
 * Un débit ferait passer un compte sous son seuil de découvert autorisé.
 * Levée par Compte.debiter (et donc par Contrepartie.debiter et AgoraEnergie.facturer).
 * Garde les chiffres pour que l'appelant puisse afficher ou journaliser le détail.
 */
public class SoldeInsuffisantException extends AgoraException {

    private final String idContrepartie;
    private final Montant soldeActuel;
    private final Montant montantDemande;
    private final Montant seuilDecouvert;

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
        super("Solde insuffisant pour "
                + Objects.requireNonNull(idContrepartie, "L'identifiant du compte ne peut pas être null.")
                + " : solde actuel " + Objects.requireNonNull(soldeActuel, "Le solde actuel ne peut pas être null.")
                + ", montant demandé " + Objects.requireNonNull(montantDemande, "Le montant demandé ne peut pas être null.")
                + ", seuil de découvert " + Objects.requireNonNull(seuilDecouvert, "Le seuil de découvert ne peut pas être null.")
                + ".");
        this.idContrepartie = idContrepartie;
        this.soldeActuel = soldeActuel;
        this.montantDemande = montantDemande;
        this.seuilDecouvert = seuilDecouvert;
    }

    /** @return l'identifiant du compte concerné */
    public String idContrepartie() {
        return idContrepartie;
    }

    /** @return le solde avant le débit refusé */
    public Montant soldeActuel() {
        return soldeActuel;
    }

    /** @return la somme qu'on a tenté de débiter */
    public Montant montantDemande() {
        return montantDemande;
    }

    /** @return le seuil de découvert autorisé */
    public Montant seuilDecouvert() {
        return seuilDecouvert;
    }
}