package fr.ensta.agora.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.ensta.agora.commun.Montant;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class ExceptionMetierTest {

    @Test
    void toutesLesExceptionsMetierDeriventDeAgoraException() {
        assertInstanceOf(AgoraException.class,
                new OffreInvalideException("quantité invalide"));
        assertInstanceOf(AgoraException.class,
                new ContratExpireException("CONTRAT-1", Instant.parse("2026-01-01T00:00:00Z")));
        assertInstanceOf(AgoraException.class,
                new CapaciteReseauDepasseeException("ZONE-A", 12.0, 10.0));
        assertInstanceOf(AgoraException.class,
                new SoldeInsuffisantException("MEMBRE-1",
                        new Montant(BigDecimal.ZERO),
                        new Montant(BigDecimal.ONE),
                        new Montant(new BigDecimal("-5"))));
    }

    @Test
    void offreInvalideConserveLeMessage() {
        OffreInvalideException exception =
                new OffreInvalideException("quantité négative : -3 kWh");
        assertEquals("quantité négative : -3 kWh", exception.getMessage());
    }

    @Test
    void contratExpireExposeSesInformations() {
        Instant instant = Instant.parse("2026-06-15T10:00:00Z");
        ContratExpireException exception =
                new ContratExpireException("CONTRAT-42", instant);

        assertEquals("CONTRAT-42", exception.idContrat());
        assertEquals(instant, exception.instant());
        assertTrue(exception.getMessage().contains("CONTRAT-42"));
        assertTrue(exception.getMessage().contains(instant.toString()));
    }

    @Test
    void capaciteDepasseeExposeLeDepassement() {
        CapaciteReseauDepasseeException exception =
                new CapaciteReseauDepasseeException("LIGNE-A-B", 12.5, 10.0);

        assertEquals("LIGNE-A-B", exception.element());
        assertEquals(12.5, exception.fluxKwh());
        assertEquals(10.0, exception.capaciteKwh());
        assertEquals(2.5, exception.depassementKwh());
        assertTrue(exception.getMessage().contains("LIGNE-A-B"));
    }

    @Test
    void soldeInsuffisantExposeTousLesMontants() {
        Montant solde = new Montant(new BigDecimal("10"));
        Montant demande = new Montant(new BigDecimal("20"));
        Montant seuil = new Montant(new BigDecimal("-5"));
        SoldeInsuffisantException exception =
                new SoldeInsuffisantException("MEMBRE-12", solde, demande, seuil);

        assertEquals("MEMBRE-12", exception.idContrepartie());
        assertEquals(solde, exception.soldeActuel());
        assertEquals(demande, exception.montantDemande());
        assertEquals(seuil, exception.seuilDecouvert());
        assertTrue(exception.getMessage().contains("MEMBRE-12"));
        assertTrue(exception.getMessage().contains(solde.toString()));
        assertTrue(exception.getMessage().contains(demande.toString()));
        assertTrue(exception.getMessage().contains(seuil.toString()));
    }

    @Test
    void agoraExceptionConserveLaCause() {
        IllegalStateException cause = new IllegalStateException("cause initiale");

        AgoraException exception = new AgoraException("échec métier", cause);

        assertEquals("échec métier", exception.getMessage());
        assertSame(cause, exception.getCause());
    }
}
