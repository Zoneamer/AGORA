package fr.ensta.agora.marche;

import fr.ensta.agora.reseau.ReseauElectrique;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Partage égalitaire : quand l'offre ne couvre pas toute la demande, chaque acheteur reçoit d'abord la même
 * quantité, plafonnée à ce qu'il a demandé. Ce qu'un petit acheteur n'utilise pas est redistribué aux autres.
 * Protège les petits consommateurs, contrairement à la stratégie proportionnelle.
 */
public class Equitable implements StrategieRepartition {

    /** Aucun paramètre : la stratégie n'a pas d'état. */
    public Equitable() {
        // rien à initialiser
    }

    @Override
    public List<Transaction> repartir(List<Ordre> offres, List<Ordre> demandes, ReseauElectrique reseau) {
        double disponible = Appariements.offreLivrable(offres, demandes, reseau);
        if (demandes.isEmpty() || disponible <= 0) {
            return new ArrayList<>();
        }
        // Parts : on sert les plus petites demandes d'abord (plafonnées), le reste est partagé à égalité
        List<Ordre> parTaille = new ArrayList<>(demandes);
        parTaille.sort(Comparator.comparingDouble(Ordre::quantiteRestanteKwh));
        Map<Ordre, Double> parts = new HashMap<>();
        double reste = disponible;
        int restants = parTaille.size();
        for (Ordre demande : parTaille) {
            double partEgale = reste / restants;
            double part = Math.min(demande.quantiteRestanteKwh(), partEgale);
            parts.put(demande, part);
            reste -= part;
            restants--;
        }
        List<Transaction> transactions = new ArrayList<>();
        for (Ordre demande : demandes) {
            Appariements.servir(demande, parts.get(demande), offres, reseau, transactions);
        }
        return transactions;
    }

    /** @return "Équitable" */
    @Override
    public String nom() {
        return "Équitable";
    }
}
