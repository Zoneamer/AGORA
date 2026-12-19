package fr.ensta.agora;

import fr.ensta.agora.agora.AgoraEnergie;
import fr.ensta.agora.commun.Montant;
import fr.ensta.agora.contrat.Contrat;
import fr.ensta.agora.contrat.PrixFixe;
import fr.ensta.agora.equipement.BatterieDomestique;
import fr.ensta.agora.equipement.ChauffeEau;
import fr.ensta.agora.equipement.ConsommateurPassif;
import fr.ensta.agora.equipement.Eolienne;
import fr.ensta.agora.equipement.PanneauSolaire;
import fr.ensta.agora.marche.MarcheEnergie;
import fr.ensta.agora.marche.ProximiteMinPertes;
import fr.ensta.agora.membre.MembreCommunaute;
import fr.ensta.agora.membre.ProsommateurProfessionnel;
import fr.ensta.agora.membre.ProsommateurResidentiel;
import fr.ensta.agora.reseau.FournisseurMeteo;
import fr.ensta.agora.reseau.LigneElectrique;
import fr.ensta.agora.reseau.MeteoSimulee;
import fr.ensta.agora.reseau.ReseauElectrique;
import fr.ensta.agora.reseau.ReseauExterne;
import fr.ensta.agora.reseau.ZoneReseau;
import fr.ensta.agora.simulation.GestionnaireCommunaute;
import fr.ensta.agora.simulation.Horloge;
import fr.ensta.agora.simulation.IndicateursPerformance;
import fr.ensta.agora.ui.cli.ConsoleApp;
import fr.ensta.agora.ui.gui.FenetrePrincipaleFX;

import java.time.Duration;
import java.time.Instant;
import java.util.Scanner;

/**
 * Point d'entrée : assemble une communauté de démonstration puis lance l'interface choisie.
 * Aucune logique métier ici : seulement la construction des objets (injection de dépendances)
 * et leur branchement. Usage : « cli » (défaut) ou « gui » en premier argument.
 *
 * Ordre de construction (chaque objet a besoin de ceux qui le précèdent) :
 *   Horloge, météo  ->  réseau (zones, lignes)  ->  EDF, marché  ->  Agora
 *   ->  membres, équipements, contrats  ->  indicateurs  ->  gestionnaire  ->  interface.
 *
 * Pour démarrer plus simplement (approche agile) : une seule zone, un PanneauSolaire, un ChauffeEau,
 * un PrixFixe, aucune ligne. Le reste s'ajoute sans modifier cette structure.
 */

//test

public class Main {

    /**
     * Construit la simulation et lance l'interface.
     *
     * @param args args[0] : "cli" (défaut) ou "gui"
     */
    public static void main(String[] args) {
        // 1. Le temps et la météo
        Instant debut = Instant.parse("2026-06-01T00:00:00Z");
        Horloge horloge = Horloge.horaire(debut);
        FournisseurMeteo meteo = new MeteoSimulee(42L, 900.0, 5.0, 18.0);

        // 2. Le réseau physique (deux zones reliées par une ligne)
        ReseauElectrique reseau = construireReseau();

        // 3. EDF, le marché et l'opérateur
        ReseauExterne edf = new ReseauExterne("EDF");
        MarcheEnergie marche = new MarcheEnergie(new ProximiteMinPertes());
        AgoraEnergie agora = new AgoraEnergie("AGORA", reseau, edf, marche);

        // 4. Les membres, leurs équipements et leurs contrats
        peuplerCommunaute(reseau, agora, debut);

        // 5. Les indicateurs (scénario de référence : tarifs 0,12 € / 0,14 €)
        IndicateursPerformance indicateurs =
                new IndicateursPerformance(Montant.de(0.12), Montant.de(0.14));

        // 6. Le chef d'orchestre
        GestionnaireCommunaute gestionnaire =
                new GestionnaireCommunaute(agora, reseau, meteo, horloge, indicateurs);

        // 7. L'interface
        lancerInterface(args, gestionnaire, reseau, agora);
    }

    /**
     * Crée deux zones et une ligne entre elles.
     * ZONE-A : transformateur de 50 kW, 2 % de pertes locales.
     * ZONE-B : transformateur de 80 kW, 3 % de pertes locales.
     * LIGNE-A-B : 5 km, 30 kW, 0,4 % de perte par km.
     *
     * @return le réseau assemblé
     */
    private static ReseauElectrique construireReseau() {
        ReseauElectrique reseau = new ReseauElectrique();

        ZoneReseau zoneA = new ZoneReseau("ZONE-A", 50.0, 0.02);
        ZoneReseau zoneB = new ZoneReseau("ZONE-B", 80.0, 0.03);
        reseau.ajouterZone(zoneA);
        reseau.ajouterZone(zoneB);

        reseau.ajouterLigne(new LigneElectrique("LIGNE-A-B", zoneA, zoneB, 5.0, 30.0, 0.004));
        return reseau;
    }

