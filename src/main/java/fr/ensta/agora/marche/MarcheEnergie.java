package fr.ensta.agora.marche;

import fr.ensta.agora.commun.TypeOrdre;
import fr.ensta.agora.exception.OffreInvalideException;
import fr.ensta.agora.reseau.ReseauElectrique;
import fr.ensta.agora.reseau.ZoneReseau;

import java.util.ArrayList;
import java.util.List;

/**
 * Le carnet d'ordres tenu par Agora pour un pas de temps. Il range les offres et les demandes,
 * puis délègue à une StrategieRepartition le choix des couples.
 * Il ne connaît ni les prix des contrats ni la facturation : il produit des Transaction PROPOSEE,
 * qu'AgoraEnergie vérifie, exécute et facture. Les ordres n'ont de sens que pour un pas : le carnet
 * est vidé en fin de pas (viderCarnet).
 * Les quantités restantes sont lues directement sur les Ordre.
 */
public class MarcheEnergie {

    private StrategieRepartition strategie;
    // Deux listes séparées : le filtrage par sens est immédiat. L'ordre d'insertion est conservé,
    // ce qui donne aux stratégies un « ordre d'arrivée » fiable (ex. Proportionnelle).
    private final List<Ordre> offres;
    private final List<Ordre> demandes;

    /**
     * Crée un carnet vide.
     *
     * @param strategie règle de répartition à utiliser (ex. new ProximiteMinPertes())
     * @throws IllegalArgumentException si strategie est null
     */
    public MarcheEnergie(StrategieRepartition strategie) {
        verifierStrategie(strategie);
        this.strategie = strategie;
        this.offres = new ArrayList<>();
        this.demandes = new ArrayList<>();
    }

    /**
     * Ajoute un ordre au carnet (dans offres ou demandes selon son type).
     *
     * @param ordre l'ordre à publier
     * @throws OffreInvalideException si l'ordre est null, déjà soldé, ou si son identifiant
     *         est déjà dans le carnet
     */
    public void publier(Ordre ordre) throws OffreInvalideException {
        if (ordre == null) {
            throw new OffreInvalideException("Aucun ordre à publier");
        }
        // Un ordre sans quantité restante n'a rien à apparier : le refuser évite d'encombrer le carnet
        if (ordre.estSolde()) {
            throw new OffreInvalideException("L'ordre " + ordre.id() + " est déjà soldé");
        }
        if (contientId(ordre.id())) {
            throw new OffreInvalideException("Un ordre d'identifiant " + ordre.id() + " est déjà dans le carnet");
        }
        listeDuType(ordre.type()).add(ordre);
    }

    /**
     * Retire un ordre du carnet avant qu'il soit apparié.
     *
     * @param idOrdre identifiant de l'ordre
     * @return true si un ordre a été retiré, false si l'identifiant est inconnu
     */
    public boolean annulerOrdre(String idOrdre) {
        if (idOrdre == null) {
            return false;
        }
        // Les identifiants sont uniques : l'ordre est soit dans les offres, soit dans les demandes
        boolean retire = offres.removeIf(o -> o.id().equals(idOrdre));
        if (!retire) {
            retire = demandes.removeIf(o -> o.id().equals(idOrdre));
        }
        return retire;
    }

    /**
     * NIVEAU 1 : apparie, dans une seule zone, les offres et les demandes de ses membres.
     * Sélectionne dans le carnet les ordres dont ordre.zone() est cette zone, puis appelle
     * la stratégie (avec reseau = null, puisque aucune ligne n'est traversée).
     * Ne vérifie pas la capacité : c'est le rôle d'AgoraEnergie.
     *
     * @param zone la zone à équilibrer
     * @return les transactions PROPOSEE créées (peut être vide)
     * @throws IllegalArgumentException si zone est null
     */
    public List<Transaction> apparier(ZoneReseau zone) {
        if (zone == null) {
            throw new IllegalArgumentException("La zone à équilibrer est obligatoire");
        }
        List<Ordre> offresZone = ordresNonSoldes(TypeOrdre.OFFRE, zone);
        List<Ordre> demandesZone = ordresNonSoldes(TypeOrdre.DEMANDE, zone);
        // Sans vendeur ou sans acheteur dans la zone, il n'y a rien à apparier : on n'appelle pas la stratégie
        if (offresZone.isEmpty() || demandesZone.isEmpty()) {
            return new ArrayList<>();
        }
        // reseau = null : à l'intérieur d'une zone, les pertes viennent de la zone, pas d'une ligne
        return strategie.repartir(offresZone, demandesZone, null);
    }

