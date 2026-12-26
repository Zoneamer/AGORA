package fr.ensta.agora.simulation;

import fr.ensta.agora.agora.AgoraEnergie;
import fr.ensta.agora.commun.Montant;
import fr.ensta.agora.marche.StatutTransaction;
import fr.ensta.agora.marche.Transaction;
import fr.ensta.agora.membre.MembreCommunaute;
import fr.ensta.agora.reseau.ReseauExterne;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Mesures de performance cumulées depuis le début de la simulation. Seules les transactions EXECUTEE
 * sont comptées. Économie d'un membre = (gain réel net) - (gain du scénario sans communauté), où le
 * scénario sans communauté vend le surplus à prixVenteReference et achète le déficit à prixAchatReference.
 */
public class IndicateursPerformance {

    private final Montant prixVenteReference;
    private final Montant prixAchatReference;
    private double productionTotaleKwh;
    private double consommationTotaleKwh;
    private double energieRacheteeParAgoraKwh;
    private double energieFournieParEdfKwh;
    private double pertesTotalesKwh;
    private final Map<MembreCommunaute, Montant> gainsReels = new HashMap<>();
    private final Map<MembreCommunaute, Montant> gainsReference = new HashMap<>();

    /**
     * @param prixVenteReference prix auquel un membre vendrait son surplus sans la communauté (€/kWh)
     * @param prixAchatReference prix auquel il achèterait son déficit sans la communauté (€/kWh)
     * @throws IllegalArgumentException si un prix est null ou négatif
     */
    public IndicateursPerformance(Montant prixVenteReference, Montant prixAchatReference) {
        if (prixVenteReference == null || prixAchatReference == null
                || prixVenteReference.estNegatif() || prixAchatReference.estNegatif()) {
            throw new IllegalArgumentException("Les prix de référence sont obligatoires et positifs");
        }
        this.prixVenteReference = prixVenteReference;
        this.prixAchatReference = prixAchatReference;
    }

    /**
     * Intègre les résultats d'un pas (une fois par pas, après exécution et facturation).
     *
     * @param membres      tous les membres de la communauté
     * @param transactions toutes les transactions du pas, tous statuts confondus
     * @param instant      début du pas : un relevé d'historique d'un autre instant est périmé et ignoré
     * @throws IllegalArgumentException si un paramètre est null
     */
    public void enregistrerPas(List<MembreCommunaute> membres, List<Transaction> transactions, Instant instant) {
        if (membres == null || transactions == null || instant == null) {
            throw new IllegalArgumentException("Membres, transactions et instant sont obligatoires");
        }
        for (MembreCommunaute membre : membres) {
            membre.historique().dernier()
                    .filter(releve -> releve.instant().equals(instant))
                    .ifPresent(releve -> {
                        productionTotaleKwh += releve.productionKwh();
                        consommationTotaleKwh += releve.consommationKwh();
                    });
        }
        for (Transaction t : transactions) {
            if (t.statut() == StatutTransaction.EXECUTEE) {
                compterEnergies(t);
                compterGains(t);
            }
        }
    }

    private void compterEnergies(Transaction t) {
        if (t.acheteur() instanceof AgoraEnergie) {
            energieRacheteeParAgoraKwh += t.quantiteInjectee();
        }
        if (t.vendeur() instanceof ReseauExterne) {
            energieFournieParEdfKwh += t.quantiteLivree();
        }
        pertesTotalesKwh += t.pertes();
    }

    private void compterGains(Transaction t) {
        if (t.montantPaye() == null || t.montantRecu() == null) {
            return; // exécutée mais jamais réglée : compte pour les énergies, pas pour les gains
        }
        if (t.vendeur() instanceof MembreCommunaute vendeur) {
            cumuler(gainsReels, vendeur, t.montantRecu());
            cumuler(gainsReference, vendeur, prixVenteReference.multiplier(t.quantiteInjectee()));
        }
        if (t.acheteur() instanceof MembreCommunaute acheteur) {
            cumuler(gainsReels, acheteur, t.montantPaye().oppose());
            cumuler(gainsReference, acheteur, prixAchatReference.multiplier(t.quantiteLivree()).oppose());
        }
    }

    private static void cumuler(Map<MembreCommunaute, Montant> table, MembreCommunaute membre, Montant montant) {
        table.merge(membre, montant, Montant::ajouter);
    }

    /**
     * @return 1 - (énergie rachetée par Agora / production totale), bornée à [0 ; 1], ou 0 sans production
     */
    public double tauxAutoconsommation() {
        if (productionTotaleKwh <= 0) {
            return 0.0;
        }
        double taux = 1.0 - energieRacheteeParAgoraKwh / productionTotaleKwh;
        return Math.max(0.0, Math.min(1.0, taux));
    }

    /**
     * @param membre le membre concerné
     * @return gain réel - gain de référence depuis le début ; zéro si le membre est inconnu
     * @throws IllegalArgumentException si membre est null
     */
    public Montant economieMembre(MembreCommunaute membre) {
        if (membre == null) {
            throw new IllegalArgumentException("Le membre est obligatoire");
        }
        return gainsReels.getOrDefault(membre, Montant.zero())
                .soustraire(gainsReference.getOrDefault(membre, Montant.zero()));
    }

    /** @return la somme des économies de tous les membres */
    public Montant economieCommunaute() {
        Montant total = Montant.zero();
        for (MembreCommunaute membre : gainsReels.keySet()) {
            total = total.ajouter(economieMembre(membre));
        }
        for (MembreCommunaute membre : gainsReference.keySet()) {
            if (!gainsReels.containsKey(membre)) {
                total = total.ajouter(economieMembre(membre));
            }
        }
        return total;
    }

    /** @return la production cumulée en kWh */
    public double productionTotaleKwh() {
        return productionTotaleKwh;
    }

    /** @return la consommation cumulée en kWh */
    public double consommationTotaleKwh() {
        return consommationTotaleKwh;
    }

    /** @return l'énergie rachetée par Agora depuis le début, en kWh */
    public double energieRacheteeParAgoraKwh() {
        return energieRacheteeParAgoraKwh;
    }

    /** @return l'énergie fournie par EDF depuis le début, en kWh */
    public double energieFournieParEdfKwh() {
        return energieFournieParEdfKwh;
    }

    /** @return les pertes en ligne cumulées en kWh */
    public double pertesTotalesKwh() {
        return pertesTotalesKwh;
    }

    /** Remet tous les cumuls à zéro. */
    public void reinitialiser() {
        productionTotaleKwh = 0;
        consommationTotaleKwh = 0;
        energieRacheteeParAgoraKwh = 0;
        energieFournieParEdfKwh = 0;
        pertesTotalesKwh = 0;
        gainsReels.clear();
        gainsReference.clear();
    }
}
