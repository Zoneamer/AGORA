package fr.ensta.agora.testutil;

import fr.ensta.agora.agora.AgoraEnergie;
import fr.ensta.agora.commun.Montant;
import fr.ensta.agora.commun.TypeOrdre;
import fr.ensta.agora.contrat.Contrat;
import fr.ensta.agora.contrat.PrixFixe;
import fr.ensta.agora.equipement.Equipement;
import fr.ensta.agora.equipement.EquipementStockage;
import fr.ensta.agora.equipement.Producteur;
import fr.ensta.agora.marche.MarcheEnergie;
import fr.ensta.agora.marche.Ordre;
import fr.ensta.agora.marche.StrategieRepartition;
import fr.ensta.agora.marche.Transaction;
import fr.ensta.agora.membre.MembreCommunaute;
import fr.ensta.agora.membre.ProsommateurResidentiel;
import fr.ensta.agora.reseau.ConditionsEnvironnementales;
import fr.ensta.agora.reseau.FournisseurMeteo;
import fr.ensta.agora.reseau.LigneElectrique;
import fr.ensta.agora.reseau.ReseauElectrique;
import fr.ensta.agora.reseau.ReseauExterne;
import fr.ensta.agora.reseau.ZoneReseau;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Doublures et fabriques partagées par les tests : de petites classes au comportement connu à l'avance,
 * pour tester une classe sans dépendre du bon fonctionnement de celles qu'elle appelle.
 * <p>
 * Conventions : l'instant de référence est {@link #T0}, un pas dure {@link #HEURE}, un foyer de test a
 * 2 occupants et 10 € sur son compte. Les doublures « à journal » écrivent dans une liste partagée
 * ce qu'on leur demande, ce qui permet de vérifier l'ORDRE des appels.
 */
public final class Doublures {

    /** Instant de référence de tous les tests : le 1er juin 2026 à minuit UTC. */
    public static final Instant T0 = Instant.parse("2026-06-01T00:00:00Z");

    /** Durée d'un pas horaire. */
    public static final Duration HEURE = Duration.ofHours(1);

    private static final AtomicInteger COMPTEUR_ORDRES = new AtomicInteger();

    private Doublures() {
    }

    // ------------------------------------------------------------------ fabriques

    /** @return un foyer de 2 occupants (volume maximal 10 kWh), nommé « Foyer id », avec 10 € sur son compte */
    public static ProsommateurResidentiel foyer(String id) {
        return new ProsommateurResidentiel(id, "Foyer " + id, Montant.de(10), 2);
    }

    /** @return un foyer comme {@link #foyer(String)}, déjà rattaché à la zone donnée */
    public static ProsommateurResidentiel foyer(String id, ZoneReseau zone) {
        ProsommateurResidentiel membre = foyer(id);
        zone.ajouterMembre(membre);
        return membre;
    }

    /**
     * @return un ordre à identifiant unique, daté de T0 : une offre à 0,12 €/kWh ou une demande à 0,14 €/kWh
     *         (prix compatibles entre eux)
     */
    public static Ordre ordre(TypeOrdre type, MembreCommunaute membre, double kwh) {
        Montant prix = (type == TypeOrdre.OFFRE) ? Montant.de(0.12) : Montant.de(0.14);
        return new Ordre("ORD-" + COMPTEUR_ORDRES.incrementAndGet(), type, membre, kwh, prix, T0);
    }

    /** @return des conditions neutres datées de T0 (toujours les mêmes) */
    public static ConditionsEnvironnementales meteo() {
        return new ConditionsEnvironnementales(0.0, 0.0, 15.0, T0);
    }

    /** @return un contrat valide autour de T0, au tarif fixe standard (0,12 / 0,14), pour ce membre */
    public static Contrat contrat(MembreCommunaute membre) {
        return new Contrat("CTR-" + membre.identifiant(), membre,
                T0.minus(Duration.ofDays(30)), T0.plus(Duration.ofDays(365)), PrixFixe.standard());
    }

