package fr.ensta.agora.equipement;

import java.time.Duration;

/**
 * Comportement d'un équipement qui conserve de l'énergie (batterie, véhicule V2G).
 * Les méthodes stocker et destocker modifient le niveau de charge ; elles renvoient
 * la quantité réellement échangée, qui peut être inférieure à celle demandée
 * (batterie pleine ou vide, puissance de charge limitée).
 */
public interface Stockable {

    /**
     * Charge l'équipement.
     *
     * @param kwh   énergie qu'on voudrait stocker, >= 0
     * @param duree durée du pas (limite la puissance de charge)
     * @return l'énergie effectivement acceptée en kWh (<= kwh)
     */
    double stocker(double kwh, Duration duree);

    /**
     * Décharge l'équipement.
     *
     * @param kwh   énergie qu'on voudrait récupérer, >= 0
     * @param duree durée du pas (limite la puissance de décharge)
     * @return l'énergie effectivement restituée en kWh (<= kwh)
     */
    double destocker(double kwh, Duration duree);

    /**
     * @return l'énergie actuellement stockée, en kWh
     */
    double niveauStock();

    /**
     * @return la capacité utile maximale, en kWh
     */
    double capaciteStockage();

    /**
     * @return le niveau de charge entre 0 (vide) et 1 (plein)
     */
    double etatDeCharge();
}