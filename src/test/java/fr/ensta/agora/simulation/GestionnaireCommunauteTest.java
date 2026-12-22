package fr.ensta.agora.simulation;

import fr.ensta.agora.commun.Montant;
import fr.ensta.agora.commun.TypeOrdre;
import fr.ensta.agora.marche.Transaction;
import fr.ensta.agora.membre.MembreCommunaute;
import fr.ensta.agora.membre.ProsommateurResidentiel;
import fr.ensta.agora.reseau.FournisseurMeteo;
import fr.ensta.agora.testutil.Doublures.AgoraTest;
import fr.ensta.agora.testutil.Doublures.EdfTest;
import fr.ensta.agora.testutil.Doublures.MeteoEnPanne;
import fr.ensta.agora.testutil.Doublures.MeteoTest;
import fr.ensta.agora.testutil.Doublures.ReseauTest;
import fr.ensta.agora.testutil.Doublures.ZoneTest;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import static fr.ensta.agora.testutil.Doublures.HEURE;
import static fr.ensta.agora.testutil.Doublures.T0;
import static fr.ensta.agora.testutil.Doublures.assertMontant;
import static fr.ensta.agora.testutil.Doublures.foyer;
import static fr.ensta.agora.testutil.Doublures.ordre;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests de GestionnaireCommunaute : l'orchestration d'un pas. Agora, le réseau et la météo sont des
 * doublures dont les réponses sont écrites à l'avance : on vérifie CE QUE FAIT le gestionnaire
 * (ordre des étapes, alertes, notifications), pas les algorithmes des classes qu'il appelle.
 */
class GestionnaireCommunauteTest {

    // Référence forte : sans elle, le réglage du journal pourrait être oublié par le ramasse-miettes
    private static Logger journalDuGestionnaire;

    @BeforeAll
    static void silencerLeJournal() {
        // Les tests provoquent volontairement des erreurs d'observateur : on évite le bruit dans la console
        journalDuGestionnaire = Logger.getLogger(GestionnaireCommunaute.class.getName());
        journalDuGestionnaire.setLevel(Level.OFF);
    }

    @AfterAll
    static void restaurerLeJournal() {
        journalDuGestionnaire.setLevel(null);
    }

    /** Observateur qui garde tout ce qu'il reçoit. */
    private static class Enregistreur implements EcouteurSimulation {
        final List<ResultatPas> recus = new ArrayList<>();
        int fins = 0;

        @Override
        public void pasTermine(ResultatPas resultat) {
            recus.add(resultat);
        }

        @Override
        public void simulationTerminee() {
            fins++;
        }
    }

    /** Observateur qui plante à chaque appel. */
    private static class Defaillant implements EcouteurSimulation {
        int appels = 0;

        @Override
        public void pasTermine(ResultatPas resultat) {
            appels++;
            throw new IllegalStateException("affichage cassé");
        }

        @Override
        public void simulationTerminee() {
            throw new IllegalStateException("fin cassée");
        }
    }

    /**
     * Quatre zones : ZA (M1 +2, M2 -3), ZB (M3 +1 mais contrat écarté, M4 -5), ZC (M5, bilan nul),
     * ZD (M6, bilan nul, isolée). ZC est reliée à ZB (5 % de pertes) et à ZA (10 %).
     * À chaque pas, Agora renvoie deux transactions : un rachat exécuté et un échange rejeté par le réseau.
     */
    private static class Scenario {
        final List<String> journal = new ArrayList<>();
        final ZoneTest za = new ZoneTest("ZA", journal);
        final ZoneTest zb = new ZoneTest("ZB", journal);
        final ZoneTest zc = new ZoneTest("ZC", journal);
        final ZoneTest zd = new ZoneTest("ZD", journal);
        final ProsommateurResidentiel m1 = foyer("M1");
        final ProsommateurResidentiel m2 = foyer("M2");
        final ProsommateurResidentiel m3 = foyer("M3");
        final ProsommateurResidentiel m4 = foyer("M4");
        final ProsommateurResidentiel m5 = foyer("M5");
        final ProsommateurResidentiel m6 = foyer("M6");
        final ReseauTest reseau = new ReseauTest(journal);
        final AgoraTest agora = new AgoraTest(journal);
        final Horloge horloge = Horloge.horaire(T0);
        final IndicateursPerformance indicateurs = new IndicateursPerformance(Montant.de(0.12), Montant.de(0.14));
        final GestionnaireCommunaute gestionnaire;

