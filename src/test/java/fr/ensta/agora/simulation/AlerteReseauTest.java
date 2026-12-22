package fr.ensta.agora.simulation;

import fr.ensta.agora.testutil.Doublures.ZoneTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static fr.ensta.agora.testutil.Doublures.T0;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests d'AlerteReseau : un record dont seule la zone est facultative. */
class AlerteReseauTest {

    private final ZoneTest zone = new ZoneTest("ZX");

    @Test
    @DisplayName("une alerte expose ses quatre composants")
    void composants() {
        AlerteReseau alerte = new AlerteReseau(TypeAlerte.SURCHARGE, zone, T0, "trop");
        assertEquals(TypeAlerte.SURCHARGE, alerte.type());
        assertEquals(zone, alerte.zone());
        assertEquals(T0, alerte.instant());
        assertEquals("trop", alerte.message());
    }

    @Test
    @DisplayName("la zone peut être absente, mais pas le type, l'instant ni le message")
    void validation() {
        assertNull(new AlerteReseau(TypeAlerte.CONTRAT_DEFAUT, null, T0, "m").zone());
        assertThrows(NullPointerException.class, () -> new AlerteReseau(null, zone, T0, "m"));
        assertThrows(NullPointerException.class, () -> new AlerteReseau(TypeAlerte.SURCHARGE, zone, null, "m"));
        assertThrows(NullPointerException.class, () -> new AlerteReseau(TypeAlerte.SURCHARGE, zone, T0, null));
    }

    @Test
    @DisplayName("toString nomme la zone, ou « réseau » quand l'alerte est globale")
    void affichage() {
        assertEquals("[SURCHARGE] ZX @ 2026-06-01T00:00:00Z : trop",
                new AlerteReseau(TypeAlerte.SURCHARGE, zone, T0, "trop").toString());
        assertTrue(new AlerteReseau(TypeAlerte.CONTRAT_DEFAUT, null, T0, "m").toString().contains("réseau"));
    }
}
