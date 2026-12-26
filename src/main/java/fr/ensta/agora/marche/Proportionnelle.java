package fr.ensta.agora.marche;

import fr.ensta.agora.reseau.ReseauElectrique;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Partage l'énergie disponible au prorata des demandes. Si l'offre couvre toute la demande, chacun est servi
 * entièrement ; sinon chacun reçoit la même fraction de sa demande, prélevée sur les offres dans l'ordre d'arrivée.
 * Approximation assumée : l'offre disponible est comptée avec la perte moyenne de chaque offre vers les demandes.
 */
public class Proportionnelle implements StrategieRepartition {

    /** Aucun paramètre : la stratégie n'a pas d'état. */
    public Proportionnelle() {
        // rien à initialiser
    }

    @Override
    public List<Transaction> repartir(List<Ordre> offres, List<Ordre> demandes, ReseauElectrique reseau) {
        double demandeTotale = demandes.stream().mapToDouble(Ordre::quantiteRestanteKwh).sum();
        double offreLivrable = Appariements.offreLivrable(offres, demandes, reseau);
        if (demandeTotale <= 0 || offreLivrable <= 0) {
            return new ArrayList<>();
        }
        double fraction = Math.min(1.0, offreLivrable / demandeTotale);
        List<Transaction> transactions = new ArrayList<>();
        for (Ordre demande : demandes) {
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
