package fr.ensta.agora.marche;

import fr.ensta.agora.reseau.ReseauElectrique;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Privilégie les échanges qui perdent le moins d'énergie : on apparie d'abord les couples offre/demande
 * dont le chemin a les pertes les plus faibles (zones proches), puis les plus lointains, jusqu'à
 * épuisement des offres ou des demandes. Algorithme glouton : simple, mais pas toujours globalement optimal.
 */
public class ProximiteMinPertes implements StrategieRepartition {

    /** Aucun paramètre : la stratégie n'a pas d'état. */
    public ProximiteMinPertes() {
        // rien à initialiser
    }

    private record Couple(Ordre offre, Ordre demande, Appariements.Liaison liaison) {
    }

    /**
     * Construit tous les couples compatibles, les trie par pertes croissantes (puis par ordre d'arrivée
     * de l'offre), puis apparie chaque couple en transférant le maximum possible.
     */
    @Override
    public List<Transaction> repartir(List<Ordre> offres, List<Ordre> demandes, ReseauElectrique reseau) {
        List<Couple> couples = new ArrayList<>();
        for (Ordre offre : offres) {
            for (Ordre demande : demandes) {
                Optional<Appariements.Liaison> liaison = Appariements.liaison(offre, demande, reseau);
                liaison.ifPresent(l -> couples.add(new Couple(offre, demande, l)));
            }
        }
        // tri stable : à pertes égales, l'ordre d'arrivée des listes est conservé
        couples.sort(Comparator.comparingDouble((Couple c) -> c.liaison().tauxPerte())
                .thenComparing(c -> c.offre().instant()));

        List<Transaction> transactions = new ArrayList<>();
        for (Couple couple : couples) {
            if (couple.offre().estSolde() || couple.demande().estSolde()) {
                continue;
            }
            Transaction transaction = Appariements.transferer(couple.offre(), couple.demande(),
                    couple.demande().quantiteRestanteKwh(), couple.liaison(), couple.offre().instant());
            if (transaction != null) {
                transactions.add(transaction);
            }
        }
        return transactions;
    }

    /** @return "Proximité / min pertes" */
    @Override
    public String nom() {
        return "Proximité / min pertes";
    }
}
