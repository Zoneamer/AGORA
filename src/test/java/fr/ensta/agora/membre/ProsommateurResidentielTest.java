package fr.ensta.agora.membre;

import fr.ensta.agora.commun.Montant;
import fr.ensta.agora.exception.SoldeInsuffisantException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static fr.ensta.agora.testutil.Doublures.assertMontant;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests des règles propres au foyer : volume proportionnel aux occupants, aucun découvert. */
class ProsommateurResidentielTest {

    @Test
    @DisplayName("le volume maximal par pas vaut 5 kWh par occupant")
    void volumeProportionnelAuxOccupants() {
        assertEquals(5.0, new ProsommateurResidentiel("M", "n", Montant.zero(), 1).volumeMaxParPasKwh());
        assertEquals(10.0, new ProsommateurResidentiel("M", "n", Montant.zero(), 2).volumeMaxParPasKwh());
        assertEquals(20.0, new ProsommateurResidentiel("M", "n", Montant.zero(), 4).volumeMaxParPasKwh());
    }

    @Test
    @DisplayName("la catégorie et le nombre d'occupants sont exposés")
    void accesseurs() {
        ProsommateurResidentiel foyer = new ProsommateurResidentiel("M", "n", Montant.zero(), 3);
        assertEquals("Résidentiel", foyer.categorie());
        assertEquals(3, foyer.nombreOccupants());
    }

    @Test
    @DisplayName("un foyer compte au moins un occupant")
    void auMoinsUnOccupant() {
        assertThrows(IllegalArgumentException.class, () -> new ProsommateurResidentiel("M", "n", Montant.zero(), 0));
        assertThrows(IllegalArgumentException.class, () -> new ProsommateurResidentiel("M", "n", Montant.zero(), -2));
    }

    @Test
    @DisplayName("le seuil de découvert d'un foyer est 0 € : on peut vider le compte, pas plus")
    void aucunDecouvert() throws SoldeInsuffisantException {
        ProsommateurResidentiel foyer = new ProsommateurResidentiel("M", "n", Montant.de(10), 1);
        foyer.debiter(Montant.de(10));
        assertMontant(0, foyer.solde());
        assertThrows(SoldeInsuffisantException.class, () -> foyer.debiter(Montant.de(0.01)));
    }
}
