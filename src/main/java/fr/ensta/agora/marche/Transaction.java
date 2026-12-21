package fr.ensta.agora.marche;

import fr.ensta.agora.commun.Contrepartie;
import fr.ensta.agora.commun.Montant;
import fr.ensta.agora.commun.TypeOrdre;
import fr.ensta.agora.reseau.Chemin;

import java.time.Instant;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Un échange d'énergie entre deux Contrepartie (membre, AgoraEnergie ou ReseauExterne).
 * Une même classe couvre les trois cas : échange interne, rachat de surplus par Agora,
 * déficit comblé par EDF. C'est la trace auditable de « qui a donné quoi à qui ».
 *
 * Pertes : le vendeur injecte quantiteInjectee, l'acheteur reçoit quantiteLivree <= quantiteInjectee.
 * Les pertes en ligne sont payées par l'acheteur (facturé sur la quantité injectée).
 * La Transaction ne calcule aucun prix : c'est Contrat/AgoraEnergie.facturer qui s'en charge,
 * puis qui enregistre le résultat ici via enregistrerReglement (le paquet marche ne doit pas
 * dépendre du paquet contrat).
 * Le statut ne change que par les méthodes accepter / executer / annuler / rejeterReseau,
 * qui vérifient les transitions autorisées par StatutTransaction.
 */
public class Transaction {

    /** Compteur partagé par toutes les transactions pour fabriquer des identifiants uniques. */
    private static final AtomicLong COMPTEUR = new AtomicLong();

    // Tout ce qui décrit l'échange est fixé à la création (trace auditable : on ne réécrit pas l'histoire)
    private final String id;
    private final Contrepartie vendeur;
    private final Contrepartie acheteur;
    private final Ordre ordreOffre;     // null si le vendeur est Agora ou EDF
    private final Ordre ordreDemande;   // null si l'acheteur est Agora ou EDF
    private final double quantiteInjectee;
    private final double quantiteLivree;
    private final Chemin chemin;        // null pour un échange dans une même zone, ou avec Agora/EDF
    private final Instant instant;
    // Seuls le statut et le règlement évoluent pendant la vie de la transaction
    private StatutTransaction statut;
    private Montant montantPaye;  // payé par l'acheteur, renseigné au règlement
    private Montant montantRecu;  // reçu par le vendeur, renseigné au règlement

    /**
     * Crée une transaction à l'état PROPOSEE. L'identifiant est généré ici
     * (compteur statique ou UUID), par exemple "TX-000123".
     *
     * @param vendeur          contrepartie qui injecte l'énergie
     * @param acheteur         contrepartie qui la reçoit
     * @param ordreOffre       ordre de vente concerné, ou null (vendeur = Agora ou EDF)
     * @param ordreDemande     ordre d'achat concerné, ou null (acheteur = Agora)
     * @param quantiteInjectee énergie injectée par le vendeur en kWh, strictement positive
     * @param quantiteLivree   énergie reçue par l'acheteur en kWh, entre 0 et quantiteInjectee
     * @param chemin           lignes traversées entre les deux zones, ou null s'il n'y en a pas
     * @param instant          instant simulé du pas
     * @throws IllegalArgumentException si vendeur ou acheteur est null ou si ce sont la même
     *         contrepartie, si quantiteInjectee <= 0 ou si quantiteLivree est hors bornes
     */
    public Transaction(Contrepartie vendeur, Contrepartie acheteur, Ordre ordreOffre, Ordre ordreDemande,
                       double quantiteInjectee, double quantiteLivree, Chemin chemin, Instant instant) {
        // 1. Les parties : présentes et distinctes (on ne se vend pas de l'énergie à soi-même)
        if (vendeur == null || acheteur == null) {
            throw new IllegalArgumentException("Le vendeur et l'acheteur sont obligatoires");
        }
        if (vendeur == acheteur || vendeur.identifiant().equals(acheteur.identifiant())) {
            throw new IllegalArgumentException("Le vendeur et l'acheteur sont la même contrepartie : "
                    + vendeur.identifiant());
        }
        if (instant == null) {
            throw new IllegalArgumentException("L'instant de la transaction est obligatoire");
        }
        // 2. Les quantités (les formes « !(...) » refusent aussi NaN)
        if (!(quantiteInjectee > 0)) {
            throw new IllegalArgumentException("La quantité injectée doit être strictement positive (reçu : "
                    + quantiteInjectee + ")");
        }
        if (!(quantiteLivree >= 0) || quantiteLivree > quantiteInjectee) {
            throw new IllegalArgumentException("La quantité livrée (" + quantiteLivree
                    + ") doit être comprise entre 0 et la quantité injectée (" + quantiteInjectee + ")");
        }
        // 3. Cohérence avec les ordres : un ordre de vente doit venir du vendeur, un ordre d'achat de l'acheteur.
        //    Ce contrôle fait remonter tout de suite une erreur d'appariement dans une stratégie.
        if (ordreOffre != null && (ordreOffre.type() != TypeOrdre.OFFRE || ordreOffre.membre() != vendeur)) {
            throw new IllegalArgumentException("L'ordre de vente " + ordreOffre.id()
                    + " n'est pas une OFFRE du vendeur " + vendeur.identifiant());
        }
        if (ordreDemande != null && (ordreDemande.type() != TypeOrdre.DEMANDE || ordreDemande.membre() != acheteur)) {
            throw new IllegalArgumentException("L'ordre d'achat " + ordreDemande.id()
                    + " n'est pas une DEMANDE de l'acheteur " + acheteur.identifiant());
        }

        this.id = String.format(Locale.ROOT, "TX-%06d", COMPTEUR.incrementAndGet());
        this.vendeur = vendeur;
        this.acheteur = acheteur;
        this.ordreOffre = ordreOffre;
        this.ordreDemande = ordreDemande;
        this.quantiteInjectee = quantiteInjectee;
        this.quantiteLivree = quantiteLivree;
        this.chemin = chemin;
        this.instant = instant;
        this.statut = StatutTransaction.PROPOSEE;
    }

