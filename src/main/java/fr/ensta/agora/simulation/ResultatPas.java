package fr.ensta.agora.simulation;

import fr.ensta.agora.commun.Montant;
import fr.ensta.agora.marche.StatutTransaction;
import fr.ensta.agora.marche.Transaction;
import fr.ensta.agora.membre.MembreCommunaute;

import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Ce qui s'est passé pendant un pas, envoyé aux observateurs (CLI, JavaFX). Immuable.
 *
 * @param numeroPas        numéro du pas (1 pour le premier)
 * @param instant          début du pas
 * @param pas              durée du pas
 * @param bilans           bilan net de chaque membre en kWh (positif = surplus), dans l'ordre d'insertion
 * @param transactions     toutes les transactions du pas, tous statuts confondus
 * @param alertes          alertes levées pendant ce pas
 * @param soldeMaintenance solde du compte de maintenance d'Agora à la fin du pas
 */
public record ResultatPas(int numeroPas, Instant instant, Duration pas,
                          Map<MembreCommunaute, Double> bilans,
                          List<Transaction> transactions,
                          List<AlerteReseau> alertes,
                          Montant soldeMaintenance) {

    /**
     * Valide et remplace les collections par des copies non modifiables.
     * Les bilans gardent leur ordre d'insertion (Map.copyOf le mélangerait).
     *
     * @throws IllegalArgumentException si numeroPas est inférieur à 1
     * @throws NullPointerException     si un composant est null
     */
    public ResultatPas {
        if (numeroPas < 1) {
            throw new IllegalArgumentException("Le numéro de pas commence à 1 (reçu : " + numeroPas + ")");
        }
        Objects.requireNonNull(instant, "L'instant est obligatoire");
        Objects.requireNonNull(pas, "La durée du pas est obligatoire");
        Objects.requireNonNull(bilans, "Les bilans sont obligatoires");
        Objects.requireNonNull(transactions, "Les transactions sont obligatoires");
        Objects.requireNonNull(alertes, "Les alertes sont obligatoires");
        Objects.requireNonNull(soldeMaintenance, "Le solde de maintenance est obligatoire");
        bilans = Collections.unmodifiableMap(new LinkedHashMap<>(bilans));
        transactions = List.copyOf(transactions);
        alertes = List.copyOf(alertes);
    }

    /** @return les transactions au statut EXECUTEE */
    public List<Transaction> transactionsExecutees() {
        return transactions.stream().filter(t -> t.statut() == StatutTransaction.EXECUTEE).toList();
    }

    /** @return les transactions au statut REJETEE_RESEAU */
    public List<Transaction> transactionsRejetees() {
        return transactions.stream().filter(t -> t.statut() == StatutTransaction.REJETEE_RESEAU).toList();
    }

    /** @return la somme des quantités livrées des transactions EXECUTEE, en kWh */
    public double energieEchangeeKwh() {
        return transactionsExecutees().stream().mapToDouble(Transaction::quantiteLivree).sum();
    }

    /** @return la somme des pertes des transactions EXECUTEE, en kWh */
    public double pertesKwh() {
        return transactionsExecutees().stream().mapToDouble(Transaction::pertes).sum();
    }

    /** @return true si au moins une alerte a été levée pendant ce pas */
    public boolean aDesAlertes() {
        return !alertes.isEmpty();
    }
}
