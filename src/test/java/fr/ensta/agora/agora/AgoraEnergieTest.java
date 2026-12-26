
package fr.ensta.agora.agora;

import fr.ensta.agora.commun.Contrepartie;
import fr.ensta.agora.commun.Montant;
import fr.ensta.agora.commun.Offre;
import fr.ensta.agora.commun.TypeOrdre;
import fr.ensta.agora.contrat.Contrat;
import fr.ensta.agora.contrat.Enchere;
import fr.ensta.agora.contrat.PrixFixe;
import fr.ensta.agora.contrat.StrategieTarification;
import fr.ensta.agora.exception.AgoraException;
import fr.ensta.agora.exception.CapaciteReseauDepasseeException;
import fr.ensta.agora.exception.SoldeInsuffisantException;
import fr.ensta.agora.marche.MarcheEnergie;
import fr.ensta.agora.marche.Ordre;
import fr.ensta.agora.marche.StatutTransaction;
import fr.ensta.agora.marche.StrategieRepartition;
import fr.ensta.agora.marche.Transaction;
import fr.ensta.agora.membre.MembreCommunaute;
import fr.ensta.agora.membre.ProsommateurResidentiel;
import fr.ensta.agora.reseau.Chemin;
import fr.ensta.agora.reseau.ConditionsEnvironnementales;
import fr.ensta.agora.reseau.ReseauElectrique;
import fr.ensta.agora.reseau.ReseauExterne;
import fr.ensta.agora.reseau.ZoneReseau;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests d'AgoraEnergie : bilans, ordres, répartition à trois niveaux et facturation.
 * Le réseau, EDF et la stratégie de répartition sont des doublures : on teste seulement Agora.
 */
class AgoraEnergieTest {

    private static final Instant T0 = Instant.parse("2027-01-01T12:00:00Z");
    private static final Duration HEURE = Duration.ofHours(1);

    // ----- Doublures -----

    /** Zone dont la capacité est donnée directement en kWh par pas. */
    private static class ZoneTest extends ZoneReseau {
        private final List<MembreCommunaute> membres = new ArrayList<>();
        private double capaciteKwh = 1000;
        private double flux;
        private Duration dureeVue;

        ZoneTest(String id) {
            super(id, 1000, 0);
        }

        void ajouter(MembreCommunaute membre) {
            membres.add(membre);
            membre.definirZone(this);
        }

        @Override
        public List<MembreCommunaute> membres() {
            return membres;
        }

        @Override
        public ConditionsEnvironnementales conditions() {
            return new ConditionsEnvironnementales(0, 0, 15, T0);
        }

        @Override
        public void verifierCapacite(double kwh, Duration duree) throws CapaciteReseauDepasseeException {
            dureeVue = duree;
            if (flux + kwh > capaciteKwh) {
                throw new CapaciteReseauDepasseeException("ZONE", flux + kwh, capaciteKwh);
            }
        }

        @Override
        public void accepterFlux(double kwh, Duration duree) throws CapaciteReseauDepasseeException {
            verifierCapacite(kwh, duree);
            flux += kwh;
        }
    }

    private static class ReseauTest extends ReseauElectrique {
        private final List<ZoneReseau> zones;

        ReseauTest(ZoneReseau... zones) {
            this.zones = List.of(zones);
        }

        @Override
        public List<ZoneReseau> zones() {
            return zones;
        }
    }

    /** Chemin qui compte le flux accepté, ou refuse tout s'il est saturé. */
    private static class CheminTest extends Chemin {
        private boolean sature;
        private double flux;

        CheminTest(ZoneReseau depart, ZoneReseau arrivee) {
            super(depart, arrivee, List.of(new fr.ensta.agora.reseau.LigneElectrique("L-TEST", depart, arrivee, 1.0, 1000.0, 0.0)));
        }

        @Override
        public void accepter(double kwh, Duration duree) throws CapaciteReseauDepasseeException {
            if (sature) {
                throw new CapaciteReseauDepasseeException("LIGNE", kwh, 0);
            }
            flux += kwh;
        }
    }