    /**
     * Crée quatre membres, leur donne des équipements, les rattache à une zone
     * puis leur fait signer un contrat avec Agora.
     *
     * @param reseau le réseau où retrouver les zones
     * @param agora  l'opérateur qui enregistre les contrats
     * @param debut  début de la simulation (début de validité des contrats)
     */
    private static void peuplerCommunaute(ReseauElectrique reseau, AgoraEnergie agora, Instant debut) {
        ZoneReseau zoneA = reseau.zone("ZONE-A").orElseThrow();
        ZoneReseau zoneB = reseau.zone("ZONE-B").orElseThrow();

        // Zone A : un foyer producteur (solaire + batterie) et un foyer consommateur
        MembreCommunaute dupont = new ProsommateurResidentiel("MEMBRE-01", "Foyer Dupont", Montant.de(50.0), 4);
        dupont.ajouterEquipement(new PanneauSolaire("PV-01", 3.0, 20.0, 0.20));
        dupont.ajouterEquipement(new BatterieDomestique("BAT-01", 3.0, 10.0, 2.0, 0.95, 5000));
        dupont.ajouterEquipement(new ConsommateurPassif("FRIGO-01", 0.15, 0.3));
        dupont.ajouterEquipement(new ChauffeEau("CE-01", 2.0, Duration.ofHours(2), 200.0, 55.0));
        zoneA.ajouterMembre(dupont);
        souscrireContrat(agora, dupont, debut);

        MembreCommunaute martin = new ProsommateurResidentiel("MEMBRE-02", "Foyer Martin", Montant.de(20.0), 2);
        martin.ajouterEquipement(new ConsommateurPassif("FRIGO-02", 0.15, 0.3));
        martin.ajouterEquipement(new ChauffeEau("CE-02", 2.0, Duration.ofHours(2), 150.0, 55.0));
        zoneA.ajouterMembre(martin);
        souscrireContrat(agora, martin, debut);

        // Zone B : une boulangerie avec éolienne, et un foyer avec solaire
        MembreCommunaute boulangerie = new ProsommateurProfessionnel(
                "MEMBRE-03", "Boulangerie Le Fournil", Montant.de(500.0), Montant.de(-200.0), 100.0, "commerce");
        boulangerie.ajouterEquipement(new Eolienne("EOL-01", 10.0, 3.0, 12.0, 25.0));
        boulangerie.ajouterEquipement(new ConsommateurPassif("FRIGO-PRO", 5.0, 0.6));
        zoneB.ajouterMembre(boulangerie);
        souscrireContrat(agora, boulangerie, debut);

        MembreCommunaute leroy = new ProsommateurResidentiel("MEMBRE-04", "Foyer Leroy", Montant.de(30.0), 3);
        leroy.ajouterEquipement(new PanneauSolaire("PV-02", 2.0, 14.0, 0.19));
        leroy.ajouterEquipement(new ConsommateurPassif("FRIGO-03", 0.15, 0.3));
        zoneB.ajouterMembre(leroy);
        souscrireContrat(agora, leroy, debut);
    }

    /**
     * Crée le contrat d'un membre (valable un an, prix fixes 0,12 / 0,14), le rattache au membre
     * puis l'enregistre chez Agora. Le contrat est créé APRÈS le membre : le lien se fait par
     * le setter, ce qui évite la dépendance circulaire à la construction.
     *
     * @param agora  l'opérateur
     * @param membre le membre qui signe
     * @param debut  début de validité du contrat
     */
    private static void souscrireContrat(AgoraEnergie agora, MembreCommunaute membre, Instant debut) {
        Contrat contrat = new Contrat("CTR-" + membre.identifiant(), membre, debut,
                debut.plus(Duration.ofDays(365)), PrixFixe.standard());
        membre.setContrat(contrat);
        agora.enregistrerContrat(contrat);
    }

    /**
     * Lance l'interface demandée. Seul endroit du programme où l'on choisit entre console et JavaFX :
     * le domaine est le même dans les deux cas.
     *
     * @param args         arguments de la ligne de commande (args[0] = "cli" ou "gui")
     * @param gestionnaire la simulation
     * @param reseau       le réseau
     * @param agora        l'opérateur
     */
    private static void lancerInterface(String[] args, GestionnaireCommunaute gestionnaire,
                                        ReseauElectrique reseau, AgoraEnergie agora) {
        String mode = (args.length > 0) ? args[0].toLowerCase() : "cli";

        switch (mode) {
            case "cli" -> new ConsoleApp(gestionnaire, reseau, agora, new Scanner(System.in), System.out).demarrer();
            case "gui" -> FenetrePrincipaleFX.lancer(gestionnaire, reseau, agora, args);
            default -> System.err.println("Mode inconnu : " + mode + ". Utilisez « cli » ou « gui ».");
        }
    }
}