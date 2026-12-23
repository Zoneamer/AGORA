package fr.ensta.agora.equipement;

import java.time.Duration;

/**
 * Lave-linge : cycle complet de durée et d'énergie fixes, entièrement décalable.
 * Sert surtout d'exemple simple d'appareil programmable pour les tests et la démo.
 */
public class LaveLinge extends ApplianceProgrammable {

    private int cyclesRealises;

    /**
     * @param id                identifiant unique
     * @param puissanceNominale puissance moyenne pendant le cycle, en kW
     * @param dureeCycle        durée d'un lavage
     * @throws IllegalArgumentException si un paramètre est invalide
     */
    public LaveLinge(String id, double puissanceNominale, Duration dureeCycle) {
        super(id, puissanceNominale, dureeCycle);
        cyclesRealises = 0;
    }

    /**
     * Signale qu'un cycle vient de se terminer : incrémente le compteur
     * et efface debutProgramme (plus rien de prévu tant qu'on ne reprogramme pas).
     */
    public void terminerCycle() {
        cyclesRealises++;
        effacerProgramme();
    }

    /** @return le nombre de cycles terminés depuis la création */
    public int cyclesRealises() {
        return cyclesRealises;
    }
}