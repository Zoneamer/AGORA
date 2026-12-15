package fr.ensta.agora.contrat;

import fr.ensta.agora.commun.Montant;

import java.time.Instant;

/**
 * Tarification dynamique : le prix varie selon l'heure (heures creuses ou pleines) et selon
 * l'équilibre offre/demande de la communauté.
 * - Si la demande dépasse l'offre, les prix montent ; dans le cas inverse, ils baissent.
 * - Le prix de vente est toujours borné entre plancher et plafond.
 * - Le prix d'achat vaut le prix de vente + la marge d'Agora (donc toujours >= prix de vente).
 * Cette classe garde en mémoire l'équilibre du dernier pas (actualiserMarche).
 */
public class PrixDynamique implements StrategieTarification {

    private Montant prixVenteBase;
    private Montant margeAgora;
    private double sensibiliteTension;
    private Montant plancher;
    private Montant plafond;
    private double tensionCourante; // (demande - offre) / (demande + offre), entre -1 et +1

    /**
     * Crée une tarification dynamique.
     *
     * @param prixVenteBase      prix de vente de référence quand tout est équilibré
     * @param margeAgora         écart ajouté au prix de vente pour obtenir le prix d'achat
     * @param sensibiliteTension coefficient : de combien le prix bouge quand la tension passe de 0 à 1
     *                           (ex. 0,5 = +50 % du prix de base quand toute l'énergie est demandée)
     * @param plancher           prix de vente minimal
     * @param plafond            prix de vente maximal
     * @throws IllegalArgumentException si plancher > plafond ou si un paramètre est négatif
     */
    public PrixDynamique(Montant prixVenteBase, Montant margeAgora, double sensibiliteTension,
                         Montant plancher, Montant plafond) {
        // TODO : valider puis stocker
    }

    /**
     * Calcule la tension du marché pour ce pas : (demande - offre) / (demande + offre).
     * Vaut 0 si les deux sont nuls. Résultat mémorisé pour prixVente / prixAchat.
     */
    @Override
    public void actualiserMarche(double offreTotaleKwh, double demandeTotaleKwh, Instant instant) {
        // TODO : calculer et mémoriser tensionCourante
    }

    /**
     * Prix de vente = base × (1 + sensibilité × tension) × coefficient horaire, borné.
     *
     * @return le prix de vente dynamique à cet instant
     */
    @Override
    public Montant prixVente(Instant instant) {
        throw new UnsupportedOperationException();
    }

    /**
     * @return prixVente(instant) + margeAgora
     */
    @Override
    public Montant prixAchat(Instant instant) {
        throw new UnsupportedOperationException();
    }

    /**
     * Coefficient selon l'heure UTC : supérieur à 1 aux heures de pointe (ex. 18h-21h),
     * inférieur à 1 la nuit, 1 sinon. Méthode privée : change sans toucher à l'interface.
     *
     * @param instant instant simulé
     * @return le coefficient multiplicateur horaire
     */
    private double coefficientHoraire(Instant instant) {
        throw new UnsupportedOperationException();
    }
}