    private static class EdfTest extends ReseauExterne {
        private Montant recu = Montant.zero();

        EdfTest() {
            super("EDF");
        }

        @Override
        public String identifiant() {
            return "EDF";
        }

        @Override
        public void crediter(Montant montant) {
            recu = recu.ajouter(montant);
        }
    }

    /** Apparie dans l'ordre d'arrivée ; 10 % de pertes entre zones, aucune dans une zone. */
    private class PremierArrive implements StrategieRepartition {
        @Override
        public List<Transaction> repartir(List<Ordre> offres, List<Ordre> demandes, ReseauElectrique r) {
            double rendement = (r == null) ? 1.0 : 0.9;
            List<Transaction> resultat = new ArrayList<>();
            for (Ordre offre : offres) {
                for (Ordre demande : demandes) {
                    if (offre.estSolde() || demande.estSolde()) {
                        continue;
                    }
                    double injectee = Math.min(offre.quantiteRestanteKwh(),
                            demande.quantiteRestanteKwh() / rendement);
                    double livree = injectee * rendement;
                    offre.consommer(injectee);
                    demande.consommer(livree);
                    resultat.add(new Transaction(offre.membre(), demande.membre(), offre, demande,
                            injectee, livree, r == null ? null : chemin, T0));
                }
            }
            return resultat;
        }

        @Override
        public String nom() {
            return "test";
        }
    }

    // ----- Scénario : A et B dans la zone 1, C dans la zone 2 -----

    private ZoneTest zone1;
    private ZoneTest zone2;
    private CheminTest chemin;
    private EdfTest edf;
    private MarcheEnergie marche;
    private AgoraEnergie agora;
    private MembreCommunaute a;
    private MembreCommunaute b;
    private MembreCommunaute c;

    @BeforeEach
    void preparer() {
        zone1 = new ZoneTest("Z1");
        zone2 = new ZoneTest("Z2");
        chemin = new CheminTest(zone1, zone2);
        edf = new EdfTest();
        marche = new MarcheEnergie(new PremierArrive());
        agora = new AgoraEnergie("AGORA", new ReseauTest(zone1, zone2), edf, marche);
        a = membre("A", 10, zone1, PrixFixe.standard());
        b = membre("B", 10, zone1, PrixFixe.standard());
        c = membre("C", 10, zone2, PrixFixe.standard());
    }

    private MembreCommunaute membre(String id, double solde, ZoneTest zone, StrategieTarification tarif) {
        MembreCommunaute membre = new ProsommateurResidentiel(id, "Foyer " + id, Montant.de(solde), 4);
        zone.ajouter(membre);
        Contrat contrat = new Contrat("CTR-" + id, membre, T0, T0.plus(Duration.ofDays(1)), tarif);
        membre.setContrat(contrat);
        agora.enregistrerContrat(contrat);
        return membre;
    }

    private List<Transaction> jouer(double bilanA, double bilanB, double bilanC) {
        Map<MembreCommunaute, Double> bilans = new LinkedHashMap<>();
        bilans.put(a, bilanA);
        bilans.put(b, bilanB);
        bilans.put(c, bilanC);
        agora.genererOrdres(bilans, T0);
        return agora.repartir(T0);
    }

    private static void verifier(Transaction t, Contrepartie vendeur, Contrepartie acheteur,
                                 double kwh, StatutTransaction statut) {
        assertSame(vendeur, t.vendeur());
        assertSame(acheteur, t.acheteur());
        assertEquals(kwh, t.quantiteInjectee(), 1e-9);
        assertEquals(statut, t.statut());
    }

    // ----- Contrats -----

    @Test
    @DisplayName("le contrat enregistré est retrouvé, le nouveau remplace l'ancien, l'inconnu est refusé")
    void contrats() {
        assertSame(a.contrat(), agora.contratDe(a));
        Contrat nouveau = new Contrat("CTR-2", a, T0, T0.plusSeconds(1), PrixFixe.standard());
        agora.enregistrerContrat(nouveau);
        assertSame(nouveau, agora.contratDe(a));
        MembreCommunaute inconnu = new ProsommateurResidentiel("X", "X", Montant.zero(), 1);
        assertThrows(IllegalArgumentException.class, () -> agora.contratDe(inconnu));
        assertThrows(IllegalArgumentException.class, () -> agora.enregistrerContrat(null));
    }

