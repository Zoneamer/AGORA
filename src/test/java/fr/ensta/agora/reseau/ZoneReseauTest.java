package fr.ensta.agora.reseau;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.ensta.agora.commun.Montant;
import fr.ensta.agora.exception.CapaciteReseauDepasseeException;
import fr.ensta.agora.membre.MembreCommunaute;
import fr.ensta.agora.membre.ProsommateurResidentiel;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests de ZoneReseau (un pylône + son transformateur) : membres, bilan, capacité en kWh sur un pas,
 * pertes locales, conditions environnementales. Capacité en kW convertie en kWh via la durée du pas.
 */
class ZoneReseauTest {

    private ZoneReseau zone;
    private ProsommateurResidentiel membre;

    @BeforeEach
    void preparer() {
        zone = new ZoneReseau("ZONE-A", 10.0, 0.02);
        membre = new ProsommateurResidentiel(
                "MEMBRE-1", "Foyer test", new Montant(BigDecimal.TEN), 2);
    }

    // ----- Membres -----

    /** GIVEN ajouterMembre(m), THEN m fait partie de la zone ET m.zone() renvoie cette zone (lien posé via definirZone). */
    @Test
    void ajouterMembreLieLesDeuxCotes() {
        zone.ajouterMembre(membre);
        assertTrue(zone.membres().contains(membre));
        assertSame(zone, membre.zone());
    }

    /** GIVEN le même membre ajouté deux fois, THEN la seconde tentative est refusée et aucun doublon n'est créé. */
    @Test
    void ajouterLeMemeMembreDeuxFois() {
        zone.ajouterMembre(membre);
        assertThrows(IllegalArgumentException.class, () -> zone.ajouterMembre(membre));
        assertEquals(1, zone.membres().size());
    }

    /** GIVEN un membre déjà rattaché à une autre zone, WHEN ajouterMembre, THEN refus (un membre appartient à une seule zone). */
    @Test
    void unMembreNAppartientQuAUneSeuleZone() {
        ZoneReseau autre = new ZoneReseau("ZONE-B", 10.0, 0.02);
        zone.ajouterMembre(membre);
        assertThrows(IllegalArgumentException.class, () -> autre.ajouterMembre(membre));
    }

    /** WHEN on modifie la liste renvoyée par membres(), THEN la zone est protégée. */
    @Test
    void listeDeMembresProtegee() {
        zone.ajouterMembre(membre);
        assertThrows(UnsupportedOperationException.class, () -> zone.membres().clear());
    }

    // ----- Bilan -----

    /** GIVEN membres à +5, -2 et -1 kWh, WHEN bilanZone, THEN +2 kWh. */
    @Test
    void bilanZoneEstLaSommeDesBilansDesMembres() {
        ZoneReseau membreZone = new ZoneReseau("ZONE-SUM", 10.0, 0.02);
        MembreTest bil1 = new MembreTest("M1", 5.0);
        MembreTest bil2 = new MembreTest("M2", -2.0);
        MembreTest bil3 = new MembreTest("M3", -1.0);
        membreZone.ajouterMembre(bil1);
        membreZone.ajouterMembre(bil2);
        membreZone.ajouterMembre(bil3);
        ConditionsEnvironnementales conditions =
                ConditionsEnvironnementales.neutres(Instant.parse("2026-01-01T12:00:00Z"));
        assertEquals(2.0, membreZone.bilanZone(conditions, Duration.ofHours(1)), 1e-9);
    }

    /** GIVEN une zone sans membre, WHEN bilanZone, THEN 0. */
    @Test
    void bilanZoneVideEstNul() {
        ConditionsEnvironnementales conditions =
                ConditionsEnvironnementales.neutres(Instant.parse("2026-01-01T12:00:00Z"));
        assertEquals(0.0, zone.bilanZone(conditions, Duration.ofHours(1)), 1e-9);
    }

    // ----- Capacité -----

    /** GIVEN capacité 10 kW et pas d'1 h, WHEN verifierCapacite(10 kWh), THEN aucune exception (limite incluse). */
    @Test
    void fluxEgalALaCapaciteEstAccepte() throws CapaciteReseauDepasseeException {
        zone.verifierCapacite(10.0, Duration.ofHours(1));
    }

