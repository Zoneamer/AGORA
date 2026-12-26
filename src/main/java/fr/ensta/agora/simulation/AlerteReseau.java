package fr.ensta.agora.simulation;

import fr.ensta.agora.reseau.ZoneReseau;

import java.time.Instant;
import java.util.Objects;

/**
 * Événement anormal à signaler à l'utilisateur pendant un pas. Immuable.
 *
 * @param type    catégorie de l'alerte
 * @param zone    zone concernée, ou null si l'alerte n'est liée à aucune zone précise
 * @param instant début du pas pendant lequel l'alerte a été levée
 * @param message texte lisible par l'utilisateur
 */
public record AlerteReseau(TypeAlerte type, ZoneReseau zone, Instant instant, String message) {

    /**
     * @throws NullPointerException si type, instant ou message est null
     */
    public AlerteReseau {
        Objects.requireNonNull(type, "Le type d'alerte est obligatoire");
        Objects.requireNonNull(instant, "L'instant de l'alerte est obligatoire");
        Objects.requireNonNull(message, "Le message de l'alerte est obligatoire");
    }

    /** Affichage lisible : « [SURCHARGE] ZX @ 2026-06-01T00:00:00Z : trop », ou « réseau » sans zone. */
    @Override
    public String toString() {
        String lieu = (zone == null) ? "réseau" : zone.id();
        return "[" + type + "] " + lieu + " @ " + instant + " : " + message;
    }
}
