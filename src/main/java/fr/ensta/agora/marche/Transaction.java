package fr.ensta.agora.marche;

import fr.ensta.agora.commun.Contrepartie;
import fr.ensta.agora.commun.Montant;
import fr.ensta.agora.reseau.Chemin;

import java.time.Instant;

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

    private String id;
    private Contrepartie vendeur;
    private Contrepartie acheteur;
    private Ordre ordreOffre;     // null si le vendeur est Agora ou EDF
    private Ordre ordreDemande;   // null si l'acheteur est Agora ou EDF
    private double quantiteInjectee;
    private double quantiteLivree;
    private Chemin chemin;        // null pour un échange dans une même zone, ou avec Agora/EDF
    private Instant instant;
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
        // TODO : valider, générer l'id, statut = PROPOSEE
    }

    /**
     * Le membre accepte la proposition (offres manuelles). PROPOSEE devient ACCEPTEE.
     *
     * @throws IllegalStateException si la transition est interdite
     */
    public void accepter() {
        // TODO : changer le statut via StatutTransaction.peutPasserA
    }

    /**
     * Marque l'échange comme réalisé, après vérification de la capacité du réseau.
     * Passe à EXECUTEE.
     *
     * @throws IllegalStateException si la transition est interdite
     */
    public void executer() {
        // TODO
    }

    /**
     * Annule l'échange avant exécution (retrait d'une offre, contrat expiré...). Passe à ANNULEE.
     *
     * @throws IllegalStateException si la transaction est déjà terminée
     */
    public void annuler() {
        // TODO
    }

    /**
     * Marque l'échange comme refusé par le réseau (ligne ou transformateur saturé).
     * Passe à REJETEE_RESEAU.
     *
     * @throws IllegalStateException si la transaction est déjà terminée
     */
    public void rejeterReseau() {
        // TODO
    }

    /**
     * Garde la trace de l'argent réellement échangé (audit, indicateurs).
     * Appelée par AgoraEnergie.facturer, après l'exécution.
     *
     * @param montantPaye  somme payée par l'acheteur, ou Montant.zero() si c'est Agora/EDF qui reçoit sans payer
     * @param montantRecu  somme reçue par le vendeur, ou Montant.zero() s'il n'est pas payé
     * @throws IllegalStateException si la transaction n'est pas EXECUTEE
     */
    public void enregistrerReglement(Montant montantPaye, Montant montantRecu) {
        // TODO
    }

    /**
     * @return l'énergie perdue en ligne : quantiteInjectee - quantiteLivree, en kWh
     */
    public double pertes() {
        throw new UnsupportedOperationException();
    }

    /** @return l'identifiant de la transaction */
    public String id() {
        throw new UnsupportedOperationException();
    }

    /** @return celui qui injecte l'énergie */
    public Contrepartie vendeur() {
        throw new UnsupportedOperationException();
    }

    /** @return celui qui reçoit l'énergie */
    public Contrepartie acheteur() {
        throw new UnsupportedOperationException();
    }

    /** @return l'ordre de vente concerné, ou null */
    public Ordre ordreOffre() {
        throw new UnsupportedOperationException();
    }

    /** @return l'ordre d'achat concerné, ou null */
    public Ordre ordreDemande() {
        throw new UnsupportedOperationException();
    }

    /** @return l'énergie injectée en kWh (base de facturation) */
    public double quantiteInjectee() {
        throw new UnsupportedOperationException();
    }

    /** @return l'énergie réellement reçue en kWh */
    public double quantiteLivree() {
        throw new UnsupportedOperationException();
    }

    /** @return le chemin emprunté entre zones, ou null */
    public Chemin chemin() {
        throw new UnsupportedOperationException();
    }

    /** @return l'instant du pas */
    public Instant instant() {
        throw new UnsupportedOperationException();
    }

    /** @return le statut actuel */
    public StatutTransaction statut() {
        throw new UnsupportedOperationException();
    }

    /** @return la somme payée par l'acheteur, ou null avant règlement */
    public Montant montantPaye() {
        throw new UnsupportedOperationException();
    }

    /** @return la somme reçue par le vendeur, ou null avant règlement */
    public Montant montantRecu() {
        throw new UnsupportedOperationException();
    }

    /** Affichage lisible pour la CLI et les logs (id, parties, quantités, statut). */
    @Override
    public String toString() {
        throw new UnsupportedOperationException();
    }
}