        Scenario(FournisseurMeteo meteo) {
            za.ajouter(m1);
            za.ajouter(m2);
            zb.ajouter(m3);
            zb.ajouter(m4);
            zc.ajouter(m5);
            zd.ajouter(m6);
            reseau.ajouter(za);
            reseau.ajouter(zb);
            reseau.ajouter(zc);
            reseau.ajouter(zd);
            reseau.relier(zc, zb, 0.05);
            reseau.relier(zc, za, 0.10);
            reseau.relier(za, zb, 0.02);

            agora.bilans.put(m1, 2.0);
            agora.bilans.put(m2, -3.0);
            agora.bilans.put(m3, 1.0);
            agora.bilans.put(m4, -5.0);
            agora.bilans.put(m5, 0.0);
            agora.bilans.put(m6, 0.0);
            agora.ecartes = new ArrayList<>(List.of(m3));
            agora.transactions = instant -> {
                // Échange M1 -> M4 rejeté par le réseau (12 kWh injectés, 11,5 livrés)
                Transaction rejetee = new Transaction(m1, m4, ordre(TypeOrdre.OFFRE, m1, 12),
                        ordre(TypeOrdre.DEMANDE, m4, 11.5), 12.0, 11.5, null, instant);
                rejetee.rejeterReseau();
                // Rachat de 2 kWh de surplus de M1 par Agora, exécuté et réglé
                Transaction executee = new Transaction(m1, agora, ordre(TypeOrdre.OFFRE, m1, 2),
                        null, 2.0, 2.0, null, instant);
                executee.executer();
                executee.enregistrerReglement(Montant.zero(), Montant.de(0.24));
                return new ArrayList<>(List.of(executee, rejetee));
            };
            gestionnaire = new GestionnaireCommunaute(agora, reseau, meteo, horloge, indicateurs);
        }

        Scenario() {
            this(new MeteoTest());
        }
    }

    private Scenario s;

    @BeforeEach
    void creerScenario() {
        s = new Scenario();
    }

    // ----- Construction -----

    @Test
    @DisplayName("le constructeur refuse tout paramètre absent")
    void constructeurRefuseLesParametresAbsents() {
        assertThrows(IllegalArgumentException.class,
                () -> new GestionnaireCommunaute(null, s.reseau, new MeteoTest(), s.horloge, s.indicateurs));
        assertThrows(IllegalArgumentException.class,
                () -> new GestionnaireCommunaute(s.agora, null, new MeteoTest(), s.horloge, s.indicateurs));
        assertThrows(IllegalArgumentException.class,
                () -> new GestionnaireCommunaute(s.agora, s.reseau, null, s.horloge, s.indicateurs));
        assertThrows(IllegalArgumentException.class,
                () -> new GestionnaireCommunaute(s.agora, s.reseau, new MeteoTest(), null, s.indicateurs));
        assertThrows(IllegalArgumentException.class,
                () -> new GestionnaireCommunaute(s.agora, s.reseau, new MeteoTest(), s.horloge, null));
    }

    @Test
    @DisplayName("avant tout pas : historiques vides, horloge et indicateurs accessibles")
    void etatInitial() {
        assertTrue(s.gestionnaire.alertes().isEmpty());
        assertTrue(s.gestionnaire.historiqueTransactions().isEmpty());
        assertSame(s.horloge, s.gestionnaire.horloge());
        assertSame(s.indicateurs, s.gestionnaire.indicateurs());
    }

    // ----- Un pas -----

    @Test
    @DisplayName("un pas enchaîne les étapes dans l'ordre : réseau, météo de chaque zone, collecte, ordres, répartition")
    void ordreDesEtapes() {
        s.gestionnaire.executerPas();
        assertEquals(List.of("reinit", "meteo:ZA", "meteo:ZB", "meteo:ZC", "meteo:ZD",
                "collecter", "ordres", "repartir"), s.journal);
    }

    @Test
    @DisplayName("le résultat porte le numéro, l'instant, la durée et le solde de maintenance du pas")
    void contenuDuResultat() {
        ResultatPas resultat = s.gestionnaire.executerPas();
        assertEquals(1, resultat.numeroPas());
        assertEquals(T0, resultat.instant());
        assertEquals(HEURE, resultat.pas());
        assertMontant(1, resultat.soldeMaintenance());
        assertEquals(2, resultat.transactions().size());
    }

