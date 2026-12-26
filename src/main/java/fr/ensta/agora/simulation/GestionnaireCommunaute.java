package fr.ensta.agora.simulation;

import fr.ensta.agora.agora.AgoraEnergie;
import fr.ensta.agora.marche.StatutTransaction;
import fr.ensta.agora.marche.Transaction;
import fr.ensta.agora.membre.MembreCommunaute;
import fr.ensta.agora.reseau.Chemin;
import fr.ensta.agora.reseau.FournisseurMeteo;
import fr.ensta.agora.reseau.ReseauElectrique;
import fr.ensta.agora.reseau.ZoneReseau;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Chef d'orchestre : fait tourner la communauté pas à pas. Il calcule presque rien lui-même : il enchaîne
 * les étapes, délègue à Agora la collecte, le marché et la facturation, crée les alertes à partir des
 * résultats et prévient les observateurs (patron Observer). Il ne connaît ni la console ni JavaFX.
 */
public class GestionnaireCommunaute {

    private static final Logger JOURNAL = Logger.getLogger(GestionnaireCommunaute.class.getName());

    private final AgoraEnergie agora;
    private final ReseauElectrique reseau;
    private final FournisseurMeteo meteo;
    private final Horloge horloge;
    private final IndicateursPerformance indicateurs;
    private final List<EcouteurSimulation> ecouteurs = new ArrayList<>();
    private final List<AlerteReseau> alertes = new ArrayList<>();
    private final List<Transaction> historiqueTransactions = new ArrayList<>();
    private Map<MembreCommunaute, Double> derniersBilans = new LinkedHashMap<>();

    /**
     * @param agora       l'opérateur central
     * @param reseau      le graphe des zones, qui contient aussi les membres
     * @param meteo       la source de météo
     * @param horloge     le temps simulé
     * @param indicateurs les mesures de performance
     * @throws IllegalArgumentException si un paramètre est null
     */
    public GestionnaireCommunaute(AgoraEnergie agora, ReseauElectrique reseau, FournisseurMeteo meteo,
                                  Horloge horloge, IndicateursPerformance indicateurs) {
        if (agora == null || reseau == null || meteo == null || horloge == null || indicateurs == null) {
            throw new IllegalArgumentException("Agora, réseau, météo, horloge et indicateurs sont obligatoires");
        }
        this.agora = agora;
        this.reseau = reseau;
        this.meteo = meteo;
        this.horloge = horloge;
        this.indicateurs = indicateurs;
    }

    /**
     * Exécute un pas de temps complet : réseau remis à zéro, météo de chaque zone, collecte des bilans,
     * génération des ordres, répartition, alertes, indicateurs, historique, notification, puis horloge.
     * Si une étape échoue, l'exception remonte, l'horloge n'avance pas et rien n'est enregistré.
     *
     * @return ce qui s'est passé pendant le pas
     */
    public ResultatPas executerPas() {
        Instant instant = horloge.instantCourant();
        Duration pas = horloge.pas();

        reseau.reinitialiserPas();
        for (ZoneReseau zone : reseau.zones()) {
            zone.mettreAJourConditions(meteo.conditionsPour(zone, instant));
        }
        Map<MembreCommunaute, Double> bilansAgora = agora.collecterBilans(instant, pas);
        List<MembreCommunaute> ecartes = agora.genererOrdres(bilansAgora, instant);
        List<Transaction> transactions = agora.repartir(instant);

        List<AlerteReseau> alertesDuPas = creerAlertes(transactions, ecartes, instant);
        indicateurs.enregistrerPas(tousLesMembres(), transactions, instant);

        historiqueTransactions.addAll(transactions);
        alertes.addAll(alertesDuPas);
        derniersBilans = ordonner(bilansAgora);

        ResultatPas resultat = new ResultatPas(horloge.numeroPas() + 1, instant, pas, derniersBilans,
                transactions, alertesDuPas, agora.soldeMaintenance());
        notifier(resultat);
        horloge.avancer();
        return resultat;
    }

    /**
     * Exécute plusieurs pas à la suite, puis appelle simulationTerminee() sur les observateurs.
     *
     * @param nbPas nombre de pas à exécuter, strictement positif
     * @throws IllegalArgumentException si nbPas <= 0
     */
    public void lancerSimulation(int nbPas) {
        if (nbPas <= 0) {
            throw new IllegalArgumentException("Le nombre de pas doit être strictement positif (reçu : " + nbPas + ")");
        }
        for (int i = 0; i < nbPas; i++) {
            executerPas();
        }
        for (EcouteurSimulation ecouteur : new ArrayList<>(ecouteurs)) {
            try {
                ecouteur.simulationTerminee();
            } catch (RuntimeException e) {
                JOURNAL.log(Level.WARNING, "Un observateur a échoué à la fin de la simulation", e);
            }
        }
    }

    /**
     * @param ecouteur l'observateur à ajouter (sans effet s'il est déjà enregistré)
     * @throws IllegalArgumentException si ecouteur est null
     */
    public void ajouterEcouteur(EcouteurSimulation ecouteur) {
        if (ecouteur == null) {
            throw new IllegalArgumentException("L'observateur est obligatoire");
        }
        if (!ecouteurs.contains(ecouteur)) {
            ecouteurs.add(ecouteur);
        }
    }

    /**
     * @param ecouteur l'observateur à retirer
     * @return true s'il était enregistré
     */
    public boolean retirerEcouteur(EcouteurSimulation ecouteur) {
        return ecouteurs.remove(ecouteur);
    }

