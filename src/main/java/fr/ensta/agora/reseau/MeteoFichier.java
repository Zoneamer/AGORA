package fr.ensta.agora.reseau;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;

/**
 * Météo lue dans un fichier CSV. Format attendu, une ligne par zone et par instant :
 * zoneId,instant,ensoleillement,vitesseVent,temperature
 * (instant au format ISO-8601 UTC, ex. 2026-06-01T12:00:00Z).
 * Le fichier est lu une seule fois à la construction.
 */
public class MeteoFichier implements FournisseurMeteo {

    private Path fichier;

    /**
     * Charge et analyse le fichier.
     *
     * @param fichier chemin du CSV
     * @throws IOException              si le fichier est illisible
     * @throws IllegalArgumentException si une ligne est mal formée (le message donne le numéro de ligne)
     */
    public MeteoFichier(Path fichier) throws IOException {
        // TODO : lire, analyser, stocker les relevés par zone et par instant
    }

    /**
     * Renvoie le relevé de la zone à cet instant. S'il n'existe pas de ligne exacte,
     * prend le dernier relevé antérieur (comportement à confirmer en équipe).
     *
     * @throws IllegalStateException si aucune donnée n'existe pour cette zone avant cet instant
     */
    @Override
    public ConditionsEnvironnementales conditionsPour(ZoneReseau zone, Instant instant) {
        throw new UnsupportedOperationException();
    }
}