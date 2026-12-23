package fr.ensta.agora.exception;

import java.time.Instant;
import java.util.Objects;

/**
 * Un contrat est utilisé hors de sa période de validité [dateDebut, dateFin[.
 * Levée par Contrat.verifierValidite, prixVente, prixAchat et facturer.
 * AgoraEnergie évite normalement de la rencontrer en testant estValide() avant de générer
 * un ordre ; si elle survient quand même, c'est une anomalie à signaler (alerte CONTRAT_DEFAUT).
 */
public class ContratExpireException extends AgoraException {

    private final String idContrat;
    private final Instant instant;

    /**
     * @param idContrat identifiant du contrat concerné
     * @param instant   instant simulé auquel il a été utilisé
     */
    public ContratExpireException(String idContrat, Instant instant) {
        super("Le contrat " + Objects.requireNonNull(idContrat, "L'identifiant du contrat ne peut pas être null.")
                + " n'est pas valide à l'instant " + Objects.requireNonNull(instant, "L'instant ne peut pas être null.")
                + ".");
        this.idContrat = idContrat;
        this.instant = instant;
    }

    /** @return l'identifiant du contrat */
    public String idContrat() {
        return idContrat;
    }

    /** @return l'instant fautif */
    public Instant instant() {
        return instant;
    }
}