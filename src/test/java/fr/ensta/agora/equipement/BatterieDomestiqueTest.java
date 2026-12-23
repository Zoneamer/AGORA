package fr.ensta.agora.equipement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.ensta.agora.reseau.ConditionsEnvironnementales;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests de BatterieDomestique : stockage, déstockage, bornes, cycles, dégradation et arbitrage.
 * arbitrer(bilanAutres, conditions, durée) renvoie le bilan résiduel envoyé au marché.
 */
class BatterieDomestiqueTest {

    private static final double EPSILON = 1e-9;
    private BatterieDomestique batterie;
    private ConditionsEnvironnementales conditions;

    @BeforeEach
    void preparer() {
        batterie = new BatterieDomestique("BAT-1", 5.0, 10.0, 5.0, 1.0, 100);
        conditions = ConditionsEnvironnementales.neutres(Instant.parse("2026-01-01T12:00:00Z"));
    }

    /** GIVEN niveau 5 kWh, WHEN stocker(2), THEN niveauStock() = 7. */
    @Test
    void stockerAugmenteLeNiveau() {
        batterie.stocker(2.0, Duration.ofHours(1));
        assertEquals(7.0, batterie.niveauStock(), EPSILON);
        assertEquals(0.2, batterie.cyclesEquivalents(), EPSILON);
    }

    /** GIVEN niveau 9 kWh et capacité 10, WHEN stocker(5), THEN niveau = 10 (jamais au-delà) et seule la partie possible est acceptée. */
    @Test
    void stockerEstLimiteParLaCapacite() {
        BatterieDomestique presquePleine = new BatterieDomestique("BAT-2", 5.0, 10.0, 9.0, 1.0, 100);
        assertEquals(1.0, presquePleine.stocker(5.0, Duration.ofHours(1)), EPSILON);
        assertEquals(presquePleine.capaciteStockage(), presquePleine.niveauStock(), EPSILON);
    }

    /** GIVEN niveau 5 kWh, WHEN destocker(2), THEN niveauStock() = 3. */
    @Test
    void destockerDiminueLeNiveau() {
        assertEquals(2.0, batterie.destocker(2.0, Duration.ofHours(1)), EPSILON);
        assertEquals(3.0, batterie.niveauStock(), EPSILON);
    }

    /** GIVEN niveau 1 kWh, WHEN destocker(5), THEN niveau = 0 (jamais négatif) et seul 1 kWh est fourni. */
    @Test
    void destockerEstLimiteParLeNiveau() {
        BatterieDomestique faible = new BatterieDomestique("BAT-3", 5.0, 10.0, 1.0, 1.0, 100);
        assertEquals(1.0, faible.destocker(5.0, Duration.ofHours(1)), EPSILON);
        assertEquals(0.0, faible.niveauStock(), EPSILON);
    }

    /** GIVEN plusieurs charges et décharges, THEN le niveau reste toujours dans [0 ; capacité utile]. */
    @Test
    void leNiveauResteToujoursDansLesBornes() {
        for (int i = 0; i < 50; i++) {
            batterie.stocker(20.0, Duration.ofHours(1));
            batterie.destocker(20.0, Duration.ofHours(1));
            assertTrue(batterie.niveauStock() >= 0.0);
            assertTrue(batterie.niveauStock() <= batterie.capaciteStockage());
        }
    }

    @Test
    void laDegradationNeLaissePasLeStockAuDessusDeLaCapaciteUtile() {
        BatterieDomestique vieillissante = new BatterieDomestique("BAT-USURE", 10.0, 10.0, 5.0, 1.0, 100);

        vieillissante.stocker(5.0, Duration.ofHours(1));

        assertEquals(vieillissante.capaciteStockage(), vieillissante.niveauStock(), EPSILON);
        assertEquals(1.0, vieillissante.etatDeCharge(), EPSILON);
    }

    /** GIVEN une succession de charges/décharges, THEN le compteur de cycles augmente. */
    @Test
    void lesCyclesSontComptes() {
        double avant = batterie.cyclesEquivalents();
        batterie.stocker(2.0, Duration.ofHours(1));
        batterie.destocker(2.0, Duration.ofHours(1));
        assertTrue(batterie.cyclesEquivalents() > avant);
    }

