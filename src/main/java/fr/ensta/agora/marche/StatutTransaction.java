package fr.ensta.agora.marche;

/**
 * États d'une Transaction et transitions autorisées (patron State simplifié).
 * Transitions permises :
 *   PROPOSEE      -> ACCEPTEE, EXECUTEE, ANNULEE, REJETEE_RESEAU
 *   ACCEPTEE      -> EXECUTEE, ANNULEE, REJETEE_RESEAU
 *   EXECUTEE, ANNULEE, REJETEE_RESEAU : états terminaux
 * PROPOSEE -> EXECUTEE est permis car l'appariement automatique n'a pas d'étape d'acceptation
 * explicite (le contrat vaut accord). ACCEPTEE sert aux offres manuelles (Negociable.accepterOffre).
 */
public enum StatutTransaction {
    /** Créée par le marché, pas encore vérifiée ni réglée. */
    PROPOSEE,
    /** Acceptée par le membre concerné (cas des offres manuelles). */
    ACCEPTEE,
    /** Capacité du réseau vérifiée, énergie échangée, facturation faite. */
    EXECUTEE,
    /** Annulée avant exécution (retrait d'une offre, contrat expiré...). */
    ANNULEE,
    /** Refusée parce qu'un transformateur ou une ligne était saturé. */
    REJETEE_RESEAU;

    /**
     * @param cible l'état visé
     * @return true si le passage de this vers cible est autorisé
     */
    public boolean peutPasserA(StatutTransaction cible) {
        // Toute la table des transitions est ici, à un seul endroit : pour autoriser une nouvelle
        // transition, on ne modifie que cette méthode (les classes qui changent de statut n'ont rien à savoir).
        // Une cible null ne correspond à aucun cas : le résultat est false.
        return switch (this) {
            case PROPOSEE -> cible == ACCEPTEE || cible == EXECUTEE
                    || cible == ANNULEE || cible == REJETEE_RESEAU;
            case ACCEPTEE -> cible == EXECUTEE || cible == ANNULEE || cible == REJETEE_RESEAU;
            // États terminaux : une fois atteints, plus aucun changement
            case EXECUTEE, ANNULEE, REJETEE_RESEAU -> false;
        };
    }

    /**
     * @return true pour EXECUTEE, ANNULEE et REJETEE_RESEAU (plus aucune transition possible)
     */
    public boolean estTerminal() {
        return this == EXECUTEE || this == ANNULEE || this == REJETEE_RESEAU;
    }
}