package fr.ensta.agora.exception;

import java.time.Instant;

/**
 * Un contrat est utilisé hors de sa période de validité [dateDebut, dateFin[.
 * Levée par Contrat.verifierValidite, prixVente, prixAchat et facturer.
 * AgoraEnergie évite normalement de la rencontrer en testant estValide() avant de générer
 * un ordre ; si elle survient quand même, c'est une anomalie à signaler (alerte CONTRAT_DEFAUT).
 */
public class ContratExpireException extends AgoraException {

    private String idContrat;
    private Instant instant;

    /**
     * @param idContrat identifiant du contrat concerné
     * @param instant   instant simulé auquel il a été utilisé
     */
    public ContratExpireException(String idContrat, Instant instant) {
        super("");
        // TODO : construire le vrai message et stocker les champs
    }

    /** @return l'identifiant du contrat */
    public String idContrat() {
        throw new UnsupportedOperationException();
    }

    /** @return l'instant fautif */
    public Instant instant() {
        throw new UnsupportedOperationException();
    }
}