    // ----- Étapes 1 et 2 -----

    @Test
    @DisplayName("collecterBilans interroge chaque membre une fois ; la durée du pas sert ensuite au réseau")
    void collecterBilans() {
        Map<MembreCommunaute, Double> bilans = agora.collecterBilans(T0, Duration.ofDays(1));
        assertEquals(List.of(a, b, c), new ArrayList<>(bilans.keySet()));
        assertEquals(1, a.historique().releves().size());
        jouer(1, -1, 0);
        assertEquals(Duration.ofDays(1), zone1.dureeVue);
    }

    @Test
    @DisplayName("surplus = OFFRE au prix de vente, déficit = DEMANDE au prix d'achat, 0 = rien")
    void genererOrdres() {
        agora.genererOrdres(Map.of(a, 3.0, b, -2.0, c, 0.0), T0);
        List<Ordre> carnet = marche.carnet();
        assertEquals(2, carnet.size());
        assertEquals(TypeOrdre.OFFRE, carnet.get(0).type());
        assertEquals(3.0, carnet.get(0).quantiteInitialeKwh());
        assertEquals(Montant.de(0.12), carnet.get(0).prixLimite());
        assertEquals(TypeOrdre.DEMANDE, carnet.get(1).type());
        assertEquals(2.0, carnet.get(1).quantiteInitialeKwh());
        assertEquals(Montant.de(0.14), carnet.get(1).prixLimite());
    }

    @Test
    @DisplayName("contrat expiré ou absent : le membre est écarté et n'a aucun ordre")
    void membresEcartes() {
        MembreCommunaute sansContrat = new ProsommateurResidentiel("X", "X", Montant.zero(), 1);
        Instant apresExpiration = T0.plus(Duration.ofDays(2));
        assertEquals(List.of(sansContrat), agora.genererOrdres(Map.of(sansContrat, 1.0), T0));
        assertEquals(List.of(a), agora.genererOrdres(Map.of(a, 1.0), apresExpiration));
        assertTrue(marche.carnet().isEmpty());
    }

    @Test
    @DisplayName("une offre manuelle fixe le prix d'une partie du bilan, sans créer d'énergie")
    void offreManuelle() throws AgoraException {
        b.proposerOffre(new Offre(TypeOrdre.DEMANDE, 3, Montant.de(0.13)));
        agora.genererOrdres(Map.of(b, -5.0), T0);
        assertEquals(List.of(3.0, 2.0), marche.carnet().stream().map(Ordre::quantiteInitialeKwh).toList());
        assertEquals(Montant.de(0.13), marche.carnet().get(0).prixLimite());
        assertEquals(Montant.de(0.14), marche.carnet().get(1).prixLimite());
        assertTrue(b.offresEnAttente().isEmpty());
    }

    @Test
    @DisplayName("une offre manuelle est limitée au bilan, et ignorée si elle va dans l'autre sens")
    void offreManuelleSuperieureAuBilan() throws AgoraException {
        b.proposerOffre(new Offre(TypeOrdre.DEMANDE, 3, Montant.de(0.13)));
        a.proposerOffre(new Offre(TypeOrdre.DEMANDE, 3, Montant.de(0.13)));
        agora.genererOrdres(Map.of(b, -1.0), T0);
        agora.genererOrdres(Map.of(a, 2.0), T0);
        assertEquals(2, marche.carnet().size());
        assertEquals(2.0, marche.carnet().get(0).quantiteInitialeKwh()); // offre de A
        assertEquals(1.0, marche.carnet().get(1).quantiteInitialeKwh()); // demande de B
    }

