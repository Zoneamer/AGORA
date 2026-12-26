package fr.ensta.agora.simulation;

import java.time.Duration;
import java.time.Instant;

/**
 * Temps simulé : instant courant et durée d'un pas. Tout le système lit l'heure ici, jamais dans
 * Instant.now(). Convention : l'instant courant est le DÉBUT du pas à exécuter ; avancer() est appelé
 * à la fin du pas.
 */
public class Horloge {

    private final Instant debut;
    private final Duration pas;
    private Instant courant;
    private int numeroPas;

    /**
     * @param debut instant de départ de la simulation
     * @param pas   durée d'un pas, strictement positive
     * @throws IllegalArgumentException si un paramètre est null ou si pas est nul ou négatif
     */
    public Horloge(Instant debut, Duration pas) {
        if (debut == null || pas == null) {
            throw new IllegalArgumentException("Le début et la durée du pas sont obligatoires");
        }
        if (pas.isZero() || pas.isNegative()) {
            throw new IllegalArgumentException("La durée du pas doit être strictement positive");
        }
        this.debut = debut;
        this.pas = pas;
        this.courant = debut;
        this.numeroPas = 0;
    }

    /** @return une horloge à pas d'une heure */
    public static Horloge horaire(Instant debut) {
        return new Horloge(debut, Duration.ofHours(1));
    }

    /** @return une horloge à pas d'un jour */
    public static Horloge journaliere(Instant debut) {
        return new Horloge(debut, Duration.ofHours(24));
    }

    /** Passe au pas suivant : courant = courant + pas, numeroPas augmente de 1. */
    public void avancer() {
        courant = courant.plus(pas);
        numeroPas++;
    }

    /** Revient au début de la simulation. */
    public void reinitialiser() {
        courant = debut;
        numeroPas = 0;
    }

    /** @return le début du pas courant */
    public Instant instantCourant() {
        return courant;
    }

    /** @return la durée d'un pas */
    public Duration pas() {
        return pas;
    }

    /** @return le nombre de pas déjà terminés (0 avant le premier pas) */
    public int numeroPas() {
        return numeroPas;
    }

    /** @return l'instant de départ de la simulation */
    public Instant debut() {
        return debut;
    }
}
