package fr.ensta.agora.commun;

/** Sens d'un ordre ou d'une offre : on vend de l'énergie ou on en achète. */
public enum TypeOrdre {
    /** Le membre a un surplus et veut vendre. */
    OFFRE,
    /** Le membre a un déficit et veut acheter. */
    DEMANDE
}