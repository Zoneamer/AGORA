package fr.ensta.agora.commun;

import java.math.BigDecimal;

/**
 * Somme d'argent ou prix unitaire (€/kWh), immuable.
 * Enveloppe un BigDecimal pour éviter les erreurs d'arrondi du double.
 * Toutes les opérations renvoient un NOUVEAU Montant.
 */
public class Montant implements Comparable<Montant> {

    private BigDecimal valeur;

    /**
     * Crée un montant à partir d'un BigDecimal.
     * La valeur est arrondie en interne à 4 décimales (HALF_EVEN) pour garder
     * de la précision sur les prix au kWh (ex. 0,12 € × 3,5 kWh).
     *
     * @param valeur la valeur numérique, non nulle
     */
    public Montant(BigDecimal valeur) {
        // TODO : stocker la valeur arrondie
    }

    /**
     * Fabrique pratique : crée un Montant depuis un double (ex. Montant.de(0.12)).
     * Passe par BigDecimal.valueOf pour éviter les imprécisions binaires.
     *
     * @param valeur la valeur en euros
     * @return le montant correspondant
     */
    public static Montant de(double valeur) {
        throw new UnsupportedOperationException();
    }

    /**
     * Fabrique pratique : montant égal à 0.
     *
     * @return un montant nul
     */
    public static Montant zero() {
        throw new UnsupportedOperationException();
    }

    /**
     * Additionne deux montants.
     *
     * @param autre le montant à ajouter
     * @return this + autre
     */
    public Montant ajouter(Montant autre) {
        throw new UnsupportedOperationException();
    }

    /**
     * Soustrait un montant (peut donner un résultat négatif : c'est le Compte
     * qui décide si un solde négatif est acceptable, pas Montant).
     *
     * @param autre le montant à retirer
     * @return this - autre
     */
    public Montant soustraire(Montant autre) {
        throw new UnsupportedOperationException();
    }

    /**
     * Multiplie par un facteur : sert à calculer prix unitaire × quantité en kWh.
     *
     * @param facteur le multiplicateur (ex. une quantité en kWh)
     * @return this × facteur
     */
    public Montant multiplier(double facteur) {
        throw new UnsupportedOperationException();
    }

    /**
     * Opposé du montant (utile pour passer d'un débit à un crédit).
     *
     * @return -this
     */
    public Montant oppose() {
        throw new UnsupportedOperationException();
    }

    /**
     * @return true si le montant est strictement inférieur à 0
     */
    public boolean estNegatif() {
        throw new UnsupportedOperationException();
    }

    /**
     * @return true si le montant vaut exactement 0
     */
    public boolean estNul() {
        throw new UnsupportedOperationException();
    }

    /**
     * Accès à la valeur brute pour l'affichage ou les calculs externes.
     *
     * @return la valeur en BigDecimal
     */
    public BigDecimal valeur() {
        throw new UnsupportedOperationException();
    }

    /**
     * Compare deux montants par valeur numérique (permet trier et comparer
     * un solde à un seuil de découvert).
     *
     * @param autre le montant à comparer
     * @return négatif, 0 ou positif selon que this est inférieur, égal ou supérieur
     */
    @Override
    public int compareTo(Montant autre) {
        throw new UnsupportedOperationException();
    }

    /** Égalité par valeur (deux Montant de même valeur sont égaux). */
    @Override
    public boolean equals(Object o) {
        throw new UnsupportedOperationException();
    }

    /** Cohérent avec equals. */
    @Override
    public int hashCode() {
        throw new UnsupportedOperationException();
    }

    /** Affichage en euros avec 2 décimales (ex. "0,14 €"). */
    @Override
    public String toString() {
        throw new UnsupportedOperationException();
    }
}