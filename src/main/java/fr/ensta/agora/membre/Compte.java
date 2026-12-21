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

    // Ces deux champs ne changent jamais après la construction : final
    private final String proprietaireId;
    private final Montant seuilDecouvert; // solde minimal autorisé : négatif ou nul (ex. -50 €)
    // Seul le solde évolue. Montant étant immuable, on remplace la référence à chaque opération.
    private Montant solde;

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
        // 1. Aucun paramètre ne peut être absent
        if (proprietaireId == null || proprietaireId.isBlank()) {
            throw new IllegalArgumentException("L'identifiant du titulaire du compte est obligatoire");
        }
        if (soldeInitial == null || seuilDecouvert == null) {
            throw new IllegalArgumentException("Le solde initial et le seuil de découvert sont obligatoires");
        }
        // 2. Le seuil est un solde MINIMAL : il doit être négatif ou nul
        if (seuilDecouvert.compareTo(Montant.zero()) > 0) {
            throw new IllegalArgumentException("Le seuil de découvert doit être négatif ou nul : " + seuilDecouvert);
        }
        // 3. On n'ouvre pas un compte qui est déjà sous son seuil
        if (soldeInitial.compareTo(seuilDecouvert) < 0) {
            throw new IllegalArgumentException("Le solde initial " + soldeInitial
                    + " est inférieur au seuil de découvert " + seuilDecouvert);
        }
        this.proprietaireId = proprietaireId;
        this.solde = soldeInitial;
        this.seuilDecouvert = seuilDecouvert;
    }

    /**
     * Ajoute de l'argent (vendeur payé, remboursement...).
     *
     * @param montant somme à ajouter, positive ou nulle
     * @throws IllegalArgumentException si montant est négatif
     */
    public void crediter(Montant montant) {
        verifierMontant(montant);
        // Un crédit ne peut jamais violer le seuil : pas d'autre vérification
        solde = solde.ajouter(montant);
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
        verifierMontant(montant);
        Montant nouveauSolde = solde.soustraire(montant);
        // On vérifie AVANT de modifier : si l'exception est levée, le compte reste intact
        if (nouveauSolde.compareTo(seuilDecouvert) < 0) {
            throw new SoldeInsuffisantException(proprietaireId, solde, montant, seuilDecouvert);
        }
        solde = nouveauSolde;
    }

    /**
     * Test sans effet de bord, pour vérifier avant d'agir.
     *
     * @param montant somme qu'on voudrait débiter
     * @return true si debiter(montant) réussirait
     */
    public boolean peutDebiter(Montant montant) {
        // Un montant absent ou négatif ferait lever IllegalArgumentException dans debiter : donc « non »
        if (montant == null || montant.estNegatif()) {
            return false;
        }
        return solde.soustraire(montant).compareTo(seuilDecouvert) >= 0;
    }

    /** @return le solde actuel (peut être négatif, dans la limite du seuil) */
    public Montant solde() {
        return solde;
    }

    /** @return le solde minimal autorisé */
    public Montant seuilDecouvert() {
        return seuilDecouvert;
    }

    /** @return ce qu'on peut encore dépenser : solde - seuilDecouvert */
    public Montant soldeDisponible() {
        // Ex. solde 20 €, seuil -50 € : on peut encore dépenser 70 €
        return solde.soustraire(seuilDecouvert);
    }

    /**
     * Contrôle commun à crediter et debiter (évite de dupliquer le code : règle DRY).
     *
     * @param montant le montant à vérifier
     * @throws IllegalArgumentException s'il est absent ou négatif
     */
    private void verifierMontant(Montant montant) {
        if (montant == null) {
            throw new IllegalArgumentException("Le montant est obligatoire");
        }
        if (montant.estNegatif()) {
            throw new IllegalArgumentException("Le montant ne peut pas être négatif : " + montant);
        }
    }
}