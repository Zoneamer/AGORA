package fr.ensta.agora.ui.gui;

import fr.ensta.agora.agora.AgoraEnergie;
import fr.ensta.agora.reseau.ReseauElectrique;
import fr.ensta.agora.simulation.GestionnaireCommunaute;
import fr.ensta.agora.simulation.ResultatPas;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

/**
 * Fait le pont entre le domaine et l'écran : exécute la simulation dans un thread séparé
 * (pour que la fenêtre ne se fige pas) et publie un {@link Instantane} après chaque pas.
 * <p>
 * Règles de fil d'exécution :
 * <ul>
 *   <li>les méthodes publiques de commande sont appelées depuis le thread JavaFX ;</li>
 *   <li>{@code executerPas()} et la capture de l'instantané se font dans l'unique thread de simulation ;</li>
 *   <li>les propriétés observables ne sont modifiées que dans le thread JavaFX ({@link Platform#runLater}).</li>
 * </ul>
 * Le gestionnaire n'est jamais appelé par deux threads en même temps : un seul thread exécute tous les pas.
 */
public final class PresentateurSimulation {

    private final GestionnaireCommunaute gestionnaire;
    private final ReseauElectrique reseau;
    private final AgoraEnergie agora;

    private final ExecutorService executeur = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "agora-simulation");
        thread.setDaemon(true);
        return thread;
    });
    /** Numéro de la boucle en cours ; le changer arrête l'ancienne boucle. */
    private final AtomicLong generation = new AtomicLong();
    private volatile int delaiMs = 600;

    private final ReadOnlyObjectWrapper<Instantane> instantane = new ReadOnlyObjectWrapper<>();
    private final ReadOnlyBooleanWrapper enMarche = new ReadOnlyBooleanWrapper(false);
    private Consumer<Throwable> surErreur;

    /**
     * @param gestionnaire le chef d'orchestre de la simulation
     * @param reseau       le réseau (pour les captures)
     * @param agora        l'opérateur (pour la marge de maintenance)
     */
    public PresentateurSimulation(GestionnaireCommunaute gestionnaire, ReseauElectrique reseau, AgoraEnergie agora) {
        this.gestionnaire = gestionnaire;
        this.reseau = reseau;
        this.agora = agora;
    }

    /** @return le dernier instantané publié (état initial, puis un par pas) */
    public ReadOnlyObjectProperty<Instantane> instantaneProperty() {
        return instantane.getReadOnlyProperty();
    }

    /** @return le dernier instantané, ou null avant l'initialisation */
    public Instantane instantane() {
        return instantane.get();
    }

    /** @return vrai tant que la simulation tourne en continu */
    public ReadOnlyBooleanProperty enMarcheProperty() {
        return enMarche.getReadOnlyProperty();
    }

    /**
     * Enregistre ce qui doit se passer si un pas échoue (par exemple afficher une boîte d'erreur).
     * Le callback est appelé dans le thread JavaFX.
     *
     * @param surErreur le traitement de l'erreur
     */
    public void surErreur(Consumer<Throwable> surErreur) {
        this.surErreur = surErreur;
    }

    /** Publie l'état initial (avant le premier pas). À appeler une fois au démarrage, dans le thread JavaFX. */
    public void initialiser() {
        instantane.set(Instantane.initial(gestionnaire, reseau));
    }

    /**
     * Règle la vitesse : pause entre deux pas en mode continu.
     *
     * @param millisecondes durée de la pause, en millisecondes
     */
    public void definirDelaiMs(int millisecondes) {
        this.delaiMs = Math.max(0, millisecondes);
    }

    /** Exécute un seul pas (sans effet si la simulation tourne en continu). */
    public void unPas() {
        if (enMarche.get()) {
            return;
        }
        executeur.submit(() -> {
            try {
                executerUnPas();
            } catch (RuntimeException e) {
                signalerErreur(e);
            }
        });
    }

    /** Lance la simulation en continu : un pas, une pause, un pas... jusqu'à {@link #arreter()}. */
    public void demarrer() {
        if (enMarche.get()) {
            return;
        }
        enMarche.set(true);
        long maGeneration = generation.incrementAndGet();
        executeur.submit(() -> boucle(maGeneration));
    }

    /** Arrête la simulation en continu (le pas en cours se termine normalement). */
    public void arreter() {
        generation.incrementAndGet();
        enMarche.set(false);
    }

    /** Arrête tout et libère le thread de simulation. À appeler à la fermeture de la fenêtre. */
    public void fermer() {
        generation.incrementAndGet();
        executeur.shutdownNow();
    }

    private void boucle(long maGeneration) {
        try {
            while (generation.get() == maGeneration) {
                executerUnPas();
                Thread.sleep(delaiMs);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (RuntimeException e) {
            Platform.runLater(this::arreter);
            signalerErreur(e);
        }
    }

    private void executerUnPas() {
        ResultatPas resultat = gestionnaire.executerPas();
        Instantane photo = Instantane.capturer(resultat, gestionnaire, reseau, agora);
        Platform.runLater(() -> instantane.set(photo));
    }

    private void signalerErreur(Throwable erreur) {
        Platform.runLater(() -> {
            if (surErreur != null) {
                surErreur.accept(erreur);
            }
        });
    }
}
