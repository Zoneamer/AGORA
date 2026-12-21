package fr.ensta.agora.membre;

import fr.ensta.agora.commun.Contrepartie;
import fr.ensta.agora.commun.Montant;
import fr.ensta.agora.commun.Negociable;
import fr.ensta.agora.commun.Offre;
import fr.ensta.agora.commun.TypeOrdre;
import fr.ensta.agora.contrat.Contrat;
import fr.ensta.agora.equipement.Equipement;
import fr.ensta.agora.equipement.EquipementStockage;
import fr.ensta.agora.equipement.Producteur;
import fr.ensta.agora.exception.OffreInvalideException;
import fr.ensta.agora.exception.SoldeInsuffisantException;
import fr.ensta.agora.reseau.ConditionsEnvironnementales;
import fr.ensta.agora.reseau.ZoneReseau;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Un participant de la communauté (foyer ou entreprise). Il possède des équipements,
 * un compte, un historique, un contrat avec Agora et une position (zone) sur le réseau.
 * Pour le reste du système, il se résume à un nombre par pas : son bilan net.
 * Il est une Contrepartie (peut payer ou être payé) et Negociable (peut déposer des offres
 * manuelles) ; il ne parle jamais au marché directement, c'est Agora qui récupère ses offres.
 * Classe abstraite : on instancie ProsommateurResidentiel ou ProsommateurProfessionnel.
 * Convention de signe : bilan = production - consommation, positif = surplus.
 *
 * Pas de equals/hashCode redéfinis volontairement : un membre est identifié par son objet
 * (les identifiants sont uniques), ce qui suffit pour l'utiliser comme clé de Map.
 */
public abstract class MembreCommunaute implements Contrepartie, Negociable {

