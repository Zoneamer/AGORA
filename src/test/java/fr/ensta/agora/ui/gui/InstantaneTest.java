package fr.ensta.agora.ui.gui;

import fr.ensta.agora.agora.AgoraEnergie;
import fr.ensta.agora.commun.Montant;
import fr.ensta.agora.contrat.Contrat;
import fr.ensta.agora.marche.MarcheEnergie;
import fr.ensta.agora.marche.ProximiteMinPertes;
import fr.ensta.agora.marche.StatutTransaction;
import fr.ensta.agora.membre.MembreCommunaute;
import fr.ensta.agora.reseau.LigneElectrique;
import fr.ensta.agora.reseau.ReseauElectrique;
import fr.ensta.agora.reseau.ReseauExterne;
import fr.ensta.agora.reseau.ZoneReseau;
import fr.ensta.agora.simulation.GestionnaireCommunaute;
import fr.ensta.agora.simulation.Horloge;
import fr.ensta.agora.simulation.IndicateursPerformance;
import fr.ensta.agora.simulation.ResultatPas;
import fr.ensta.agora.simulation.TypeAlerte;
import fr.ensta.agora.testutil.Doublures.EquipementFixe;
import fr.ensta.agora.testutil.Doublures.MeteoTest;
import fr.ensta.agora.testutil.Doublures.ProducteurFixe;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static fr.ensta.agora.testutil.Doublures.HEURE;
import static fr.ensta.agora.testutil.Doublures.T0;
import static fr.ensta.agora.testutil.Doublures.contrat;
import static fr.ensta.agora.testutil.Doublures.foyer;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests d'Instantane avec une vraie petite communauté (aucune doublure du domaine) :
 * VENDEUR (zone A, produit 5 kWh) et ACHETEUR (zone B, consomme 3 kWh), reliés par une ligne de 10 km.
 */
class InstantaneTest {

    private ReseauElectrique reseau;
    private AgoraEnergie agora;
    private GestionnaireCommunaute gestionnaire;

    private MembreCommunaute rattacher(ZoneReseau zone, MembreCommunaute membre, boolean avecContrat) {
        zone.ajouterMembre(membre);
        if (avecContrat) {
            Contrat contrat = contrat(membre);
            membre.setContrat(contrat);
            agora.enregistrerContrat(contrat);
        }
        return membre;
    }

    @BeforeEach
    void creerLaCommunaute() {
        reseau = new ReseauElectrique();
        ZoneReseau zoneA = new ZoneReseau("ZONE-A", 100.0, 0.0);
        ZoneReseau zoneB = new ZoneReseau("ZONE-B", 100.0, 0.0);
        reseau.ajouterZone(zoneA);
        reseau.ajouterZone(zoneB);
        reseau.ajouterLigne(new LigneElectrique("LIGNE-AB", zoneA, zoneB, 10.0, 50.0, 0.01));
        agora = new AgoraEnergie("AGORA", reseau, new ReseauExterne("EDF"), new MarcheEnergie(new ProximiteMinPertes()));

        MembreCommunaute vendeur = foyer("VENDEUR");
        vendeur.ajouterEquipement(new ProducteurFixe("PV", 5.0));
        rattacher(zoneA, vendeur, true);
        MembreCommunaute acheteur = foyer("ACHETEUR");
        acheteur.ajouterEquipement(new EquipementFixe("CONSO", -3.0));
        rattacher(zoneB, acheteur, true);

        gestionnaire = new GestionnaireCommunaute(agora, reseau, new MeteoTest(), Horloge.horaire(T0),
                new IndicateursPerformance(Montant.de(0.12), Montant.de(0.14)));
    }

    @Test
    @DisplayName("l'état initial n'a aucune transaction, aucun indicateur et des bilans nuls")
    void etatInitial() {
        Instantane initial = Instantane.initial(gestionnaire, reseau);
        assertTrue(initial.initial());
        assertEquals(-1, initial.numeroPas());
        assertEquals(T0, initial.instant());
        assertEquals(HEURE, initial.pas());
        assertEquals(2, initial.zones().size());
        assertEquals(2, initial.membres().size());
        assertEquals(1, initial.lignes().size());
        assertTrue(initial.transactions().isEmpty());
        assertTrue(initial.ordres().isEmpty());
        assertTrue(initial.alertes().isEmpty());
        assertEquals(0.0, initial.membres().get(0).bilanKwh()); // aucun relevé : bilan 0
        assertEquals(0.0, initial.indicateurs().autoconsommation());
        assertNull(initial.indicateurs().economie());
        assertNull(initial.indicateurs().margeAgora());
        assertEquals(0.0, initial.energieEchangeeKwh());
    }

