package fr.ensta.agora.membre;

import fr.ensta.agora.commun.Montant;
import fr.ensta.agora.exception.SoldeInsuffisantException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static fr.ensta.agora.testutil.Doublures.assertMontant;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests des règles propres au professionnel : volume et découvert négociés. */
class ProsommateurProfessionnelTest {

    private ProsommateurProfessionnel boulangerie() {
        return new ProsommateurProfessionnel("P1", "Boulangerie", Montant.de(100), Montant.de(-200), 80, "commerce");
    }

    @Test
    @DisplayName("le volume maximal et le secteur sont ceux fixés à la construction")
    void accesseurs() {
        ProsommateurProfessionnel pro = boulangerie();
        assertEquals(80.0, pro.volumeMaxParPasKwh());
        assertEquals("Professionnel", pro.categorie());
        assertEquals("commerce", pro.secteurActivite());
    }

    @Test
    @DisplayName("le découvert négocié permet de débiter sous zéro, jusqu'au seuil")
    void decouvertNegocie() throws SoldeInsuffisantException {
        ProsommateurProfessionnel pro = boulangerie();
        pro.debiter(Montant.de(300)); // 100 - 300 = -200 : pile le seuil
        assertMontant(-200, pro.solde());
        assertThrows(SoldeInsuffisantException.class, () -> pro.debiter(Montant.de(0.01)));
    }

    @Test
    @DisplayName("le volume maximal doit être strictement positif")
    void volumeInvalide() {
        assertThrows(IllegalArgumentException.class,
                () -> new ProsommateurProfessionnel("P", "n", Montant.zero(), Montant.zero(), 0, "s"));
        assertThrows(IllegalArgumentException.class,
                () -> new ProsommateurProfessionnel("P", "n", Montant.zero(), Montant.zero(), -1, "s"));
        assertThrows(IllegalArgumentException.class,
                () -> new ProsommateurProfessionnel("P", "n", Montant.zero(), Montant.zero(), Double.NaN, "s"));
    }

    @Test
    @DisplayName("le secteur d'activité est obligatoire")
    void secteurInvalide() {
        assertThrows(IllegalArgumentException.class,
                () -> new ProsommateurProfessionnel("P", "n", Montant.zero(), Montant.zero(), 5, null));
        assertThrows(IllegalArgumentException.class,
                () -> new ProsommateurProfessionnel("P", "n", Montant.zero(), Montant.zero(), 5, "  "));
    }

    @Test
    @DisplayName("un seuil de découvert positif est refusé par le compte")
    void seuilInvalide() {
        assertThrows(IllegalArgumentException.class,
                () -> new ProsommateurProfessionnel("P", "n", Montant.zero(), Montant.de(5), 5, "s"));
    }
}
