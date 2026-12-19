package fr.ensta.agora.marche;

import fr.ensta.agora.reseau.ReseauElectrique;

import java.util.List;

/**
 * Partage égalitaire : quand l'offre ne couvre pas toute la demande, chaque acheteur reçoit
 * d'abord la même quantité, plafonnée à ce qu'il a demandé. Ce qu'un petit acheteur n'utilise pas
 * est redistribué aux autres (principe du « partage à parts égales avec plafond »).
 * Protège les petits consommateurs, contrairement à la stratégie proportionnelle.
 */
public class Equitable implements StrategieRepartition {

    /** Aucun paramètre : la stratégie n'a pas d'état. */
    public Equitable() {
        // rien à initialiser
    }

    /**
     * Répète : part = énergie restante / nombre d'acheteurs non servis ; les acheteurs dont la
     * demande est <= part sont servis complètement et sortent ; on recalcule la part pour les autres,
     * jusqu'à stabilisation. Crée ensuite les transactions correspondantes.
     */
    @Override
    public List<Transaction> repartir(List<Ordre> offres, List<Ordre> demandes, ReseauElectrique reseau) {
        throw new UnsupportedOperationException();
    }

    /** @return "Équitable" */
    @Override
    public String nom() {
        throw new UnsupportedOperationException();
    }
}