    // Attributs fixés à la construction : final (encapsulation, pas de modification accidentelle)
    private final String id;
    private final String nom;
    private final Compte compte;           // composition : créé par le membre, n'existe pas sans lui
    private final Historique historique;   // idem
    // Les équipements sont rangés en deux listes pour que bilanNet n'ait jamais besoin de tester
    // le type de chacun : le tri se fait UNE fois, à l'ajout (voir ajouterEquipement)
    private final List<Equipement> equipementsStandard; // producteurs et consommateurs
    private final List<EquipementStockage> stockages;   // batteries, V2G (traitées à part)
    private final List<Offre> offresEnAttente;          // offres manuelles pas encore vues par Agora
    private final List<Offre> offresAcceptees;          // propositions d'Agora acceptées par le membre
    // Liens rattachés APRÈS la construction (le contrat et la zone n'existent pas encore au départ)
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
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("L'identifiant du membre est obligatoire");
        }
        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("Le nom du membre est obligatoire");
        }
        this.id = id;
        this.nom = nom;
        // Le Compte valide lui-même le solde initial et le seuil (il lève IllegalArgumentException)
        this.compte = new Compte(id, soldeInitial, seuilDecouvert);
        this.historique = new Historique();
        this.equipementsStandard = new ArrayList<>();
        this.stockages = new ArrayList<>();
        this.offresEnAttente = new ArrayList<>();
        this.offresAcceptees = new ArrayList<>();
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
        if (equipement == null) {
            throw new IllegalArgumentException("L'équipement à ajouter est absent");
        }
        // Unicité de l'id parmi TOUS les équipements du membre (standards et stockages)
        for (Equipement existant : equipements()) {
            if (existant.id().equals(equipement.id())) {
                throw new IllegalArgumentException("Le membre " + id + " possède déjà un équipement d'id "
                        + equipement.id());
            }
        }
        // Seul endroit où l'on teste le type : à l'ajout, pas dans la boucle de simulation
        if (equipement instanceof EquipementStockage stockage) {
            stockages.add(stockage);
        } else {
            equipementsStandard.add(equipement);
        }
    }

    /**
     * @param idEquipement identifiant de l'équipement à retirer
     * @return true si un équipement a été retiré
     */
    public boolean retirerEquipement(String idEquipement) {
        // removeIf renvoie true si au moins un élément a été supprimé ; les ids sont uniques,
        // donc l'équipement est soit dans une liste, soit dans l'autre
        boolean retire = equipementsStandard.removeIf(e -> e.id().equals(idEquipement));
        if (!retire) {
            retire = stockages.removeIf(s -> s.id().equals(idEquipement));
        }
        return retire;
    }

    /** @return une vue non modifiable de tous les équipements (standards puis stockages) */
    public List<Equipement> equipements() {
        List<Equipement> tous = new ArrayList<>(equipementsStandard);
        tous.addAll(stockages);
        // Copie immuable : l'appelant ne peut pas modifier nos listes internes
        return List.copyOf(tous);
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
     * Précision sur l'historique : il note la production et la consommation RÉELLES des équipements
     * standard. Les charges et décharges de batterie n'y figurent pas : ce sont des déplacements
     * d'énergie internes, les compter comme production gonflerait artificiellement le taux
     * d'autoconsommation. Le bilan renvoyé, lui, tient compte du stockage.
     *
     * @param conditions météo de la zone au début du pas
     * @param pas        durée du pas
     * @return le bilan résiduel en kWh, à transmettre au marché (positif = surplus à vendre)
     * @throws IllegalArgumentException si conditions ou pas est null
     */
    public double bilanNet(ConditionsEnvironnementales conditions, Duration pas) {
        if (conditions == null) {
            throw new IllegalArgumentException("Conditions environnementales absentes : "
                    + "la météo de la zone n'a pas été définie (ZoneReseau.mettreAJourConditions)");
        }
        if (pas == null) {
            throw new IllegalArgumentException("La durée du pas est obligatoire");
        }

        // Étape 1 : chaque équipement donne un bilan signé ; on sépare production et consommation
        // sans jamais tester le type de l'équipement (polymorphisme : c'est bilan() qui sait)
        double production = 0.0;
        double consommation = 0.0;
        for (Equipement equipement : equipementsStandard) {
            double bilan = equipement.bilan(conditions, pas);
            if (bilan >= 0) {
                production += bilan;
            } else {
                consommation -= bilan; // bilan négatif : on ajoute sa valeur absolue
            }
        }

        // Étape 2 : le stockage agit AVANT la création des ordres (choix d'architecture de l'équipe).
        // Chaque batterie reçoit le bilan restant après la précédente : la première de la liste
        // a donc la priorité (ordre d'ajout, à faire évoluer si on veut une autre règle).
        double bilanResiduel = production - consommation;
        for (EquipementStockage stockage : stockages) {
            bilanResiduel = stockage.arbitrer(bilanResiduel, conditions, pas);
        }

        // Étape 3 : trace du pas pour les indicateurs et l'affichage
        historique.enregistrer(conditions.instant(), production, consommation);
        return bilanResiduel;
    }

    // ----- Negociable -----

    /**
     * Dépose une offre manuelle, mise en attente jusqu'au prochain pas (Agora la convertit en Ordre).
     * Refuse l'offre si le membre n'a pas de contrat, si sa quantité dépasse volumeMaxParPasKwh(),
     * ou (pour une vente) si le membre ne possède aucun équipement capable de produire.
     * La comparaison fine avec la production réelle du pas n'est pas faite ici : cette méthode
     * ne connaît ni la durée du pas ni la météo. Elle se fait côté Agora, qui dispose du bilan.
     *
     * @param offre l'offre à proposer
     * @throws OffreInvalideException si l'offre est incohérente pour ce membre
     */
    @Override
    public void proposerOffre(Offre offre) throws OffreInvalideException {
        if (offre == null) {
            throw new OffreInvalideException("Aucune offre fournie");
        }
        if (offre.type() == null) {
            throw new OffreInvalideException("Le sens de l'offre (vente ou achat) est inconnu");
        }
        // Sans contrat, Agora ignorerait de toute façon l'offre : autant la refuser tout de suite
        if (contrat == null) {
            throw new OffreInvalideException("Le membre " + id + " n'a aucun contrat avec Agora");
        }
        // Plafond propre à la catégorie de membre (foyer ou professionnel)
        if (offre.quantiteKwh() > volumeMaxParPasKwh()) {
            throw new OffreInvalideException("Quantité " + offre.quantiteKwh() + " kWh supérieure au maximum de "
                    + volumeMaxParPasKwh() + " kWh par pas pour ce membre");
        }
        // On ne peut pas vendre de l'énergie qu'on ne peut pas produire (ni stocker puis restituer)
        if (offre.type() == TypeOrdre.OFFRE && !possedeUnProducteur()) {
            throw new OffreInvalideException("Le membre " + id + " ne possède aucun équipement producteur : "
                    + "il ne peut pas vendre d'énergie");
        }
        if (offresEnAttente.contains(offre)) {
            throw new OffreInvalideException("Cette offre est déjà en attente");
        }
        offresEnAttente.add(offre);
    }

    /**
     * Le membre accepte une proposition d'Agora. Ne modifie pas la Transaction elle-même
     * (c'est Transaction.accepter) : enregistre seulement l'accord de ce côté.
     *
     * @param offre la proposition acceptée
     * @throws IllegalArgumentException si offre est null
     */
    @Override
    public void accepterOffre(Offre offre) {
        if (offre == null) {
            throw new IllegalArgumentException("L'offre acceptée est absente");
        }
        // Pas de doublon : accepter deux fois la même proposition n'a aucun effet de plus
        if (!offresAcceptees.contains(offre)) {
            offresAcceptees.add(offre);
        }
    }

    /**
     * Retire une offre en attente, non encore transformée en ordre.
     * Sans effet si l'offre n'est pas (ou plus) en attente : retirer deux fois est inoffensif.
     *
     * @param offre l'offre à retirer
     * @throws IllegalArgumentException si offre est null
     */
    @Override
    public void retirerOffre(Offre offre) {
        if (offre == null) {
            throw new IllegalArgumentException("L'offre à retirer est absente");
        }
        offresEnAttente.remove(offre);
    }

    /** @return une copie non modifiable des offres manuelles en attente */
    public List<Offre> offresEnAttente() {
        // Copie (et non vue) : Agora parcourt cette liste puis appelle viderOffresEnAttente().
        // Avec une vue, ce vidage pendant le parcours provoquerait une ConcurrentModificationException.
        return List.copyOf(offresEnAttente);
    }

    /** @return une copie non modifiable des propositions d'Agora acceptées par le membre */
    public List<Offre> offresAcceptees() {
        return List.copyOf(offresAcceptees);
    }

    /** Vide la liste des offres en attente ; appelé par AgoraEnergie.genererOrdres après conversion. */
    public void viderOffresEnAttente() {
        offresEnAttente.clear();
    }

    // ----- Contrepartie -----

    /** @return l'identifiant du membre */
    @Override
    public String identifiant() {
        return id;
    }

    /** Délègue à Compte.crediter. */
    @Override
    public void crediter(Montant montant) {
        compte.crediter(montant);
    }

    /** Délègue à Compte.debiter. */
    @Override
    public void debiter(Montant montant) throws SoldeInsuffisantException {
        compte.debiter(montant);
    }

    // ----- Liens et accesseurs -----

    /** @return le solde du compte (le Compte lui-même n'est pas exposé) */
    public Montant solde() {
        return compte.solde();
    }

    /** @return l'historique des relevés du membre */
    public Historique historique() {
        return historique;
    }

    /** @return le contrat du membre, ou null s'il n'en a pas encore */
    public Contrat contrat() {
        return contrat;
    }

    /**
     * Rattache le contrat (le contrat est créé après le membre).
     *
     * @param contrat le contrat de ce membre
     * @throws IllegalArgumentException si contrat est null ou ne désigne pas ce membre
     */
    public void setContrat(Contrat contrat) {
        if (contrat == null) {
            throw new IllegalArgumentException("Le contrat est absent");
        }
        // Un membre ne peut pas se voir attribuer le contrat de quelqu'un d'autre
        if (contrat.membre() != this) {
            throw new IllegalArgumentException("Ce contrat ne désigne pas le membre " + id);
        }
        this.contrat = contrat;
    }

    /** @return la zone du membre, ou null s'il n'est pas encore rattaché */
    public ZoneReseau zone() {
        return zone;
    }

    /**
     * Mémorise la zone. Appelée par ZoneReseau.ajouterMembre : n'appelez pas cette méthode
     * ailleurs, ajoutez plutôt le membre à la zone. Accepte null, pour détacher le membre
     * quand ZoneReseau.retirerMembre le retire.
     *
     * @param zone la zone à laquelle le membre appartient (ou null)
     */
    public void definirZone(ZoneReseau zone) {
        this.zone = zone;
    }

    /** @return le nom affiché */
    public String nom() {
        return nom;
    }

    /** Affichage lisible pour la CLI et les logs, ex. « MEMBRE-01 - Foyer Dupont (Résidentiel) ». */
    @Override
    public String toString() {
        return id + " - " + nom + " (" + categorie() + ")";
    }

    /**
     * Indique si au moins un équipement peut injecter de l'énergie (producteur, batterie, V2G).
     * Les stockages implémentent aussi Producteur, donc un seul test suffit.
     *
     * @return true si le membre peut vendre de l'énergie
     */
    private boolean possedeUnProducteur() {
        for (Equipement equipement : equipements()) {
            if (equipement instanceof Producteur) {
                return true;
            }
        }
        return false;
    }
}