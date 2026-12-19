package fr.ensta.agora.equipement;

import static org.junit.jupiter.api.Assertions.fail;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests de BatterieDomestique : stockage, déstockage, bornes, cycles, dégradation et arbitrage.
 * arbitrer(bilanAutres, conditions, durée) renvoie le bilan résiduel envoyé au marché.
 */
class BatterieDomestiqueTest {

    @BeforeEach
    void preparer() {
        // TODO : créer une BatterieDomestique (capacité 10 kWh, état de charge initial 50 %)
    }

    /** GIVEN niveau 5 kWh, WHEN stocker(2), THEN niveauStock() = 7. */
    @Test
    void stockerAugmenteLeNiveau() { fail("À implémenter"); }

    /** GIVEN niveau 9 kWh et capacité 10, WHEN stocker(5), THEN niveau = 10 (jamais au-delà) et seule la partie possible est acceptée. */
    @Test
    void stockerEstLimiteParLaCapacite() { fail("À implémenter"); }

    /** GIVEN niveau 5 kWh, WHEN destocker(2), THEN niveauStock() = 3. */
    @Test
    void destockerDiminueLeNiveau() { fail("À implémenter"); }

    /** GIVEN niveau 1 kWh, WHEN destocker(5), THEN niveau = 0 (jamais négatif) et seul 1 kWh est fourni. */
    @Test
    void destockerEstLimiteParLeNiveau() { fail("À implémenter"); }

    /** GIVEN plusieurs charges et décharges, THEN le niveau reste toujours dans [0 ; capacité utile]. */
    @Test
    void leNiveauResteToujoursDansLesBornes() { fail("À implémenter"); }

    /** GIVEN une succession de charges/décharges, THEN le compteur de cycles augmente. */
    @Test
    void lesCyclesSontComptes() { fail("À implémenter"); }

    /** GIVEN un grand nombre de cycles, THEN la capacité utile diminue (dégradation), sans devenir négative. */
    @Test
    void lesCyclesDegradentLaCapaciteUtile() { fail("À implémenter"); }

    /** GIVEN bilanAutres = +3 kWh (surplus) et place disponible, WHEN arbitrer, THEN la batterie se charge et le résidu est inférieur à +3. */
    @Test
    void arbitrerAbsorbeUnSurplus() { fail("À implémenter"); }

    /** GIVEN bilanAutres = -3 kWh (déficit) et batterie chargée, WHEN arbitrer, THEN la batterie se décharge et le résidu est supérieur à -3 (moins négatif). */
    @Test
    void arbitrerCombleUnDeficit() { fail("À implémenter"); }

    /** GIVEN batterie pleine et surplus, WHEN arbitrer, THEN le surplus passe intact au marché. */
    @Test
    void arbitrerBatteriePleineLaisseLeSurplus() { fail("À implémenter"); }

    /** GIVEN batterie vide et déficit, WHEN arbitrer, THEN le déficit passe intact au marché. */
    @Test
    void arbitrerBatterieVideLaisseLeDeficit() { fail("À implémenter"); }

    /** GIVEN n'importe quel arbitrage, THEN énergie conservée : variation de stock + résidu = bilanAutres (aux pertes de charge près si modélisées). */
    @Test
    void arbitrerConserveLEnergie() { fail("À implémenter"); }

    /** WHEN estDisponible(instant) pour n'importe quel instant, THEN toujours true. */
    @Test
    void estToujoursDisponible() { fail("À implémenter"); }

    /** GIVEN appels à produireEnergie et consommerEnergie, THEN niveauStock inchangé (ce sont des quantités maximales, lecture seule). */
    @Test
    void produireEtConsommerNeModifientPasLeStock() { fail("À implémenter"); }

    /** GIVEN capacité <= 0 ou état de charge hors [0 ; 1], WHEN construction, THEN IllegalArgumentException (à confirmer). */
    @Test
    void constructeurRefuseDesParametresInvalides() { fail("À implémenter"); }
}