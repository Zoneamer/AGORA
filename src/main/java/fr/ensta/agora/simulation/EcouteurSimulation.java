package fr.ensta.agora.simulation;

/**
 * Observateur de la simulation (patron Observer). Le domaine ne connaît que cette interface :
 * il ignore si le récepteur est une console ou une fenêtre JavaFX, donc aucune classe du
 * domaine n'importe le paquet ui. ConsoleApp et FenetrePrincipaleFX l'implémentent.
 */
public interface EcouteurSimulation {

    /**
     * Appelée par GestionnaireCommunaute à la fin de chaque pas, après règlement,
     * calcul des indicateurs et alertes.
     *
     * @param resultat ce qui s'est passé pendant le pas (immuable)
     */
    void pasTermine(ResultatPas resultat);

    /**
     * Appelée à la fin de lancerSimulation. Par défaut ne fait rien : un observateur qui
     * n'a besoin que des pas n'est pas obligé de la redéfinir (ségrégation des interfaces).
     */
    default void simulationTerminee() {
        // par défaut : rien à faire
    }
}