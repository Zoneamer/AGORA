package fr.ensta.agora.ui.gui;

import javafx.geometry.Point2D;
import javafx.scene.Node;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Dessin du réseau : zones (pylônes), lignes électriques colorées selon leur charge, et membres autour de leur zone.
 * <p>
 * Les positions sont calculées ici, dans l'interface uniquement (zones réparties sur un cercle) : le domaine
 * ({@code ZoneReseau}) n'a pas à connaître de coordonnées d'écran. Le dessin est refait à chaque nouvel instantané
 * et à chaque redimensionnement.
 */
public final class VueReseau extends Pane {

    private static final Color VERT = Color.web("#3B9B4A");
    private static final Color ORANGE = Color.web("#E08A1E");
    private static final Color ROUGE = Color.web("#D64545");
    private static final Color GRIS = Color.web("#8A8A8A");
    private static final Color TEXTE = Color.web("#222222");
    private static final double LARGEUR_ZONE = 82;
    private static final double HAUTEUR_ZONE = 46;
    private static final double RAYON_MEMBRE = 9;
    private static final double DISTANCE_MEMBRE = 95;
    private static final double SEUIL_BILAN = 0.005;

    private Instantane courant;

    /** Crée une vue vide ; elle se dessine dès qu'un instantané lui est fourni. */
    public VueReseau() {
        setMinSize(320, 260);
        Rectangle decoupe = new Rectangle();
        decoupe.widthProperty().bind(widthProperty());
        decoupe.heightProperty().bind(heightProperty());
        setClip(decoupe);
        widthProperty().addListener((o, ancien, nouveau) -> dessiner());
        heightProperty().addListener((o, ancien, nouveau) -> dessiner());
    }

    /**
     * Affiche l'état du réseau.
     *
     * @param instantane le dernier état publié
     */
    public void afficher(Instantane instantane) {
        this.courant = instantane;
        dessiner();
    }

    private void dessiner() {
        getChildren().clear();
        double largeur = getWidth();
        double hauteur = getHeight();
        if (largeur < 50 || hauteur < 50) {
            return;
        }
        if (courant == null || courant.zones().isEmpty()) {
            getChildren().add(texteCentre(I18n.t("reseau.vide"), largeur / 2, hauteur / 2, 13, false));
            return;
        }

        List<Instantane.VueZone> zones = courant.zones();
        int nbZones = zones.size();
        // Ellipse qui laisse autour des zones la place des membres et de leurs libellés
        double rayonX = Math.max(40, largeur / 2 - LARGEUR_ZONE / 2 - DISTANCE_MEMBRE - 55);
        double rayonY = Math.max(40, hauteur / 2 - DISTANCE_MEMBRE - 40);
        // Deux zones : côte à côte (l'écran est plus large que haut) ; sinon la première en haut
        double depart = nbZones == 2 ? Math.PI : -Math.PI / 2;
        Map<String, Point2D> positions = new HashMap<>();
        Map<String, Double> angles = new HashMap<>();
        for (int k = 0; k < nbZones; k++) {
            double angle = depart + 2 * Math.PI * k / nbZones;
            angles.put(zones.get(k).id(), angle);
            positions.put(zones.get(k).id(), nbZones == 1
                    ? new Point2D(largeur / 2, hauteur / 2)
                    : new Point2D(largeur / 2 + rayonX * Math.cos(angle), hauteur / 2 + rayonY * Math.sin(angle)));
        }

        for (Instantane.VueLigne ligne : courant.lignes()) {
            dessinerLigne(ligne, positions);
        }
        for (Instantane.VueZone zone : zones) {
            dessinerMembres(zone, positions.get(zone.id()), angles.get(zone.id()), nbZones);
        }
        for (Instantane.VueZone zone : zones) {
            dessinerZone(zone, positions.get(zone.id()));
        }
    }

