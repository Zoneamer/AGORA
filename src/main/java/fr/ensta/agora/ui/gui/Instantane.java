package fr.ensta.agora.ui.gui;

import fr.ensta.agora.agora.AgoraEnergie;
import fr.ensta.agora.commun.Montant;
import fr.ensta.agora.commun.TypeOrdre;
import fr.ensta.agora.marche.Ordre;
import fr.ensta.agora.marche.StatutTransaction;
import fr.ensta.agora.marche.Transaction;
import fr.ensta.agora.membre.MembreCommunaute;
import fr.ensta.agora.reseau.LigneElectrique;
import fr.ensta.agora.reseau.ReseauElectrique;
import fr.ensta.agora.reseau.ZoneReseau;
import fr.ensta.agora.simulation.AlerteReseau;
import fr.ensta.agora.simulation.GestionnaireCommunaute;
import fr.ensta.agora.simulation.Horloge;
import fr.ensta.agora.simulation.IndicateursPerformance;
import fr.ensta.agora.simulation.ResultatPas;
import fr.ensta.agora.simulation.TypeAlerte;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Photographie immuable de l'état de la simulation à la fin d'un pas, destinée à l'affichage.
 * <p>
 * Pourquoi une copie : la simulation tourne dans un thread à part et modifie les objets du domaine à chaque pas
 * (flux des lignes remis à zéro, soldes, historiques). L'écran lit cette copie, jamais le domaine directement,
 * ce qui évite les lectures incohérentes entre deux threads. La capture est faite dans le thread de simulation.
 *
 * @param numeroPas          numéro du pas, ou -1 pour l'état initial (avant le premier pas)
 * @param instant            date simulée du pas
 * @param pas                durée du pas
 * @param zones              les zones du réseau et leur bilan
 * @param lignes             les lignes et leur flux
 * @param membres            les membres, leur bilan du pas et leur solde
 * @param transactions       l'historique complet des transactions
 * @param ordres             les ordres qui ont participé aux transactions de ce pas
 * @param alertes            l'historique complet des alertes
 * @param indicateurs        les indicateurs cumulés
 * @param energieEchangeeKwh énergie échangée pendant ce pas
 * @param pertesPasKwh       pertes en ligne pendant ce pas
 */
