package fr.ensta.agora.ui.cli;

import fr.ensta.agora.agora.AgoraEnergie;
import fr.ensta.agora.commun.Montant;
import fr.ensta.agora.commun.TypeOrdre;
import fr.ensta.agora.contrat.Contrat;
import fr.ensta.agora.contrat.PrixFixe;
import fr.ensta.agora.equipement.ConsommateurPassif;
import fr.ensta.agora.equipement.Equipement;
import fr.ensta.agora.marche.MarcheEnergie;
import fr.ensta.agora.marche.ProximiteMinPertes;
import fr.ensta.agora.membre.MembreCommunaute;
import fr.ensta.agora.membre.ProsommateurResidentiel;
import fr.ensta.agora.reseau.LigneElectrique;
import fr.ensta.agora.reseau.MeteoSimulee;
import fr.ensta.agora.reseau.ReseauElectrique;
import fr.ensta.agora.reseau.ReseauExterne;
import fr.ensta.agora.reseau.ZoneReseau;
import fr.ensta.agora.simulation.GestionnaireCommunaute;
import fr.ensta.agora.simulation.Horloge;
import fr.ensta.agora.simulation.IndicateursPerformance;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Scanner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests de la console avec un clavier et un écran simulés. La communauté contient un seul membre,
 * M1, qui consomme 1 kWh par heure dans la zone ZA ; la zone ZB est vide.
 */
class ConsoleAppTest {

    private static final Instant T0 = Instant.parse("2027-01-01T00:00:00Z");

    private ReseauElectrique reseau;
    private AgoraEnergie agora;
    private GestionnaireCommunaute gestionnaire;
    private MembreCommunaute m1;

    @BeforeEach
    void preparer() {
        reseau = new ReseauElectrique();
        ZoneReseau za = new ZoneReseau("ZA", 50, 0);
        ZoneReseau zb = new ZoneReseau("ZB", 50, 0);
        reseau.ajouterZone(za);
        reseau.ajouterZone(zb);
        reseau.ajouterLigne(new LigneElectrique("L1", za, zb, 5, 30, 0.004));
        agora = new AgoraEnergie("AGORA", reseau, new ReseauExterne("EDF"),
                new MarcheEnergie(new ProximiteMinPertes()));
        gestionnaire = new GestionnaireCommunaute(agora, reseau, new MeteoSimulee(1L, 900, 5, 18),
                Horloge.horaire(T0), new IndicateursPerformance(Montant.de(0.12), Montant.de(0.14)));

        m1 = new ProsommateurResidentiel("M1", "Dupont", Montant.de(50), 2);
        m1.ajouterEquipement(new ConsommateurPassif("FRIGO", 1, 1));
        za.ajouterMembre(m1);
        Contrat contrat = new Contrat("CTR-M1", m1, T0, T0.plus(Duration.ofDays(30)), PrixFixe.standard());
        m1.setContrat(contrat);
        agora.enregistrerContrat(contrat);
    }

    /** Joue une session : chaque argument est une ligne tapée au clavier. Renvoie tout l'affichage. */
    private String jouer(String... saisies) {
        ByteArrayOutputStream ecran = new ByteArrayOutputStream();
        PrintStream sortie = new PrintStream(ecran, true, StandardCharsets.UTF_8);
        new ConsoleApp(gestionnaire, reseau, agora, new Scanner(String.join("\n", saisies)), sortie).demarrer();
        return ecran.toString(StandardCharsets.UTF_8);
    }

    private static void contient(String ecran, String attendu) {
        assertTrue(ecran.contains(attendu), "Absent : « " + attendu + " » dans :\n" + ecran);
    }

    @Test
    @DisplayName("le constructeur refuse un paramètre absent")
    void constructeur() {
        Scanner clavier = new Scanner("");
        assertThrows(IllegalArgumentException.class,
                () -> new ConsoleApp(null, reseau, agora, clavier, System.out));
        assertThrows(IllegalArgumentException.class,
                () -> new ConsoleApp(gestionnaire, reseau, agora, clavier, null));
    }

    @Test
    @DisplayName("0 quitte ; la fin des saisies quitte aussi, sans erreur")
    void quitter() {
        contient(jouer("0"), "Au revoir.");
        contient(jouer("4"), "Au revoir."); // saisies terminées au milieu d'une action
    }

    @Test
    @DisplayName("lettres, ligne vide et nombre hors menu sont refusés, puis le menu continue")
    void saisiesInvalides() {
        String ecran = jouer("abc", "", "12", "-1", "1", "0");
        contient(ecran, "entre 0 et 11");
        contient(ecran, "Saisie vide.");
        assertEquals(1, gestionnaire.horloge().numeroPas());
    }

    @Test
    @DisplayName("choix 1 : un pas exécuté et résumé")
    void unPas() {
        String ecran = jouer("1", "0");
        contient(ecran, "Pas 1 (01/01/2027 00:00 UTC) : bilan -1,00 kWh, échangé 1,00 kWh");
        contient(ecran, "1 exécutée(s), 0 rejetée(s), 0 annulée(s) ; alertes : 0");
    }

    @Test
    @DisplayName("choix 2 : n pas, puis les indicateurs de fin")
    void plusieursPas() {
        String ecran = jouer("2", "0", "3", "0"); // 0 pas est refusé, 3 est accepté
        assertEquals(3, gestionnaire.horloge().numeroPas());
        contient(ecran, "Simulation terminée");
        contient(ecran, "Énergie fournie par EDF     : 3,00 kWh");
    }

