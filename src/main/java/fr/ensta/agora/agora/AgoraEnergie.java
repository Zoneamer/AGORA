package fr.ensta.agora.agora;

import fr.ensta.agora.commun.Contrepartie;
import fr.ensta.agora.commun.Montant;
import fr.ensta.agora.commun.Offre;
import fr.ensta.agora.commun.TypeOrdre;
import fr.ensta.agora.contrat.Contrat;
import fr.ensta.agora.contrat.StrategieTarification;
import fr.ensta.agora.exception.CapaciteReseauDepasseeException;
import fr.ensta.agora.exception.ContratExpireException;
import fr.ensta.agora.exception.OffreInvalideException;
import fr.ensta.agora.exception.SoldeInsuffisantException;
import fr.ensta.agora.marche.MarcheEnergie;
import fr.ensta.agora.marche.Ordre;
import fr.ensta.agora.marche.StatutTransaction;
import fr.ensta.agora.marche.Transaction;
import fr.ensta.agora.membre.Compte;
import fr.ensta.agora.membre.MembreCommunaute;
import fr.ensta.agora.reseau.ReseauElectrique;
import fr.ensta.agora.reseau.ReseauExterne;
import fr.ensta.agora.reseau.ZoneReseau;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * L'opérateur central de la communauté. Il a un contrat avec chaque membre,
 * collecte leurs bilans, alimente le carnet d'ordres, répartit l'énergie
 * (zone par zone, puis entre zones, puis le résidu), facture et encaisse la marge
 * qui finance la maintenance.
 * Il est lui-même une Contrepartie : il peut racheter les surplus.
 */
public class AgoraEnergie implements Contrepartie {

    /** Solde minimal du compte de maintenance : Agora avance l'argent des surplus rachetés. */
    private static final Montant DECOUVERT_MAINTENANCE = Montant.de(-1_000_000);

    private final String id;
    private final Compte compteMaintenance;
    private final MarcheEnergie marche;
    private final ReseauElectrique reseau;
    private final ReseauExterne reseauExterne;
    private final Map<String, Contrat> contrats; // clé = identifiant du membre
    private Duration dureePas;                   // durée du pas courant, reçue par collecterBilans
    private long compteurOrdres;                 // sert à fabriquer les identifiants d'ordres

    /**
     * Les deux côtés financiers d'une transaction, calculés avant tout mouvement d'argent.
     *
     * @param du   somme à débiter à l'acheteur
     * @param recu somme à créditer au vendeur
     */
    private record Reglement(Montant du, Montant recu) {
    }

    /**
     * Crée l'opérateur. Son compte de maintenance est créé ici, à 0 €,
     * avec un seuil de découvert élevé (il avance l'argent des surplus rachetés).
     *
     * @param id            identifiant d'Agora (ex. "AGORA")
     * @param reseau        le graphe des zones et des lignes
     * @param reseauExterne EDF, qui couvre automatiquement les déficits
     * @param marche        le carnet d'ordres
     */
    public AgoraEnergie(String id, ReseauElectrique reseau, ReseauExterne reseauExterne, MarcheEnergie marche) {
        this.id = id;
        this.reseau = reseau;
        this.reseauExterne = reseauExterne;
        this.marche = marche;
        this.compteMaintenance = new Compte(id, Montant.zero(), DECOUVERT_MAINTENANCE);
        this.contrats = new HashMap<>();
        this.dureePas = Duration.ofHours(1);
    }

    /**
     * Enregistre le contrat d'un membre (un contrat par membre).
     * Remplace l'éventuel ancien contrat de ce membre.
     *
     * @param contrat le contrat à enregistrer
     */
    public void enregistrerContrat(Contrat contrat) {
        if (contrat == null) {
            throw new IllegalArgumentException("Le contrat à enregistrer est absent");
        }
        contrats.put(contrat.membre().identifiant(), contrat);
    }

    /**
     * Retrouve le contrat d'un membre.
     *
     * @param membre le membre concerné
     * @return son contrat
     * @throws IllegalArgumentException si le membre n'a aucun contrat enregistré
     */
    public Contrat contratDe(MembreCommunaute membre) {
        Contrat contrat = contrats.get(membre.identifiant());
        if (contrat == null) {
            throw new IllegalArgumentException("Aucun contrat enregistré pour " + membre.identifiant());
        }
        return contrat;
    }

