package fr.ensta.agora.exception;

/**
 * Racine de toutes les erreurs métier du projet.
 * Exception VÉRIFIÉE (hérite de Exception) : le compilateur oblige l'appelant à décider
 * quoi faire (réessayer, rejeter la transaction, créer une alerte). Les erreurs de programmation
 * (argument null, transition de statut interdite) restent des exceptions non vérifiées
 * (IllegalArgumentException, IllegalStateException).
 * Permet aussi un catch (AgoraException e) global dans la boucle de simulation.
 */
public class AgoraException extends Exception {

    /**
     * @param message description de l'erreur, lisible par l'utilisateur
     */
    public AgoraException(String message) {
        super(message);
    }

    /**
     * @param message description de l'erreur
     * @param cause   exception d'origine (conservée pour le débogage)
     */
    public AgoraException(String message, Throwable cause) {
        super(message, cause);
    }
}