    /** Vérifie un montant à un dix-millième d'euro près. */
    public static void assertMontant(double attendu, Montant reel) {
        assertNotNull(reel, "Le montant est absent");
        assertEquals(attendu, reel.valeur().doubleValue(), 1e-4, "Montant attendu : " + attendu + ", reçu : " + reel);
    }

    // ------------------------------------------------------------------ réseau

    /** Zone de grande capacité, sans perte locale. Si un journal est donné, y note « meteo:ID » à chaque mise à jour de la météo. */
    public static class ZoneTest extends ZoneReseau {
        private final List<String> journal;

        public ZoneTest(String id) {
            this(id, null);
        }

        public ZoneTest(String id, List<String> journal) {
            super(id, 1000.0, 0.0);
            this.journal = journal;
        }

        /** Raccourci : rattache un membre à cette zone (dans les deux sens). */
        public void ajouter(MembreCommunaute membre) {
            ajouterMembre(membre);
        }

        @Override
        public void mettreAJourConditions(ConditionsEnvironnementales conditions) {
            super.mettreAJourConditions(conditions);
            if (journal != null) {
                journal.add("meteo:" + id());
            }
        }
    }

    /** Vrai réseau (graphe de zones et de lignes) avec des raccourcis de construction, et un journal pour « reinit ». */
    public static class ReseauTest extends ReseauElectrique {
        private final List<String> journal;

        public ReseauTest() {
            this((List<String>) null);
        }

        public ReseauTest(List<String> journal) {
            this.journal = journal;
        }

        /** Raccourci pour ajouterZone. */
        public void ajouter(ZoneReseau zone) {
            ajouterZone(zone);
        }

        /** Relie deux zones par une ligne de 1 km dont le taux de perte total vaut {@code tauxPerte}, de forte capacité. */
        public void relier(ZoneReseau a, ZoneReseau b, double tauxPerte) {
            ajouterLigne(new LigneElectrique("L-" + a.id() + "-" + b.id(), a, b, 1.0, 100000.0, tauxPerte));
        }

        @Override
        public void reinitialiserPas() {
            if (journal != null) {
                journal.add("reinit");
            }
            super.reinitialiserPas();
        }
    }

    /** Réseau externe (EDF) de test. */
    public static class EdfTest extends ReseauExterne {
        public EdfTest() {
            super("EDF");
        }
    }

    // ------------------------------------------------------------------ Agora

    /**
     * Agora aux réponses écrites à l'avance : {@link #bilans} (les bilans qu'elle « collecte »), {@link #ecartes}
     * (les membres écartés pour contrat expiré) et {@link #transactions} (ce que « répartir » renvoie).
     * Chaque étape note son nom dans le journal : « collecter », « ordres », « repartir ».
     * Son solde de maintenance vaut toujours 1 €. En collectant, elle note aussi dans l'historique de chaque
     * membre un relevé de 1 kWh produit et 0,5 kWh consommé, ce que ferait un vrai bilanNet().
     */
    public static class AgoraTest extends AgoraEnergie {
        public final Map<MembreCommunaute, Double> bilans = new LinkedHashMap<>();
        public List<MembreCommunaute> ecartes = new ArrayList<>();
        public Function<Instant, List<Transaction>> transactions = instant -> new ArrayList<>();
        private final List<String> journal;

        public AgoraTest() {
            this(null);
        }

        public AgoraTest(List<String> journal) {
            super("AGORA", new ReseauElectrique(), new EdfTest(), new MarcheEnergie(new EspionStrategie()));
            this.journal = journal;
        }

        @Override
        public Map<MembreCommunaute, Double> collecterBilans(Instant instant, Duration pas) {
            noter("collecter");
            for (MembreCommunaute membre : bilans.keySet()) {
                membre.historique().enregistrer(instant, 1.0, 0.5);
            }
            return new LinkedHashMap<>(bilans);
        }