    /**
     * ÉTAPE 1 d'un pas : demande à chaque membre de chaque zone son bilan net
     * (production − consommation) pour la durée du pas, en utilisant la météo
     * courante de sa zone. Positif = surplus, négatif = déficit.
     *
     * @param instant instant simulé du pas
     * @param pas     durée du pas (heure ou jour)
     * @return le bilan en kWh de chaque membre
     */
    public Map<MembreCommunaute, Double> collecterBilans(Instant instant, Duration pas) {
        // repartir ne reçoit pas la durée du pas, mais en a besoin pour convertir les kW en kWh
        this.dureePas = pas;
        // LinkedHashMap : l'ordre de parcours est toujours le même, donc la simulation est reproductible
        Map<MembreCommunaute, Double> bilans = new LinkedHashMap<>();
        for (ZoneReseau zone : reseau.zones()) {
            for (MembreCommunaute membre : zone.membres()) {
                bilans.put(membre, membre.bilanNet(zone.conditions(), pas));
            }
        }
        return bilans;
    }

    /**
     * ÉTAPE 2 d'un pas : transforme les bilans en Ordres publiés dans le carnet.
     * Bilan > 0 donne un Ordre OFFRE, bilan < 0 donne un Ordre DEMANDE, 0 ne donne rien.
     * Le prix limite vient du contrat du membre (prixVente ou prixAchat).
     * Les offres manuelles en attente chez les membres (Negociable) sont aussi converties.
     * Un membre dont le contrat est expiré est ignoré.
     *
     * @param bilans  résultat de collecterBilans
     * @param instant instant du pas
     * @return les membres écartés car leur contrat est expiré (pour créer des alertes CONTRAT_DEFAUT)
     */
    public List<MembreCommunaute> genererOrdres(Map<MembreCommunaute, Double> bilans, Instant instant) {
        // 1. Séparer les membres actifs des membres sans contrat valide
        List<MembreCommunaute> ecartes = new ArrayList<>();
        List<MembreCommunaute> actifs = new ArrayList<>();
        double offreTotale = 0.0;
        double demandeTotale = 0.0;
        for (Map.Entry<MembreCommunaute, Double> entree : bilans.entrySet()) {
            MembreCommunaute membre = entree.getKey();
            Contrat contrat = contrats.get(membre.identifiant());
            System.out.println(
                    membre.identifiant()
                            + " | Bilan : " + entree.getValue()
                            + " | Contrat : " + contrat
                            + " | Instant : " + instant
            );

            if (contrat == null || !contrat.estValide(instant)) {
                ecartes.add(membre);
                continue;
            }
            System.out.println(
                    "Membre actif : " + membre.identifiant()
            );
            actifs.add(membre);
            double bilan = entree.getValue();
            offreTotale += Math.max(0.0, bilan);
            demandeTotale += Math.max(0.0, -bilan);
        }
        // 2. Informer les tarifs AVANT de lire le moindre prix, sinon les premiers membres
        //    traités n'auraient pas le même prix que les derniers
        actualiserTarifs(actifs, offreTotale, demandeTotale, instant);
        // 3. Publier les ordres
        for (MembreCommunaute membre : actifs) {
            publierOrdres(membre, bilans.get(membre), instant);
            membre.viderOffresEnAttente();
        }
        return ecartes;
    }

    /**
     * ÉTAPES 3, 4 et 5 d'un pas : la répartition proprement dite.
     * Niveau 1 : marche.apparier(zone) pour chaque zone.
     * Niveau 2 : marche.apparierInterZones(reseau) sur les soldes restants.
     * Niveau 3 : les offres restantes sont rachetées par Agora (absorberSurplus),
     * les demandes restantes sont servies par EDF (comblerDeficit).
     * Chaque Transaction proposée est exécutée ou rejetée selon la capacité du réseau.
     * À la fin, le carnet est vidé.
     *
     * @param instant instant du pas
     * @return toutes les transactions créées pendant ce pas, tous statuts confondus
     */
    public List<Transaction> repartir(Instant instant) {
        List<Transaction> transactions = new ArrayList<>();
        // Niveau 1 : échanges à l'intérieur de chaque zone
        for (ZoneReseau zone : reseau.zones()) {
            executerToutes(marche.apparier(zone), transactions);
        }
        // Niveau 2 : échanges entre zones, sur ce qui reste
        executerToutes(marche.apparierInterZones(reseau), transactions);
        // Niveau 3 : Agora rachète les surplus, EDF couvre les déficits
        //for (Ordre offre : marche.offresRestantes()) {
        //    executerToutes(List.of(absorberSurplus(offre, instant)), transactions);
        //}
        for (Ordre demande : marche.demandesRestantes()) {
            executerToutes(List.of(comblerDeficit(demande, instant)), transactions);
        }
        marche.viderCarnet();
        return transactions;
    }

