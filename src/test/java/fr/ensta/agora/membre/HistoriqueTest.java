package fr.ensta.agora.membre;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static fr.ensta.agora.testutil.Doublures.T0;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests de Historique : un relevé par pas, du plus ancien au plus récent. */
class HistoriqueTest {

    private Historique historique;

    @BeforeEach
    void creerHistorique() {
        historique = new Historique();
    }

    private void remplir() {
        historique.enregistrer(T0, 5, 2);
        historique.enregistrer(T0.plusSeconds(3600), 1, 4);
        historique.enregistrer(T0.plusSeconds(7200), 0, 0);
    }

    @Test
    @DisplayName("un historique neuf est vide")
    void historiqueVide() {
        assertEquals(0, historique.taille());
        assertTrue(historique.dernier().isEmpty());
        assertTrue(historique.releves().isEmpty());
        assertEquals(0.0, historique.productionTotaleKwh());
        assertEquals(0.0, historique.consommationTotaleKwh());
    }

    @Test
    @DisplayName("enregistrer ajoute les relevés dans l'ordre")
    void enregistrer() {
        remplir();
        assertEquals(3, historique.taille());
        assertEquals(T0, historique.releves().get(0).instant());
        assertEquals(T0.plusSeconds(7200), historique.dernier().orElseThrow().instant());
    }

    @Test
    @DisplayName("le bilan d'un relevé est production - consommation")
    void bilanDuReleve() {
        remplir();
        assertEquals(3.0, historique.releves().get(0).bilan());
        assertEquals(-3.0, historique.releves().get(1).bilan());
    }

    @Test
    @DisplayName("les totaux additionnent tous les relevés")
    void totaux() {
        remplir();
        assertEquals(6.0, historique.productionTotaleKwh());
        assertEquals(6.0, historique.consommationTotaleKwh());
    }

    @Test
    @DisplayName("entre renvoie les relevés de [début, fin[ : début inclus, fin exclue")
    void entre() {
        remplir();
        assertEquals(2, historique.entre(T0, T0.plusSeconds(7200)).size());
        assertEquals(3, historique.entre(T0, T0.plusSeconds(7201)).size());
        assertTrue(historique.entre(T0.plusSeconds(10), T0.plusSeconds(20)).isEmpty());
    }

    @Test
    @DisplayName("entre refuse des bornes absentes ou inversées")
    void entreRefuseLesBornesInvalides() {
        assertThrows(IllegalArgumentException.class, () -> historique.entre(null, T0));
        assertThrows(IllegalArgumentException.class, () -> historique.entre(T0, null));
        assertThrows(IllegalArgumentException.class, () -> historique.entre(T0.plusSeconds(5), T0));
    }

    @Test
    @DisplayName("enregistrer refuse un instant absent, une valeur négative ou NaN")
    void enregistrerRefuseLesValeursInvalides() {
        assertThrows(IllegalArgumentException.class, () -> historique.enregistrer(null, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> historique.enregistrer(T0, -1, 0));
        assertThrows(IllegalArgumentException.class, () -> historique.enregistrer(T0, 0, -1));
        assertThrows(IllegalArgumentException.class, () -> historique.enregistrer(T0, Double.NaN, 0));
        assertThrows(IllegalArgumentException.class, () -> historique.enregistrer(T0, 0, Double.NaN));
        assertEquals(0, historique.taille());
    }

    @Test
    @DisplayName("la liste des relevés est en lecture seule")
    void releveEnLectureSeule() {
        remplir();
        assertThrows(UnsupportedOperationException.class, () -> historique.releves().clear());
    }
}
