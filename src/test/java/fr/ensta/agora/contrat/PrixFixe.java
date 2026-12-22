package fr.ensta.agora.contrat;

import fr.ensta.agora.commun.Montant;

import java.time.Instant;

/**
 * Tarification à prix fixe communautaire : les prix ne changent jamais.
 * Valeurs standard du projet : 0,12 €/kWh à la vente, 0,14 €/kWh à l'achat.
 */
public class PrixFixe implements StrategieTarification {

    private final Montant prixVente;
    private final Montant prixAchat;

    /**
     * Crée une tarification fixe.
     *
     * @param prixVente prix payé au membre par kWh vendu
     * @param prixAchat prix payé par le membre par kWh acheté
     * @throws IllegalArgumentException si prixAchat < prixVente ou si un prix est négatif
     */
    public PrixFixe(Montant prixVente, Montant prixAchat) {
        if (prixVente == null || prixAchat == null) {
            throw new IllegalArgumentException("Les deux prix sont obligatoires");
        }
        if (prixVente.estNegatif() || prixAchat.compareTo(prixVente) < 0) {
            throw new IllegalArgumentException("Il faut 0 <= prix de vente <= prix d'achat (reçu : "
                    + prixVente + " et " + prixAchat + ")");
        }
        this.prixVente = prixVente;
        this.prixAchat = prixAchat;
    }

    /**
     * Fabrique pratique pour le tarif de référence du projet.
     *
     * @return un PrixFixe à 0,12 € (vente) et 0,14 € (achat)
     */
    public static PrixFixe standard() {
        return new PrixFixe(Montant.de(0.12), Montant.de(0.14));
    }

    /** @return toujours le prix de vente fixé à la construction, quel que soit l'instant */
    @Override
    public Montant prixVente(Instant instant) {
        return prixVente;
    }

    /** @return toujours le prix d'achat fixé à la construction, quel que soit l'instant */
    @Override
    public Montant prixAchat(Instant instant) {
        return prixAchat;
    }
}