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

    private final String id;
    private Montant encaisse;

    /**
     * @param id identifiant (ex. "EDF")
     * @throws IllegalArgumentException si id est vide
     */
    public ReseauExterne(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("L'identifiant du réseau externe est obligatoire.");
        }
        this.id = id;
        this.encaisse = Montant.zero();
    }

    /**
     * EDF peut toujours fournir : capacité illimitée.
     *
     * @param kwh énergie demandée
     * @return toujours true
     */
    public boolean peutFournir(double kwh) {
        return true;
    }

    /** @return l'identifiant d'EDF */
    @Override
    public String identifiant() {
        return id;
    }

    /** Ajoute le montant à ce qu'EDF a encaissé (un membre lui a payé de l'énergie). */
    @Override
    public void crediter(Montant montant) {
        if (montant == null) {
            throw new IllegalArgumentException("Le montant ne peut pas être null.");
        }
        encaisse = encaisse.ajouter(montant);
    }

    /** Retire le montant de ce qu'EDF a encaissé (EDF paierait de l'énergie reprise). Ne refuse jamais. */
    @Override
    public void debiter(Montant montant) {
        if (montant == null) {
            throw new IllegalArgumentException("Le montant ne peut pas être null.");
        }
        encaisse = encaisse.soustraire(montant);
    }

    /** @return le cumul d'argent encaissé par EDF (pour les indicateurs) */
    public Montant encaisse() {
        return encaisse;
    }
}
