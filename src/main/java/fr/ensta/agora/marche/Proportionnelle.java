package fr.ensta.agora.marche;

import fr.ensta.agora.reseau.ReseauElectrique;

import java.util.List;

/**
 * Partage l'énergie disponible au prorata des demandes : un acheteur qui demande deux fois plus
 * qu'un autre reçoit deux fois plus (dans la limite de ce que l'offre totale permet).
 * Si l'offre couvre toute la demande, chacun est servi entièrement. Sinon, chacun reçoit la même
 * fraction de sa demande.
 */
public class Proportionnelle implements StrategieRepartition {

    /** Aucun paramètre : la stratégie n'a pas d'état. */
    public Proportionnelle() {
        // rien à initialiser
    }

    /**
     * Calcule l'offre totale et la demande totale (en tenant compte des pertes), en déduit la
     * fraction servie = min(1, offre / demande), puis crée pour chaque demande une ou plusieurs
     * transactions couvrant cette fraction, prélevées sur les offres dans l'ordre d'arrivée.
     */
    @Override
    public List<Transaction> repartir(List<Ordre> offres, List<Ordre> demandes, ReseauElectrique reseau) {
        throw new UnsupportedOperationException();
    }

    /** @return "Proportionnelle" */
    @Override
    public String nom() {
        throw new UnsupportedOperationException();
    }
}