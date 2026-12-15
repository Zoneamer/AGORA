package fr.ensta.agora.contrat;

import fr.ensta.agora.commun.Montant;
import fr.ensta.agora.exception.ContratExpireException;
import fr.ensta.agora.marche.Transaction;
import fr.ensta.agora.membre.MembreCommunaute;

import java.time.Instant;

/**
 * Lien entre un membre et Agora. Il dit pendant quelle période le membre a le droit
 * d'échanger de l'énergie, et à quels prix (via une StrategieTarification).
 * Un contrat par membre. La différence entre contrat fixe, variable ou communautaire
 * se fait par COMPOSITION : on change de StrategieTarification, pas de classe Contrat.
 */
public class Contrat {

    private String id;
    private MembreCommunaute membre;
    private Instant dateDebut;
    private Instant dateFin;
    private StrategieTarification tarif;

    /**
     * Crée un contrat.
     *
     * @param id        identifiant du contrat (ex. "CTR-0012")
     * @param membre    le membre lié
     * @param dateDebut début de validité (inclus)
     * @param dateFin   fin de validité (exclue)
     * @param tarif     la règle de prix appliquée
     * @throws IllegalArgumentException si dateFin n'est pas strictement après dateDebut
     */
    public Contrat(String id, MembreCommunaute membre, Instant dateDebut, Instant dateFin,
                   StrategieTarification tarif) {
        // TODO : valider puis stocker
    }

    /**
     * @param instant instant simulé
     * @return true si dateDebut <= instant < dateFin
     */
    public boolean estValide(Instant instant) {
        throw new UnsupportedOperationException();
    }

    /**
     * Version qui signale l'erreur au lieu de renvoyer false.
     *
     * @param instant instant simulé
     * @throws ContratExpireException si le contrat n'est pas valide à cet instant
     */
    public void verifierValidite(Instant instant) throws ContratExpireException {
        throw new UnsupportedOperationException();
    }

    /**
     * Prix auquel Agora paie ce membre pour 1 kWh vendu.
     *
     * @param instant instant simulé
     * @return le prix de vente de la stratégie
     * @throws ContratExpireException si le contrat n'est pas valide à cet instant
     */
    public Montant prixVente(Instant instant) throws ContratExpireException {
        throw new UnsupportedOperationException();
    }

    /**
     * Prix que ce membre paie à Agora pour 1 kWh acheté.
     *
     * @param instant instant simulé
     * @return le prix d'achat de la stratégie
     * @throws ContratExpireException si le contrat n'est pas valide à cet instant
     */
    public Montant prixAchat(Instant instant) throws ContratExpireException {
        throw new UnsupportedOperationException();
    }

    /**
     * Calcule ce que CE membre doit ou reçoit pour une Transaction.
     * - Si le membre est l'acheteur : prixAchat × quantiteInjectee (les pertes en ligne sont à sa charge).
     * - Si le membre est le vendeur : prixVente × quantiteInjectee.
     * Le résultat est toujours positif ; c'est AgoraEnergie.facturer qui décide de débiter ou de créditer.
     *
     * @param transaction la transaction concernée (instant et parties lus dans la transaction)
     * @return le montant dû ou reçu par ce membre
     * @throws ContratExpireException   si le contrat n'était pas valide à l'instant de la transaction
     * @throws IllegalArgumentException si le membre n'est ni vendeur ni acheteur de la transaction
     */
    public Montant facturer(Transaction transaction) throws ContratExpireException {
        throw new UnsupportedOperationException();
    }

    /**
     * Prolonge le contrat (renouvellement).
     *
     * @param nouvelleDateFin nouvelle date de fin, postérieure à l'ancienne
     * @throws IllegalArgumentException si elle n'est pas postérieure à la date de fin actuelle
     */
    public void prolonger(Instant nouvelleDateFin) {
        // TODO : mettre à jour dateFin
    }

    /**
     * Donne à Agora l'accès à la stratégie, pour appeler ses crochets
     * (actualiserMarche, enregistrerPropositionManuelle).
     *
     * @return la StrategieTarification de ce contrat
     */
    public StrategieTarification tarif() {
        throw new UnsupportedOperationException();
    }

    /** @return l'identifiant du contrat */
    public String id() {
        throw new UnsupportedOperationException();
    }

    /** @return le membre lié à ce contrat */
    public MembreCommunaute membre() {
        throw new UnsupportedOperationException();
    }

    /** @return le début de validité */
    public Instant dateDebut() {
        throw new UnsupportedOperationException();
    }

    /** @return la fin de validité */
    public Instant dateFin() {
        throw new UnsupportedOperationException();
    }
}