    /**
     * Conseil : quel membre peut absorber un excédent (kwh > 0) ou combler un déficit (kwh < 0).
     * S'appuie sur les bilans du dernier pas. Cherche d'abord dans la zone, puis dans les zones
     * voisines, de la moins perdante à la plus perdante.
     *
     * @param zone zone de départ
     * @param kwh  quantité en kWh : positive pour un excédent, négative pour un déficit
     * @return le membre conseillé, ou vide si aucun pas n'a eu lieu, si kwh est nul ou si personne ne convient
     * @throws IllegalArgumentException si zone est null ou kwh n'est pas un nombre
     */
    public Optional<MembreCommunaute> suggererMembre(ZoneReseau zone, double kwh) {
        if (zone == null || Double.isNaN(kwh)) {
            throw new IllegalArgumentException("La zone et la quantité (un nombre) sont obligatoires");
        }
        if (derniersBilans.isEmpty() || kwh == 0.0) {
            return Optional.empty();
        }
        boolean excedent = kwh > 0;
        Optional<MembreCommunaute> local = meilleurCandidat(zone, excedent);
        if (local.isPresent()) {
            return local;
        }
        List<ZoneReseau> voisines = new ArrayList<>();
        Map<ZoneReseau, Double> pertes = new LinkedHashMap<>();
        for (ZoneReseau autre : reseau.zones()) {
            if (autre != zone) {
                reseau.cheminEntre(zone, autre).ifPresent(chemin -> {
                    voisines.add(autre);
                    pertes.put(autre, chemin.tauxPerte());
                });
            }
        }
        voisines.sort(Comparator.comparingDouble(pertes::get));
        for (ZoneReseau voisine : voisines) {
            Optional<MembreCommunaute> candidat = meilleurCandidat(voisine, excedent);
            if (candidat.isPresent()) {
                return candidat;
            }
        }
        return Optional.empty();
    }

    /** @return une vue non modifiable de toutes les alertes levées depuis le début */
    public List<AlerteReseau> alertes() {
        return Collections.unmodifiableList(alertes);
    }

    /** @return une vue non modifiable de toutes les transactions depuis le début */
    public List<Transaction> historiqueTransactions() {
        return Collections.unmodifiableList(historiqueTransactions);
    }

    /** @return les indicateurs de performance cumulés */
    public IndicateursPerformance indicateurs() {
        return indicateurs;
    }

    /** @return l'horloge de la simulation */
    public Horloge horloge() {
        return horloge;
    }

    private List<MembreCommunaute> tousLesMembres() {
        List<MembreCommunaute> membres = new ArrayList<>();
        for (ZoneReseau zone : reseau.zones()) {
            membres.addAll(zone.membres());
        }
        return membres;
    }

    /** Bilans rendus dans l'ordre des zones puis des membres ; ceux d'un membre hors réseau viennent à la fin. */
    private Map<MembreCommunaute, Double> ordonner(Map<MembreCommunaute, Double> bilansAgora) {
        Map<MembreCommunaute, Double> ordonnes = new LinkedHashMap<>();
        for (MembreCommunaute membre : tousLesMembres()) {
            if (bilansAgora.containsKey(membre)) {
                ordonnes.put(membre, bilansAgora.get(membre));
            }
        }
        bilansAgora.forEach(ordonnes::putIfAbsent);
        return ordonnes;
    }

    /** Le membre déficitaire (si excédent) le plus déficitaire, ou l'excédentaire le plus excédentaire. */
    private Optional<MembreCommunaute> meilleurCandidat(ZoneReseau zone, boolean excedent) {
        MembreCommunaute meilleur = null;
        double meilleurBilan = 0.0;
        for (MembreCommunaute membre : zone.membres()) {
            Double bilan = derniersBilans.get(membre);
            if (bilan == null) {
                continue;
            }
            boolean convient = excedent ? bilan < 0 : bilan > 0;
            boolean mieux = meilleur == null || (excedent ? bilan < meilleurBilan : bilan > meilleurBilan);
            if (convient && mieux) {
                meilleur = membre;
                meilleurBilan = bilan;
            }
        }
        return Optional.ofNullable(meilleur);
    }

    /** Alertes CONTRAT_DEFAUT d'abord, puis une alerte SURCHARGE par transaction rejetée par le réseau. */
    private List<AlerteReseau> creerAlertes(List<Transaction> transactions, List<MembreCommunaute> membresEcartes,
                                            Instant instant) {
        List<AlerteReseau> creees = new ArrayList<>();
        for (MembreCommunaute membre : membresEcartes) {
            creees.add(new AlerteReseau(TypeAlerte.CONTRAT_DEFAUT, membre.zone(), instant,
                    "Contrat absent ou expiré : " + membre.identifiant() + " est écarté de ce pas"));
        }
        for (Transaction transaction : transactions) {
            if (transaction.statut() == StatutTransaction.REJETEE_RESEAU) {
                ZoneReseau zone = null;
                if (transaction.ordreOffre() != null) {
                    zone = transaction.ordreOffre().zone();
                } else if (transaction.ordreDemande() != null) {
                    zone = transaction.ordreDemande().zone();
                }
                creees.add(new AlerteReseau(TypeAlerte.SURCHARGE, zone, instant,
                        String.format(Locale.FRANCE, "Échange %s -> %s rejeté par le réseau : %.1f kWh refusés",
                                transaction.vendeur().identifiant(), transaction.acheteur().identifiant(),
                                transaction.quantiteInjectee())));
            }
        }
        return creees;
    }

    /** Un observateur qui lève une exception n'empêche ni la simulation ni les observateurs suivants. */
    private void notifier(ResultatPas resultat) {
        for (EcouteurSimulation ecouteur : new ArrayList<>(ecouteurs)) {
            try {
                ecouteur.pasTermine(resultat);
            } catch (RuntimeException e) {
                JOURNAL.log(Level.WARNING, "Un observateur a échoué pendant un pas", e);
            }
        }
    }
}
