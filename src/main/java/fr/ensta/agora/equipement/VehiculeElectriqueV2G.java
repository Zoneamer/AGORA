package fr.ensta.agora.equipement;

import java.time.Instant;
import java.time.Duration;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.Objects;

/**
 * Véhicule électrique capable de renvoyer de l'énergie au réseau (Vehicle-to-Grid).
 * Se comporte comme une batterie, avec deux différences :
 * - il n'est disponible que lorsqu'il est branché (entre heureRetour et heureDepart) ;
 * - il doit conserver une réserve pour les déplacements : on ne le décharge jamais
 *   en dessous de niveauMinimumKwh.
 * Pilotable : activer() autorise la décharge vers le réseau (V2G), desactiver() ne permet que la charge.
 */
public class VehiculeElectriqueV2G extends EquipementStockage implements Pilotable {

    private LocalTime heureRetour;  // le véhicule est branché à partir de cette heure (UTC)
    private LocalTime heureDepart;  // et jusqu'à celle-ci
    private double niveauMinimumKwh;
    private boolean v2gAutorise;
    private Instant debutCharge;

    /**
     * @param id                identifiant unique
     * @param puissanceBorne    puissance de la borne en kW
     * @param capaciteKwh       capacité de la batterie du véhicule
     * @param niveauInitialKwh  énergie stockée au départ
     * @param rendement         rendement de charge ou de décharge
     * @param heureRetour       heure (UTC) à laquelle il est branché
     * @param heureDepart       heure (UTC) à laquelle il est débranché
     * @param niveauMinimumKwh  réserve à conserver, entre 0 et capaciteKwh
     * @throws IllegalArgumentException si un paramètre est invalide
     */
    public VehiculeElectriqueV2G(String id, double puissanceBorne, double capaciteKwh,
                                 double niveauInitialKwh, double rendement,
                                 LocalTime heureRetour, LocalTime heureDepart, double niveauMinimumKwh) {
        super(id, puissanceBorne, capaciteKwh, niveauInitialKwh, rendement);
        this.heureRetour = Objects.requireNonNull(heureRetour, "L'heure de retour ne peut pas être null.");
        this.heureDepart = Objects.requireNonNull(heureDepart, "L'heure de départ ne peut pas être null.");
        if (heureRetour.equals(heureDepart)) {
            throw new IllegalArgumentException("Les heures de branchement et de départ doivent différer.");
        }
        if (!Double.isFinite(niveauMinimumKwh) || niveauMinimumKwh < 0.0
                || niveauMinimumKwh > capaciteKwh) {
            throw new IllegalArgumentException("La réserve minimale doit être comprise entre zéro et la capacité.");
        }
        this.niveauMinimumKwh = niveauMinimumKwh;
        this.v2gAutorise = true;
        this.debutCharge = null;
    }

    /**
     * @param instant instant du pas
     * @return true si le véhicule est branché à cet instant (gère le cas où la plage passe minuit)
     */
    public boolean estBranche(Instant instant) {
        Objects.requireNonNull(instant, "L'instant ne peut pas être null.");
        LocalTime heure = LocalTime.ofInstant(instant, ZoneOffset.UTC);
        if (heureRetour.isBefore(heureDepart)) {
            return !heure.isBefore(heureRetour) && heure.isBefore(heureDepart);
        }
        return !heure.isBefore(heureRetour) || heure.isBefore(heureDepart);
    }

    /** Redéfinition : disponible seulement s'il est branché. */
    @Override
    public boolean estDisponible(Instant instant) {
        return estBranche(instant);
    }

    /**
     * Surcharge : refuse de décharger si v2gAutorise est faux,
     * et ne descend jamais sous niveauMinimumKwh.
     */
    @Override
    public double destocker(double kwh, java.time.Duration duree) {
        if (!Double.isFinite(kwh) || kwh < 0.0) {
            throw new IllegalArgumentException("L'énergie demandée doit être finie et positive ou nulle.");
        }
        double heures = enHeures(duree);
        if (!v2gAutorise) {
            return 0.0;
        }
        double energieAuDessusDeLaReserve = Math.max(0.0, niveauStock() - niveauMinimumKwh) * rendement();
        double energieLimiteeParPuissance = puissanceNominale() * heures;
        return super.destocker(Math.min(kwh, Math.min(energieAuDessusDeLaReserve, energieLimiteeParPuissance)), duree);
    }