    /** GIVEN un grand nombre de cycles, THEN la capacité utile diminue (dégradation), sans devenir négative. */
    @Test
    void lesCyclesDegradentLaCapaciteUtile() {
        BatterieDomestique vive = new BatterieDomestique("BAT-4", 100.0, 10.0, 10.0, 1.0, 10);
        double capaciteInitiale = vive.capaciteStockage();
        for (int i = 0; i < 30; i++) {
            vive.destocker(10.0, Duration.ofHours(1));
            vive.stocker(10.0, Duration.ofHours(1));
        }
        assertTrue(vive.capaciteStockage() < capaciteInitiale);
        assertTrue(vive.capaciteStockage() >= 0.0);
        assertTrue(vive.etatSante() >= 0.0 && vive.etatSante() <= 1.0);
    }

    /** GIVEN une batterie au rendement de 80 %, WHEN elle stocke 2 kWh, THEN 1,6 kWh sont conservés. */
    @Test
    void rendementDeChargeReduitLeStock() {
        BatterieDomestique rendementReduit =
                new BatterieDomestique("BAT-EFF", 5.0, 10.0, 0.0, 0.8, 100);

        assertEquals(2.0, rendementReduit.stocker(2.0, Duration.ofHours(1)), EPSILON);
        assertEquals(1.6, rendementReduit.niveauStock(), EPSILON);
    }

    /** GIVEN un stock de 5 kWh et un rendement de 80 %, WHEN 2 kWh sont restitués, THEN le stock baisse de 2,5 kWh. */
    @Test
    void rendementDeDechargeAugmenteLEnergiePrelevee() {
        BatterieDomestique rendementReduit =
                new BatterieDomestique("BAT-EFF", 5.0, 10.0, 5.0, 0.8, 100);

        assertEquals(2.0, rendementReduit.destocker(2.0, Duration.ofHours(1)), EPSILON);
        assertEquals(2.5, rendementReduit.niveauStock(), EPSILON);
    }

    /** GIVEN bilanAutres = +3 kWh (surplus) et place disponible, WHEN arbitrer, THEN la batterie se charge et le résidu est inférieur à +3. */
    @Test
    void arbitrerAbsorbeUnSurplus() {
        double residu = batterie.arbitrer(3.0, conditions, Duration.ofHours(1));
        assertEquals(0.0, residu, EPSILON);
        assertEquals(8.0, batterie.niveauStock(), EPSILON);
    }

    /** GIVEN bilanAutres = -3 kWh (déficit) et batterie chargée, WHEN arbitrer, THEN la batterie se décharge et le résidu est supérieur à -3 (moins négatif). */
    @Test
    void arbitrerCombleUnDeficit() {
        double residu = batterie.arbitrer(-3.0, conditions, Duration.ofHours(1));
        assertEquals(0.0, residu, EPSILON);
        assertEquals(2.0, batterie.niveauStock(), EPSILON);
    }

    /** GIVEN batterie pleine et surplus, WHEN arbitrer, THEN le surplus passe intact au marché. */
    @Test
    void arbitrerBatteriePleineLaisseLeSurplus() {
        BatterieDomestique pleine = new BatterieDomestique("BAT-5", 5.0, 10.0, 10.0, 1.0, 100);
        assertEquals(3.0, pleine.arbitrer(3.0, conditions, Duration.ofHours(1)), EPSILON);
    }

    /** GIVEN batterie vide et déficit, WHEN arbitrer, THEN le déficit passe intact au marché. */
    @Test
    void arbitrerBatterieVideLaisseLeDeficit() {
        BatterieDomestique vide = new BatterieDomestique("BAT-6", 5.0, 10.0, 0.0, 1.0, 100);
        assertEquals(-3.0, vide.arbitrer(-3.0, conditions, Duration.ofHours(1)), EPSILON);
    }

    /** GIVEN n'importe quel arbitrage, THEN énergie conservée : variation de stock + résidu = bilanAutres (aux pertes de charge près si modélisées). */
    @Test
    void arbitrerConserveLEnergie() {
        double niveauAvant = batterie.niveauStock();
        double bilan = 3.0;
        double residu = batterie.arbitrer(bilan, conditions, Duration.ofHours(1));
        double variation = batterie.niveauStock() - niveauAvant;
        assertEquals(bilan, residu + variation, EPSILON);
    }

