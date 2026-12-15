package fr.ensta.agora.contrat;

import fr.ensta.agora.commun.Montant;

import java.time.Instant;

/**
 * Tarification à prix fixe communautaire : les prix ne changent jamais.
 * Valeurs standard du projet : 0,12 €/kWh à la vente, 0,14 €/kWh à l'achat.
 */
public class PrixFixe implements StrategieTarification {

    private Montant prixVente;
    private Montant prixAchat;

    /**
     * Crée une tarification fixe.
     *
     * @param prixVente prix payé au membre par kWh vendu
     * @param prixAchat prix payé par le membre par kWh acheté
     * @throws IllegalArgumentException si prixAchat < prixVente ou si un prix est négatif
     */
    public PrixFixe(Montant prixVente, Montant prixAchat) {
        // TODO : valider puis stocker
    }

    /**
     * Fabrique pratique pour le tarif de référence du projet.
     *
     * @return un PrixFixe à 0,12 € (vente) et 0,14 € (achat)
     */
    public static PrixFixe standard() {
        throw new UnsupportedOperationException();
    }

    /** @return toujours le prix de vente fixé à la construction, quel que soit l'instant */
    @Override
    public Montant prixVente(Instant instant) {
        throw new UnsupportedOperationException();
    }

    /** @return toujours le prix d'achat fixé à la construction, quel que soit l'instant */
    @Override
    public Montant prixAchat(Instant instant) {
        throw new UnsupportedOperationException();
    }
}