package fr.ensta.agora.ui.cli;

import fr.ensta.agora.agora.AgoraEnergie;
import fr.ensta.agora.commun.Montant;
import fr.ensta.agora.commun.Offre;
import fr.ensta.agora.commun.TypeOrdre;
import fr.ensta.agora.contrat.Contrat;
import fr.ensta.agora.contrat.PrixFixe;
import fr.ensta.agora.equipement.BatterieDomestique;
import fr.ensta.agora.equipement.ChauffeEau;
import fr.ensta.agora.equipement.ConsommateurPassif;
import fr.ensta.agora.equipement.Eolienne;
import fr.ensta.agora.equipement.Equipement;
import fr.ensta.agora.equipement.PanneauSolaire;
import fr.ensta.agora.exception.OffreInvalideException;
import fr.ensta.agora.marche.StatutTransaction;
import fr.ensta.agora.marche.Transaction;
import fr.ensta.agora.membre.Historique;
import fr.ensta.agora.membre.MembreCommunaute;
import fr.ensta.agora.membre.ProsommateurProfessionnel;
import fr.ensta.agora.membre.ProsommateurResidentiel;
import fr.ensta.agora.reseau.ConditionsEnvironnementales;
import fr.ensta.agora.reseau.LigneElectrique;
import fr.ensta.agora.reseau.ReseauElectrique;
import fr.ensta.agora.reseau.ZoneReseau;
import fr.ensta.agora.simulation.AlerteReseau;
import fr.ensta.agora.simulation.EcouteurSimulation;
import fr.ensta.agora.simulation.GestionnaireCommunaute;
import fr.ensta.agora.simulation.IndicateursPerformance;
import fr.ensta.agora.simulation.ResultatPas;

import java.io.PrintStream;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Scanner;
import java.util.function.Function;

/**
 * Interface en ligne de commande : à développer EN PREMIER, avant la version JavaFX.
 * Elle dépend du domaine, jamais l'inverse : GestionnaireCommunaute ne la connaît que par
 * l'interface EcouteurSimulation. Elle ne contient aucune logique métier, seulement de
 * l'affichage et de la lecture d'entrées. Toute règle (validation d'une offre, calcul
 * d'un prix) reste dans le domaine : la CLI attrape les exceptions et affiche leur message.
 * Le clavier et l'écran sont injectés (Scanner, PrintStream) pour pouvoir tester la CLI
 * avec des flux simulés.
 *
 * Menu prévu :
 *  1. Exécuter un pas            5. Voir les transactions récentes
 *  2. Lancer N pas               6. Voir les alertes
 *  3. Voir les zones             7. Voir les indicateurs
 *  4. Voir un membre             8. Proposer une offre manuelle
 *                                9. Suggérer un membre
 *                               10. Créer un membre
 *                               11. Ajouter un équipement
 *  0. Quitter
 */