    @Test
    @DisplayName("l'horloge avance d'un pas, après le pas")
    void horlogeAvance() {
        s.gestionnaire.executerPas();
        assertEquals(T0.plusSeconds(3600), s.horloge.instantCourant());
        assertEquals(1, s.horloge.numeroPas());
        assertEquals(2, s.gestionnaire.executerPas().numeroPas());
    }

    @Test
    @DisplayName("chaque zone reçoit la météo de l'instant du pas")
    void meteoPoseeDansChaqueZone() {
        s.gestionnaire.executerPas();
        for (ZoneTest zone : List.of(s.za, s.zb, s.zc, s.zd)) {
            assertNotNull(zone.conditions());
            assertEquals(T0, zone.conditions().instant());
        }
    }

    @Test
    @DisplayName("les bilans sont rendus dans l'ordre des zones puis des membres, quel que soit l'ordre d'Agora")
    void bilansOrdonnes() {
        ResultatPas resultat = s.gestionnaire.executerPas();
        assertEquals(List.of(s.m1, s.m2, s.m3, s.m4, s.m5, s.m6), new ArrayList<>(resultat.bilans().keySet()));
        assertEquals(2.0, resultat.bilans().get(s.m1));
        assertEquals(-3.0, resultat.bilans().get(s.m2));
    }

    @Test
    @DisplayName("un bilan d'Agora concernant un membre hors réseau est conservé, à la fin")
    void bilanDunMembreHorsReseau() {
        MembreCommunaute etranger = foyer("ETRANGER");
        s.agora.bilans.put(etranger, 7.0);
        ResultatPas resultat = s.gestionnaire.executerPas();
        List<MembreCommunaute> membres = new ArrayList<>(resultat.bilans().keySet());
        assertEquals(7, membres.size());
        assertSame(etranger, membres.get(6));
    }

    @Test
    @DisplayName("un membre écarté donne une alerte CONTRAT_DEFAUT, un échange rejeté une alerte SURCHARGE")
    void alertes() {
        ResultatPas resultat = s.gestionnaire.executerPas();
        assertEquals(2, resultat.alertes().size());
        AlerteReseau contrat = resultat.alertes().get(0); // les contrats d'abord
        assertEquals(TypeAlerte.CONTRAT_DEFAUT, contrat.type());
        assertSame(s.zb, contrat.zone());
        assertTrue(contrat.message().contains("M3"));
        AlerteReseau surcharge = resultat.alertes().get(1);
        assertEquals(TypeAlerte.SURCHARGE, surcharge.type());
        assertSame(s.za, surcharge.zone()); // zone du vendeur
        assertTrue(surcharge.message().contains("12,0"));
        assertTrue(surcharge.message().contains("M1"));
        assertTrue(surcharge.message().contains("M4"));
        assertEquals(T0, surcharge.instant());
    }

    @Test
    @DisplayName("la zone d'une alerte de surcharge vient de l'ordre de vente, sinon de l'ordre d'achat, sinon elle est absente")
    void zoneDeLAlerteDeSurcharge() {
        s.agora.ecartes = new ArrayList<>();
        s.agora.transactions = instant -> {
            // Rejet d'une fourniture EDF -> M2 : seul l'ordre d'achat existe (zone ZA)
            Transaction avecDemande = new Transaction(new EdfTest(), s.m2, null,
                    ordre(TypeOrdre.DEMANDE, s.m2, 3), 3, 3, null, instant);
            avecDemande.rejeterReseau();
            // Rejet d'une fourniture EDF -> M4 sans aucun ordre : pas de zone
            Transaction sansOrdre = new Transaction(new EdfTest(), s.m4, null, null, 1, 1, null, instant);
            sansOrdre.rejeterReseau();
            return new ArrayList<>(List.of(avecDemande, sansOrdre));
        };
        ResultatPas resultat = s.gestionnaire.executerPas();
        assertEquals(2, resultat.alertes().size());
        assertSame(s.za, resultat.alertes().get(0).zone());
        assertNull(resultat.alertes().get(1).zone());
    }

    @Test
    @DisplayName("un pas sans rejet ni contrat écarté ne produit aucune alerte")
    void pasSansAlerte() {
        s.agora.ecartes = new ArrayList<>();
        s.agora.transactions = instant -> new ArrayList<>();
        ResultatPas resultat = s.gestionnaire.executerPas();
        assertFalse(resultat.aDesAlertes());
        assertTrue(s.gestionnaire.alertes().isEmpty());
    }