    /**
     * NIVEAU 2 : apparie les ordres restants de TOUTES les zones, en passant par les lignes.
     * À appeler après apparier(zone) pour chaque zone. Le reseau sert à trouver les chemins
     * et leurs pertes.
     *
     * @param reseau le graphe des zones et des lignes
     * @return les transactions PROPOSEE créées (peut être vide)
     * @throws IllegalArgumentException si reseau est null
     */
    public List<Transaction> apparierInterZones(ReseauElectrique reseau) {
        if (reseau == null) {
            throw new IllegalArgumentException("Le réseau est obligatoire pour apparier entre zones");
        }
        // zone = null : on prend les ordres de toutes les zones (seuls les non soldés, donc les restes du niveau 1)
        List<Ordre> toutesOffres = ordresNonSoldes(TypeOrdre.OFFRE, null);
        List<Ordre> toutesDemandes = ordresNonSoldes(TypeOrdre.DEMANDE, null);
        if (toutesOffres.isEmpty() || toutesDemandes.isEmpty()) {
            return new ArrayList<>();
        }
        return strategie.repartir(toutesOffres, toutesDemandes, reseau);
    }

    /**
     * @return une vue non modifiable de tous les ordres du carnet (offres puis demandes),
     *         soldés ou non, pour l'affichage et les tests
     */
    public List<Ordre> carnet() {
        List<Ordre> tous = new ArrayList<>(offres);
        tous.addAll(demandes);
        // Copie immuable : l'appelant ne peut pas modifier le carnet de l'extérieur
        return List.copyOf(tous);
    }

    /**
     * Pour le NIVEAU 3 d'Agora : ce qu'il reste après les deux niveaux d'appariement.
     *
     * @return les offres dont quantiteRestante > 0 (à racheter par Agora)
     */
    public List<Ordre> offresRestantes() {
        return ordresNonSoldes(TypeOrdre.OFFRE, null);
    }

    /**
     * Pour le NIVEAU 3 d'Agora.
     *
     * @return les demandes dont quantiteRestante > 0 (à servir par EDF)
     */
    public List<Ordre> demandesRestantes() {
        return ordresNonSoldes(TypeOrdre.DEMANDE, null);
    }

    /**
     * Vide le carnet en fin de pas : tous les ordres sont supprimés,
     * qu'ils soient soldés ou non.
     */
    public void viderCarnet() {
        offres.clear();
        demandes.clear();
    }

    /**
     * Remplace l'algorithme de répartition (ex. passer de Proportionnelle à Equitable en
     * cours de simulation).
     *
     * @param strategie la nouvelle stratégie
     * @throws IllegalArgumentException si strategie est null
     */
    public void changerStrategie(StrategieRepartition strategie) {
        verifierStrategie(strategie);
        this.strategie = strategie;
    }

    /**
     * @return la stratégie actuellement utilisée
     */
    public StrategieRepartition strategie() {
        return strategie;
    }

    /**
     * Sélectionne dans le carnet les ordres non soldés d'un type donné et, si zone n'est pas null,
     * d'une zone donnée. Méthode interne partagée par apparier et apparierInterZones.
     *
     * @param type OFFRE ou DEMANDE
     * @param zone la zone voulue, ou null pour toutes les zones
     * @return la liste filtrée
     */
    private List<Ordre> ordresNonSoldes(TypeOrdre type, ZoneReseau zone) {
        // Résultat dans une NOUVELLE liste : la stratégie peut la parcourir pendant qu'elle consomme
        // les ordres, sans toucher au carnet lui-même
        List<Ordre> resultat = new ArrayList<>();
        for (Ordre ordre : listeDuType(type)) {
            // Comparaison de zones par identité : chaque zone est un objet unique du réseau
            boolean bonneZone = (zone == null) || ordre.zone() == zone;
            if (!ordre.estSolde() && bonneZone) {
                resultat.add(ordre);
            }
        }
        return resultat;
    }

    /**
     * @param type OFFRE ou DEMANDE
     * @return la liste interne correspondante (jamais exposée à l'extérieur)
     */
    private List<Ordre> listeDuType(TypeOrdre type) {
        if (type == null) {
            throw new IllegalArgumentException("Le sens de l'ordre est obligatoire");
        }
        return (type == TypeOrdre.OFFRE) ? offres : demandes;
    }

    /**
     * @param id identifiant recherché
     * @return true si un ordre (offre ou demande) porte déjà cet identifiant
     */
    private boolean contientId(String id) {
        return offres.stream().anyMatch(o -> o.id().equals(id))
                || demandes.stream().anyMatch(o -> o.id().equals(id));
    }

    /**
     * Contrôle commun au constructeur et à changerStrategie (règle DRY).
     *
     * @param strategie la stratégie à vérifier
     * @throws IllegalArgumentException si elle est null
     */
    private static void verifierStrategie(StrategieRepartition strategie) {
        if (strategie == null) {
            throw new IllegalArgumentException("La stratégie de répartition est obligatoire");
        }
    }
}