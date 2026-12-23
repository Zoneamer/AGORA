package fr.ensta.agora.reseau;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * Le graphe du réseau : les ZoneReseau sont les nœuds, les LigneElectrique les arêtes.
 * Il répond à la question « par où passe l'énergie entre la zone A et la zone C, et combien
 * s'en perd ? ». Topologie : arbre au départ (un seul chemin entre deux zones) ; un graphe
 * quelconque est possible plus tard en gardant la même interface, seul cheminEntre change.
 */
public class ReseauElectrique {

    private final List<ZoneReseau> zones;
    private final List<LigneElectrique> lignes;

    /** Crée un réseau vide. */
    public ReseauElectrique() {
        zones = new ArrayList<>();
        lignes = new ArrayList<>();
    }

    /**
     * @param zone la zone à ajouter
     * @throws IllegalArgumentException si zone est null ou si une zone de même id existe déjà
     */
    public void ajouterZone(ZoneReseau zone) {
        if (zone == null) {
            throw new IllegalArgumentException("La zone à ajouter est absente.");
        }
        if (zones.stream().anyMatch(existante -> existante.id().equals(zone.id()))) {
            throw new IllegalArgumentException("Une zone d'identifiant " + zone.id() + " existe déjà.");
        }
        zones.add(zone);
    }

    /**
     * Ajoute un câble entre deux zones déjà présentes dans le réseau.
     *
     * @param ligne la ligne à ajouter
     * @throws IllegalArgumentException si l'une de ses extrémités n'est pas dans le réseau
     *         ou si une ligne de même id existe déjà
     */
    public void ajouterLigne(LigneElectrique ligne) {
        if (ligne == null) {
            throw new IllegalArgumentException("La ligne à ajouter est absente.");
        }
        if (!zones.contains(ligne.zoneA()) || !zones.contains(ligne.zoneB())) {
            throw new IllegalArgumentException("Les deux extrémités de la ligne doivent appartenir au réseau.");
        }
        if (lignes.stream().anyMatch(existante -> existante.id().equals(ligne.id()))) {
            throw new IllegalArgumentException("Une ligne d'identifiant " + ligne.id() + " existe déjà.");
        }
        lignes.add(ligne);
    }

    /**
     * Cherche le chemin entre deux zones. Dans un arbre, il est unique. Dans un graphe,
     * retient celui qui perd le moins (algorithme de Dijkstra sur le poids -ln(1 - tauxPerte)).
     *
     * @param depart  zone où l'énergie est injectée
     * @param arrivee zone où elle est livrée
     * @return le chemin (vide si depart == arrivee), ou Optional.empty() si les zones ne sont pas reliées
     * @throws IllegalArgumentException si une des zones n'appartient pas au réseau
     */
    public Optional<Chemin> cheminEntre(ZoneReseau depart, ZoneReseau arrivee) {
        if (!zones.contains(depart) || !zones.contains(arrivee)) {
            throw new IllegalArgumentException("Les deux zones doivent appartenir au réseau.");
        }
        if (depart == arrivee) {
            return Optional.of(new Chemin(depart, arrivee, List.of()));
        }

        Map<ZoneReseau, Double> distances = new HashMap<>();
        Map<ZoneReseau, ZoneReseau> precedente = new HashMap<>();
        Map<ZoneReseau, LigneElectrique> lignePrecedente = new HashMap<>();
        Set<ZoneReseau> decouvertes = new HashSet<>();
        Set<ZoneReseau> traitees = new HashSet<>();
        PriorityQueue<Etape> file = new PriorityQueue<>(Comparator.comparingDouble(Etape::cout));
        for (ZoneReseau zone : zones) {
            distances.put(zone, Double.POSITIVE_INFINITY);
        }
        distances.put(depart, 0.0);
        decouvertes.add(depart);
        file.add(new Etape(depart, 0.0));

        while (!file.isEmpty()) {
            Etape etape = file.remove();
            ZoneReseau zone = etape.zone();
            if (Double.compare(etape.cout(), distances.get(zone)) != 0 || !traitees.add(zone)) {
                continue;
            }
            if (zone == arrivee) {
                break;
            }
            for (LigneElectrique ligne : lignesDe(zone)) {
                ZoneReseau voisine = ligne.autreExtremite(zone);
                if (traitees.contains(voisine)) {
                    continue;
                }
                double tauxPerte = ligne.tauxPerte();
                double poids = tauxPerte == 1.0 ? Double.POSITIVE_INFINITY : -Math.log1p(-tauxPerte);
                double nouvelleDistance = etape.cout() + poids;
                if (!decouvertes.contains(voisine) || nouvelleDistance < distances.get(voisine)) {
                    distances.put(voisine, nouvelleDistance);
                    decouvertes.add(voisine);
                    precedente.put(voisine, zone);
                    lignePrecedente.put(voisine, ligne);
                    file.add(new Etape(voisine, nouvelleDistance));
                }
            }
        }

        if (!decouvertes.contains(arrivee)) {
            return Optional.empty();
        }
        List<LigneElectrique> cheminInverse = new ArrayList<>();
        ZoneReseau zoneCourante = arrivee;
        while (zoneCourante != depart) {
            LigneElectrique ligne = lignePrecedente.get(zoneCourante);
            if (ligne == null) {
                return Optional.empty();
            }
            cheminInverse.add(ligne);
            zoneCourante = precedente.get(zoneCourante);
        }
        Collections.reverse(cheminInverse);
        return Optional.of(new Chemin(depart, arrivee, cheminInverse));
    }