public class ConsoleApp implements EcouteurSimulation {

    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneOffset.UTC);
    /** Numéro du dernier choix du menu. */
    private static final int CHOIX_MAX = 11;
    /** Nombre maximal de pas par lancement (plus d'un an en pas horaires). */
    private static final int PAS_MAX = 10_000;
    /** Nombre de transactions ou de relevés affichés. */
    private static final int NB_RECENTS = 10;
    /** Durée du contrat d'un membre créé en console. */
    private static final Duration DUREE_CONTRAT = Duration.ofDays(365);

    private final GestionnaireCommunaute gestionnaire;
    private final ReseauElectrique reseau;
    private final AgoraEnergie agora;
    private final Scanner entree;
    private final PrintStream sortie;

    /**
     * Branche la CLI sur la simulation et s'enregistre comme observateur
     * (gestionnaire.ajouterEcouteur(this)).
     *
     * @param gestionnaire la simulation à piloter
     * @param reseau       le réseau, pour lister les zones et les membres
     * @param agora        l'opérateur, pour afficher la marge de maintenance
     * @param entree       source des saisies (ex. new Scanner(System.in))
     * @param sortie       destination de l'affichage (ex. System.out)
     * @throws IllegalArgumentException si un paramètre est null
     */
    public ConsoleApp(GestionnaireCommunaute gestionnaire, ReseauElectrique reseau, AgoraEnergie agora,
                      Scanner entree, PrintStream sortie) {
        if (gestionnaire == null || reseau == null || agora == null || entree == null || sortie == null) {
            throw new IllegalArgumentException("Gestionnaire, réseau, Agora, entrée et sortie sont obligatoires");
        }
        this.gestionnaire = gestionnaire;
        this.reseau = reseau;
        this.agora = agora;
        this.entree = entree;
        this.sortie = sortie;
        gestionnaire.ajouterEcouteur(this);
    }

    /**
     * Boucle principale : affiche le menu, lit un choix, exécute l'action, recommence
     * jusqu'à ce que l'utilisateur choisisse 0. Une saisie invalide ou une AgoraException ne
     * doit jamais arrêter le programme : on affiche un message et on revient au menu.
     */
    public void demarrer() {
        sortie.println("AGORA-ÉNERGIE - simulateur de communauté énergétique");
        try {
            boolean continuer = true;
            while (continuer) {
                afficherMenu();
                continuer = executerChoix(lireEntier("Votre choix : ", 0, CHOIX_MAX));
            }
        } catch (NoSuchElementException e) {
            // Fin des saisies (Ctrl+D, ou fichier d'entrée terminé) : on quitte proprement
            sortie.println();
        }
        sortie.println("Au revoir.");
    }

    /**
     * Observateur : appelé par le gestionnaire à la fin de chaque pas. Affiche un résumé
     * (voir formaterResultatPas). Ne modifie rien dans le domaine.
     */
    @Override
    public void pasTermine(ResultatPas resultat) {
        sortie.println(formaterResultatPas(resultat));
    }

    /** Observateur : affiche un message de fin et un résumé des indicateurs. */
    @Override
    public void simulationTerminee() {
        sortie.println("\n--- Simulation terminée ---");
        actionAfficherIndicateurs();
    }

    // ----- Actions du menu -----

    /** Choix 1 : gestionnaire.executerPas(). L'affichage vient de pasTermine. */
    private void actionExecuterPas() {
        gestionnaire.executerPas();
    }

    /** Choix 2 : demande un nombre de pas strictement positif, puis gestionnaire.lancerSimulation(n). */
    private void actionLancerSimulation() {
        gestionnaire.lancerSimulation(lireEntier("Nombre de pas : ", 1, PAS_MAX));
    }

    /**
     * Choix 3 : pour chaque zone du réseau, affiche son identifiant, le nombre de membres,
     * la capacité du transformateur, le flux du pas courant et la météo courante.
     */
    private void actionAfficherZones() {
        for (ZoneReseau zone : reseau.zones()) {
            sortie.println(texte("%s : %d membre(s), transformateur %.1f kW, flux du dernier pas %.2f kWh",
                    zone.id(), zone.membres().size(), zone.capaciteTransformateurKw(), zone.fluxPasKwh()));
            ConditionsEnvironnementales meteo = zone.conditions();
            if (meteo == null) {
                sortie.println("    météo : inconnue avant le premier pas");
            } else {
                sortie.println(texte("    météo : soleil %.0f W/m², vent %.1f m/s, %.1f °C",
                        meteo.ensoleillement(), meteo.vitesseVent(), meteo.temperature()));
            }
            for (MembreCommunaute membre : zone.membres()) {
                sortie.println("    - " + membre + ", solde " + membre.solde());
            }
        }
        for (LigneElectrique ligne : reseau.lignes()) {
            sortie.println(texte("%s : %s <-> %s, %.1f km, %.1f kW, flux du dernier pas %.2f kWh", ligne.id(),
                    ligne.zoneA().id(), ligne.zoneB().id(), ligne.longueurKm(), ligne.capaciteKw(), ligne.fluxPasKwh()));
        }
    }

    /**
     * Choix 4 : fait choisir un membre (choisirMembre), puis affiche son identifiant, sa catégorie,
     * son solde, ses équipements et son dernier relevé d'historique.
     */
    private void actionAfficherMembre() {
        MembreCommunaute membre = choisirMembre();
        sortie.println(membre);
        sortie.println("    solde : " + membre.solde());
        sortie.println("    économie depuis le début : " + gestionnaire.indicateurs().economieMembre(membre));
        sortie.println("    équipements :");
        if (membre.equipements().isEmpty()) {
            sortie.println("      aucun");
        }
        for (Equipement equipement : membre.equipements()) {
            sortie.println(texte("      - %s (%s, %.2f kW)", equipement.id(),
                    equipement.getClass().getSimpleName(), equipement.puissanceNominale()));
        }
        List<Historique.Releve> releves = membre.historique().releves();
        sortie.println("    derniers relevés :");
        if (releves.isEmpty()) {
            sortie.println("      aucun pas exécuté");
        }
        for (Historique.Releve releve : derniers(releves)) {
            sortie.println(texte("      %s : production %.2f kWh, consommation %.2f kWh",
                    DATE.format(releve.instant()), releve.productionKwh(), releve.consommationKwh()));
        }
    }

    /** Choix 5 : affiche les N dernières transactions de gestionnaire.historiqueTransactions(). */
    private void actionAfficherTransactions() {
        List<Transaction> historique = gestionnaire.historiqueTransactions();
        if (historique.isEmpty()) {
            sortie.println("Aucune transaction pour l'instant.");
        }
        for (Transaction transaction : derniers(historique)) {
            sortie.println(formaterTransaction(transaction));
        }
    }

    /** Choix 6 : affiche gestionnaire.alertes(), la plus récente en dernier. */
    private void actionAfficherAlertes() {
        List<AlerteReseau> alertes = gestionnaire.alertes();
        if (alertes.isEmpty()) {
            sortie.println("Aucune alerte.");
        }
        for (AlerteReseau alerte : alertes) {
            sortie.println(alerte);
        }
    }

    /**
     * Choix 7 : affiche le taux d'autoconsommation, les économies de la communauté, l'énergie
     * rachetée par Agora, l'énergie fournie par EDF, les pertes et agora.soldeMaintenance().
     */
    private void actionAfficherIndicateurs() {
        IndicateursPerformance indicateurs = gestionnaire.indicateurs();
        sortie.println(texte("Autoconsommation collective : %.1f %%", indicateurs.tauxAutoconsommation() * 100));
        sortie.println("Économies de la communauté  : " + indicateurs.economieCommunaute());
        sortie.println(texte("Production / consommation   : %.2f / %.2f kWh",
                indicateurs.productionTotaleKwh(), indicateurs.consommationTotaleKwh()));
        sortie.println(texte("Énergie rachetée par Agora  : %.2f kWh", indicateurs.energieRacheteeParAgoraKwh()));
        sortie.println(texte("Énergie fournie par EDF     : %.2f kWh", indicateurs.energieFournieParEdfKwh()));
        sortie.println(texte("Pertes en ligne             : %.2f kWh", indicateurs.pertesTotalesKwh()));
        sortie.println("Compte de maintenance Agora : " + agora.soldeMaintenance());
    }

    /**
     * Choix 8 : fait choisir un membre, le sens (vente ou achat), la quantité en kWh et le prix
     * limite, construit une Offre puis appelle membre.proposerOffre(offre). Les erreurs de
     * validation (OffreInvalideException) sont affichées, pas relancées.
     */
    private void actionProposerOffre() {
        MembreCommunaute membre = choisirMembre();
        int sens = lireEntier("1. Vendre   2. Acheter : ", 1, 2);
        double kwh = lireDecimal("Quantité (kWh) : ");
        double prix = lireDecimal("Prix limite (€/kWh) : ");
        try {
            membre.proposerOffre(new Offre(sens == 1 ? TypeOrdre.OFFRE : TypeOrdre.DEMANDE, kwh, Montant.de(prix)));
            sortie.println("Offre enregistrée : elle sera traitée au prochain pas.");
        } catch (OffreInvalideException e) {
            sortie.println("Offre refusée : " + e.getMessage());
        }
    }

    /**
     * Choix 9 : fait choisir une zone et une quantité (positive pour un excédent, négative pour un
     * déficit), puis affiche le résultat de gestionnaire.suggererMembre(zone, kwh)
     * ou un message si personne ne convient.
     */
    private void actionSuggererMembre() {
        ZoneReseau zone = choisirZone();
        double kwh = lireDecimal("Quantité en kWh (positive = excédent, négative = déficit) : ");
        Optional<MembreCommunaute> conseil = gestionnaire.suggererMembre(zone, kwh);
        if (conseil.isPresent()) {
            sortie.println("Membre conseillé : " + conseil.get());
        } else {
            sortie.println("Personne ne convient (il faut au moins un pas exécuté et une quantité non nulle).");
        }
    }

    /**
     * Choix 10 : crée un membre dans une zone, avec un contrat d'un an au tarif fixe standard.
     * L'identifiant est attribué automatiquement.
     */
    private void actionCreerMembre() {
        ZoneReseau zone = choisirZone();
        int type = lireEntier("1. Résidentiel   2. Professionnel : ", 1, 2);
        String nom = lireTexte("Nom : ");
        Montant solde = Montant.de(lireDecimal("Solde initial (€) : "));
        String id = prochainIdMembre();
        MembreCommunaute membre;
        if (type == 1) {
            membre = new ProsommateurResidentiel(id, nom, solde, lireEntier("Nombre d'occupants : ", 1, 20));
        } else {
            Montant decouvert = Montant.de(lireDecimal("Découvert autorisé (€, négatif ou nul) : "));
            double volume = lireDecimal("Volume maximal par pas (kWh) : ");
            membre = new ProsommateurProfessionnel(id, nom, solde, decouvert, volume,
                    lireTexte("Secteur d'activité : "));
        }
        zone.ajouterMembre(membre);
        Instant debut = gestionnaire.horloge().instantCourant();
        Contrat contrat = new Contrat("CTR-" + id, membre, debut, debut.plus(DUREE_CONTRAT), PrixFixe.standard());
        membre.setContrat(contrat);
        agora.enregistrerContrat(contrat);
        sortie.println("Membre créé : " + membre + ". Ajoutez-lui des équipements avec le choix 11.");
    }

    /** Choix 11 : fait choisir un membre et un type d'équipement, demande ses paramètres et l'ajoute. */
    private void actionAjouterEquipement() {
        MembreCommunaute membre = choisirMembre();
        sortie.println("1. Panneau solaire   2. Éolienne   3. Batterie   4. Chauffe-eau   5. Consommateur permanent");
        int type = lireEntier("Type d'équipement : ", 1, 5);
        double puissance = lireDecimal("Puissance (kW) : ");
        Equipement equipement = switch (type) {
            case 1 -> new PanneauSolaire(prochainIdEquipement(membre, "PV"), puissance,
                    lireDecimal("Surface (m²) : "), lireDecimal("Rendement (0 à 1, ex. 0,2) : "));
            case 2 -> new Eolienne(prochainIdEquipement(membre, "EOL"), puissance,
                    lireDecimal("Vent de démarrage (m/s, ex. 3) : "), lireDecimal("Vent nominal (m/s, ex. 12) : "),
                    lireDecimal("Vent de coupure (m/s, ex. 25) : "));
            case 3 -> new BatterieDomestique(prochainIdEquipement(membre, "BAT"), puissance,
                    lireDecimal("Capacité (kWh) : "), lireDecimal("Niveau initial (kWh) : "),
                    lireDecimal("Rendement (0 à 1, ex. 0,95) : "), lireEntier("Cycles maximum : ", 1, 100_000));
            case 4 -> new ChauffeEau(prochainIdEquipement(membre, "CE"), puissance,
                    Duration.ofHours(lireEntier("Durée d'un cycle (h) : ", 1, 24)),
                    lireDecimal("Volume (litres) : "), lireDecimal("Température cible (°C) : "));
            default -> new ConsommateurPassif(prochainIdEquipement(membre, "CONSO"), puissance,
                    lireDecimal("Part du temps en marche (0 à 1) : "));
        };
        membre.ajouterEquipement(equipement);
        sortie.println("Équipement " + equipement.id() + " ajouté à " + membre.nom() + ".");
    }

    /**
     * Exécute un choix du menu. Une erreur métier ou un paramètre refusé par le domaine est affiché,
     * puis on revient au menu.
     *
     * @param choix numéro choisi, déjà validé
     * @return false si l'utilisateur veut quitter
     */
    private boolean executerChoix(int choix) {
        try {
            switch (choix) {
                case 0 -> {
                    return false;
                }
                case 1 -> actionExecuterPas();
                case 2 -> actionLancerSimulation();
                case 3 -> actionAfficherZones();
                case 4 -> actionAfficherMembre();
                case 5 -> actionAfficherTransactions();
                case 6 -> actionAfficherAlertes();
                case 7 -> actionAfficherIndicateurs();
                case 8 -> actionProposerOffre();
                case 9 -> actionSuggererMembre();
                case 10 -> actionCreerMembre();
                default -> actionAjouterEquipement();
            }
        } catch (IllegalArgumentException | IllegalStateException e) {
            sortie.println("Action impossible : " + e.getMessage());
        }
        return true;
    }

    // ----- Affichage -----

    /** Affiche le menu et l'invite de saisie. */
    private void afficherMenu() {
        sortie.println();
        sortie.println("===== Pas terminés : " + gestionnaire.horloge().numeroPas() + " | prochain pas : "
                + DATE.format(gestionnaire.horloge().instantCourant()) + " UTC =====");
        sortie.println(" 1. Exécuter un pas           7. Voir les indicateurs");
        sortie.println(" 2. Lancer N pas              8. Proposer une offre manuelle");
        sortie.println(" 3. Voir les zones            9. Suggérer un membre");
        sortie.println(" 4. Voir un membre           10. Créer un membre");
        sortie.println(" 5. Transactions récentes    11. Ajouter un équipement");
        sortie.println(" 6. Voir les alertes          0. Quitter");
    }

    /**
     * Met en forme un résumé de pas : numéro, instant, bilan total de la communauté,
     * nombre de transactions exécutées et rejetées, énergie échangée, pertes, alertes.
     *
     * @param resultat le résultat du pas
     * @return le texte à afficher
     */
    private String formaterResultatPas(ResultatPas resultat) {
        double bilan = resultat.bilans().values().stream().mapToDouble(Double::doubleValue).sum();
        long annulees = resultat.transactions().stream()
                .filter(t -> t.statut() == StatutTransaction.ANNULEE).count();
        StringBuilder resume = new StringBuilder();
        resume.append(texte("Pas %d (%s UTC) : bilan %+.2f kWh, échangé %.2f kWh, pertes %.2f kWh%n",
                resultat.numeroPas(), DATE.format(resultat.instant()), bilan,
                resultat.energieEchangeeKwh(), resultat.pertesKwh()));
        resume.append(texte("    transactions : %d exécutée(s), %d rejetée(s), %d annulée(s) ; alertes : %d",
                resultat.transactionsExecutees().size(), resultat.transactionsRejetees().size(),
                annulees, resultat.alertes().size()));
        for (AlerteReseau alerte : resultat.alertes()) {
            resume.append(System.lineSeparator()).append("    ! ").append(alerte);
        }
        return resume.toString();
    }

    /**
     * Met en forme une transaction sur une ligne : id, vendeur, acheteur, quantités injectée et
     * livrée, statut.
     *
     * @param transaction la transaction à afficher
     * @return une ligne de texte
     */
    private String formaterTransaction(Transaction transaction) {
        // Transaction.toString donne déjà l'id, les parties, les quantités et le statut : on ajoute la date
        return DATE.format(transaction.instant()) + " " + transaction;
    }

    /** Met en forme avec la virgule décimale française, quel que soit le réglage de la machine. */
    private static String texte(String format, Object... valeurs) {
        return String.format(Locale.FRANCE, format, valeurs);
    }

    /** @return les NB_RECENTS derniers éléments d'une liste, dans le même ordre */
    private static <T> List<T> derniers(List<T> elements) {
        return elements.subList(Math.max(0, elements.size() - NB_RECENTS), elements.size());
    }

    // ----- Identifiants automatiques -----

    /** @return le premier identifiant « MEMBRE-xx » libre dans la communauté */
    private String prochainIdMembre() {
        List<String> pris = tousLesMembres().stream().map(MembreCommunaute::identifiant).toList();
        return premierLibre("MEMBRE", pris);
    }

    /** @return le premier identifiant libre chez ce membre pour ce préfixe, ex. « PV-02 » */
    private String prochainIdEquipement(MembreCommunaute membre, String prefixe) {
        return premierLibre(prefixe, membre.equipements().stream().map(Equipement::id).toList());
    }

    /** @return « prefixe-01 », « prefixe-02 »... : le premier qui n'est pas dans la liste des ids pris */
    private static String premierLibre(String prefixe, List<String> pris) {
        int numero = 1;
        while (pris.contains(texte("%s-%02d", prefixe, numero))) {
            numero++;
        }
        return texte("%s-%02d", prefixe, numero);
    }

    // ----- Lecture des entrées -----

    /**
     * Lit une ligne non vide, en redemandant tant qu'elle est vide.
     *
     * @param invite texte affiché avant la saisie
     * @return la saisie, sans espaces autour
     * @throws NoSuchElementException s'il n'y a plus rien à lire (attrapée par demarrer)
     */
    private String lireTexte(String invite) {
        while (true) {
            sortie.print(invite);
            sortie.flush();
            String saisie = entree.nextLine().trim();
            if (!saisie.isEmpty()) {
                return saisie;
            }
            sortie.println("Saisie vide.");
        }
    }

    /**
     * Affiche une liste numérotée à partir de 1 et fait choisir un élément.
     *
     * @param invite   texte affiché avant la saisie
     * @param elements éléments proposés, au moins un
     * @param libelle  texte à afficher pour un élément
     * @return l'élément choisi
     */
    private <T> T choisir(String invite, List<T> elements, Function<T, String> libelle) {
        for (int i = 0; i < elements.size(); i++) {
            sortie.println("  " + (i + 1) + ". " + libelle.apply(elements.get(i)));
        }
        return elements.get(lireEntier(invite, 1, elements.size()) - 1);
    }

    /**
     * Lit un entier entre min et max, en redemandant tant que la saisie est invalide.
     *
     * @param invite texte affiché avant la saisie
     * @param min    valeur minimale acceptée
     * @param max    valeur maximale acceptée
     * @return l'entier saisi
     */
    private int lireEntier(String invite, int min, int max) {
        while (true) {
            String saisie = lireTexte(invite);
            try {
                int valeur = Integer.parseInt(saisie);
                if (valeur >= min && valeur <= max) {
                    return valeur;
                }
            } catch (NumberFormatException e) {
                // Pas un entier : même message que pour une valeur hors bornes
            }
            sortie.println("Saisie invalide : entrez un entier entre " + min + " et " + max + ".");
        }
    }

    /**
     * Lit un nombre décimal (virgule ou point acceptés), en redemandant si la saisie est invalide.
     *
     * @param invite texte affiché avant la saisie
     * @return le nombre saisi
     */
    private double lireDecimal(String invite) {
        while (true) {
            String saisie = lireTexte(invite).replace(',', '.');
            try {
                double valeur = Double.parseDouble(saisie);
                if (Double.isFinite(valeur)) { // parseDouble accepte « NaN » et « Infinity »
                    return valeur;
                }
            } catch (NumberFormatException e) {
                // Pas un nombre : on redemande
            }
            sortie.println("Saisie invalide : entrez un nombre, par exemple 2,5.");
        }
    }

    /**
     * Affiche la liste numérotée de tous les membres du réseau et fait choisir l'un d'eux.
     *
     * @return le membre choisi
     */
    private MembreCommunaute choisirMembre() {
        List<MembreCommunaute> membres = tousLesMembres();
        if (membres.isEmpty()) {
            throw new IllegalStateException("La communauté n'a encore aucun membre");
        }
        return choisir("Numéro du membre : ", membres, MembreCommunaute::toString);
    }

    /**
     * Affiche la liste numérotée des zones et fait choisir l'une d'elles.
     *
     * @return la zone choisie
     */
    private ZoneReseau choisirZone() {
        if (reseau.zones().isEmpty()) {
            throw new IllegalStateException("Le réseau n'a aucune zone");
        }
        return choisir("Numéro de la zone : ", reseau.zones(), ZoneReseau::id);
    }

    /**
     * Parcourt les zones du réseau pour rassembler tous les membres.
     *
     * @return la liste de tous les membres
     */
    private List<MembreCommunaute> tousLesMembres() {
        List<MembreCommunaute> membres = new ArrayList<>();
        for (ZoneReseau zone : reseau.zones()) {
            membres.addAll(zone.membres());
        }
        return membres;
    }
}
