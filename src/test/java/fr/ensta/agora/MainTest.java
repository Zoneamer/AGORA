package fr.ensta.agora;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests du point d'entrée : on remplace le clavier et l'écran par des flux en mémoire, puis on appelle main
 * comme le ferait un utilisateur. Cela vérifie aussi que toute la communauté de démonstration s'assemble
 * sans erreur (réseau, membres, contrats, Agora, gestionnaire). Le mode « gui » (qui est aussi le mode par
 * défaut sans argument) n'est pas testé ici : il exige un écran.
 */
class MainTest {

    private InputStream ancienClavier;
    private PrintStream ancienEcran;
    private PrintStream ancienneSortieErreur;
    private ByteArrayOutputStream ecran;
    private ByteArrayOutputStream erreurs;

    @BeforeEach
    void remplacerLesFlux() {
        ancienClavier = System.in;
        ancienEcran = System.out;
        ancienneSortieErreur = System.err;
        ecran = new ByteArrayOutputStream();
        erreurs = new ByteArrayOutputStream();
        System.setOut(new PrintStream(ecran, true, StandardCharsets.UTF_8));
        System.setErr(new PrintStream(erreurs, true, StandardCharsets.UTF_8));
    }

    @AfterEach
    void restaurerLesFlux() {
        System.setIn(ancienClavier);
        System.setOut(ancienEcran);
        System.setErr(ancienneSortieErreur);
    }

    private void taper(String saisie) {
        System.setIn(new ByteArrayInputStream(saisie.getBytes(StandardCharsets.UTF_8)));
    }

    private String ecran() {
        return ecran.toString(StandardCharsets.UTF_8);
    }

    @Test
    @DisplayName("le mode console affiche le menu puis quitte quand on tape 0")
    void modeConsole() {
        taper("0\n");
        Main.main(new String[]{"cli"});
        assertTrue(ecran().contains("AGORA-ÉNERGIE"));
        assertTrue(ecran().contains("Au revoir"));
    }

    @Test
    @DisplayName("la casse du mode est ignorée : CLI et cli sont équivalents")
    void casseDuModeIgnoree() {
        taper("0\n");
        Main.main(new String[]{"CLI"});
        assertTrue(ecran().contains("Au revoir"));
    }

    @Test
    @DisplayName("une simulation de 24 pas s'exécute jusqu'au bout sur la communauté de démonstration")
    void simulationComplete() {
        taper("2\n24\n7\n0\n");
        Main.main(new String[]{"cli"});
        String sortie = ecran();
        assertTrue(sortie.contains("Pas 24"));
        assertTrue(sortie.contains("Autoconsommation collective"));
        assertEquals("", erreurs.toString(StandardCharsets.UTF_8));
    }

    @Test
    @DisplayName("un mode inconnu est signalé sur la sortie d'erreur et ne lance aucune interface")
    void modeInconnu() {
        taper("");
        Main.main(new String[]{"inconnu"});
        assertTrue(erreurs.toString(StandardCharsets.UTF_8).contains("Mode inconnu : inconnu"));
        assertEquals("", ecran());
    }
}
