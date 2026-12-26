package fr.ensta.agora.marche;

import fr.ensta.agora.reseau.Chemin;
import fr.ensta.agora.reseau.ReseauElectrique;
import fr.ensta.agora.reseau.ZoneReseau;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Outils communs aux stratégies de répartition (règle DRY) : trouver le lien entre deux ordres et
 * transférer de l'énergie de l'un à l'autre en respectant la convention de pertes.
 * Une OFFRE est en kWh injectés, une DEMANDE en kWh livrés.
 */
final class Appariements {

    private Appariements() {
    }

    /** Lien physique entre l'offre et la demande : taux de perte et chemin (null dans une même zone). */
    record Liaison(double tauxPerte, Chemin chemin) {
    }

    /**
     * @return le lien entre les deux ordres, ou vide s'ils ne peuvent pas s'échanger (même membre, zone
     *         inconnue, zones non reliées, prix limites incompatibles)
     */
    static Optional<Liaison> liaison(Ordre offre, Ordre demande, ReseauElectrique reseau) {
        if (offre.membre() == demande.membre()) {
            return Optional.empty();
        }
        if (demande.prixLimite().compareTo(offre.prixLimite()) < 0) {
            return Optional.empty();
        }
        ZoneReseau depart = offre.zone();
        ZoneReseau arrivee = demande.zone();
        if (depart == null || arrivee == null) {
            return Optional.empty();
        }
        if (depart == arrivee) {
            return Optional.of(new Liaison(depart.tauxPerteLocal(), null));
        }
        if (reseau == null) {
            return Optional.empty();
        }
        return reseau.cheminEntre(depart, arrivee)
                .filter(chemin -> chemin.tauxPerte() < 1.0)
                .map(chemin -> new Liaison(chemin.tauxPerte(), chemin));
    }

    /**
     * Transfère de l'énergie de l'offre vers la demande, dans la limite de cibleLivreeKwh,
     * de ce que la demande attend encore et de ce que l'offre peut encore injecter.
     * Consomme les deux ordres et crée la Transaction PROPOSEE.
     *
     * @return la transaction, ou null si la quantité transférable est négligeable
     */
    static Transaction transferer(Ordre offre, Ordre demande, double cibleLivreeKwh, Liaison liaison, Instant instant) {
        double energieRestante = 1.0 - liaison.tauxPerte();
        double besoinLivre = Math.min(demande.quantiteRestanteKwh(), cibleLivreeKwh);
        double injecte = Math.min(offre.quantiteRestanteKwh(), besoinLivre / energieRestante);
        double livre = Math.min(injecte * energieRestante, demande.quantiteRestanteKwh());
        if (injecte <= Ordre.TOLERANCE_KWH || livre <= Ordre.TOLERANCE_KWH) {
            return null;
        }
        offre.consommer(injecte);
        demande.consommer(livre);
        return new Transaction(offre.membre(), demande.membre(), offre, demande, injecte, livre,
                liaison.chemin(), instant);
    }

    /**
     * Énergie que les offres peuvent livrer aux demandes : chaque offre, diminuée de sa perte moyenne vers
     * les demandes avec lesquelles elle peut s'échanger. Sert à calculer les parts des stratégies de partage.
     */
    static double offreLivrable(List<Ordre> offres, List<Ordre> demandes, ReseauElectrique reseau) {
        double total = 0.0;
        for (Ordre offre : offres) {
            double sommeTaux = 0.0;
            int nb = 0;
            for (Ordre demande : demandes) {
                Optional<Liaison> liaison = liaison(offre, demande, reseau);
                if (liaison.isPresent()) {
                    sommeTaux += liaison.get().tauxPerte();
                    nb++;
                }
            }
            if (nb > 0) {
                total += offre.quantiteRestanteKwh() * (1.0 - sommeTaux / nb);
            }
        }
        return total;
    }

    /**
     * Sert une demande jusqu'à cibleLivreeKwh en prélevant sur les offres compatibles, dans l'ordre de la liste.
     * Les transactions créées sont ajoutées à resultat.
     */
    static void servir(Ordre demande, double cibleLivreeKwh, List<Ordre> offres, ReseauElectrique reseau,
                       List<Transaction> resultat) {
        double aServir = cibleLivreeKwh;
        for (Ordre offre : offres) {
            if (aServir <= Ordre.TOLERANCE_KWH) {
                return;
            }
            if (offre.estSolde()) {
                continue;
            }
            Optional<Liaison> liaison = liaison(offre, demande, reseau);
            if (liaison.isEmpty()) {
                continue;
            }
            Transaction transaction = transferer(offre, demande, aServir, liaison.get(), offre.instant());
            if (transaction != null) {
                resultat.add(transaction);
                aServir -= transaction.quantiteLivree();
            }
        }
    }
}