    /**
     * Le membre accepte la proposition (offres manuelles). PROPOSEE devient ACCEPTEE.
     *
     * @throws IllegalStateException si la transition est interdite
     */
    public void accepter() {
        changerStatut(StatutTransaction.ACCEPTEE);
    }

    /**
     * Marque l'échange comme réalisé, après vérification de la capacité du réseau.
     * Passe à EXECUTEE.
     *
     * @throws IllegalStateException si la transition est interdite
     */
    public void executer() {
        changerStatut(StatutTransaction.EXECUTEE);
    }

    /**
     * Annule l'échange avant exécution (retrait d'une offre, contrat expiré...). Passe à ANNULEE.
     * Ne remet pas les quantités dans les ordres : voir Ordre.restituer.
     *
     * @throws IllegalStateException si la transaction est déjà terminée
     */
    public void annuler() {
        changerStatut(StatutTransaction.ANNULEE);
    }

    /**
     * Marque l'échange comme refusé par le réseau (ligne ou transformateur saturé).
     * Passe à REJETEE_RESEAU. Ne remet pas les quantités dans les ordres : voir Ordre.restituer.
     *
     * @throws IllegalStateException si la transaction est déjà terminée
     */
    public void rejeterReseau() {
        changerStatut(StatutTransaction.REJETEE_RESEAU);
    }

    /**
     * Garde la trace de l'argent réellement échangé (audit, indicateurs).
     * Appelée par AgoraEnergie.facturer, après l'exécution.
     *
     * @param montantPaye  somme payée par l'acheteur, ou Montant.zero() si c'est Agora/EDF qui reçoit sans payer
     * @param montantRecu  somme reçue par le vendeur, ou Montant.zero() s'il n'est pas payé
     * @throws IllegalStateException    si la transaction n'est pas EXECUTEE, ou si elle est déjà réglée
     * @throws IllegalArgumentException si un des deux montants est null
     */
    public void enregistrerReglement(Montant montantPaye, Montant montantRecu) {
        if (statut != StatutTransaction.EXECUTEE) {
            throw new IllegalStateException("Seule une transaction EXECUTEE peut être réglée (statut : "
                    + statut + ", transaction " + id + ")");
        }
        // Garde-fou contre une double facturation : un règlement ne s'enregistre qu'une fois
        if (this.montantPaye != null) {
            throw new IllegalStateException("La transaction " + id + " est déjà réglée");
        }
        if (montantPaye == null || montantRecu == null) {
            throw new IllegalArgumentException("Les deux montants du règlement sont obligatoires");
        }
        this.montantPaye = montantPaye;
        this.montantRecu = montantRecu;
    }

    /**
     * @return l'énergie perdue en ligne : quantiteInjectee - quantiteLivree, en kWh
     */
    public double pertes() {
        return quantiteInjectee - quantiteLivree;
    }

    /** @return l'identifiant de la transaction */
    public String id() {
        return id;
    }

    /** @return celui qui injecte l'énergie */
    public Contrepartie vendeur() {
        return vendeur;
    }

    /** @return celui qui reçoit l'énergie */
    public Contrepartie acheteur() {
        return acheteur;
    }

    /** @return l'ordre de vente concerné, ou null */
    public Ordre ordreOffre() {
        return ordreOffre;
    }

    /** @return l'ordre d'achat concerné, ou null */
    public Ordre ordreDemande() {
        return ordreDemande;
    }

    /** @return l'énergie injectée en kWh (base de facturation) */
    public double quantiteInjectee() {
        return quantiteInjectee;
    }

    /** @return l'énergie réellement reçue en kWh */
    public double quantiteLivree() {
        return quantiteLivree;
    }

    /** @return le chemin emprunté entre zones, ou null */
    public Chemin chemin() {
        return chemin;
    }

    /** @return l'instant du pas */
    public Instant instant() {
        return instant;
    }

    /** @return le statut actuel */
    public StatutTransaction statut() {
        return statut;
    }

    /** @return la somme payée par l'acheteur, ou null avant règlement */
    public Montant montantPaye() {
        return montantPaye;
    }

    /** @return la somme reçue par le vendeur, ou null avant règlement */
    public Montant montantRecu() {
        return montantRecu;
    }

    /** Affichage lisible pour la CLI et les logs (id, parties, quantités, statut). */
    @Override
    public String toString() {
        // Locale.FRANCE : virgule décimale, quel que soit le réglage de la machine
        return String.format(Locale.FRANCE, "%s [%s] %s -> %s : %.2f kWh injectés, %.2f kWh livrés",
                id, statut, vendeur.identifiant(), acheteur.identifiant(), quantiteInjectee, quantiteLivree);
    }

    /**
     * Point de passage unique de tous les changements de statut (règle DRY) : la validité de la
     * transition est vérifiée ici, une seule fois, par StatutTransaction.
     *
     * @param cible le statut voulu
     * @throws IllegalStateException si la transition est interdite
     */
    private void changerStatut(StatutTransaction cible) {
        if (!statut.peutPasserA(cible)) {
            throw new IllegalStateException("Transition interdite : " + statut + " -> " + cible
                    + " (transaction " + id + ")");
        }
        statut = cible;
    }
}