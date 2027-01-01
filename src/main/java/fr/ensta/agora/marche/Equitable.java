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
 * Seules les demandes qu'une offre peut réellement servir entrent dans le partage.
 */
public class Equitable implements StrategieRepartition {

    /** Aucun paramètre : la stratégie n'a pas d'état. */
    public Equitable() {
        // rien à initialiser
    }

    @Override
    public List<Transaction> repartir(List<Ordre> offres, List<Ordre> demandes, ReseauElectrique reseau) {
        // Une demande inatteignable recevrait une part qu'elle ne peut pas utiliser : cette part serait perdue
        // pour les autres. On ne partage donc qu'entre les demandes servables.
        List<Ordre> servables = Appariements.demandesServables(offres, demandes, reseau);
        double disponible = Appariements.offreLivrable(offres, servables, reseau);
        if (servables.isEmpty() || disponible <= 0) {
            return new ArrayList<>();
        }
        // Parts : on sert les plus petites demandes d'abord (plafonnées), le reste est partagé à égalité
        List<Ordre> parTaille = new ArrayList<>(servables);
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
        for (Ordre demande : servables) {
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
