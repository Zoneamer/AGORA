package fr.ensta.agora.reseau;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Objects;
import java.util.TreeMap;
import java.nio.file.Files;

/**
 * Météo lue dans un fichier CSV. Format attendu, une ligne par zone et par instant :
 * zoneId,instant,ensoleillement,vitesseVent,temperature
 * (instant au format ISO-8601 UTC, ex. 2026-06-01T12:00:00Z).
 * Le fichier est lu une seule fois à la construction.
 */
public class MeteoFichier implements FournisseurMeteo {

    private final Map<String, NavigableMap<Instant, ConditionsEnvironnementales>> releves;

    /**
     * Charge et analyse le fichier.
     *
     * @param fichier chemin du CSV
     * @throws IOException              si le fichier est illisible
     * @throws IllegalArgumentException si une ligne est mal formée (le message donne le numéro de ligne)
     */
    public MeteoFichier(Path fichier) throws IOException {
        Objects.requireNonNull(fichier, "Le chemin du fichier ne peut pas être null.");
        this.releves = new java.util.HashMap<>();
        int numero = 0;
        for (String ligne : Files.readAllLines(fichier)) {
            numero++;
            String contenu = ligne.trim();
            if (contenu.isEmpty() || contenu.startsWith("#")) {
                continue;
            }
            String[] champs = contenu.split(",", -1);
            try {
                if (champs.length != 5) {
                    throw new IllegalArgumentException("5 champs attendus");
                }
                String zoneId = champs[0].trim();
                if (zoneId.isEmpty()) {
                    throw new IllegalArgumentException("identifiant de zone vide");
                }
                Instant instant = Instant.parse(champs[1].trim());
                ConditionsEnvironnementales conditions = new ConditionsEnvironnementales(
                        Double.parseDouble(champs[2].trim()),
                        Double.parseDouble(champs[3].trim()),
                        Double.parseDouble(champs[4].trim()), instant);
                NavigableMap<Instant, ConditionsEnvironnementales> parInstant =
                        releves.computeIfAbsent(zoneId, cle -> new TreeMap<>());
                if (parInstant.putIfAbsent(instant, conditions) != null) {
                    throw new IllegalArgumentException("relevé dupliqué pour cette zone et cet instant");
                }
            } catch (RuntimeException e) {
                throw new IllegalArgumentException("Ligne " + numero + " mal formée : " + e.getMessage(), e);
            }
        }
    }

    /**
     * Renvoie le relevé de la zone à cet instant. S'il n'existe pas de ligne exacte,
     * prend le dernier relevé antérieur (comportement à confirmer en équipe).
     *
     * @throws IllegalStateException si aucune donnée n'existe pour cette zone avant cet instant
     */
    @Override
    public ConditionsEnvironnementales conditionsPour(ZoneReseau zone, Instant instant) {
        Objects.requireNonNull(zone, "La zone ne peut pas être null.");
        Objects.requireNonNull(instant, "L'instant ne peut pas être null.");
        NavigableMap<Instant, ConditionsEnvironnementales> parInstant = releves.get(zone.id());
        if (parInstant == null) {
            throw new IllegalStateException("Aucune météo disponible pour la zone " + zone.id() + ".");
        }
        Map.Entry<Instant, ConditionsEnvironnementales> releve = parInstant.floorEntry(instant);
        if (releve == null) {
            throw new IllegalStateException("Aucune météo disponible pour la zone " + zone.id()
                    + " avant " + instant + ".");
        }
        return releve.getValue();
    }
}
