package fr.ensta.agora.equipement;

import java.time.Instant;

/**
 * Comportement d'un équipement dont le fonctionnement peut être commandé
 * ou décalé dans le temps (chauffe-eau, lave-linge, véhicule V2G).
 */
public interface Pilotable {

    /**
     * Autorise l'équipement à fonctionner.
     */
    void activer();

    /**
     * Interdit à l'équipement de fonctionner (il ne consomme ni ne produit plus).
     */
    void desactiver();

    /**
     * @return true si l'équipement est actuellement autorisé à fonctionner
     */
    boolean estActif();

    /**
     * Décale le prochain fonctionnement de l'équipement (ex. attendre les heures creuses).
     *
     * @param nouveauDebut nouvel instant de début de fonctionnement
     * @throws IllegalArgumentException si nouveauDebut est null
     */
    void reprogrammer(Instant nouveauDebut);
}