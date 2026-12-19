package fr.ensta.agora.membre;

import fr.ensta.agora.commun.Contrepartie;
import fr.ensta.agora.commun.Montant;
import fr.ensta.agora.commun.Negociable;
import fr.ensta.agora.commun.Offre;
import fr.ensta.agora.contrat.Contrat;
import fr.ensta.agora.equipement.Equipement;
import fr.ensta.agora.exception.OffreInvalideException;
import fr.ensta.agora.exception.SoldeInsuffisantException;
import fr.ensta.agora.reseau.ConditionsEnvironnementales;
import fr.ensta.agora.reseau.ZoneReseau;

import java.time.Duration;
import java.util.List;

/**
 * Un participant de la communauté (foyer ou entreprise). Il possède des équipements,
 * un compte, un historique, un contrat avec Agora et une position (zone) sur le réseau.
 * Pour le reste du système, il se résume à un nombre par pas : son bilan net.
 * Il est une Contrepartie (peut payer ou être payé) et Negociable (peut déposer des offres
 * manuelles) ; il ne parle jamais au marché directement, c'est Agora qui récupère ses offres.
 * Classe abstraite : on instancie ProsommateurResidentiel ou ProsommateurProfessionnel.
 * Convention de signe : bilan = production - consommation, positif = surplus.
 */
public abstract class MembreCommunaute implements Contrepartie, Negociable {

    private String id;
    private String nom;
    private Compte compte;
    private Historique historique;
    private List<Equipement> equipementsStandard; // producteurs et consommateurs
    private List<fr.ensta.agora.equipement.EquipementStockage> stockages; // batteries, V2G (traitées à part)
    private List<Offre> offresEnAttente;
    private Contrat contrat;
    private ZoneReseau zone;

    /**
     * Crée un membre avec un compte et un historique neufs (composition : ils n'existent
     * pas sans lui). Le contrat et la zone sont rattachés ensuite (setContrat, ZoneReseau.ajouterMembre).
     *
     * @param id             identifiant unique (ex. "MEMBRE-12")
     * @param nom            nom affiché
     * @param soldeInitial   solde de départ du compte
     * @param seuilDecouvert solde minimal autorisé, négatif ou nul
     * @throws IllegalArgumentException si un paramètre est invalide
     */
    protected MembreCommunaute(String id, String nom, Montant soldeInitial, Montant seuilDecouvert) {
        // TODO : valider, créer Compte(id, soldeInitial, seuilDecouvert) et Historique, initialiser les listes
    }

    /**
     * Volume maximal qu'un membre peut proposer ou demander en un pas. Chaque type de membre
     * a sa propre valeur : c'est la règle métier qui justifie les deux sous-classes.
     *
     * @return le volume maximal en kWh par pas
     */
    public abstract double volumeMaxParPasKwh();

    /**
     * @return le type de membre pour l'affichage (ex. "Résidentiel", "Professionnel")
     */
    public abstract String categorie();

    /**
     * Ajoute un équipement. Un EquipementStockage est rangé dans la liste des stockages,
     * tout autre équipement dans la liste standard.
     *
     * @param equipement l'équipement à ajouter
     * @throws IllegalArgumentException si equipement est null ou si son id existe déjà chez ce membre
     */
    public void ajouterEquipement(Equipement equipement) {
        // TODO
    }

    /**
     * @param idEquipement identifiant de l'équipement à retirer
     * @return true si un équipement a été retiré
     */
    public boolean retirerEquipement(String idEquipement) {
        throw new UnsupportedOperationException();
    }

    /** @return une vue non modifiable de tous les équipements (standards puis stockages) */
    public List<Equipement> equipements() {
        throw new UnsupportedOperationException();
    }

