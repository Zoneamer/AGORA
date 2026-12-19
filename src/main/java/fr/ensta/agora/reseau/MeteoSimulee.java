package fr.ensta.agora.reseau;

import java.time.Instant;

/**
 * Météo générée par formules, sans fichier. Reproductible : pour une même graine, une même zone
 * et un même instant, le résultat est toujours identique (indispensable pour les tests).
 * Ensoleillement : courbe en cloche entre le lever et le coucher du soleil (UTC), modulée par
 * une nébulosité pseudo-aléatoire. Vent : valeur moyenne + variation pseudo-aléatoire.
 */
public class MeteoSimulee implements FournisseurMeteo {

    private long graine;
    private double ensoleillementMax;   // W/m² à midi par ciel dégagé (ex. 900)
    private double ventMoyen;           // m/s
    private double temperatureMoyenne;  // °C

    /**
     * @param graine             graine du générateur pseudo-aléatoire
     * @param ensoleillementMax  ensoleillement maximal en W/m², strictement positif
     * @param ventMoyen          vent moyen en m/s, >= 0
     * @param temperatureMoyenne température moyenne en °C
     * @throws IllegalArgumentException si ensoleillementMax <= 0 ou ventMoyen < 0
     */
    public MeteoSimulee(long graine, double ensoleillementMax, double ventMoyen, double temperatureMoyenne) {
        // TODO : valider puis stocker
    }

    /**
     * Calcule les conditions à partir de l'heure UTC de l'instant et d'un hasard déduit de
     * (graine, identifiant de zone, instant), pour rester déterministe.
     */
    @Override
    public ConditionsEnvironnementales conditionsPour(ZoneReseau zone, Instant instant) {
        throw new UnsupportedOperationException();
    }

    /**
     * Courbe d'ensoleillement théorique par ciel dégagé : 0 la nuit, maximum à midi UTC.
     *
     * @param instant instant du pas
     * @return la fraction de ensoleillementMax, entre 0 et 1
     */
    private double fractionSoleil(Instant instant) {
        throw new UnsupportedOperationException();
    }
}