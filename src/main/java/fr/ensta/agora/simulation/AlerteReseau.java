package fr.ensta.agora.simulation;

import fr.ensta.agora.reseau.ZoneReseau;

import java.time.Instant;

/**
 * Événement anormal à signaler à l'utilisateur pendant un pas. Immuable (record).
 * Créée par GestionnaireCommunaute (jamais par le domaine bas niveau, qui lève des exceptions)
 * et transmise aux observateurs dans le ResultatPas.
 *
 * @param type    catégorie de l'alerte
 * @param zone    zone concernée, ou null si l'alerte n'est liée à aucune zone précise
 * @param instant début du pas pendant lequel l'alerte a été levée
 * @param message texte lisible par l'utilisateur (ex. "Ligne A-B saturée : 12,0 kWh refusés")
 */
public record AlerteReseau(TypeAlerte type, ZoneReseau zone, Instant instant, String message) {

    /**
     * Constructeur compact : valide les paramètres.
     *
     * @throws NullPointerException si type, instant ou message est null
     */
    public AlerteReseau {
        // TODO : valider
    }

    /** Affichage lisible pour la CLI et les logs (type, zone, instant, message). */
    @Override
    public String toString() {
        throw new UnsupportedOperationException();
    }
}