    @Test
    @DisplayName("les indicateurs et l'historique sont mis à jour à chaque pas")
    void indicateursEtHistorique() {
        s.gestionnaire.executerPas();
        assertEquals(6.0, s.indicateurs.productionTotaleKwh());
        assertEquals(3.0, s.indicateurs.consommationTotaleKwh());
        assertEquals(2.0, s.indicateurs.energieRacheteeParAgoraKwh());
        assertEquals(2, s.gestionnaire.historiqueTransactions().size());
        assertEquals(2, s.gestionnaire.alertes().size());
    }

    @Test
    @DisplayName("les alertes et l'historique renvoyés sont en lecture seule")
    void lectureSeule() {
        s.gestionnaire.executerPas();
        assertThrows(UnsupportedOperationException.class, () -> s.gestionnaire.alertes().clear());
        assertThrows(UnsupportedOperationException.class, () -> s.gestionnaire.historiqueTransactions().clear());
    }

    @Test
    @DisplayName("si la météo échoue, l'exception remonte, l'horloge n'avance pas et rien n'est enregistré")
    void echecDeLaMeteo() {
        Scenario enPanne = new Scenario(new MeteoEnPanne());
        assertThrows(IllegalStateException.class, () -> enPanne.gestionnaire.executerPas());
        assertEquals(0, enPanne.horloge.numeroPas());
        assertEquals(T0, enPanne.horloge.instantCourant());
        assertTrue(enPanne.gestionnaire.historiqueTransactions().isEmpty());
        assertTrue(enPanne.gestionnaire.alertes().isEmpty());
    }

    // ----- Observateurs -----

    @Test
    @DisplayName("un observateur reçoit le résultat de chaque pas, même si un autre observateur plante avant lui")
    void notification() {
        Defaillant defaillant = new Defaillant();
        Enregistreur enregistreur = new Enregistreur();
        s.gestionnaire.ajouterEcouteur(defaillant);   // enregistré en premier : il plante avant l'autre
        s.gestionnaire.ajouterEcouteur(enregistreur);
        ResultatPas resultat = s.gestionnaire.executerPas();
        assertEquals(1, defaillant.appels);
        assertEquals(1, enregistreur.recus.size());
        assertSame(resultat, enregistreur.recus.get(0));
    }

    @Test
    @DisplayName("un observateur ajouté deux fois n'est prévenu qu'une fois ; un observateur absent est refusé")
    void ajouterEcouteur() {
        Enregistreur enregistreur = new Enregistreur();
        s.gestionnaire.ajouterEcouteur(enregistreur);
        s.gestionnaire.ajouterEcouteur(enregistreur);
        assertThrows(IllegalArgumentException.class, () -> s.gestionnaire.ajouterEcouteur(null));
        s.gestionnaire.executerPas();
        assertEquals(1, enregistreur.recus.size());
    }

    @Test
    @DisplayName("un observateur retiré n'est plus prévenu")
    void retirerEcouteur() {
        Enregistreur enregistreur = new Enregistreur();
        s.gestionnaire.ajouterEcouteur(enregistreur);
        assertTrue(s.gestionnaire.retirerEcouteur(enregistreur));
        assertFalse(s.gestionnaire.retirerEcouteur(enregistreur));
        s.gestionnaire.executerPas();
        assertTrue(enregistreur.recus.isEmpty());
    }

    // ----- Plusieurs pas -----

    @Test
    @DisplayName("lancerSimulation exécute n pas, cumule les historiques et signale la fin une seule fois")
    void lancerSimulation() {
        Enregistreur enregistreur = new Enregistreur();
        Defaillant defaillant = new Defaillant(); // sa fin plante : la fin doit quand même être signalée aux autres
        s.gestionnaire.ajouterEcouteur(defaillant);
        s.gestionnaire.ajouterEcouteur(enregistreur);
        s.gestionnaire.lancerSimulation(3);
        assertEquals(3, enregistreur.recus.size());
        assertEquals(1, enregistreur.recus.get(0).numeroPas());
        assertEquals(3, enregistreur.recus.get(2).numeroPas());
        assertEquals(1, enregistreur.fins);
        assertEquals(T0.plusSeconds(3 * 3600), s.horloge.instantCourant());
        assertEquals(6, s.gestionnaire.historiqueTransactions().size());
        assertEquals(6, s.gestionnaire.alertes().size());
    }

