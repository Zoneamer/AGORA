package fr.ensta.agora.marche;

import fr.ensta.agora.commun.Montant;
import fr.ensta.agora.commun.TypeOrdre;
import fr.ensta.agora.membre.ProsommateurResidentiel;
import fr.ensta.agora.testutil.Doublures.ZoneTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static fr.ensta.agora.testutil.Doublures.T0;
import static fr.ensta.agora.testutil.Doublures.assertMontant;
import static fr.ensta.agora.testutil.Doublures.foyer;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests d'Ordre : une quantité restante qui diminue (consommer), remonte (restituer) et se solde. */
class OrdreTest {

    private final Montant prix = Montant.de(0.12);
    private ProsommateurResidentiel membre;
    private Ordre ordre;

    @BeforeEach
    void creerOrdre() {
        membre = foyer("M1");
        ordre = new Ordre("ORD-1", TypeOrdre.OFFRE, membre, 5.0, prix, T0);
    }

    @Test
    @DisplayName("un ordre neuf expose ses attributs, avec une quantité restante égale à la quantité initiale")
    void ordreNeuf() {
        assertEquals("ORD-1", ordre.id());
        assertEquals(TypeOrdre.OFFRE, ordre.type());
        assertSame(membre, ordre.membre());
        assertEquals(5.0, ordre.quantiteInitialeKwh());
        assertEquals(5.0, ordre.quantiteRestanteKwh());
        assertSame(prix, ordre.prixLimite());
        assertEquals(T0, ordre.instant());
        assertFalse(ordre.estSolde());
    }

    @Test
    @DisplayName("la zone de l'ordre est celle du membre, et le suit s'il change de zone")
    void zoneDeduiteDuMembre() {
        ZoneTest zoneA = new ZoneTest("A");
        ZoneTest zoneB = new ZoneTest("B");
        membre.definirZone(zoneA);
        assertSame(zoneA, ordre.zone());
        membre.definirZone(zoneB);
        assertSame(zoneB, ordre.zone());
    }

    @Test
    @DisplayName("le constructeur refuse les paramètres absents, une quantité invalide ou un prix négatif")
    void constructeurRefuseLesParametresInvalides() {
        assertThrows(IllegalArgumentException.class, () -> new Ordre(null, TypeOrdre.OFFRE, membre, 1, prix, T0));
        assertThrows(IllegalArgumentException.class, () -> new Ordre(" ", TypeOrdre.OFFRE, membre, 1, prix, T0));
        assertThrows(IllegalArgumentException.class, () -> new Ordre("x", null, membre, 1, prix, T0));
        assertThrows(IllegalArgumentException.class, () -> new Ordre("x", TypeOrdre.OFFRE, null, 1, prix, T0));
        assertThrows(IllegalArgumentException.class, () -> new Ordre("x", TypeOrdre.OFFRE, membre, 1, null, T0));
        assertThrows(IllegalArgumentException.class, () -> new Ordre("x", TypeOrdre.OFFRE, membre, 1, prix, null));
        assertThrows(IllegalArgumentException.class, () -> new Ordre("x", TypeOrdre.OFFRE, membre, 0, prix, T0));
        assertThrows(IllegalArgumentException.class, () -> new Ordre("x", TypeOrdre.OFFRE, membre, -1, prix, T0));
        assertThrows(IllegalArgumentException.class, () -> new Ordre("x", TypeOrdre.OFFRE, membre, Double.NaN, prix, T0));
        assertThrows(IllegalArgumentException.class,
                () -> new Ordre("x", TypeOrdre.OFFRE, membre, 1, Montant.de(-0.01), T0));
    }

    @Test
    @DisplayName("consommer retire une quantité et la solde quand il ne reste plus rien")
    void consommer() {
        ordre.consommer(2.0);
        assertEquals(3.0, ordre.quantiteRestanteKwh());
        assertFalse(ordre.estSolde());
        ordre.consommer(3.0);
        assertEquals(0.0, ordre.quantiteRestanteKwh());
        assertTrue(ordre.estSolde());
        assertEquals(5.0, ordre.quantiteInitialeKwh()); // la quantité initiale ne change jamais
    }

    @Test
    @DisplayName("consommer refuse une quantité nulle, négative, NaN ou supérieure au restant")
    void consommerRefuseLesQuantitesInvalides() {
        ordre.consommer(2.0);
        assertThrows(IllegalArgumentException.class, () -> ordre.consommer(0));
        assertThrows(IllegalArgumentException.class, () -> ordre.consommer(-1));
        assertThrows(IllegalArgumentException.class, () -> ordre.consommer(Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> ordre.consommer(3.5));
        assertEquals(3.0, ordre.quantiteRestanteKwh()); // rien n'a changé après les refus
    }

    @Test
    @DisplayName("les restes d'arrondi des double ne laissent pas un ordre « presque soldé »")
    void toleranceAuxArrondis() {
        Ordre petit = new Ordre("ORD-2", TypeOrdre.DEMANDE, membre, 0.3, prix, T0);
        petit.consommer(0.1);
        petit.consommer(0.2); // 0,1 + 0,2 n'est pas exactement 0,3 en double
        assertTrue(petit.estSolde());
    }

    @Test
    @DisplayName("un dépassement inférieur à la tolérance est accepté sans rendre le reste négatif")
    void depassementMinuscule() {
        Ordre petit = new Ordre("ORD-3", TypeOrdre.DEMANDE, membre, 1.0, prix, T0);
        petit.consommer(1.0 + Ordre.TOLERANCE_KWH / 2);
        assertEquals(0.0, petit.quantiteRestanteKwh());
        assertTrue(petit.estSolde());
    }

    @Test
    @DisplayName("restituer remet dans l'ordre une quantité déjà consommée")
    void restituer() {
        ordre.consommer(4.0);
        ordre.restituer(1.5);
        assertEquals(2.5, ordre.quantiteRestanteKwh());
        ordre.restituer(2.5); // retour exact à la quantité initiale
        assertEquals(5.0, ordre.quantiteRestanteKwh());
    }

    @Test
    @DisplayName("restituer refuse une quantité invalide ou qui dépasserait la quantité initiale")
    void restituerRefuseLesQuantitesInvalides() {
        ordre.consommer(1.0);
        assertThrows(IllegalArgumentException.class, () -> ordre.restituer(0));
        assertThrows(IllegalArgumentException.class, () -> ordre.restituer(-1));
        assertThrows(IllegalArgumentException.class, () -> ordre.restituer(Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> ordre.restituer(1.5));
        assertEquals(4.0, ordre.quantiteRestanteKwh());
    }

    @Test
    @DisplayName("restituer avec un excédent de l'ordre de l'arrondi ramène à la quantité initiale")
    void restituerAvecArrondi() {
        ordre.consommer(1.0);
        ordre.restituer(1.0 + Ordre.TOLERANCE_KWH / 2);
        assertEquals(5.0, ordre.quantiteRestanteKwh());
    }

    @Test
    @DisplayName("toString résume l'ordre")
    void affichage() {
        assertEquals("ORD-1 [OFFRE] M1 : 5.0/5.0 kWh restants", ordre.toString());
    }

    @Test
    @DisplayName("le prix limite se vérifie à la valeur")
    void prixLimite() {
        assertMontant(0.12, ordre.prixLimite());
    }
}