    /**
     * @return l'énergie manquante pour atteindre la charge de départ souhaitée
     *         (niveauMinimumKwh) avant heureDepart, en kWh, >= 0
     */
    public double energieAvantDepart() {
        return Math.max(0.0, niveauMinimumKwh - niveauStock());
    }

    @Override
    public void activer() {
        v2gAutorise = true;
    }

    @Override
    public void desactiver() {
        v2gAutorise = false;
    }

    @Override
    public boolean estActif() {
        return v2gAutorise;
    }

    /** Décale le début de la charge (ex. attendre les heures creuses). */
    @Override
    public void reprogrammer(Instant nouveauDebut) {
        if (nouveauDebut == null) {
            throw new IllegalArgumentException("Le début de charge ne peut pas être null.");
        }
        debutCharge = nouveauDebut;
    }

    /** @return la réserve minimale à conserver, en kWh */
    public double niveauMinimumKwh() {
        return niveauMinimumKwh;
    }

    @Override
    public double produireEnergie(fr.ensta.agora.reseau.ConditionsEnvironnementales conditions,
                                  java.time.Duration duree) {
        Objects.requireNonNull(conditions, "Les conditions ne peuvent pas être null.");
        double heures = enHeures(dureeBranchee(conditions.instant(), duree));
        if (!v2gAutorise || !estDisponible(conditions.instant())) {
            return 0.0;
        }
        double energieAuDessusDeLaReserve = Math.max(0.0, niveauStock() - niveauMinimumKwh) * rendement();
        return Math.min(energieAuDessusDeLaReserve, puissanceNominale() * heures);
    }

    @Override
    public double capaciteProduction(fr.ensta.agora.reseau.ConditionsEnvironnementales conditions) {
        Objects.requireNonNull(conditions, "Les conditions ne peuvent pas être null.");
        return v2gAutorise && estDisponible(conditions.instant()) && niveauStock() > niveauMinimumKwh
                ? puissanceNominale() : 0.0;
    }

    @Override
    public double arbitrer(double bilanAutresKwh,
                           fr.ensta.agora.reseau.ConditionsEnvironnementales conditions,
                           java.time.Duration duree) {
        if (!Double.isFinite(bilanAutresKwh)) {
            throw new IllegalArgumentException("Le bilan doit être fini.");
        }
        Objects.requireNonNull(conditions, "Les conditions ne peuvent pas être null.");
        Duration dureeBranchee = dureeBranchee(conditions.instant(), duree);
        if (bilanAutresKwh > 0.0 && debutCharge != null && conditions.instant().isBefore(debutCharge)) {
            if (!Double.isFinite(bilanAutresKwh)) {
                throw new IllegalArgumentException("Le bilan doit être fini.");
            }
            enHeures(duree);
            return bilanAutresKwh;
        }
        if (dureeBranchee.isZero()) {
            return bilanAutresKwh;
        }
        return super.arbitrer(bilanAutresKwh, conditions, dureeBranchee);
    }

    @Override
    public double consommerEnergie(fr.ensta.agora.reseau.ConditionsEnvironnementales conditions,
                                   java.time.Duration duree) {
        Objects.requireNonNull(conditions, "Les conditions ne peuvent pas être null.");
        return super.consommerEnergie(conditions, dureeBranchee(conditions.instant(), duree));
    }

    private Duration dureeBranchee(Instant instant, Duration duree) {
        Objects.requireNonNull(instant, "L'instant ne peut pas être null.");
        enHeures(duree);
        if (!estBranche(instant) || duree.isZero()) {
            return Duration.ZERO;
        }
        LocalTime heure = LocalTime.ofInstant(instant, ZoneOffset.UTC);
        Instant depart = instant.atZone(ZoneOffset.UTC).toLocalDate()
                .atTime(heureDepart).toInstant(ZoneOffset.UTC);
        if (!heure.isBefore(heureDepart)) {
            depart = depart.plusSeconds(24 * 60 * 60L);
        }
        Duration restante = Duration.between(instant, depart);
        return duree.compareTo(restante) < 0 ? duree : restante;
    }
}