    @Test
    @DisplayName("lancerSimulation refuse un nombre de pas nul ou négatif")
    void lancerSimulationRefuseLesNombresInvalides() {
        assertThrows(IllegalArgumentException.class, () -> s.gestionnaire.lancerSimulation(0));
        assertThrows(IllegalArgumentException.class, () -> s.gestionnaire.lancerSimulation(-2));
        assertEquals(0, s.horloge.numeroPas());
    }

    @Test
    @DisplayName("si un pas échoue en cours de simulation, la fin n'est pas signalée")
    void finNonSignaleeEnCasDEchec() {
        Scenario enPanne = new Scenario(new MeteoEnPanne());
        Enregistreur enregistreur = new Enregistreur();
        enPanne.gestionnaire.ajouterEcouteur(enregistreur);
        assertThrows(IllegalStateException.class, () -> enPanne.gestionnaire.lancerSimulation(2));
        assertEquals(0, enregistreur.fins);
    }

    // ----- Suggestion de membre -----

    @Test
    @DisplayName("sans pas exécuté, ou pour une quantité nulle, il n'y a rien à suggérer")
    void suggererSansDonnees() {
        assertTrue(s.gestionnaire.suggererMembre(s.za, 1).isEmpty());
        s.gestionnaire.executerPas();
        assertTrue(s.gestionnaire.suggererMembre(s.za, 0).isEmpty());
    }

    @Test
    @DisplayName("suggererMembre refuse une zone absente ou une quantité qui n'est pas un nombre")
    void suggererRefuseLesParametresInvalides() {
        s.gestionnaire.executerPas();
        assertThrows(IllegalArgumentException.class, () -> s.gestionnaire.suggererMembre(null, 1));
        assertThrows(IllegalArgumentException.class, () -> s.gestionnaire.suggererMembre(s.za, Double.NaN));
    }

    @Test
    @DisplayName("un excédent va au membre le plus déficitaire de la zone, un déficit au plus excédentaire")
    void suggererDansLaZone() {
        s.gestionnaire.executerPas();
        assertSame(s.m2, s.gestionnaire.suggererMembre(s.za, 1).orElseThrow());
        assertSame(s.m1, s.gestionnaire.suggererMembre(s.za, -1).orElseThrow());
        assertSame(s.m4, s.gestionnaire.suggererMembre(s.zb, 1).orElseThrow());
        assertSame(s.m3, s.gestionnaire.suggererMembre(s.zb, -1).orElseThrow());
    }

    @Test
    @DisplayName("quand la zone n'a personne de convenable, on cherche dans la zone voisine la moins perdante")
    void suggererDansUneZoneVoisine() {
        s.gestionnaire.executerPas();
        // ZC n'a que M5 (bilan nul) : ZB (5 % de pertes) passe avant ZA (10 %)
        assertSame(s.m4, s.gestionnaire.suggererMembre(s.zc, 1).orElseThrow());
        assertSame(s.m3, s.gestionnaire.suggererMembre(s.zc, -1).orElseThrow());
    }

    @Test
    @DisplayName("si la zone voisine la plus proche n'a pas de candidat, on passe à la suivante")
    void suggererRepliSurUneZonePlusLointaine() {
        s.agora.bilans.put(s.m4, 1.0); // ZB n'a plus aucun déficit
        s.gestionnaire.executerPas();
        assertSame(s.m2, s.gestionnaire.suggererMembre(s.zc, 1).orElseThrow());
    }

    @Test
    @DisplayName("une zone isolée, ou un réseau sans candidat, ne donne personne")
    void suggererPersonne() {
        s.gestionnaire.executerPas();
        assertTrue(s.gestionnaire.suggererMembre(s.zd, 1).isEmpty()); // ZD n'est reliée à rien

        Scenario sansDeficit = new Scenario();
        sansDeficit.agora.bilans.put(sansDeficit.m2, 1.0);
        sansDeficit.agora.bilans.put(sansDeficit.m4, 1.0);
        sansDeficit.gestionnaire.executerPas();
        assertTrue(sansDeficit.gestionnaire.suggererMembre(sansDeficit.za, 1).isEmpty());
    }

    @Test
    @DisplayName("un membre sans bilan connu n'est jamais suggéré")
    void suggererIgnoreLesMembresSansBilan() {
        s.agora.bilans.remove(s.m2); // M2 n'a pas de bilan ce pas-ci
        s.gestionnaire.executerPas();
        assertTrue(s.gestionnaire.suggererMembre(s.za, 1).isEmpty() || s.gestionnaire.suggererMembre(s.za, 1).get() != s.m2);
    }
}