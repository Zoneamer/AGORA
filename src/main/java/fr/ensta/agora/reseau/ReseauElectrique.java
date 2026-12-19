package fr.ensta.agora.reseau;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

/**
 * Le graphe du réseau : les ZoneReseau sont les nœuds, les LigneElectrique les arêtes.
 * Il répond à la question « par où passe l'énergie entre la zone A et la zone C, et combien
 * s'en perd ? ». Topologie : arbre au départ (un seul chemin entre deux zones) ; un graphe
 * quelconque est possible plus tard en gardant la même interface, seul cheminEntre change.
 */
public class ReseauElectrique {

    private List<ZoneReseau> zones;
    private List<LigneElectrique> lignes;

    /** Crée un réseau vide. */
    public ReseauElectrique() {
        // TODO : initialiser les deux listes
    }

    /**
     * @param zone la zone à ajouter
     * @throws IllegalArgumentException si zone est null ou si une zone de même id existe déjà
     */
    public void ajouterZone(ZoneReseau zone) {
        // TODO
    }

    /**
     * Ajoute un câble entre deux zones déjà présentes dans le réseau.
     *
     * @param ligne la ligne à ajouter
     * @throws IllegalArgumentException si l'une de ses extrémités n'est pas dans le réseau
     *         ou si une ligne de même id existe déjà
     */
    public void ajouterLigne(LigneElectrique ligne) {
        // TODO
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
        throw new UnsupportedOperationException();
    }

    /**
     * Raccourci : délègue à chemin.pertes(kwhInjectes).
     *
     * @param chemin      le chemin emprunté
     * @param kwhInjectes énergie injectée au départ
     * @return l'énergie perdue en kWh
     */
    public double pertesCumulees(Chemin chemin, double kwhInjectes) {
        throw new UnsupportedOperationException();
    }

    /**
     * Raccourci : délègue à chemin.capaciteResiduelleKwh(duree).
     *
     * @param chemin le chemin emprunté
     * @param duree  durée du pas
     * @return l'énergie maximale encore injectable au départ, en kWh
     */
    public double capaciteResiduelle(Chemin chemin, Duration duree) {
        throw new UnsupportedOperationException();
    }

    /**
     * Remet à zéro les flux de toutes les zones et de toutes les lignes.
     * À appeler UNE FOIS au début de chaque pas (par GestionnaireCommunaute).
     */
    public void reinitialiserPas() {
        // TODO : appeler reinitialiserPas() sur chaque zone et chaque ligne
    }

    /**
     * @param id identifiant recherché
     * @return la zone correspondante, ou Optional.empty()
     */
    public Optional<ZoneReseau> zone(String id) {
        throw new UnsupportedOperationException();
    }

    /** @return une vue non modifiable de toutes les zones (AgoraEnergie les parcourt pour le niveau 1) */
    public List<ZoneReseau> zones() {
        throw new UnsupportedOperationException();
    }

    /** @return une vue non modifiable de toutes les lignes */
    public List<LigneElectrique> lignes() {
        throw new UnsupportedOperationException();
    }

    /**
     * Contrôle de cohérence à lancer avant la simulation.
     *
     * @return true si toutes les zones sont reliées entre elles (sans zone isolée)
     */
    public boolean estConnexe() {
        throw new UnsupportedOperationException();
    }

    /**
     * @param zone une zone du réseau
     * @return les lignes qui touchent cette zone (méthode interne utile à cheminEntre)
     */
    private List<LigneElectrique> lignesDe(ZoneReseau zone) {
        throw new UnsupportedOperationException();
    }
}