    /**
     * Niveau 3, cas surplus : Agora rachète à un membre ce qui n'a pas trouvé preneur.
     * Vendeur = le membre, acheteur = Agora, au prixVente du contrat du membre (0,12 €/kWh).
     * Il n'y a pas de pertes de ligne : l'énergie n'est pas transportée plus loin.
     *
     * @param offreRestante l'ordre d'offre dont il reste une quantité non appariée
     * @param instant       instant du pas
     * @return la Transaction créée, encore PROPOSEE (repartir l'exécute ensuite)
     */
    public Transaction absorberSurplus(Ordre offreRestante, Instant instant) {
        double kwh = offreRestante.quantiteRestanteKwh();
        Transaction transaction = new Transaction(offreRestante.membre(), this, offreRestante, null,
                kwh, kwh, null, instant);
        offreRestante.consommer(kwh);
        return transaction;
    }

    /**
     * Niveau 3, cas déficit : EDF prend automatiquement le relais.
     * Vendeur = ReseauExterne, acheteur = le membre, au prixAchat du contrat du membre (0,14 €/kWh).
     *
     * @param demandeRestante l'ordre de demande dont il reste une quantité non servie
     * @param instant         instant du pas
     * @return la Transaction créée, encore PROPOSEE (repartir l'exécute ensuite)
     */
    public Transaction comblerDeficit(Ordre demandeRestante, Instant instant) {
        double kwh = demandeRestante.quantiteRestanteKwh();
        Transaction transaction = new Transaction(reseauExterne, demandeRestante.membre(), null, demandeRestante,
                kwh, kwh, null, instant);
        demandeRestante.consommer(kwh);
        return transaction;
    }

    /**
     * Règle financièrement une Transaction exécutée, en s'appuyant sur les Contrats.
     * L'acheteur paie le prixAchat de son contrat sur la quantité INJECTÉE
     * (les pertes en ligne sont donc à sa charge).
     * Le vendeur reçoit le prixVente de son contrat sur la même quantité.
     * L'écart est la marge d'Agora, créditée sur son compte de maintenance.
     * Si l'un des deux est Agora ou EDF, seul l'autre côté est facturé.
     *
     * @param transaction la transaction EXECUTEE à facturer
     * @return la marge encaissée par Agora sur cette transaction
     * @throws SoldeInsuffisantException si l'acheteur ne peut pas payer
     */
    public Montant facturer(Transaction transaction) throws SoldeInsuffisantException {
        if (transaction.statut() != StatutTransaction.EXECUTEE || transaction.montantPaye() != null) {
            throw new IllegalStateException("La transaction " + transaction.id()
                    + " n'est pas exécutée ou est déjà facturée");
        }
        Reglement reglement = calculerReglement(transaction);
        Montant marge = reglement.du().soustraire(reglement.recu());
        // Le débit passe en premier : s'il est refusé, personne n'a encore été payé
        transaction.acheteur().debiter(reglement.du());
        transaction.vendeur().crediter(reglement.recu());
        encaisserMarge(marge);
        // La transaction ne garde que l'argent des membres : 0 du côté d'Agora ou d'EDF
        transaction.enregistrerReglement(
                aUnContrat(transaction.acheteur()) ? reglement.du() : Montant.zero(),
                aUnContrat(transaction.vendeur()) ? reglement.recu() : Montant.zero());
        return marge;
    }

    /**
     * @return le solde actuel du compte de maintenance d'Agora (marge cumulée)
     */
    public Montant soldeMaintenance() {
        return compteMaintenance.solde();
    }

    /**
     * Étape interne de repartir() : tente d'exécuter une Transaction PROPOSEE.
     * Vérifie la capacité des transformateurs et des lignes du chemin.
     * Si tout passe, statut EXECUTEE puis facturer(). Si CapaciteReseauDepasseeException,
     * statut REJETEE_RESEAU (une alerte SURCHARGE sera créée par le gestionnaire).
     * Si l'acheteur ne peut pas payer, statut ANNULEE. Dans ces deux cas, les quantités
     * sont remises dans les ordres pour le niveau suivant.
     *
     * @param transaction la transaction à exécuter
     * @return true si exécutée, false si rejetée par le réseau ou annulée
     */
    private boolean executerTransaction(Transaction transaction) {
        // La solvabilité est testée avant l'exécution, car EXECUTEE est un statut définitif
        if (!peutPayer(transaction.acheteur(), calculerReglement(transaction).du())) {
            transaction.annuler();
            restituerQuantites(transaction);
            return false;
        }
        try {
            faireTransiter(transaction);
        } catch (CapaciteReseauDepasseeException e) {
            transaction.rejeterReseau();
            restituerQuantites(transaction);
            return false;
        }
        transaction.executer();
        try {
            facturer(transaction);
        } catch (SoldeInsuffisantException e) {
            throw new IllegalStateException("Solde vérifié mais débit refusé : " + transaction.id(), e);
        }
        return true;
    }