    @Test
    @DisplayName("après un pas, l'instantané décrit les zones, les membres, la ligne et les échanges")
    void apresUnPas() {
        ResultatPas resultat = gestionnaire.executerPas();
        Instantane photo = Instantane.capturer(resultat, gestionnaire, reseau, agora);

        assertFalse(photo.initial());
        assertEquals(1, photo.numeroPas());
        assertEquals(T0, photo.instant());
        assertEquals(HEURE, photo.pas());

        // zones : bilan = somme des bilans des membres (+5 en A, -3 en B)
        assertEquals("ZONE-A", photo.zones().get(0).id());
        assertEquals(100.0, photo.zones().get(0).capaciteKw());
        assertEquals(5.0, photo.zones().get(0).bilanKwh(), 1e-9);
        assertEquals(-3.0, photo.zones().get(1).bilanKwh(), 1e-9);

        // membres
        assertEquals(2, photo.membres().size());
        Instantane.VueMembre vendeur = photo.membres().get(0);
        assertEquals("VENDEUR", vendeur.id());
        assertEquals("Résidentiel", vendeur.categorie());
        assertEquals("ZONE-A", vendeur.zone());
        assertEquals(5.0, vendeur.bilanKwh(), 1e-9);
        assertNotNull(vendeur.solde());

        // ligne : un flux circule, la capacité du pas est 50 kW x 1 h
        Instantane.VueLigne ligne = photo.lignes().get(0);
        assertEquals("LIGNE-AB", ligne.id());
        assertEquals("ZONE-A", ligne.zoneA());
        assertEquals("ZONE-B", ligne.zoneB());
        assertEquals(10.0, ligne.longueurKm());
        assertEquals(50.0, ligne.capaciteKwh(), 1e-9);
        assertTrue(ligne.fluxKwh() > 0);
        assertTrue(ligne.charge() > 0 && ligne.charge() < 1);

        // transactions : vendeur -> acheteur (entre zones) et vendeur -> Agora (surplus)
        assertEquals(2, photo.transactions().size());
        Set<String> acheteurs = photo.transactions().stream()
                .map(Instantane.VueTransaction::acheteur).collect(Collectors.toSet());
        assertEquals(Set.of("ACHETEUR", "AGORA"), acheteurs);
        assertTrue(photo.transactions().stream().allMatch(t -> t.statut() == StatutTransaction.EXECUTEE));
        Instantane.VueTransaction entreZones = photo.transactions().stream()
                .filter(t -> t.acheteur().equals("ACHETEUR")).findFirst().orElseThrow();
        assertEquals(3.0, entreZones.livreKwh(), 1e-9);
        assertEquals(entreZones.injecteKwh() - entreZones.livreKwh(), entreZones.pertesKwh(), 1e-9);
        assertNotNull(entreZones.paye());

        // ordres du pas : l'offre du vendeur (partagée par les deux transactions) et la demande de l'acheteur
        assertEquals(2, photo.ordres().size());
        Set<String> membresDesOrdres = photo.ordres().stream().map(Instantane.VueOrdre::membre).collect(Collectors.toSet());
        assertEquals(Set.of("VENDEUR", "ACHETEUR"), membresDesOrdres);
        assertTrue(photo.ordres().stream().allMatch(o -> o.zone().startsWith("ZONE-")));

        // indicateurs
        assertEquals(5.0, photo.indicateurs().productionKwh(), 1e-9);
        assertEquals(3.0, photo.indicateurs().consommationKwh(), 1e-9);
        assertTrue(photo.indicateurs().rachatAgoraKwh() > 1.0);
        assertEquals(0.0, photo.indicateurs().fourniEdfKwh());
        assertNotNull(photo.indicateurs().economie());
        assertNotNull(photo.indicateurs().margeAgora());
        assertEquals(resultat.energieEchangeeKwh(), photo.energieEchangeeKwh(), 1e-12);
        assertEquals(resultat.pertesKwh(), photo.pertesPasKwh(), 1e-12);
        assertTrue(photo.alertes().isEmpty());
    }

    @Test
    @DisplayName("un membre sans contrat donne une alerte, rattachée à sa zone")
    void alerteDansLInstantane() {
        rattacher(reseau.zone("ZONE-A").orElseThrow(), foyer("SANS-CONTRAT"), false);
        Instantane photo = Instantane.capturer(gestionnaire.executerPas(), gestionnaire, reseau, agora);
        assertEquals(1, photo.alertes().size());
        assertEquals(TypeAlerte.CONTRAT_DEFAUT, photo.alertes().get(0).type());
        assertEquals("ZONE-A", photo.alertes().get(0).zone());
        assertEquals(T0, photo.alertes().get(0).instant());
    }

    @Test
    @DisplayName("l'historique des transactions s'allonge à chaque pas")
    void historiqueCumule() {
        gestionnaire.executerPas();
        Instantane deuxieme = Instantane.capturer(gestionnaire.executerPas(), gestionnaire, reseau, agora);
        assertEquals(2, deuxieme.numeroPas());
        assertEquals(4, deuxieme.transactions().size());
        assertEquals(2, deuxieme.ordres().size()); // mais seuls les ordres du dernier pas
    }

    @Test
    @DisplayName("le taux de charge d'une ligne est 0 quand sa capacité est nulle")
    void chargeDUneLigne() {
        assertEquals(0.5, new Instantane.VueLigne("L", "A", "B", 1.0, 10.0, 20.0).charge());
        assertEquals(0.0, new Instantane.VueLigne("L", "A", "B", 1.0, 10.0, 0.0).charge());
        assertEquals(1.0, new Instantane.VueLigne("L", "A", "B", 1.0, 20.0, 20.0).charge());
    }

    @Test
    @DisplayName("l'instantané est immuable : modifier les listes d'origine ne le change pas")
    void immuable() {
        List<Instantane.VueZone> zones = new ArrayList<>(List.of(new Instantane.VueZone("A", 10, 1)));
        Instantane photo = new Instantane(1, T0, HEURE, zones, List.of(), List.of(), List.of(), List.of(), List.of(),
                Instantane.VueIndicateurs.vide(), 0, 0);
        zones.clear();
        assertEquals(1, photo.zones().size());
        assertThrows(UnsupportedOperationException.class, () -> photo.zones().clear());
        assertThrows(UnsupportedOperationException.class, () -> photo.membres().clear());
    }
}