    /**
     * Raccourci : délègue à chemin.pertes(kwhInjectes).
     *
     * @param chemin      le chemin emprunté
     * @param kwhInjectes énergie injectée au départ
     * @return l'énergie perdue en kWh
     */
    public double pertesCumulees(Chemin chemin, double kwhInjectes) {
        if (chemin == null) {
            throw new IllegalArgumentException("Le chemin est absent.");
        }
        return chemin.pertes(kwhInjectes);
    }

    /**
     * Raccourci : délègue à chemin.capaciteResiduelleKwh(duree).
     *
     * @param chemin le chemin emprunté
     * @param duree  durée du pas
     * @return l'énergie maximale encore injectable au départ, en kWh
     */
    public double capaciteResiduelle(Chemin chemin, Duration duree) {
        if (chemin == null) {
            throw new IllegalArgumentException("Le chemin est absent.");
        }
        return chemin.capaciteResiduelleKwh(duree);
    }

    /**
     * Remet à zéro les flux de toutes les zones et de toutes les lignes.
     * À appeler UNE FOIS au début de chaque pas (par GestionnaireCommunaute).
     */
    public void reinitialiserPas() {
        zones.forEach(ZoneReseau::reinitialiserPas);
        lignes.forEach(LigneElectrique::reinitialiserPas);
    }

    /**
     * @param id identifiant recherché
     * @return la zone correspondante, ou Optional.empty()
     */
    public Optional<ZoneReseau> zone(String id) {
        if (id == null) {
            return Optional.empty();
        }
        return zones.stream().filter(zone -> zone.id().equals(id)).findFirst();
    }

    /** @return une vue non modifiable de toutes les zones (AgoraEnergie les parcourt pour le niveau 1) */
    public List<ZoneReseau> zones() {
        return Collections.unmodifiableList(zones);
    }

    /** @return une vue non modifiable de toutes les lignes */
    public List<LigneElectrique> lignes() {
        return Collections.unmodifiableList(lignes);
    }

    /**
     * Contrôle de cohérence à lancer avant la simulation.
     *
     * @return true si toutes les zones sont reliées entre elles (sans zone isolée)
     */
    public boolean estConnexe() {
        if (zones.isEmpty()) {
            return true;
        }
        Set<ZoneReseau> visitees = new HashSet<>();
        ArrayDeque<ZoneReseau> aVisiter = new ArrayDeque<>();
        aVisiter.add(zones.get(0));
        visitees.add(zones.get(0));
        while (!aVisiter.isEmpty()) {
            ZoneReseau zone = aVisiter.remove();
            for (LigneElectrique ligne : lignesDe(zone)) {
                ZoneReseau voisine = ligne.autreExtremite(zone);
                if (visitees.add(voisine)) {
                    aVisiter.add(voisine);
                }
            }
        }
        return visitees.size() == zones.size();
    }

    /**
     * @param zone une zone du réseau
     * @return les lignes qui touchent cette zone (méthode interne utile à cheminEntre)
     */
    private List<LigneElectrique> lignesDe(ZoneReseau zone) {
        return lignes.stream()
                .filter(ligne -> ligne.zoneA() == zone || ligne.zoneB() == zone)
                .toList();
    }

    private record Etape(ZoneReseau zone, double cout) {
    }
}