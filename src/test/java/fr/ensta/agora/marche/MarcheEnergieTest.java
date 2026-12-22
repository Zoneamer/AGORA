package fr.ensta.agora.marche;

import fr.ensta.agora.commun.TypeOrdre;
import fr.ensta.agora.exception.OffreInvalideException;
import fr.ensta.agora.membre.ProsommateurResidentiel;
import fr.ensta.agora.reseau.ReseauElectrique;
import fr.ensta.agora.testutil.Doublures.EspionStrategie;
import fr.ensta.agora.testutil.Doublures.ZoneTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static fr.ensta.agora.testutil.Doublures.foyer;
import static fr.ensta.agora.testutil.Doublures.ordre;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests de MarcheEnergie. La stratégie est un espion : elle note ce que le marché lui transmet,
 * ce qui permet de vérifier le filtrage par zone sans dépendre des vrais algorithmes de répartition.
 */
class MarcheEnergieTest {

    private EspionStrategie espion;
    private MarcheEnergie marche;
    private ZoneTest zoneA;
    private ZoneTest zoneB;
    private ProsommateurResidentiel m1; // zone A
    private ProsommateurResidentiel m2; // zone A
    private ProsommateurResidentiel m3; // zone B
    private ProsommateurResidentiel m4; // zone B
    private Ordre offreA;
    private Ordre demandeA;
    private Ordre offreB;
    private Ordre demandeB;

    @BeforeEach
    void creerMarche() throws OffreInvalideException {
        espion = new EspionStrategie();
        marche = new MarcheEnergie(espion);
        zoneA = new ZoneTest("A");
        zoneB = new ZoneTest("B");
        m1 = foyer("M1", zoneA);
        m2 = foyer("M2", zoneA);
        m3 = foyer("M3", zoneB);
        m4 = foyer("M4", zoneB);
        offreA = ordre(TypeOrdre.OFFRE, m1, 5);
        demandeA = ordre(TypeOrdre.DEMANDE, m2, 3);
        offreB = ordre(TypeOrdre.OFFRE, m3, 4);
        demandeB = ordre(TypeOrdre.DEMANDE, m4, 6);
    }

    private void toutPublier() throws OffreInvalideException {
        marche.publier(offreA);
        marche.publier(demandeA);
        marche.publier(offreB);
        marche.publier(demandeB);
    }

    // ----- Construction, stratégie -----

    @Test
    @DisplayName("le constructeur refuse une stratégie absente ; un carnet neuf est vide")
    void construction() {
        assertThrows(IllegalArgumentException.class, () -> new MarcheEnergie(null));
        assertSame(espion, marche.strategie());
        assertTrue(marche.carnet().isEmpty());
    }

    @Test
    @DisplayName("changerStrategie remplace la stratégie, et refuse une stratégie absente")
    void changerStrategie() {
        EspionStrategie autre = new EspionStrategie();
        marche.changerStrategie(autre);
        assertSame(autre, marche.strategie());
        assertThrows(IllegalArgumentException.class, () -> marche.changerStrategie(null));
        assertSame(autre, marche.strategie()); // inchangée après le refus
    }

    // ----- Publication, annulation -----

    @Test
    @DisplayName("le carnet liste les offres puis les demandes, dans l'ordre de publication, en lecture seule")
    void carnet() throws OffreInvalideException {
        toutPublier();
        assertEquals(List.of(offreA, offreB, demandeA, demandeB), marche.carnet());
        assertThrows(UnsupportedOperationException.class, () -> marche.carnet().clear());
    }

    @Test
    @DisplayName("publier refuse un ordre absent, soldé, ou dont l'identifiant est déjà pris")
    void publierRefuseLesOrdresInvalides() throws OffreInvalideException {
        marche.publier(offreA);
        assertThrows(OffreInvalideException.class, () -> marche.publier(null));
        Ordre solde = ordre(TypeOrdre.OFFRE, m1, 1);
        solde.consommer(1);
        assertThrows(OffreInvalideException.class, () -> marche.publier(solde));
        // même identifiant que offreA, même dans l'autre liste (demande)
        Ordre doublon = new Ordre(offreA.id(), TypeOrdre.DEMANDE, m2, 1, offreA.prixLimite(), offreA.instant());
        assertThrows(OffreInvalideException.class, () -> marche.publier(doublon));
        assertEquals(1, marche.carnet().size());
    }