    private void dessinerLigne(Instantane.VueLigne ligne, Map<String, Point2D> positions) {
        Point2D a = positions.get(ligne.zoneA());
        Point2D b = positions.get(ligne.zoneB());
        if (a == null || b == null) {
            return;
        }
        Line trait = new Line(a.getX(), a.getY(), b.getX(), b.getY());
        trait.setStroke(couleurCharge(ligne.charge()));
        trait.setStrokeWidth(3 + 3 * Math.min(1, ligne.charge()));
        Tooltip.install(trait, new Tooltip(I18n.t("reseau.tooltip_ligne", ligne.id(), ligne.longueurKm(),
                Formats.kwh(ligne.fluxKwh()), Formats.kwh(ligne.capaciteKwh()), Formats.pourcent(ligne.charge()))));
        getChildren().add(trait);
        getChildren().add(texteCentre(Formats.kwh(ligne.fluxKwh()),
                (a.getX() + b.getX()) / 2, (a.getY() + b.getY()) / 2 - 8, 11, false));
    }

    private void dessinerMembres(Instantane.VueZone zone, Point2D centre, double base, int nbZones) {
        List<Instantane.VueMembre> membres = courant.membres().stream()
                .filter(m -> m.zone().equals(zone.id())).toList();
        int nb = membres.size();
        double ecart = nbZones == 1 ? 2 * Math.PI / Math.max(nb, 1) : Math.min(0.9, 2 * Math.PI / Math.max(nb, 1));
        for (int k = 0; k < nb; k++) {
            Instantane.VueMembre membre = membres.get(k);
            double angle = nbZones == 1 ? base + ecart * k : base + ecart * (k - (nb - 1) / 2.0);
            double x = centre.getX() + DISTANCE_MEMBRE * Math.cos(angle);
            double y = centre.getY() + DISTANCE_MEMBRE * Math.sin(angle);

            Line lien = new Line(centre.getX(), centre.getY(), x, y);
            lien.setStroke(GRIS);
            Circle rond = new Circle(x, y, RAYON_MEMBRE);
            rond.setFill(couleurBilan(membre.bilanKwh()));
            rond.setStroke(TEXTE);
            Tooltip.install(rond, new Tooltip(I18n.t("reseau.tooltip_membre", membre.nom(), membre.categorie(),
                    Formats.kwhSigne(membre.bilanKwh()), Formats.euros(membre.solde()))));
            getChildren().addAll(lien, rond, texteCentre(membre.id(), x, y + RAYON_MEMBRE + 11, 10, false));
        }
    }

    private void dessinerZone(Instantane.VueZone zone, Point2D centre) {
        Rectangle boite = new Rectangle(centre.getX() - LARGEUR_ZONE / 2, centre.getY() - HAUTEUR_ZONE / 2,
                LARGEUR_ZONE, HAUTEUR_ZONE);
        boite.setArcWidth(12);
        boite.setArcHeight(12);
        boite.setStrokeWidth(2);
        if (zone.bilanKwh() > SEUIL_BILAN) {
            boite.setFill(Color.web("#D7EEDB"));
            boite.setStroke(VERT);
        } else if (zone.bilanKwh() < -SEUIL_BILAN) {
            boite.setFill(Color.web("#FBE5CF"));
            boite.setStroke(ORANGE);
        } else {
            boite.setFill(Color.web("#ECECEC"));
            boite.setStroke(GRIS);
        }
        Tooltip.install(boite, new Tooltip(I18n.t("reseau.tooltip_zone", zone.id(), zone.capaciteKw(),
                Formats.kwhSigne(zone.bilanKwh()))));
        getChildren().addAll(boite,
                texteCentre(zone.id(), centre.getX(), centre.getY() - 4, 13, true),
                texteCentre(Formats.kwhSigne(zone.bilanKwh()), centre.getX(), centre.getY() + 14, 11, false));
    }

    private static Color couleurCharge(double charge) {
        if (charge < 0.6) {
            return VERT;
        }
        return charge < 0.9 ? ORANGE : ROUGE;
    }

    private static Color couleurBilan(double bilan) {
        if (bilan > SEUIL_BILAN) {
            return Color.web("#9ED8A8");
        }
        return bilan < -SEUIL_BILAN ? Color.web("#F5B97F") : Color.web("#DDDDDD");
    }

    private static Node texteCentre(String contenu, double x, double y, int taille, boolean gras) {
        Text texte = new Text(contenu);
        texte.setFont(Font.font("System", gras ? FontWeight.BOLD : FontWeight.NORMAL, taille));
        texte.setFill(TEXTE);
        texte.setX(x - texte.getLayoutBounds().getWidth() / 2);
        texte.setY(y);
        texte.setMouseTransparent(true);
        return texte;
    }
}
