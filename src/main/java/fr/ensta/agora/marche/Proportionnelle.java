package fr.ensta.agora.marche;

import fr.ensta.agora.reseau.ReseauElectrique;

import java.util.ArrayList;
import java.util.List;

/**
 * Partage l'énergie disponible au prorata des demandes. Si l'offre couvre toute la demande, chacun est servi
 * entièrement ; sinon chacun reçoit la même fraction de sa demande, prélevée sur les offres dans l'ordre d'arrivée.
 * Approximation assumée : l'offre disponible est comptée avec la perte moyenne de chaque offre vers les demandes.
 * Seules les demandes qu'une offre peut réellement servir entrent dans le partage.
 */
public class Proportionnelle implements StrategieRepartition {

    /** Aucun paramètre : la stratégie n'a pas d'état. */
    public Proportionnelle() {
        // rien à initialiser
    }

    @Override
    public List<Transaction> repartir(List<Ordre> offres, List<Ordre> demandes, ReseauElectrique reseau) {
        // Une demande inatteignable (zone non reliée, prix refusé) compterait dans le total sans pouvoir être servie :
        // elle ferait baisser la fraction de toutes les autres. On ne partage donc qu'entre les demandes servables.
        List<Ordre> servables = Appariements.demandesServables(offres, demandes, reseau);
        double demandeTotale = servables.stream().mapToDouble(Ordre::quantiteRestanteKwh).sum();
        double offreLivrable = Appariements.offreLivrable(offres, servables, reseau);
        if (demandeTotale <= 0 || offreLivrable <= 0) {
            return new ArrayList<>();
        }
        double fraction = Math.min(1.0, offreLivrable / demandeTotale);
        List<Transaction> transactions = new ArrayList<>();
        for (Ordre demande : servables) {
            Appariements.servir(demande, fraction * demande.quantiteRestanteKwh(), offres, reseau, transactions);
        }
        return transactions;
    }

    /** @return "Proportionnelle" */
    @Override
    public String nom() {
        return "Proportionnelle";
    }
}