    @Test
    @DisplayName("les offres manuelles alimentent l'enchère avant le calcul des prix")
    void enchere() throws AgoraException {
        Enchere tarif = new Enchere(Montant.de(0.10), Montant.de(0.20), Montant.de(0.02));
        MembreCommunaute vendeur = membre("V", 10, zone1, tarif);
        MembreCommunaute acheteur = membre("W", 10, zone1, tarif);
        acheteur.proposerOffre(new Offre(TypeOrdre.DEMANDE, 1, Montant.de(0.18)));
        Map<MembreCommunaute, Double> bilans = new LinkedHashMap<>();
        bilans.put(vendeur, 1.0); // traité en premier : il doit pourtant déjà voir la proposition
        bilans.put(acheteur, -1.0);
        agora.genererOrdres(bilans, T0);
        assertEquals(Montant.de(0.14), marche.carnet().get(0).prixLimite()); // milieu de 0,10 et 0,18
    }

    // ----- Répartition -----

    @Test
    @DisplayName("niveau 1 : échange dans la zone, facturation des deux membres et marge pour Agora")
    void niveau1() {
        List<Transaction> transactions = jouer(10, -10, 0);
        assertEquals(1, transactions.size());
        verifier(transactions.get(0), a, b, 10, StatutTransaction.EXECUTEE);
        assertEquals(Montant.de(11.20), a.solde());
        assertEquals(Montant.de(8.60), b.solde());
        assertEquals(Montant.de(0.20), agora.soldeMaintenance());
        assertEquals(10, zone1.flux);
        assertTrue(marche.carnet().isEmpty());
    }

    @Test
    @DisplayName("niveau 2 : l'acheteur paie les pertes, les deux zones et le chemin portent le flux")
    void niveau2() {
        List<Transaction> transactions = jouer(10, 0, -9);
        assertEquals(1, transactions.size());
        verifier(transactions.get(0), a, c, 10, StatutTransaction.EXECUTEE);
        assertEquals(Montant.de(8.60), c.solde()); // 10 kWh injectés x 0,14, et non 9 livrés
        assertEquals(10, zone1.flux, 1e-9);
        assertEquals(9, zone2.flux, 1e-9);
        assertEquals(10, chemin.flux, 1e-9);
    }

    @Test
    @DisplayName("niveau 3 : Agora rachète le surplus et avance l'argent")
    void surplus() {
        List<Transaction> transactions = jouer(5, 0, 0);
        assertEquals(1, transactions.size());
        verifier(transactions.get(0), a, agora, 5, StatutTransaction.EXECUTEE);
        assertEquals(Montant.de(10.60), a.solde());
        assertEquals(Montant.de(-0.60), agora.soldeMaintenance());
        assertEquals(Montant.zero(), transactions.get(0).montantPaye());
        assertEquals(Montant.de(0.60), transactions.get(0).montantRecu());
    }

    @Test
    @DisplayName("niveau 3 : EDF couvre le déficit et encaisse ce que paie le membre")
    void deficit() {
        List<Transaction> transactions = jouer(0, -5, 0);
        assertEquals(1, transactions.size());
        verifier(transactions.get(0), edf, b, 5, StatutTransaction.EXECUTEE);
        assertEquals(Montant.de(9.30), b.solde());
        assertEquals(Montant.de(0.70), edf.recu);
        assertEquals(Montant.zero(), agora.soldeMaintenance());
        assertEquals(Montant.zero(), transactions.get(0).montantRecu());
    }

    @Test
    @DisplayName("transformateur saturé : échange rejeté, puis l'énergie passe par Agora et EDF")
    void transformateurSature() {
        zone1.capaciteKwh = 3;
        List<Transaction> transactions = jouer(5, -5, 0);
        // Le niveau 2 retente le même couple (toutes zones confondues) : deux rejets, puis le niveau 3
        List<StatutTransaction> statuts = transactions.stream().map(Transaction::statut).toList();
        assertEquals(List.of(StatutTransaction.REJETEE_RESEAU, StatutTransaction.REJETEE_RESEAU,
                StatutTransaction.EXECUTEE, StatutTransaction.EXECUTEE), statuts);
        verifier(transactions.get(2), a, agora, 5, StatutTransaction.EXECUTEE);
        verifier(transactions.get(3), edf, b, 5, StatutTransaction.EXECUTEE);
        assertEquals(0, zone1.flux);
    }