    /**
     * Calcule le bilan net du membre pour un pas, en kWh : production - consommation.
     * Étapes :
     *  1. somme les bilans des équipements standard (positifs = production, négatifs = consommation) ;
     *  2. laisse chaque stockage agir avec arbitrer(), qui absorbe le surplus ou comble le déficit ;
     *  3. enregistre production et consommation du pas dans l'Historique.
     * ATTENTION : cette méthode modifie l'état des batteries et l'historique. Elle ne doit être
     * appelée qu'UNE SEULE FOIS par pas (par AgoraEnergie.collecterBilans).
     *
     * @param conditions météo de la zone au début du pas
     * @param pas        durée du pas
     * @return le bilan résiduel en kWh, à transmettre au marché (positif = surplus à vendre)
     */
    public double bilanNet(ConditionsEnvironnementales conditions, Duration pas) {
        throw new UnsupportedOperationException();
    }

    // ----- Negociable -----

    /**
     * Dépose une offre manuelle, mise en attente jusqu'au prochain pas (Agora la convertit en Ordre).
     * Refuse l'offre si son type est inconnu, si sa quantité dépasse volumeMaxParPasKwh(),
     * ou (pour une vente) si elle excède ce que les équipements peuvent produire.
     *
     * @param offre l'offre à proposer
     * @throws OffreInvalideException si l'offre est incohérente pour ce membre
     */
    @Override
    public void proposerOffre(Offre offre) throws OffreInvalideException {
        throw new UnsupportedOperationException();
    }

    /**
     * Le membre accepte une proposition d'Agora. Ne modifie pas la Transaction elle-même
     * (c'est Transaction.accepter) : enregistre seulement l'accord de ce côté.
     *
     * @param offre la proposition acceptée
     */
    @Override
    public void accepterOffre(Offre offre) {
        // TODO
    }

    /**
     * Retire une offre en attente, non encore transformée en ordre.
     *
     * @param offre l'offre à retirer
     */
    @Override
    public void retirerOffre(Offre offre) {
        // TODO
    }

    /** @return une vue non modifiable des offres manuelles en attente */
    public List<Offre> offresEnAttente() {
        throw new UnsupportedOperationException();
    }

    /** Vide la liste des offres en attente ; appelé par AgoraEnergie.genererOrdres après conversion. */
    public void viderOffresEnAttente() {
        // TODO
    }

    // ----- Contrepartie -----

    /** @return l'identifiant du membre */
    @Override
    public String identifiant() {
        throw new UnsupportedOperationException();
    }

    /** Délègue à Compte.crediter. */
    @Override
    public void crediter(Montant montant) {
        // TODO
    }

    /** Délègue à Compte.debiter. */
    @Override
    public void debiter(Montant montant) throws SoldeInsuffisantException {
        // TODO
    }

    // ----- Liens et accesseurs -----

    /** @return le solde du compte (le Compte lui-même n'est pas exposé) */
    public Montant solde() {
        throw new UnsupportedOperationException();
    }

    /** @return l'historique des relevés du membre */
    public Historique historique() {
        throw new UnsupportedOperationException();
    }

    /** @return le contrat du membre, ou null s'il n'en a pas encore */
    public Contrat contrat() {
        throw new UnsupportedOperationException();
    }

    /**
     * Rattache le contrat (le contrat est créé après le membre).
     *
     * @param contrat le contrat de ce membre
     * @throws IllegalArgumentException si contrat est null ou ne désigne pas ce membre
     */
    public void setContrat(Contrat contrat) {
        // TODO
    }

    /** @return la zone du membre, ou null s'il n'est pas encore rattaché */
    public ZoneReseau zone() {
        throw new UnsupportedOperationException();
    }

    /**
     * Mémorise la zone. Appelée par ZoneReseau.ajouterMembre : n'appelez pas cette méthode
     * ailleurs, ajoutez plutôt le membre à la zone.
     *
     * @param zone la zone à laquelle le membre appartient
     */
    public void definirZone(ZoneReseau zone) {
        // TODO
    }

    /** @return le nom affiché */
    public String nom() {
        throw new UnsupportedOperationException();
    }
}