package fr.ensta.agora.simulation;

import fr.ensta.agora.commun.Montant;
import fr.ensta.agora.marche.Transaction;
import fr.ensta.agora.membre.MembreCommunaute;

import java.util.List;
import java.util.Map;

/**
 * Mesures de performance cumulées depuis le début de la simulation : autoconsommation,
 * énergie échangée, pertes, économies. Classe à part de GestionnaireCommunaute (SRP).
 * Seules les transactions EXECUTEE sont comptées.
 *
 * Scénario de référence pour les économies : sans communauté, chaque membre vendrait son surplus
 * à prixVenteReference et achèterait son déficit à prixAchatReference (ex. tarifs EDF 0,12 / 0,14).
 * Économie d'un membre = (gain réel net) - (gain de référence), où gain net = argent reçu - argent payé.
 */
public class IndicateursPerformance {

    private Montant prixVenteReference;
    private Montant prixAchatReference;
    private double productionTotaleKwh;
    private double consommationTotaleKwh;
    private double energieRacheteeParAgoraKwh;
    private double energieFournieParEdfKwh;
    private double pertesTotalesKwh;
    private Map<MembreCommunaute, Montant> gainsReels;
    private Map<MembreCommunaute, Montant> gainsReference;

    /**
     * @param prixVenteReference  prix auquel un membre vendrait son surplus sans la communauté (€/kWh)
     * @param prixAchatReference  prix auquel il achèterait son déficit sans la communauté (€/kWh)
     * @throws IllegalArgumentException si un prix est null ou négatif
     */
    public IndicateursPerformance(Montant prixVenteReference, Montant prixAchatReference) {
        // TODO : valider puis stocker ; cumuls à 0 ; deux tables vides
    }

    /**
     * Intègre les résultats d'un pas. Appelée une fois par pas par GestionnaireCommunaute,
     * après exécution et facturation :
     *  - production et consommation du pas, lues dans le dernier relevé de l'Historique de chaque membre ;
     *  - énergie rachetée par Agora : transactions EXECUTEE dont l'acheteur est une AgoraEnergie ;
     *  - énergie fournie par EDF : transactions EXECUTEE dont le vendeur est un ReseauExterne ;
     *  - pertes : somme de Transaction.pertes() ;
     *  - gains réels : montantRecu et montantPaye enregistrés dans les transactions ;
     *  - gains de référence : quantité injectée × prixVenteReference pour un vendeur,
     *    quantité livrée × prixAchatReference pour un acheteur.
     *
     * @param membres      tous les membres de la communauté
     * @param transactions toutes les transactions du pas, tous statuts confondus
     */
    public void enregistrerPas(List<MembreCommunaute> membres, List<Transaction> transactions) {
        throw new UnsupportedOperationException();
    }

    /**
     * Part de la production de la communauté qui n'a pas dû être revendue à Agora :
     * 1 - (énergie rachetée par Agora / production totale). Les pertes en ligne sont ignorées
     * ici (simplification à justifier).
     *
     * @return un taux entre 0 et 1, ou 0 si rien n'a été produit
     */
    public double tauxAutoconsommation() {
        throw new UnsupportedOperationException();
    }

    /**
     * @param membre le membre concerné
     * @return gain réel - gain de référence du membre depuis le début (négatif = perte par rapport
     *         au scénario sans communauté) ; Montant.zero() si le membre est inconnu
     */
    public Montant economieMembre(MembreCommunaute membre) {
        throw new UnsupportedOperationException();
    }

    /** @return la somme des économies de tous les membres */
    public Montant economieCommunaute() {
        throw new UnsupportedOperationException();
    }

    /** @return la production cumulée de la communauté en kWh */
    public double productionTotaleKwh() {
        throw new UnsupportedOperationException();
    }

    /** @return la consommation cumulée de la communauté en kWh */
    public double consommationTotaleKwh() {
        throw new UnsupportedOperationException();
    }

    /** @return l'énergie rachetée par Agora depuis le début, en kWh */
    public double energieRacheteeParAgoraKwh() {
        throw new UnsupportedOperationException();
    }

    /** @return l'énergie fournie par EDF depuis le début, en kWh */
    public double energieFournieParEdfKwh() {
        throw new UnsupportedOperationException();
    }

    /** @return les pertes en ligne cumulées en kWh */
    public double pertesTotalesKwh() {
        throw new UnsupportedOperationException();
    }

    /** Remet tous les cumuls à zéro (pour relancer une simulation). */
    public void reinitialiser() {
        // TODO
    }
}