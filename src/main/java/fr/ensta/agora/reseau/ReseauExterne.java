package fr.ensta.agora.reseau;

import fr.ensta.agora.commun.Contrepartie;
import fr.ensta.agora.commun.Montant;

/**
 * Le réseau EDF, hors de la communauté. Contrepartie spéciale à capacité illimitée : elle couvre
 * automatiquement tout déficit que la communauté ne peut pas combler (c'est ce qui donne une fin
 * à l'algorithme de répartition). Ce n'est pas un nœud du graphe : aucune perte de ligne n'est
 * modélisée entre EDF et la communauté.
 * Elle ne fixe aucun prix : le membre paie son prixAchat de contrat et EDF est crédité du même
 * montant (voir AgoraEnergie.facturer). Elle garde seulement le cumul de ce qu'elle a encaissé.
 */
public class ReseauExterne implements Contrepartie {

    private String id;
    private Montant encaisse;

    /**
     * @param id identifiant (ex. "EDF")
     * @throws IllegalArgumentException si id est vide
     */
    public ReseauExterne(String id) {
        // TODO : stocker id ; encaisse = Montant.zero()
    }

    /**
     * EDF peut toujours fournir : capacité illimitée.
     *
     * @param kwh énergie demandée
     * @return toujours true
     */
    public boolean peutFournir(double kwh) {
        throw new UnsupportedOperationException();
    }

    /** @return l'identifiant d'EDF */
    @Override
    public String identifiant() {
        throw new UnsupportedOperationException();
    }

    /** Ajoute le montant à ce qu'EDF a encaissé (un membre lui a payé de l'énergie). */
    @Override
    public void crediter(Montant montant) {
        // TODO
    }

    /** Retire le montant de ce qu'EDF a encaissé (EDF paierait de l'énergie reprise). Ne refuse jamais. */
    @Override
    public void debiter(Montant montant) {
        // TODO
    }

    /** @return le cumul d'argent encaissé par EDF (pour les indicateurs) */
    public Montant encaisse() {
        throw new UnsupportedOperationException();
    }
}