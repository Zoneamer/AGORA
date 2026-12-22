package fr.ensta.agora.contrat;

import fr.ensta.agora.commun.Montant;

import java.time.Instant;
import java.time.ZoneOffset;

/**
 * Tarification dynamique : le prix varie selon l'heure (heures creuses ou pleines) et selon
 * l'équilibre offre/demande de la communauté.
 * - Si la demande dépasse l'offre, les prix montent ; dans le cas inverse, ils baissent.
 * - Le prix de vente est toujours borné entre plancher et plafond.
 * - Le prix d'achat vaut le prix de vente + la marge d'Agora (donc toujours >= prix de vente).
 * Cette classe garde en mémoire l'équilibre du dernier pas (actualiserMarche).
 */
public class PrixDynamique implements StrategieTarification {

    /** Majoration de 18h à 21h UTC (valeur de départ, à ajuster). */
    private static final double COEFFICIENT_POINTE = 1.2;
    /** Réduction de 22h à 6h UTC (valeur de départ, à ajuster). */
    private static final double COEFFICIENT_NUIT = 0.8;

    private final Montant prixVenteBase;
    private final Montant margeAgora;
    private final double sensibiliteTension;
    private final Montant plancher;
    private final Montant plafond;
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
        if (prixVenteBase == null || margeAgora == null || plancher == null || plafond == null) {
            throw new IllegalArgumentException("Tous les montants sont obligatoires");
        }
        if (prixVenteBase.estNegatif() || margeAgora.estNegatif() || plancher.estNegatif()
                || !(sensibiliteTension >= 0)) {
            throw new IllegalArgumentException("Aucun paramètre du tarif dynamique ne peut être négatif");
        }
        if (plancher.compareTo(plafond) > 0) {
            throw new IllegalArgumentException("Le plancher " + plancher + " dépasse le plafond " + plafond);
        }
        this.prixVenteBase = prixVenteBase;
        this.margeAgora = margeAgora;
        this.sensibiliteTension = sensibiliteTension;
        this.plancher = plancher;
        this.plafond = plafond;
    }

    /**
     * Calcule la tension du marché pour ce pas : (demande - offre) / (demande + offre).
     * Vaut 0 si les deux sont nuls. Résultat mémorisé pour prixVente / prixAchat.
     */
    @Override
    public void actualiserMarche(double offreTotaleKwh, double demandeTotaleKwh, Instant instant) {
        double total = demandeTotaleKwh + offreTotaleKwh;
        // Sans échange possible, le marché est considéré comme équilibré (et on évite 0 / 0)
        tensionCourante = (total == 0) ? 0.0 : (demandeTotaleKwh - offreTotaleKwh) / total;
    }

    /**
     * Prix de vente = base × (1 + sensibilité × tension) × coefficient horaire, borné.
     *
     * @return le prix de vente dynamique à cet instant
     */
    @Override
    public Montant prixVente(Instant instant) {
        double facteur = (1 + sensibiliteTension * tensionCourante) * coefficientHoraire(instant);
        Montant prix = prixVenteBase.multiplier(facteur);
        if (prix.compareTo(plancher) < 0) {
            return plancher;
        }
        return (prix.compareTo(plafond) > 0) ? plafond : prix;
    }

    /**
     * @return prixVente(instant) + margeAgora
     */
    @Override
    public Montant prixAchat(Instant instant) {
        return prixVente(instant).ajouter(margeAgora);
    }

    /**
     * Coefficient selon l'heure UTC : supérieur à 1 aux heures de pointe (ex. 18h-21h),
     * inférieur à 1 la nuit, 1 sinon. Méthode privée : change sans toucher à l'interface.
     *
     * @param instant instant simulé
     * @return le coefficient multiplicateur horaire
     */
    private double coefficientHoraire(Instant instant) {
        int heure = instant.atZone(ZoneOffset.UTC).getHour();
        if (heure >= 18 && heure < 21) {
            return COEFFICIENT_POINTE;
        }
        if (heure >= 22 || heure < 6) {
            return COEFFICIENT_NUIT;
        }
        return 1.0;
    }
}