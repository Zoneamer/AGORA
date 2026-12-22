package fr.ensta.agora.commun;

import fr.ensta.agora.exception.OffreInvalideException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests d'Offre : validation à la construction et accesseurs. */
class OffreTest {

    @Test
    @DisplayName("une offre valide rend ce qu'on lui a donné")
    void offreValide() throws OffreInvalideException {
        Offre offre = new Offre(TypeOrdre.OFFRE, 3.5, Montant.de(0.12));
        assertEquals(TypeOrdre.OFFRE, offre.type());
        assertEquals(3.5, offre.quantiteKwh());
        assertEquals(Montant.de(0.12), offre.prixLimite());
    }

    @Test
    @DisplayName("type absent, quantité non positive ou prix invalide : l'offre est refusée")
    void offresInvalides() {
        refuse(null, 1, Montant.de(0.12));
        refuse(TypeOrdre.OFFRE, 0, Montant.de(0.12));
        refuse(TypeOrdre.OFFRE, -3, Montant.de(0.12));
        refuse(TypeOrdre.OFFRE, Double.NaN, Montant.de(0.12));
        refuse(TypeOrdre.OFFRE, Double.POSITIVE_INFINITY, Montant.de(0.12));
        refuse(TypeOrdre.DEMANDE, 1, Montant.de(-0.01));
        refuse(TypeOrdre.DEMANDE, 1, null);
    }

    private static void refuse(TypeOrdre type, double kwh, Montant prix) {
        assertThrows(OffreInvalideException.class, () -> new Offre(type, kwh, prix));
    }
}