        @Override
        public List<MembreCommunaute> genererOrdres(Map<MembreCommunaute, Double> bilansCollectes, Instant instant) {
            noter("ordres");
            return new ArrayList<>(ecartes);
        }

        @Override
        public List<Transaction> repartir(Instant instant) {
            noter("repartir");
            return transactions.apply(instant);
        }

        @Override
        public Montant soldeMaintenance() {
            return Montant.de(1);
        }

        private void noter(String etape) {
            if (journal != null) {
                journal.add(etape);
            }
        }
    }

    // ------------------------------------------------------------------ marché, météo

    /** Stratégie espion : note ce qu'on lui transmet et ne crée aucune transaction. */
    public static class EspionStrategie implements StrategieRepartition {
        public int appels = 0;
        public List<Ordre> offres;
        public List<Ordre> demandes;
        public ReseauElectrique reseau;

        @Override
        public List<Transaction> repartir(List<Ordre> offresRecues, List<Ordre> demandesRecues, ReseauElectrique reseauRecu) {
            appels++;
            offres = new ArrayList<>(offresRecues);
            demandes = new ArrayList<>(demandesRecues);
            reseau = reseauRecu;
            return new ArrayList<>();
        }

        @Override
        public String nom() {
            return "Espion";
        }
    }

    /** Météo neutre : mêmes valeurs partout, à l'instant demandé. */
    public static class MeteoTest implements FournisseurMeteo {
        @Override
        public ConditionsEnvironnementales conditionsPour(ZoneReseau zone, Instant instant) {
            return new ConditionsEnvironnementales(0.0, 0.0, 15.0, instant);
        }
    }

    /** Météo qui échoue toujours, pour tester la gestion d'une panne. */
    public static class MeteoEnPanne implements FournisseurMeteo {
        @Override
        public ConditionsEnvironnementales conditionsPour(ZoneReseau zone, Instant instant) {
            throw new IllegalStateException("Source météo en panne");
        }
    }

    // ------------------------------------------------------------------ équipements

    /**
     * Équipement dont le bilan par pas est fixe, quelle que soit la durée : positif = production,
     * négatif = consommation. Ne produit pas d'« énergie » au sens de l'interface Producteur.
     */
    public static class EquipementFixe extends Equipement {
        private final double bilanKwh;

        public EquipementFixe(String id, double bilanKwh) {
            super(id, Math.max(Math.abs(bilanKwh), 1.0));
            this.bilanKwh = bilanKwh;
        }

        @Override
        public double bilan(ConditionsEnvironnementales conditions, Duration duree) {
            return bilanKwh;
        }
    }

    /** Équipement fixe qui est aussi un Producteur (il permet de proposer des offres de vente). */
    public static class ProducteurFixe extends EquipementFixe implements Producteur {
        private final double kwh;

        public ProducteurFixe(String id, double kwh) {
            super(id, kwh);
            this.kwh = kwh;
        }

        @Override
        public double produireEnergie(ConditionsEnvironnementales conditions, Duration duree) {
            return kwh;
        }

        @Override
        public double capaciteProduction(ConditionsEnvironnementales conditions) {
            return kwh;
        }
    }

    /**
     * Stockage dont l'arbitrage est connu : face à un surplus, il absorbe {@code absorbeKwh} (au plus le surplus),
     * sinon il ne change rien. Compte ses appels.
     */
    public static class BatterieTest extends EquipementStockage {
        public int appels = 0;
        private final double absorbeKwh;

        public BatterieTest(String id, double absorbeKwh) {
            super(id, 10.0, 100.0, 50.0, 1.0);
            this.absorbeKwh = absorbeKwh;
        }

        @Override
        public double arbitrer(double bilanAutresKwh, ConditionsEnvironnementales conditions, Duration duree) {
            appels++;
            if (bilanAutresKwh > 0) {
                return bilanAutresKwh - Math.min(absorbeKwh, bilanAutresKwh);
            }
            return bilanAutresKwh;
        }
    }
}
