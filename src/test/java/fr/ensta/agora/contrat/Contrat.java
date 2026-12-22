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

    private final String id;
    private final MembreCommunaute membre;
    private final Instant dateDebut;
    private final StrategieTarification tarif;
    private Instant dateFin; // seul champ modifiable : voir prolonger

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
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("L'identifiant du contrat est obligatoire");
        }
        if (membre == null || dateDebut == null || dateFin == null || tarif == null) {
            throw new IllegalArgumentException("Membre, dates et tarif sont obligatoires");
        }
        if (!dateFin.isAfter(dateDebut)) {
            throw new IllegalArgumentException("La fin du contrat " + id + " doit être postérieure à son début");
        }
        this.id = id;
        this.membre = membre;
        this.dateDebut = dateDebut;
        this.dateFin = dateFin;
        this.tarif = tarif;
    }

    /**
     * @param instant instant simulé
     * @return true si dateDebut <= instant < dateFin
     */
    public boolean estValide(Instant instant) {
        // Intervalle [dateDebut, dateFin[ : « pas avant le début » inclut le début, « avant la fin » exclut la fin
        return !instant.isBefore(dateDebut) && instant.isBefore(dateFin);
    }

    /**
     * Version qui signale l'erreur au lieu de renvoyer false.
     *
     * @param instant instant simulé
     * @throws ContratExpireException si le contrat n'est pas valide à cet instant
     */
    public void verifierValidite(Instant instant) throws ContratExpireException {
        if (!estValide(instant)) {
            throw new ContratExpireException(id, instant);
        }
    }

    /**
     * Prix auquel Agora paie ce membre pour 1 kWh vendu.
     *
     * @param instant instant simulé
     * @return le prix de vente de la stratégie
     * @throws ContratExpireException si le contrat n'est pas valide à cet instant
     */
    public Montant prixVente(Instant instant) throws ContratExpireException {
        verifierValidite(instant);
        return tarif.prixVente(instant);
    }

    /**
     * Prix que ce membre paie à Agora pour 1 kWh acheté.
     *
     * @param instant instant simulé
     * @return le prix d'achat de la stratégie
     * @throws ContratExpireException si le contrat n'est pas valide à cet instant
     */
    public Montant prixAchat(Instant instant) throws ContratExpireException {
        verifierValidite(instant);
        return tarif.prixAchat(instant);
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
        Montant prixUnitaire;
        if (transaction.acheteur() == membre) {
            prixUnitaire = prixAchat(transaction.instant());
        } else if (transaction.vendeur() == membre) {
            prixUnitaire = prixVente(transaction.instant());
        } else {
            throw new IllegalArgumentException("Le membre " + membre.identifiant()
                    + " ne participe pas à la transaction " + transaction.id());
        }
        // Même quantité des deux côtés : l'acheteur supporte donc les pertes en ligne
        return prixUnitaire.multiplier(transaction.quantiteInjectee());
    }

    /**
     * Prolonge le contrat (renouvellement).
     *
     * @param nouvelleDateFin nouvelle date de fin, postérieure à l'ancienne
     * @throws IllegalArgumentException si elle n'est pas postérieure à la date de fin actuelle
     */
    public void prolonger(Instant nouvelleDateFin) {
        if (nouvelleDateFin == null || !nouvelleDateFin.isAfter(dateFin)) {
            throw new IllegalArgumentException("La nouvelle date de fin doit être postérieure à " + dateFin);
        }
        dateFin = nouvelleDateFin;
    }

    /**
     * Donne à Agora l'accès à la stratégie, pour appeler ses crochets
     * (actualiserMarche, enregistrerPropositionManuelle).
     *
     * @return la StrategieTarification de ce contrat
     */
    public StrategieTarification tarif() {
        return tarif;
    }

    /** @return l'identifiant du contrat */
    public String id() {
        return id;
    }

    /** @return le membre lié à ce contrat */
    public MembreCommunaute membre() {
        return membre;
    }

    /** @return le début de validité */
    public Instant dateDebut() {
        return dateDebut;
    }

    /** @return la fin de validité */
    public Instant dateFin() {
        return dateFin;
    }
}