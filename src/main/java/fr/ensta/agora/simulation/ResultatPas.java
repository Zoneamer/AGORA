package fr.ensta.agora.simulation;

import fr.ensta.agora.commun.Montant;
import fr.ensta.agora.marche.Transaction;
import fr.ensta.agora.membre.MembreCommunaute;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Ce qui s'est passé pendant un pas, envoyé aux observateurs (CLI, JavaFX).
 * Immuable : l'interface peut le garder sans risque de le voir changer sous ses pieds.
 * Les listes et la table sont copiées en lecture seule à la construction.
 *
 * @param numeroPas          numéro du pas (1 pour le premier)
 * @param instant            début du pas
 * @param pas                durée du pas
 * @param bilans             bilan net de chaque membre en kWh (positif = surplus)
 * @param transactions       toutes les transactions du pas, tous statuts confondus
 * @param alertes            alertes levées pendant ce pas
 * @param soldeMaintenance   solde du compte de maintenance d'Agora à la fin du pas
 */
public record ResultatPas(int numeroPas, Instant instant, Duration pas,
                          Map<MembreCommunaute, Double> bilans,
                          List<Transaction> transactions,
                          List<AlerteReseau> alertes,
                          Montant soldeMaintenance) {

    /** Constructeur compact : valide et remplace les collections par des copies non modifiables. */
    public ResultatPas {
        // TODO : Map.copyOf / List.copyOf
    }

    /** @return les transactions au statut EXECUTEE */
    public List<Transaction> transactionsExecutees() {
        throw new UnsupportedOperationException();
    }

    /** @return les transactions au statut REJETEE_RESEAU */
    public List<Transaction> transactionsRejetees() {
        throw new UnsupportedOperationException();
    }

    /** @return la somme des quantités livrées des transactions EXECUTEE, en kWh */
    public double energieEchangeeKwh() {
        throw new UnsupportedOperationException();
    }

    /** @return la somme des pertes des transactions EXECUTEE, en kWh */
    public double pertesKwh() {
        throw new UnsupportedOperationException();
    }

    /** @return true si au moins une alerte a été levée pendant ce pas */
    public boolean aDesAlertes() {
        throw new UnsupportedOperationException();
    }
}