    @Test
    @DisplayName("choix 3 : zones, lignes et météo, avant et après un pas")
    void zones() {
        String ecran = jouer("3", "1", "3", "0");
        contient(ecran, "ZA : 1 membre(s), transformateur 50,0 kW");
        contient(ecran, "inconnue avant le premier pas");
        contient(ecran, "soleil");
        contient(ecran, "L1 : ZA <-> ZB");
    }

    @Test
    @DisplayName("choix 4 : solde, équipements et relevés du membre")
    void membre() {
        String ecran = jouer("4", "1", "1", "4", "1", "0");
        contient(ecran, "aucun pas exécuté");
        contient(ecran, "FRIGO (ConsommateurPassif, 1,00 kW)");
        contient(ecran, "solde : 49,86 €");
        contient(ecran, "consommation 1,00 kWh");
    }

    @Test
    @DisplayName("choix 5 : seulement les 10 dernières transactions")
    void transactions() {
        contient(jouer("5", "0"), "Aucune transaction");
        String ecran = jouer("2", "12", "5", "0");
        assertEquals(10, ecran.lines().filter(ligne -> ligne.contains("EDF -> M1")).count());
        assertFalse(ecran.contains("01/01/2027 01:00 TX-"));
        contient(ecran, "01/01/2027 11:00 TX-");
    }

    @Test
    @DisplayName("choix 6 : une alerte apparaît quand le contrat a expiré")
    void alertes() {
        contient(jouer("6", "0"), "Aucune alerte.");
        agora.enregistrerContrat(new Contrat("CTR-COURT", m1, T0.minusSeconds(60), T0, PrixFixe.standard()));
        String ecran = jouer("1", "6", "0");
        assertEquals(2, ecran.lines().filter(ligne -> ligne.contains("CONTRAT_DEFAUT")).count());
    }

    @Test
    @DisplayName("choix 7 : indicateurs")
    void indicateurs() {
        String ecran = jouer("7", "0");
        contient(ecran, "Autoconsommation collective : 0,0 %");
        contient(ecran, "Compte de maintenance Agora : 0,00 €");
    }

    @Test
    @DisplayName("choix 8 : offre acceptée (virgule ou point), ou refusée avec la raison")
    void offres() {
        contient(jouer("8", "1", "2", "1,5", "0.14", "0"), "Offre enregistrée");
        assertEquals(1, m1.offresEnAttente().size());
        assertEquals(TypeOrdre.DEMANDE, m1.offresEnAttente().get(0).type());
        assertEquals(1.5, m1.offresEnAttente().get(0).quantiteKwh());
        contient(jouer("8", "1", "1", "1", "0,12", "0"), "Offre refusée : "); // M1 ne produit rien
        String ecran = jouer("8", "1", "2", "NaN", "beaucoup", "-1", "0,14", "0");
        contient(ecran, "entrez un nombre");
        contient(ecran, "Offre refusée : ");
    }

    @Test
    @DisplayName("choix 9 : membre conseillé, ou personne avant le premier pas")
    void suggestion() {
        contient(jouer("9", "1", "3", "0"), "Personne ne convient");
        contient(jouer("1", "9", "2", "3", "0"), "Membre conseillé : M1");
    }

    @Test
    @DisplayName("choix 10 : membre créé dans la zone, sous contrat, puis pris en compte au pas suivant")
    void creerMembre() {
        contient(jouer("10", "2", "1", "Foyer Leroy", "25", "3", "10", "2", "2", "Boulangerie", "100",
                "-50", "80", "commerce", "1", "0"), "Membre créé : MEMBRE-02 - Boulangerie (Professionnel)");
        List<MembreCommunaute> membres = reseau.zone("ZB").orElseThrow().membres();
        assertEquals(List.of("MEMBRE-01", "MEMBRE-02"),
                membres.stream().map(MembreCommunaute::identifiant).toList());
        assertEquals(Montant.de(25), membres.get(0).solde());
        assertTrue(agora.contratDe(membres.get(0)).estValide(T0));
        assertEquals(1, membres.get(0).historique().taille());
        assertTrue(gestionnaire.alertes().isEmpty());
    }

    @Test
    @DisplayName("choix 10 : un solde initial négatif est refusé par le domaine, sans créer le membre")
    void creerMembreInvalide() {
        contient(jouer("10", "2", "1", "Foyer", "-5", "3", "0"), "Action impossible : ");
        assertTrue(reseau.zone("ZB").orElseThrow().membres().isEmpty());
    }

    @Test
    @DisplayName("choix 11 : les cinq types d'équipement, avec des identifiants libres")
    void ajouterEquipements() {
        jouer("11", "1", "1", "3", "20", "0,2",
                "11", "1", "1", "3", "20", "0,2",
                "11", "1", "2", "10", "3", "12", "25",
                "11", "1", "3", "3", "10", "2", "0,95", "5000",
                "11", "1", "4", "2", "2", "200", "55",
                "11", "1", "5", "0,15", "0,3",
                "0");
        List<String> ids = m1.equipements().stream().map(Equipement::id).toList();
        assertEquals(List.of("FRIGO", "PV-01", "PV-02", "EOL-01", "CE-01", "CONSO-01", "BAT-01"), ids);
    }

    @Test
    @DisplayName("choix 11 : un paramètre impossible est refusé et rien n'est ajouté")
    void ajouterEquipementInvalide() {
        contient(jouer("11", "1", "1", "3", "20", "20", "0"), "Action impossible : ");
        assertEquals(1, m1.equipements().size());
    }

    @Test
    @DisplayName("sans membre ni zone, les choix qui en ont besoin affichent un message")
    void communauteVide() {
        reseau.zone("ZA").orElseThrow().retirerMembre(m1);
        contient(jouer("4", "0"), "aucun membre");
        reseau = new ReseauElectrique();
        contient(jouer("9", "0"), "aucune zone");
    }
}