    /** GIVEN un rendement de 80 %, WHEN la batterie arbitre un surplus de 3 kWh, THEN la perte de charge vaut 0,6 kWh. */
    @Test
    void arbitrageTientCompteDesPertesDeCharge() {
        BatterieDomestique rendementReduit =
                new BatterieDomestique("BAT-EFF", 5.0, 10.0, 0.0, 0.8, 100);

        double residu = rendementReduit.arbitrer(3.0, conditions, Duration.ofHours(1));

        assertEquals(0.0, residu, EPSILON);
        assertEquals(2.4, rendementReduit.niveauStock(), EPSILON);
        assertEquals(0.6, 3.0 - residu - rendementReduit.niveauStock(), EPSILON);
    }

    /** GIVEN une limite de puissance de 2 kW, WHEN charge et décharge durent 30 minutes, THEN chaque échange est limité à 1 kWh. */
    @Test
    void puissanceLimiteLesEchangesSelonLaDuree() {
        BatterieDomestique limitee =
                new BatterieDomestique("BAT-LIM", 2.0, 10.0, 0.0, 1.0, 100);
        Duration demiHeure = Duration.ofMinutes(30);

        assertEquals(1.0, limitee.stocker(5.0, demiHeure), EPSILON);
        assertEquals(1.0, limitee.niveauStock(), EPSILON);
        assertEquals(1.0, limitee.destocker(5.0, demiHeure), EPSILON);
        assertEquals(0.0, limitee.niveauStock(), EPSILON);
    }

    /** GIVEN cyclesMax = 10, WHEN 5 cycles équivalents sont effectués, THEN l'état de santé vaut 0,9 et atteint 0,8 à 10 cycles. */
    @Test
    void degradationLineaireAvecUnPlancherAQuatreVingtsPourCent() {
        BatterieDomestique vieillissante =
                new BatterieDomestique("BAT-VIE", 10.0, 10.0, 0.0, 1.0, 10);
        for (int i = 0; i < 10; i++) {
            vieillissante.stocker(5.0, Duration.ofHours(1));
            vieillissante.destocker(5.0, Duration.ofHours(1));
        }
        assertEquals(5.0, vieillissante.cyclesEquivalents(), EPSILON);
        assertEquals(0.9, vieillissante.etatSante(), EPSILON);

        for (int i = 0; i < 10; i++) {
            vieillissante.stocker(5.0, Duration.ofHours(1));
            vieillissante.destocker(5.0, Duration.ofHours(1));
        }
        assertEquals(10.0, vieillissante.cyclesEquivalents(), EPSILON);
        assertEquals(0.8, vieillissante.etatSante(), EPSILON);

        vieillissante.stocker(5.0, Duration.ofHours(1));
        assertEquals(0.8, vieillissante.etatSante(), EPSILON);
    }

    /** WHEN estDisponible(instant) pour n'importe quel instant, THEN toujours true. */
    @Test
    void estToujoursDisponible() {
        assertTrue(batterie.estDisponible(Instant.parse("2026-01-01T12:00:00Z")));
    }

    /** GIVEN appels à produireEnergie et consommerEnergie, THEN niveauStock inchangé (ce sont des quantités maximales, lecture seule). */
    @Test
    void produireEtConsommerNeModifientPasLeStock() {
        double niveauAvant = batterie.niveauStock();
        batterie.produireEnergie(conditions, Duration.ofHours(1));
        batterie.consommerEnergie(conditions, Duration.ofHours(1));
        assertEquals(niveauAvant, batterie.niveauStock(), EPSILON);
    }

    /** GIVEN capacité <= 0, état initial supérieur à la capacité ou rendement invalide, THEN IllegalArgumentException. */
    @Test
    void constructeurRefuseDesParametresInvalides() {
        assertThrows(IllegalArgumentException.class,
                () -> new BatterieDomestique("BAT", 5.0, 0.0, 0.0, 1.0, 100));
        assertThrows(IllegalArgumentException.class,
                () -> new BatterieDomestique("BAT", 5.0, 10.0, 11.0, 1.0, 100));
        assertThrows(IllegalArgumentException.class,
                () -> new BatterieDomestique("BAT", 5.0, 10.0, 5.0, 0.0, 100));
        assertThrows(IllegalArgumentException.class,
                () -> new BatterieDomestique("BAT", 5.0, 10.0, 5.0, 1.0, 0));
    }

    @Test
    void echangesNegatifsRefuses() {
        assertThrows(IllegalArgumentException.class,
                () -> batterie.stocker(-1.0, Duration.ofHours(1)));
        assertThrows(IllegalArgumentException.class,
                () -> batterie.destocker(-1.0, Duration.ofHours(1)));
    }
}