    @Test
    @DisplayName("annulerOrdre retire une offre ou une demande, et signale un identifiant inconnu")
    void annulerOrdre() throws OffreInvalideException {
        toutPublier();
        assertTrue(marche.annulerOrdre(offreA.id()));
        assertTrue(marche.annulerOrdre(demandeA.id()));
        assertFalse(marche.annulerOrdre(offreA.id())); // déjà retiré
        assertFalse(marche.annulerOrdre("inconnu"));
        assertFalse(marche.annulerOrdre(null));
        assertEquals(2, marche.carnet().size());
    }

    @Test
    @DisplayName("viderCarnet supprime tous les ordres et libère leurs identifiants")
    void viderCarnet() throws OffreInvalideException {
        toutPublier();
        marche.viderCarnet();
        assertTrue(marche.carnet().isEmpty());
        marche.publier(offreA); // l'identifiant est de nouveau libre
        assertEquals(1, marche.carnet().size());
    }

    // ----- Niveau 1 : une zone -----

    @Test
    @DisplayName("apparier(zone) ne transmet à la stratégie que les ordres de cette zone, sans réseau")
    void apparierUneZone() throws OffreInvalideException {
        toutPublier();
        List<Transaction> resultat = marche.apparier(zoneA);
        assertEquals(1, espion.appels);
        assertEquals(List.of(offreA), espion.offres);
        assertEquals(List.of(demandeA), espion.demandes);
        assertNull(espion.reseau);
        assertTrue(resultat.isEmpty());
    }

    @Test
    @DisplayName("apparier(zone) n'appelle pas la stratégie s'il manque les offres ou les demandes de la zone")
    void apparierZoneIncomplete() throws OffreInvalideException {
        marche.publier(offreA);                       // une offre, aucune demande en zone A
        assertTrue(marche.apparier(zoneA).isEmpty());
        assertTrue(marche.apparier(new ZoneTest("VIDE")).isEmpty());
        marche.publier(demandeB);                     // une demande en zone B, mais pas d'offre en B
        assertTrue(marche.apparier(zoneB).isEmpty());
        assertEquals(0, espion.appels);
    }

    @Test
    @DisplayName("apparier refuse une zone absente")
    void apparierRefuseUneZoneAbsente() {
        assertThrows(IllegalArgumentException.class, () -> marche.apparier(null));
    }

    @Test
    @DisplayName("apparier ignore les ordres soldés")
    void apparierIgnoreLesOrdresSoldes() throws OffreInvalideException {
        toutPublier();
        offreA.consommer(5);
        assertTrue(marche.apparier(zoneA).isEmpty());
        assertEquals(0, espion.appels);
    }

    // ----- Niveau 2 : toutes les zones -----

    @Test
    @DisplayName("apparierInterZones transmet les ordres non soldés de toutes les zones, avec le réseau")
    void apparierInterZones() throws OffreInvalideException {
        toutPublier();
        offreB.consommer(4); // soldé au niveau 1 : doit être exclu
        ReseauElectrique reseau = new ReseauElectrique();
        marche.apparierInterZones(reseau);
        assertEquals(1, espion.appels);
        assertSame(reseau, espion.reseau);
        assertEquals(List.of(offreA), espion.offres);
        assertEquals(List.of(demandeA, demandeB), espion.demandes);
    }

    @Test
    @DisplayName("apparierInterZones n'appelle pas la stratégie sans offre ou sans demande, et refuse un réseau absent")
    void apparierInterZonesLimites() throws OffreInvalideException {
        ReseauElectrique reseau = new ReseauElectrique();
        assertThrows(IllegalArgumentException.class, () -> marche.apparierInterZones(null));
        assertTrue(marche.apparierInterZones(reseau).isEmpty());   // carnet vide
        marche.publier(offreA);
        assertTrue(marche.apparierInterZones(reseau).isEmpty());   // offres seulement
        marche.annulerOrdre(offreA.id());
        marche.publier(demandeA);
        assertTrue(marche.apparierInterZones(reseau).isEmpty());   // demandes seulement
        assertEquals(0, espion.appels);
    }

    // ----- Niveau 3 : les restes -----

    @Test
    @DisplayName("offresRestantes et demandesRestantes ne contiennent que les ordres non soldés")
    void restes() throws OffreInvalideException {
        toutPublier();
        assertEquals(List.of(offreA, offreB), marche.offresRestantes());
        assertEquals(List.of(demandeA, demandeB), marche.demandesRestantes());
        offreA.consommer(5);
        demandeB.consommer(6);
        assertEquals(List.of(offreB), marche.offresRestantes());
        assertEquals(List.of(demandeA), marche.demandesRestantes());
    }
}