    /** GIVEN capacité 10 kW et pas d'1 h, WHEN verifierCapacite(10,01 kWh), THEN CapaciteReseauDepasseeException. */
    @Test
    void fluxSuperieurALaCapaciteLeveUneException() {
        assertThrows(CapaciteReseauDepasseeException.class,
                () -> zone.verifierCapacite(10.01, Duration.ofHours(1)));
    }

    /** GIVEN capacité 10 kW, WHEN pas de 2 h, THEN capacité d'énergie = 20 kWh : 15 kWh acceptés (conversion kW → kWh). */
    @Test
    void laCapaciteDependDeLaDureeDuPas() throws CapaciteReseauDepasseeException {
        zone.accepterFlux(15.0, Duration.ofHours(2));
        assertEquals(15.0, zone.fluxPasKwh(), 1e-9);
    }

    /** GIVEN deux flux de 6 kWh acceptés successivement dans le même pas (capacité 10 kWh), THEN le second est refusé (cumul des flux du pas). */
    @Test
    void lesFluxSeCumulentDansUnPas() throws CapaciteReseauDepasseeException {
        zone.accepterFlux(6.0, Duration.ofHours(1));
        assertThrows(CapaciteReseauDepasseeException.class,
                () -> zone.accepterFlux(6.0, Duration.ofHours(1)));
        assertEquals(6.0, zone.fluxPasKwh(), 1e-9);
    }

    /** GIVEN flux cumulé proche de la limite, WHEN reinitialiserPas, THEN la capacité redevient entièrement disponible. */
    @Test
    void reinitialiserPasLibereLaCapacite() throws CapaciteReseauDepasseeException {
        zone.accepterFlux(9.0, Duration.ofHours(1));
        zone.reinitialiserPas();
        zone.verifierCapacite(10.0, Duration.ofHours(1));
        assertEquals(0.0, zone.fluxPasKwh(), 1e-9);
    }

    /** GIVEN un flux négatif, WHEN verifierCapacite, THEN IllegalArgumentException. */
    @Test
    void fluxNegatifRefuse() {
        assertThrows(IllegalArgumentException.class,
                () -> zone.verifierCapacite(-1.0, Duration.ofHours(1)));
    }

    // ----- Pertes locales et météo -----

    /** GIVEN taux de perte local 2 %, WHEN pertesLocales(10 kWh), THEN 0,2 kWh. */
    @Test
    void pertesLocalesProportionnellesAuTaux() {
        assertEquals(0.2, zone.pertesLocales(10.0), 1e-9);
    }

    /** GIVEN taux hors [0 ; 1[, WHEN construction, THEN IllegalArgumentException. */
    @Test
    void constructeurRefuseUnTauxInvalide() {
        assertThrows(IllegalArgumentException.class,
                () -> new ZoneReseau("ZONE", 10.0, -0.1));
        assertThrows(IllegalArgumentException.class,
                () -> new ZoneReseau("ZONE", 10.0, 1.0));
    }

    /** GIVEN mettreAJourConditions(c), THEN conditions() renvoie c. */
    @Test
    void mettreAJourConditionsEstLue() {
        ConditionsEnvironnementales conditions =
                ConditionsEnvironnementales.neutres(Instant.parse("2026-01-01T12:00:00Z"));
        zone.mettreAJourConditions(conditions);
        assertSame(conditions, zone.conditions());
    }

    /** GIVEN une zone neuve, WHEN conditions(), THEN null jusqu'à la première mise à jour. */
    @Test
    void conditionsAvantLaPremiereMiseAJour() {
        assertNull(zone.conditions());
    }

    /** GIVEN capacité <= 0, WHEN construction, THEN IllegalArgumentException. */
    @Test
    void constructeurRefuseUneCapaciteNonPositive() {
        assertThrows(IllegalArgumentException.class,
                () -> new ZoneReseau("ZONE", 0.0, 0.02));
    }

    private static final class MembreTest extends MembreCommunaute {
        private final double bilan;

        private MembreTest(String id, double bilan) {
            super(id, "Membre " + id, new Montant(BigDecimal.ZERO), new Montant(BigDecimal.ZERO));
            this.bilan = bilan;
        }

        @Override
        public double volumeMaxParPasKwh() {
            return 100.0;
        }

        @Override
        public String categorie() {
            return "Test";
        }

        @Override
        public double bilanNet(ConditionsEnvironnementales conditions, Duration pas) {
            return bilan;
        }
    }
}