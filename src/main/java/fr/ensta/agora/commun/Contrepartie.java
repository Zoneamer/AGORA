package fr.ensta.agora.commun;

import fr.ensta.agora.exception.SoldeInsuffisantException;

/**
 * Tout acteur qui peut être vendeur ou acheteur d'une Transaction et dont
 * on peut mouvementer l'argent : un MembreCommunaute, AgoraEnergie ou ReseauExterne (EDF).
 * Cette interface permet à Transaction de traiter les trois cas de la même façon.
 */
public interface Contrepartie {

    /**
     * @return l'identifiant unique de cette contrepartie (ex. "MEMBRE-12", "AGORA", "EDF")
     */
    String identifiant();

    /**
     * Ajoute de l'argent sur le compte de la contrepartie (ex. un vendeur est payé).
     *
     * @param montant la somme à créditer, positive
     */
    void crediter(Montant montant);

    /**
     * Retire de l'argent du compte de la contrepartie (ex. un acheteur paie).
     *
     * @param montant la somme à débiter, positive
     * @throws SoldeInsuffisantException si le solde passerait sous le seuil autorisé
     */
    void debiter(Montant montant) throws SoldeInsuffisantException;
}