public record Instantane(int numeroPas, Instant instant, Duration pas,
                         List<VueZone> zones, List<VueLigne> lignes, List<VueMembre> membres,
                         List<VueTransaction> transactions, List<VueOrdre> ordres, List<VueAlerte> alertes,
                         VueIndicateurs indicateurs, double energieEchangeeKwh, double pertesPasKwh) {

    /** Zone du réseau. */
    public record VueZone(String id, double capaciteKw, double bilanKwh) {
    }

    /** Ligne électrique entre deux zones ; le flux et la capacité sont en kWh sur la durée du pas. */
    public record VueLigne(String id, String zoneA, String zoneB, double longueurKm,
                           double fluxKwh, double capaciteKwh) {
        /** @return le taux de charge de la ligne (0 = vide, 1 = saturée) */
        public double charge() {
            return capaciteKwh <= 0 ? 0 : fluxKwh / capaciteKwh;
        }
    }

    /** Membre de la communauté. */
    public record VueMembre(String id, String nom, String categorie, String zone,
                            double bilanKwh, Montant solde) {
    }

    /** Transaction entre deux contreparties. */
    public record VueTransaction(String id, Instant instant, String vendeur, String acheteur,
                                 double injecteKwh, double livreKwh, double pertesKwh,
                                 StatutTransaction statut, Montant paye, Montant recu) {
    }

    /** Ordre d'achat ou de vente. */
    public record VueOrdre(String id, TypeOrdre type, String membre, String zone,
                           double initialKwh, double restantKwh, Montant prixLimite) {
    }

    /** Alerte réseau. */
    public record VueAlerte(TypeAlerte type, String zone, Instant instant, String message) {
    }

    /** Indicateurs de performance cumulés. */
    public record VueIndicateurs(double autoconsommation, Montant economie, Montant margeAgora,
                                 double productionKwh, double consommationKwh, double pertesTotalesKwh,
                                 double rachatAgoraKwh, double fourniEdfKwh) {
        /** @return des indicateurs à zéro, pour l'état initial */
        static VueIndicateurs vide() {
            return new VueIndicateurs(0, null, null, 0, 0, 0, 0, 0);
        }
    }

    /** Copie défensive des listes pour que l'instantané soit réellement immuable. */
    public Instantane {
        zones = List.copyOf(zones);
        lignes = List.copyOf(lignes);
        membres = List.copyOf(membres);
        transactions = List.copyOf(transactions);
        ordres = List.copyOf(ordres);
        alertes = List.copyOf(alertes);
    }

    /** @return true si c'est l'état initial, avant tout pas de simulation */
    public boolean initial() {
        return numeroPas < 0;
    }

    /**
     * Photographie l'état juste après un pas. À appeler dans le thread qui exécute la simulation.
     *
     * @param resultat     le résultat renvoyé par {@code executerPas()}
     * @param gestionnaire le gestionnaire (historiques, alertes, indicateurs)
     * @param reseau       le réseau (zones, lignes, membres)
     * @param agora        l'opérateur (marge de maintenance)
     * @return l'instantané correspondant
     */
    public static Instantane capturer(ResultatPas resultat, GestionnaireCommunaute gestionnaire,
                                      ReseauElectrique reseau, AgoraEnergie agora) {
        List<Transaction> duPas = new ArrayList<>(resultat.transactionsExecutees());
        duPas.addAll(resultat.transactionsRejetees());
        IndicateursPerformance ind = gestionnaire.indicateurs();
        VueIndicateurs indicateurs = new VueIndicateurs(
                ind.tauxAutoconsommation(), ind.economieCommunaute(), agora.soldeMaintenance(),
                ind.productionTotaleKwh(), ind.consommationTotaleKwh(), ind.pertesTotalesKwh(),
                ind.energieRacheteeParAgoraKwh(), ind.energieFournieParEdfKwh());
        return construire(resultat.numeroPas(), resultat.instant(), resultat.pas(), duPas,
                indicateurs, resultat.energieEchangeeKwh(), resultat.pertesKwh(),
                resultat.bilans(), gestionnaire, reseau);
    }

    /**
     * Photographie l'état initial, avant le premier pas (aucune transaction, indicateurs à zéro).
     *
     * @param gestionnaire le gestionnaire
     * @param reseau       le réseau
     * @return l'instantané initial
     */
    public static Instantane initial(GestionnaireCommunaute gestionnaire, ReseauElectrique reseau) {
        Horloge horloge = gestionnaire.horloge();
        return construire(-1, horloge.instantCourant(), horloge.pas(), List.of(),
                VueIndicateurs.vide(), 0, 0, Map.of(), gestionnaire, reseau);
    }

    private static Instantane construire(int numeroPas, Instant instant, Duration pas, List<Transaction> duPas,
                                         VueIndicateurs indicateurs, double echange, double pertes,
                                         Map<MembreCommunaute, Double> bilans,
                                         GestionnaireCommunaute gestionnaire, ReseauElectrique reseau) {
        List<VueZone> zones = new ArrayList<>();
        List<VueMembre> membres = new ArrayList<>();
        for (ZoneReseau zone : reseau.zones()) {
            double bilanZone = 0;
            for (MembreCommunaute m : zone.membres()) {
                double bilan = bilans.getOrDefault(m, 0.0);

                bilanZone += bilan;

                membres.add(new VueMembre(
                        m.identifiant(),
                        m.nom(),
                        m.categorie(),
                        zone.id(),
                        bilan,
                        m.solde()
                ));
            }
            zones.add(new VueZone(zone.id(), zone.capaciteTransformateurKw(), bilanZone));
        }

        double heures = pas.toSeconds() / 3600.0;
        List<VueLigne> lignes = new ArrayList<>();
        for (LigneElectrique l : reseau.lignes()) {
            lignes.add(new VueLigne(l.id(), l.zoneA().id(), l.zoneB().id(), l.longueurKm(),
                    l.fluxPasKwh(), l.capaciteKw() * heures));
        }

        List<VueTransaction> transactions = new ArrayList<>();
        for (Transaction t : gestionnaire.historiqueTransactions()) {
            transactions.add(new VueTransaction(t.id(), t.instant(), t.vendeur().identifiant(),
                    t.acheteur().identifiant(), t.quantiteInjectee(), t.quantiteLivree(), t.pertes(),
                    t.statut(), t.montantPaye(), t.montantRecu()));
        }

        Map<String, VueOrdre> ordres = new LinkedHashMap<>();
        for (Transaction t : duPas) {
            ajouterOrdre(ordres, t.ordreOffre());
            ajouterOrdre(ordres, t.ordreDemande());
        }

        List<VueAlerte> alertes = new ArrayList<>();
        for (AlerteReseau a : gestionnaire.alertes()) {
            alertes.add(new VueAlerte(a.type(), a.zone() == null ? "-" : a.zone().id(), a.instant(), a.message()));
        }

        return new Instantane(numeroPas, instant, pas, zones, lignes, membres, transactions,
                new ArrayList<>(ordres.values()), alertes, indicateurs, echange, pertes);
    }

    private static void ajouterOrdre(Map<String, VueOrdre> ordres, Ordre o) {
        if (o == null) {
            return;
        }
        ordres.putIfAbsent(o.id(), new VueOrdre(o.id(), o.type(),
                o.membre() == null ? "-" : o.membre().identifiant(),
                o.zone() == null ? "-" : o.zone().id(),
                o.quantiteInitialeKwh(), o.quantiteRestanteKwh(), o.prixLimite()));
    }
}
