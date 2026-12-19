package fr.ensta.agora.equipement;

import java.time.Instant;
import java.time.LocalTime;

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
        // TODO : valider puis stocker ; v2gAutorise = true
    }

    /**
     * @param instant instant du pas
     * @return true si le véhicule est branché à cet instant (gère le cas où la plage passe minuit)
     */
    public boolean estBranche(Instant instant) {
        throw new UnsupportedOperationException();
    }

    /** Redéfinition : disponible seulement s'il est branché. */
    @Override
    public boolean estDisponible(Instant instant) {
        throw new UnsupportedOperationException();
    }

    /**
     * Surcharge : refuse de décharger si v2gAutorise est faux,
     * et ne descend jamais sous niveauMinimumKwh.
     */
    @Override
    public double destocker(double kwh, java.time.Duration duree) {
        throw new UnsupportedOperationException();
    }

    /**
     * @return l'énergie manquante pour atteindre la charge de départ souhaitée
     *         (niveauMinimumKwh) avant heureDepart, en kWh, >= 0
     */
    public double energieAvantDepart() {
        throw new UnsupportedOperationException();
    }

    @Override
    public void activer() {
        // TODO : v2gAutorise = true
    }

    @Override
    public void desactiver() {
        // TODO : v2gAutorise = false
    }

    @Override
    public boolean estActif() {
        throw new UnsupportedOperationException();
    }

    /** Décale le début de la charge (ex. attendre les heures creuses). */
    @Override
    public void reprogrammer(Instant nouveauDebut) {
        // TODO : debutCharge = nouveauDebut
    }

    /** @return la réserve minimale à conserver, en kWh */
    public double niveauMinimumKwh() {
        throw new UnsupportedOperationException();
    }
}