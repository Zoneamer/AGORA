package fr.ensta.agora.commun;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

/**
 * Somme d'argent ou prix unitaire (€/kWh), immuable.
 * Enveloppe un BigDecimal pour éviter les erreurs d'arrondi du double.
 * Toutes les opérations renvoient un NOUVEAU Montant.
 */
public final class Montant implements Comparable<Montant> {

    /** Nombre de décimales conservées en interne. */
    private static final int DECIMALES = 4;

    /** Valeur en euros, toujours arrondie à DECIMALES chiffres. */
    private final BigDecimal valeur;

    /**
     * Crée un montant à partir d'un BigDecimal.
     * La valeur est arrondie en interne à 4 décimales (HALF_EVEN) pour garder
     * de la précision sur les prix au kWh (ex. 0,12 € × 3,5 kWh).
     *
     * @param valeur la valeur numérique, non nulle
     */
    public Montant(BigDecimal valeur) {
        if (valeur == null) {
            throw new IllegalArgumentException("La valeur du montant est obligatoire");
        }
        // Toujours 4 décimales : deux montants égaux ont donc aussi la même échelle (utile pour equals)
        this.valeur = valeur.setScale(DECIMALES, RoundingMode.HALF_EVEN);
    }

    /**
     * Fabrique pratique : crée un Montant depuis un double (ex. Montant.de(0.12)).
     * Passe par BigDecimal.valueOf pour éviter les imprécisions binaires.
     *
     * @param valeur la valeur en euros
     * @return le montant correspondant
     */
    public static Montant de(double valeur) {
        return new Montant(BigDecimal.valueOf(valeur));
    }

    /**
     * Fabrique pratique : montant égal à 0.
     *
     * @return un montant nul
     */
    public static Montant zero() {
        return new Montant(BigDecimal.ZERO);
    }

    /**
     * Additionne deux montants.
     *
     * @param autre le montant à ajouter
     * @return this + autre
     */
    public Montant ajouter(Montant autre) {
        return new Montant(valeur.add(autre.valeur));
    }

    /**
     * Soustrait un montant (peut donner un résultat négatif : c'est le Compte
     * qui décide si un solde négatif est acceptable, pas Montant).
     *
     * @param autre le montant à retirer
     * @return this - autre
     */
    public Montant soustraire(Montant autre) {
        return new Montant(valeur.subtract(autre.valeur));
    }

    /**
     * Multiplie par un facteur : sert à calculer prix unitaire × quantité en kWh.
     *
     * @param facteur le multiplicateur (ex. une quantité en kWh)
     * @return this × facteur
     */
    public Montant multiplier(double facteur) {
        // Le produit est calculé exactement, puis arrondi une seule fois par le constructeur
        return new Montant(valeur.multiply(BigDecimal.valueOf(facteur)));
    }

    /**
     * Opposé du montant (utile pour passer d'un débit à un crédit).
     *
     * @return -this
     */
    public Montant oppose() {
        return new Montant(valeur.negate());
    }

    /**
     * @return true si le montant est strictement inférieur à 0
     */
    public boolean estNegatif() {
        return valeur.signum() < 0;
    }

    /**
     * @return true si le montant vaut exactement 0
     */
    public boolean estNul() {
        return valeur.signum() == 0;
    }

    /**
     * Accès à la valeur brute pour l'affichage ou les calculs externes.
     *
     * @return la valeur en BigDecimal
     */
    public BigDecimal valeur() {
        return valeur;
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
        return valeur.compareTo(autre.valeur);
    }

    /** Égalité par valeur (deux Montant de même valeur sont égaux). */
    @Override
    public boolean equals(Object o) {
        return o instanceof Montant autre && valeur.equals(autre.valeur);
    }

    /** Cohérent avec equals. */
    @Override
    public int hashCode() {
        return valeur.hashCode();
    }

    /** Affichage en euros avec 2 décimales (ex. "0,14 €"). */
    @Override
    public String toString() {
        // Arrondir avant d'afficher évite « -0,00 € » pour un montant négatif inférieur au centime
        return String.format(Locale.FRANCE, "%.2f €", valeur.setScale(2, RoundingMode.HALF_UP));
    }
}