    /** @return "AGORA" (ou l'id donné à la construction) */
    @Override
    public String identifiant() {
        return id;
    }

    /**
     * Crédite le compte de maintenance (marge ou revenu d'Agora).
     *
     * @param montant la somme à créditer
     */
    @Override
    public void crediter(Montant montant) {
        compteMaintenance.crediter(montant);
    }

    /**
     * Débite le compte de maintenance (ex. rachat d'un surplus).
     *
     * @param montant la somme à débiter
     * @throws SoldeInsuffisantException si le découvert autorisé d'Agora est dépassé
     */
    @Override
    public void debiter(Montant montant) throws SoldeInsuffisantException {
        compteMaintenance.debiter(montant);
    }

    // ----- Étapes internes de genererOrdres -----

    /**
     * Appelle les crochets de chaque tarif : d'abord l'équilibre du marché, puis toutes les
     * propositions manuelles. Une stratégie partagée par plusieurs contrats n'est prévenue qu'une fois.
     *
     * @param membres       membres dont le contrat est valide
     * @param offreTotale   somme des surplus en kWh
     * @param demandeTotale somme des déficits en kWh
     * @param instant       instant du pas
     */
    private void actualiserTarifs(List<MembreCommunaute> membres, double offreTotale,
                                  double demandeTotale, Instant instant) {
        Set<StrategieTarification> tarifs = Collections.newSetFromMap(new IdentityHashMap<>());
        for (MembreCommunaute membre : membres) {
            tarifs.add(contratDe(membre).tarif());
        }
        for (StrategieTarification tarif : tarifs) {
            tarif.actualiserMarche(offreTotale, demandeTotale, instant);
            for (MembreCommunaute membre : membres) {
                for (Offre offre : membre.offresEnAttente()) {
                    tarif.enregistrerPropositionManuelle(offre.type(), offre.prixLimite());
                }
            }
        }
    }

    /**
     * Publie les ordres d'un membre. Ses offres manuelles sont servies d'abord, à leur prix limite,
     * dans la limite du bilan réel : on ne vend pas deux fois la même énergie. Le reste du bilan
     * donne un ordre automatique au prix du contrat.
     *
     * @param membre  membre dont le contrat est valide
     * @param bilan   son bilan net en kWh
     * @param instant instant du pas
     */
    private void publierOrdres(MembreCommunaute membre, double bilan, Instant instant) {
        TypeOrdre sens = (bilan > 0) ? TypeOrdre.OFFRE : TypeOrdre.DEMANDE;
        double reste = Math.abs(bilan);
        for (Offre offre : membre.offresEnAttente()) {
            if (offre.type() == sens) {
                double kwh = Math.min(reste, offre.quantiteKwh());
                publier(sens, membre, kwh, offre.prixLimite(), instant);
                reste -= kwh;
            }
        }
        try {
            Contrat contrat = contratDe(membre);
            Montant prix = (sens == TypeOrdre.OFFRE) ? contrat.prixVente(instant) : contrat.prixAchat(instant);
            publier(sens, membre, reste, prix, instant);
        } catch (ContratExpireException e) {
            throw new IllegalStateException("Contrat vérifié mais expiré : " + membre.identifiant(), e);
        }
    }

    /**
     * Crée un ordre et l'ajoute au carnet ; une quantité nulle (à la tolérance près) ne donne rien.
     *
     * @param sens    OFFRE ou DEMANDE
     * @param membre  membre concerné
     * @param kwh     quantité en kWh
     * @param prix    prix limite en €/kWh
     * @param instant instant du pas
     */
    private void publier(TypeOrdre sens, MembreCommunaute membre, double kwh, Montant prix, Instant instant) {
        if (kwh <= Ordre.TOLERANCE_KWH) {
            return;
        }
        compteurOrdres++;
        String idOrdre = String.format("ORD-%04d", compteurOrdres);
        try {
            marche.publier(new Ordre(idOrdre, sens, membre, kwh, prix, instant));
        } catch (OffreInvalideException e) {
            throw new IllegalStateException("Ordre généré par Agora refusé par le carnet", e);
        }
    }

    // ----- Étapes internes de repartir -----

