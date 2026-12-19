package fr.ensta.agora.simulation;

import java.time.Duration;
import java.time.Instant;

/**
 * Temps simulé : instant courant et durée d'un pas (une heure ou un jour). Tout le système lit
 * l'heure ici, jamais dans Instant.now(), pour que les simulations soient reproductibles.
 * Les instants sont en UTC. Convention : l'instant courant est le DÉBUT du pas à exécuter ;
 * avancer() est appelé à la fin du pas.
 */
public class Horloge {

    private Instant debut;
    private Instant courant;
    private Duration pas;
    private int numeroPas;

    /**
     * @param debut instant de départ de la simulation
     * @param pas   durée d'un pas, strictement positive (ex. Duration.ofHours(1))
     * @throws IllegalArgumentException si un paramètre est null ou si pas est nul ou négatif
     */
    public Horloge(Instant debut, Duration pas) {
        // TODO : valider puis stocker ; courant = debut ; numeroPas = 0
    }

    /**
     * Fabrique pratique : pas d'une heure.
     *
     * @param debut instant de départ
     * @return une horloge horaire
     */
    public static Horloge horaire(Instant debut) {
        throw new UnsupportedOperationException();
    }

    /**
     * Fabrique pratique : pas d'un jour.
     *
     * @param debut instant de départ
     * @return une horloge journalière
     */
    public static Horloge journaliere(Instant debut) {
        throw new UnsupportedOperationException();
    }

    /** Passe au pas suivant : courant = courant + pas, numeroPas augmente de 1. */
    public void avancer() {
        // TODO
    }

    /** Revient au début de la simulation : courant = debut, numeroPas = 0. */
    public void reinitialiser() {
        // TODO
    }

    /** @return le début du pas courant */
    public Instant instantCourant() {
        throw new UnsupportedOperationException();
    }

    /** @return la durée d'un pas */
    public Duration pas() {
        throw new UnsupportedOperationException();
    }

    /** @return le nombre de pas déjà terminés (0 avant le premier pas) */
    public int numeroPas() {
        throw new UnsupportedOperationException();
    }

    /** @return l'instant de départ de la simulation */
    public Instant debut() {
        throw new UnsupportedOperationException();
    }
}