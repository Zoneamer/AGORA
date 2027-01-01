package fr.ensta.agora.marche;

import fr.ensta.agora.commun.Montant;
import fr.ensta.agora.commun.TypeOrdre;
import fr.ensta.agora.membre.MembreCommunaute;
import fr.ensta.agora.reseau.LigneElectrique;
import fr.ensta.agora.reseau.ReseauElectrique;
import fr.ensta.agora.reseau.ZoneReseau;

import java.util.List;

import static fr.ensta.agora.testutil.Doublures.T0;
import static fr.ensta.agora.testutil.Doublures.foyer;

/**
 * Petit réseau RÉEL (aucune doublure) partagé par les tests de Appariements et des trois stratégies.
 * Quatre zones : A, B et D sont reliées, ISOLEE ne l'est à rien.
 * <pre>
 *   B --(10 km)-- A --(20 km)-- D          ISOLEE
 * </pre>
 * Avec pertesParKm = 0,01 : A-B perd 10 %, A-D perd 20 %, et B-D (en passant par A) 28 %.
 * Dans une même zone, la perte est celle de la zone (perteLocale).
 */
final class ReseauDeTest {

    final ReseauElectrique reseau = new ReseauElectrique();
    final ZoneReseau zoneA;
    final ZoneReseau zoneB;
    final ZoneReseau zoneD;
    final ZoneReseau zoneIsolee;
    private int compteur = 0;

    private ReseauDeTest(double perteLocale, double pertesParKm) {
        zoneA = new ZoneReseau("A", 1000.0, perteLocale);
        zoneB = new ZoneReseau("B", 1000.0, perteLocale);
        zoneD = new ZoneReseau("D", 1000.0, perteLocale);
        zoneIsolee = new ZoneReseau("ISOLEE", 1000.0, perteLocale);
        for (ZoneReseau zone : List.of(zoneA, zoneB, zoneD, zoneIsolee)) {
            reseau.ajouterZone(zone);
        }
        reseau.ajouterLigne(new LigneElectrique("L-AB", zoneA, zoneB, 10.0, 1000.0, pertesParKm));
        reseau.ajouterLigne(new LigneElectrique("L-AD", zoneA, zoneD, 20.0, 1000.0, pertesParKm));
    }

    /** @return un réseau où rien ne se perd : les quantités injectées et livrées sont égales */
    static ReseauDeTest sansPertes() {
        return new ReseauDeTest(0.0, 0.0);
    }

    /** @return un réseau avec 2 % de pertes dans chaque zone et 1 % par km sur les lignes */
    static ReseauDeTest avecPertes() {
        return new ReseauDeTest(0.02, 0.01);
    }

    /** Crée un foyer et le rattache à la zone. */
    MembreCommunaute membre(String id, ZoneReseau zone) {
        MembreCommunaute membre = foyer(id);
        zone.ajouterMembre(membre);
        return membre;
    }

    /** Ordre de vente à 0,12 €/kWh. */
    Ordre offre(MembreCommunaute membre, double kwh) {
        return ordre(TypeOrdre.OFFRE, membre, kwh, 0.12);
    }

    /** Ordre d'achat à 0,12 €/kWh (le même prix que l'offre : compatible). */
    Ordre demande(MembreCommunaute membre, double kwh) {
        return ordre(TypeOrdre.DEMANDE, membre, kwh, 0.12);
    }

    Ordre ordre(TypeOrdre type, MembreCommunaute membre, double kwh, double prix) {
        return new Ordre("T-" + (++compteur), type, membre, kwh, Montant.de(prix), T0);
    }

    /** @return l'énergie livrée à ce membre dans ces transactions */
    static double livre(List<Transaction> transactions, MembreCommunaute acheteur) {
        return transactions.stream().filter(t -> t.acheteur() == acheteur)
                .mapToDouble(Transaction::quantiteLivree).sum();
    }

    /** @return l'énergie injectée par ce membre dans ces transactions */
    static double injecte(List<Transaction> transactions, MembreCommunaute vendeur) {
        return transactions.stream().filter(t -> t.vendeur() == vendeur)
                .mapToDouble(Transaction::quantiteInjectee).sum();
    }
}