    /**
     * Exécute des transactions proposées et les ajoute toutes au journal du pas, même refusées.
     *
     * @param proposees transactions à exécuter
     * @param journal   liste des transactions du pas, complétée ici
     */
    private void executerToutes(List<Transaction> proposees, List<Transaction> journal) {
        for (Transaction transaction : proposees) {
            executerTransaction(transaction);
            journal.add(transaction);
        }
    }

    /**
     * Fait passer l'énergie dans les transformateurs et les lignes. Tout est vérifié avant le premier
     * enregistrement, donc un refus ne laisse aucun flux partiel.
     * Un échange avec Agora ou EDF (niveau 3) n'occupe pas le réseau local : c'est ce qui garantit
     * une issue à l'énergie refusée aux niveaux 1 et 2.
     *
     * @param transaction la transaction à faire transiter
     * @throws CapaciteReseauDepasseeException si un élément du trajet est saturé
     */
    private void faireTransiter(Transaction transaction) throws CapaciteReseauDepasseeException {
        if (transaction.ordreOffre() == null || transaction.ordreDemande() == null) {
            return;
        }
        ZoneReseau depart = transaction.ordreOffre().zone();
        ZoneReseau arrivee = transaction.ordreDemande().zone();
        double injectee = transaction.quantiteInjectee();
        if (depart == arrivee) {
            depart.accepterFlux(injectee, dureePas);
            return;
        }
        double livree = transaction.quantiteLivree();
        depart.verifierCapacite(injectee, dureePas);
        arrivee.verifierCapacite(livree, dureePas);
        transaction.chemin().accepter(injectee, dureePas); // vérifie toutes ses lignes avant d'enregistrer
        depart.accepterFlux(injectee, dureePas);
        arrivee.accepterFlux(livree, dureePas);
    }

    /**
     * Remet dans les ordres l'énergie d'une transaction qui n'a pas eu lieu.
     *
     * @param transaction transaction rejetée ou annulée
     */
    private void restituerQuantites(Transaction transaction) {
        if (transaction.ordreOffre() != null) {
            transaction.ordreOffre().restituer(transaction.quantiteInjectee());
        }
        if (transaction.ordreDemande() != null && transaction.quantiteLivree() > 0) {
            transaction.ordreDemande().restituer(transaction.quantiteLivree());
        }
    }

    // ----- Étapes internes de facturer -----

    /**
     * Calcule ce que l'acheteur doit et ce que le vendeur reçoit, sans rien débiter.
     * Agora et EDF n'ont pas de contrat : ils paient ou reçoivent le montant de l'autre partie.
     *
     * @param transaction la transaction concernée
     * @return les deux montants
     */

    private Reglement calculerReglement(Transaction transaction) {
        Contrat contratAcheteur = contrats.get(transaction.acheteur().identifiant());
        Contrat contratVendeur = contrats.get(transaction.vendeur().identifiant());
        if (contratAcheteur == null && contratVendeur == null) {
            throw new IllegalArgumentException("Aucun membre sous contrat dans " + transaction.id());
        }
        try {
            Montant du = (contratAcheteur != null) ? contratAcheteur.facturer(transaction) : null;
            Montant recu = (contratVendeur != null) ? contratVendeur.facturer(transaction) : null;
            return new Reglement(du != null ? du : recu, recu != null ? recu : du);
        } catch (ContratExpireException e) {
            throw new IllegalStateException("Contrat expiré pour " + transaction.id(), e);
        }
    }


    /**
     * @param contrepartie une partie de transaction
     * @return true si c'est un membre sous contrat (et non Agora ou EDF)
     */
    private boolean aUnContrat(Contrepartie contrepartie) {
        return contrats.containsKey(contrepartie.identifiant());
    }

    /**
     * Teste si une contrepartie peut payer. Contrepartie n'expose pas cette question : on fait donc
     * un débit d'essai, aussitôt remboursé.
     *
     * @param payeur  contrepartie à tester
     * @param montant somme à payer
     * @return true si le débit est possible
     */
    private boolean peutPayer(Contrepartie payeur, Montant montant) {
        try {
            payeur.debiter(montant);
            payeur.crediter(montant);
            return true;
        } catch (SoldeInsuffisantException e) {
            return false;
        }
    }

    /**
     * Porte la marge au compte de maintenance. Elle est négative si le contrat du vendeur est
     * plus généreux que celui de l'acheteur : Agora paie alors la différence.
     *
     * @param marge somme due par l'acheteur moins somme reçue par le vendeur
     * @throws SoldeInsuffisantException si le découvert autorisé d'Agora est dépassé
     */
    private void encaisserMarge(Montant marge) throws SoldeInsuffisantException {
        if (marge.estNegatif()) {
            debiter(marge.oppose());
        } else {
            crediter(marge);
        }
    }
}
