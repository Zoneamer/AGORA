package fr.ensta.agora.reseau;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Objects;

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
        if (!Double.isFinite(ensoleillementMax) || ensoleillementMax <= 0.0) {
            throw new IllegalArgumentException("L'ensoleillement maximal doit être fini et strictement positif.");
        }
        if (!Double.isFinite(ventMoyen) || ventMoyen < 0.0) {
            throw new IllegalArgumentException("Le vent moyen doit être fini et positif ou nul.");
        }
        if (!Double.isFinite(temperatureMoyenne)) {
            throw new IllegalArgumentException("La température moyenne doit être finie.");
        }
        this.graine = graine;
        this.ensoleillementMax = ensoleillementMax;
        this.ventMoyen = ventMoyen;
        this.temperatureMoyenne = temperatureMoyenne;
    }

    /**
     * Calcule les conditions à partir de l'heure UTC de l'instant et d'un hasard déduit de
     * (graine, identifiant de zone, instant), pour rester déterministe.
     */
    @Override
    public ConditionsEnvironnementales conditionsPour(ZoneReseau zone, Instant instant) {
        Objects.requireNonNull(zone, "La zone ne peut pas être null.");
        Objects.requireNonNull(instant, "L'instant ne peut pas être null.");
        long base = melanger(graine ^ ((long) zone.id().hashCode() << 32) ^ instant.getEpochSecond());
        double nuages = 0.65 + 0.35 * fraction(base);
        double variationVent = 0.7 + 0.6 * fraction(melanger(base));
        double phaseJour = 2.0 * Math.PI * (instant.atZone(ZoneOffset.UTC).getHour()
                + instant.atZone(ZoneOffset.UTC).getMinute() / 60.0) / 24.0;
        double temperature = temperatureMoyenne + 5.0 * Math.sin(phaseJour - Math.PI / 2.0)
                + 2.0 * (fraction(melanger(base + 1)) - 0.5);
        return new ConditionsEnvironnementales(ensoleillementMax * fractionSoleil(instant) * nuages,
                ventMoyen * variationVent, temperature, instant);
    }

    /**
     * Courbe d'ensoleillement théorique par ciel dégagé : 0 la nuit, maximum à midi UTC.
     *
     * @param instant instant du pas
     * @return la fraction de ensoleillementMax, entre 0 et 1
     */
    private double fractionSoleil(Instant instant) {
        double heure = instant.atZone(ZoneOffset.UTC).getHour()
                + instant.atZone(ZoneOffset.UTC).getMinute() / 60.0
                + instant.atZone(ZoneOffset.UTC).getSecond() / 3600.0;
        if (heure <= 6.0 || heure >= 18.0) {
            return 0.0;
        }
        return Math.sin(Math.PI * (heure - 6.0) / 12.0);
    }

    private static long melanger(long valeur) {
        valeur = (valeur ^ (valeur >>> 30)) * 0xbf58476d1ce4e5b9L;
        valeur = (valeur ^ (valeur >>> 27)) * 0x94d049bb133111ebL;
        return valeur ^ (valeur >>> 31);
    }

    private static double fraction(long valeur) {
        return (valeur >>> 11) * 0x1.0p-53;
    }
}