    @Test
    @DisplayName("ligne ou zone d'arrivée saturée : rien n'est enregistré nulle part")
    void trajetSature() {
        chemin.sature = true;
        assertEquals(StatutTransaction.REJETEE_RESEAU, jouer(10, 0, -9).get(0).statut());
        chemin.sature = false;
        zone2.capaciteKwh = 1;
        assertEquals(StatutTransaction.REJETEE_RESEAU, jouer(10, 0, -9).get(0).statut());
        assertEquals(0, zone1.flux);
        assertEquals(0, zone2.flux);
        assertEquals(0, chemin.flux);
    }

    @Test
    @DisplayName("acheteur insolvable : transactions annulées, aucun argent ne lui est pris, le vendeur est racheté")
    void acheteurInsolvable() {
        b = membre("PAUVRE", 0.10, zone1, PrixFixe.standard());
        List<Transaction> transactions = jouer(5, -5, 0);
        verifier(transactions.get(0), a, b, 5, StatutTransaction.ANNULEE);
        verifier(transactions.get(transactions.size() - 1), edf, b, 5, StatutTransaction.ANNULEE);
        assertEquals(Montant.de(0.10), b.solde());
        assertEquals(Montant.de(10.60), a.solde()); // racheté par Agora
        assertEquals(0, zone1.flux);
    }

    // ----- Facturation -----

    @Test
    @DisplayName("facturer refuse une transaction non exécutée, déjà réglée ou sans aucun membre")
    void facturerRefuse() throws AgoraException {
        Transaction t = new Transaction(a, b, null, null, 1, 1, null, T0);
        assertThrows(IllegalStateException.class, () -> agora.facturer(t));
        t.executer();
        assertEquals(Montant.de(0.02), agora.facturer(t));
        assertThrows(IllegalStateException.class, () -> agora.facturer(t));
        Transaction sansMembre = new Transaction(edf, agora, null, null, 1, 1, null, T0);
        sansMembre.executer();
        assertThrows(IllegalArgumentException.class, () -> agora.facturer(sansMembre));
    }

    @Test
    @DisplayName("facturer lève SoldeInsuffisantException sans payer le vendeur")
    void facturerSansArgent() {
        MembreCommunaute pauvre = membre("P", 0, zone1, PrixFixe.standard());
        Transaction t = new Transaction(a, pauvre, null, null, 1, 1, null, T0);
        t.executer();
        assertThrows(SoldeInsuffisantException.class, () -> agora.facturer(t));
        assertEquals(Montant.de(10), a.solde());
        assertNull(t.montantPaye());
    }

    @Test
    @DisplayName("facturer hors contrat est une anomalie : IllegalStateException")
    void facturerContratExpire() {
        Transaction t = new Transaction(a, b, null, null, 1, 1, null, T0.plus(Duration.ofDays(2)));
        t.executer();
        assertThrows(IllegalStateException.class, () -> agora.facturer(t));
    }

    @Test
    @DisplayName("contrats différents : si le vendeur est mieux payé que l'acheteur ne paie, Agora comble l'écart")
    void margeNegative() throws AgoraException {
        MembreCommunaute cher = membre("CHER", 0, zone1, new PrixFixe(Montant.de(0.20), Montant.de(0.25)));
        Transaction t = new Transaction(cher, b, null, null, 10, 10, null, T0);
        t.executer();
        assertEquals(Montant.de(-0.60), agora.facturer(t));
        assertEquals(Montant.de(2.00), cher.solde());
        assertEquals(Montant.de(-0.60), agora.soldeMaintenance());
    }

    @Test
    @DisplayName("Agora est une contrepartie : identifiant, crédit et débit de son compte")
    void contrepartie() throws AgoraException {
        assertEquals("AGORA", agora.identifiant());
        agora.crediter(Montant.de(3));
        agora.debiter(Montant.de(1));
        assertEquals(Montant.de(2), agora.soldeMaintenance());
        assertThrows(SoldeInsuffisantException.class, () -> agora.debiter(Montant.de(2_000_000)));
    }
}



