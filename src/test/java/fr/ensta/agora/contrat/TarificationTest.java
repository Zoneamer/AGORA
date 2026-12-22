package fr.ensta.agora.contrat;

import fr.ensta.agora.commun.Montant;
import fr.ensta.agora.commun.TypeOrdre;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests des trois stratégies de tarification. */
class TarificationTest {

    private static final Instant MIDI = Instant.parse("2027-01-01T12:00:00Z");
    private static final Instant POINTE = Instant.parse("2027-01-01T18:00:00Z");
    private static final Instant NUIT = Instant.parse("2027-01-01T23:00:00Z");

    private static Montant eur(double valeur) {
        return Montant.de(valeur);
    }

    private static PrixDynamique dynamique() {
        return new PrixDynamique(eur(0.10), eur(0.02), 0.5, eur(0.05), eur(0.16));
    }

    private static Enchere enchere() {
        return new Enchere(eur(0.08), eur(0.20), eur(0.02));
    }

    @Test
    @DisplayName("prix fixe : 0,12 / 0,14 à tout instant, même après une actualisation du marché")
    void prixFixe() {
        PrixFixe tarif = PrixFixe.standard();
        tarif.actualiserMarche(0, 100, MIDI);
        tarif.enregistrerPropositionManuelle(TypeOrdre.OFFRE, eur(1));
        assertEquals(eur(0.12), tarif.prixVente(MIDI));
        assertEquals(eur(0.14), tarif.prixAchat(NUIT));
    }

    @Test
    @DisplayName("prix fixe : achat inférieur à la vente, prix négatif ou absent refusés")
    void prixFixeInvalide() {
        assertThrows(IllegalArgumentException.class, () -> new PrixFixe(eur(0.14), eur(0.12)));
        assertThrows(IllegalArgumentException.class, () -> new PrixFixe(eur(-0.1), eur(0.12)));
        assertThrows(IllegalArgumentException.class, () -> new PrixFixe(null, eur(0.12)));
    }

    @Test
    @DisplayName("dynamique : à l'équilibre le prix suit seulement l'heure")
    void dynamiqueSelonLHeure() {
        PrixDynamique tarif = dynamique();
        tarif.actualiserMarche(0, 0, MIDI); // aucun échange : tension nulle, pas de division par zéro
        assertEquals(eur(0.10), tarif.prixVente(MIDI));
        assertEquals(eur(0.12), tarif.prixVente(POINTE));
        assertEquals(eur(0.08), tarif.prixVente(NUIT));
        assertEquals(eur(0.08), tarif.prixVente(Instant.parse("2027-01-01T05:59:59Z")));
        assertEquals(eur(0.10), tarif.prixVente(Instant.parse("2027-01-01T21:00:00Z")));
        assertEquals(eur(0.12), tarif.prixAchat(MIDI));
    }

    @Test
    @DisplayName("dynamique : la demande fait monter le prix, l'offre le fait baisser, entre plancher et plafond")
    void dynamiqueSelonLaTension() {
        PrixDynamique tarif = dynamique();
        tarif.actualiserMarche(1, 3, MIDI); // tension (3 - 1) / 4 = 0,5 : +25 %
        assertEquals(eur(0.125), tarif.prixVente(MIDI));
        tarif.actualiserMarche(0, 5, MIDI); // tension 1 : 0,15 à midi, 0,18 en pointe donc plafonné
        assertEquals(eur(0.15), tarif.prixVente(MIDI));
        assertEquals(eur(0.16), tarif.prixVente(POINTE));
        assertEquals(eur(0.18), tarif.prixAchat(POINTE)); // le plafond porte sur la vente, pas sur l'achat
        tarif.actualiserMarche(5, 0, MIDI); // tension -1 : 0,05 à midi, 0,04 la nuit donc plancher
        assertEquals(eur(0.05), tarif.prixVente(NUIT));
    }

    @Test
    @DisplayName("dynamique : paramètres incohérents refusés")
    void dynamiqueInvalide() {
        assertThrows(IllegalArgumentException.class,
                () -> new PrixDynamique(eur(0.1), eur(0), 0.5, eur(0.2), eur(0.1)));
        assertThrows(IllegalArgumentException.class,
                () -> new PrixDynamique(eur(0.1), eur(0), -0.5, eur(0), eur(0.1)));
        assertThrows(IllegalArgumentException.class,
                () -> new PrixDynamique(null, eur(0), 0.5, eur(0), eur(0.1)));
    }

    @Test
    @DisplayName("enchère sans proposition : plancher à la vente, plafond à l'achat")
    void enchereVide() {
        assertEquals(eur(0.08), enchere().prixVente(MIDI));
        assertEquals(eur(0.20), enchere().prixAchat(MIDI));
    }

    @Test
    @DisplayName("enchère : milieu entre la vente la plus basse et l'achat le plus haut, plus la marge")
    void enchereMilieu() {
        Enchere tarif = enchere();
        tarif.enregistrerPropositionManuelle(TypeOrdre.OFFRE, eur(0.10));
        tarif.enregistrerPropositionManuelle(TypeOrdre.OFFRE, eur(0.12)); // moins bonne : ignorée
        tarif.enregistrerPropositionManuelle(TypeOrdre.DEMANDE, eur(0.16));
        tarif.enregistrerPropositionManuelle(TypeOrdre.DEMANDE, eur(0.11)); // moins bonne : ignorée
        assertEquals(eur(0.13), tarif.prixVente(MIDI));
        assertEquals(eur(0.15), tarif.prixAchat(MIDI));
        tarif.actualiserMarche(1, 1, MIDI); // nouveau pas : le tableau d'enchères est vidé
        assertEquals(eur(0.08), tarif.prixVente(MIDI));
    }

    @Test
    @DisplayName("enchère : un seul côté proposé, l'autre prend sa valeur par défaut")
    void enchereUnSeulCote() {
        Enchere vente = enchere();
        vente.enregistrerPropositionManuelle(TypeOrdre.OFFRE, eur(0.10));
        assertEquals(eur(0.15), vente.prixVente(MIDI)); // milieu de 0,10 et du plafond 0,20
        Enchere achat = enchere();
        achat.enregistrerPropositionManuelle(TypeOrdre.DEMANDE, eur(0.12));
        assertEquals(eur(0.10), achat.prixVente(MIDI)); // milieu du plancher 0,08 et de 0,12
    }

    @Test
    @DisplayName("enchère : les prix restent entre plancher et plafond")
    void enchereBornee() {
        Enchere haute = enchere();
        haute.enregistrerPropositionManuelle(TypeOrdre.DEMANDE, eur(5));
        assertEquals(eur(0.20), haute.prixVente(MIDI));
        assertEquals(eur(0.20), haute.prixAchat(MIDI));
        Enchere basse = enchere();
        basse.enregistrerPropositionManuelle(TypeOrdre.OFFRE, eur(0));
        basse.enregistrerPropositionManuelle(TypeOrdre.DEMANDE, eur(0));
        assertEquals(eur(0.08), basse.prixVente(MIDI));
    }

    @Test
    @DisplayName("enchère : paramètres incohérents refusés")
    void enchereInvalide() {
        assertThrows(IllegalArgumentException.class, () -> new Enchere(eur(0.2), eur(0.1), eur(0)));
        assertThrows(IllegalArgumentException.class, () -> new Enchere(eur(0), eur(0.1), eur(-1)));
        assertThrows(IllegalArgumentException.class, () -> new Enchere(eur(0), null, eur(0)));
    }
}
