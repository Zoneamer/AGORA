package fr.ensta.agora.simulation;

import fr.ensta.agora.commun.Montant;
import fr.ensta.agora.marche.Transaction;
import fr.ensta.agora.membre.MembreCommunaute;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static fr.ensta.agora.testutil.Doublures.HEURE;
import static fr.ensta.agora.testutil.Doublures.T0;
import static fr.ensta.agora.testutil.Doublures.assertMontant;
import static fr.ensta.agora.testutil.Doublures.foyer;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests de ResultatPas : un instantané immuable de ce qui s'est passé pendant un pas. */
class ResultatPasTest {

    private MembreCommunaute a;
    private MembreCommunaute b;
    private Transaction executee1;
    private Transaction rejetee;
    private Transaction executee2;
    private Transaction proposee;
    private AlerteReseau alerte;

    @BeforeEach
    void preparer() {
        a = foyer("A");
        b = foyer("B");
        executee1 = new Transaction(a, b, null, null, 10, 9, null, T0);
        executee1.executer();
        rejetee = new Transaction(a, b, null, null, 5, 5, null, T0);
        rejetee.rejeterReseau();
        executee2 = new Transaction(a, b, null, null, 3, 3, null, T0);
        executee2.executer();
        proposee = new Transaction(a, b, null, null, 1, 1, null, T0);
        alerte = new AlerteReseau(TypeAlerte.SURCHARGE, null, T0, "trop");
    }

    private ResultatPas resultat(List<Transaction> transactions, List<AlerteReseau> alertes) {
        Map<MembreCommunaute, Double> bilans = new LinkedHashMap<>();
        bilans.put(a, 1.0);
        bilans.put(b, -1.0);
        return new ResultatPas(1, T0, HEURE, bilans, transactions, alertes, Montant.de(2));
    }

    @Test
    @DisplayName("un résultat expose ses composants, bilans dans l'ordre d'insertion")
    void composants() {
        ResultatPas resultat = resultat(List.of(executee1), List.of(alerte));
        assertEquals(1, resultat.numeroPas());
        assertEquals(T0, resultat.instant());
        assertEquals(HEURE, resultat.pas());
        assertEquals(List.of(a, b), new ArrayList<>(resultat.bilans().keySet()));
        assertEquals(1, resultat.transactions().size());
        assertEquals(1, resultat.alertes().size());
        assertMontant(2, resultat.soldeMaintenance());
    }

    @Test
    @DisplayName("modifier les collections d'origine après la construction ne change pas le résultat")
    void copiesDefensives() {
        List<Transaction> transactions = new ArrayList<>(List.of(executee1, rejetee));
        List<AlerteReseau> alertes = new ArrayList<>(List.of(alerte));
        Map<MembreCommunaute, Double> bilans = new LinkedHashMap<>(Map.of(a, 1.0));
        ResultatPas resultat = new ResultatPas(1, T0, HEURE, bilans, transactions, alertes, Montant.zero());
        transactions.clear();
        alertes.clear();
        bilans.clear();
        assertEquals(2, resultat.transactions().size());
        assertEquals(1, resultat.alertes().size());
        assertEquals(1, resultat.bilans().size());
    }

    @Test
    @DisplayName("les collections du résultat sont en lecture seule")
    void lectureSeule() {
        ResultatPas resultat = resultat(List.of(executee1), List.of(alerte));
        assertThrows(UnsupportedOperationException.class, () -> resultat.bilans().put(a, 0.0));
        assertThrows(UnsupportedOperationException.class, () -> resultat.transactions().clear());
        assertThrows(UnsupportedOperationException.class, () -> resultat.alertes().clear());
    }

    @Test
    @DisplayName("on distingue les transactions exécutées des rejetées, et les proposées ne comptent dans aucune")
    void filtresParStatut() {
        ResultatPas resultat = resultat(List.of(executee1, rejetee, executee2, proposee), List.of());
        assertEquals(List.of(executee1, executee2), resultat.transactionsExecutees());
        assertEquals(List.of(rejetee), resultat.transactionsRejetees());
    }

    @Test
    @DisplayName("l'énergie échangée est la somme des quantités livrées des transactions exécutées")
    void energieEchangee() {
        ResultatPas resultat = resultat(List.of(executee1, rejetee, executee2, proposee), List.of());
        assertEquals(12.0, resultat.energieEchangeeKwh(), 1e-9); // 9 + 3 : ni la rejetée ni la proposée
    }

    @Test
    @DisplayName("les pertes sont la somme des pertes des transactions exécutées")
    void pertes() {
        ResultatPas resultat = resultat(List.of(executee1, rejetee, executee2), List.of());
        assertEquals(1.0, resultat.pertesKwh(), 1e-9);
    }

    @Test
    @DisplayName("aDesAlertes reflète la présence d'au moins une alerte")
    void aDesAlertes() {
        assertTrue(resultat(List.of(), List.of(alerte)).aDesAlertes());
        assertFalse(resultat(List.of(), List.of()).aDesAlertes());
    }

    @Test
    @DisplayName("le constructeur refuse un numéro de pas inférieur à 1 et tout composant absent")
    void validation() {
        Map<MembreCommunaute, Double> bilans = Map.of();
        assertThrows(IllegalArgumentException.class,
                () -> new ResultatPas(0, T0, HEURE, bilans, List.of(), List.of(), Montant.zero()));
        assertThrows(NullPointerException.class,
                () -> new ResultatPas(1, null, HEURE, bilans, List.of(), List.of(), Montant.zero()));
        assertThrows(NullPointerException.class,
                () -> new ResultatPas(1, T0, null, bilans, List.of(), List.of(), Montant.zero()));
        assertThrows(NullPointerException.class,
                () -> new ResultatPas(1, T0, HEURE, null, List.of(), List.of(), Montant.zero()));
        assertThrows(NullPointerException.class,
                () -> new ResultatPas(1, T0, HEURE, bilans, null, List.of(), Montant.zero()));
        assertThrows(NullPointerException.class,
                () -> new ResultatPas(1, T0, HEURE, bilans, List.of(), null, Montant.zero()));
        assertThrows(NullPointerException.class,
                () -> new ResultatPas(1, T0, HEURE, bilans, List.of(), List.of(), null));
    }
}
