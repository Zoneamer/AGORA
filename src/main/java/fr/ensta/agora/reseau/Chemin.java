package fr.ensta.agora.reseau;

import fr.ensta.agora.exception.CapaciteReseauDepasseeException;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Suite de lignes entre une zone de départ et une zone d'arrivée. C'est la traduction de
 * votre schéma x → y → z : les pertes de chaque ligne se cumulent.
 * Les lignes sont stockées dans l'ordre de parcours. Un chemin vide (aucune ligne) désigne
 * un échange dans une même zone : taux de perte nul.
 * Créé par ReseauElectrique.cheminEntre ; porté par les Transaction pour tracer le trajet.
 */
public class Chemin {

    private final ZoneReseau depart;
    private final ZoneReseau arrivee;
    private final List<LigneElectrique> lignes;

    /**
     * @param depart  zone où l'énergie est injectée
     * @param arrivee zone où elle est livrée
     * @param lignes  lignes traversées, dans l'ordre (vide si depart == arrivee)
     * @throws IllegalArgumentException si un paramètre est null ou si les lignes ne forment pas
     *         une suite continue de depart à arrivee
     */
    public Chemin(ZoneReseau depart, ZoneReseau arrivee, List<LigneElectrique> lignes) {
        if (depart == null || arrivee == null || lignes == null) {
            throw new IllegalArgumentException("Les zones de départ et d'arrivée et les lignes sont obligatoires.");
        }
        List<LigneElectrique> copie = new ArrayList<>(lignes);
        ZoneReseau courante = depart;
        for (LigneElectrique ligne : copie) {
            if (ligne == null || (ligne.zoneA() != courante && ligne.zoneB() != courante)) {
                throw new IllegalArgumentException("Les lignes ne forment pas un chemin continu.");
            }
            courante = ligne.autreExtremite(courante);
        }
        if (courante != arrivee) {
            throw new IllegalArgumentException("Les lignes ne relient pas le départ à l'arrivée.");
        }
        this.depart = depart;
        this.arrivee = arrivee;
        this.lignes = List.copyOf(copie);
    }

    /**
     * Part d'énergie perdue sur l'ensemble du chemin : 1 - Π(1 - tauxPerte de chaque ligne).
     * Exemple : deux lignes à 5 % donnent 9,75 %.
     *
     * @return un taux entre 0 et 1 (0 pour un chemin vide)
     */
    public double tauxPerte() {
        double energieRestante = 1.0;
        for (LigneElectrique ligne : lignes) {
            energieRestante *= 1.0 - ligne.tauxPerte();
        }
        return 1.0 - energieRestante;
    }

    /**
     * @param kwhInjectes énergie injectée au départ
     * @return l'énergie perdue en kWh
     */
    public double pertes(double kwhInjectes) {
        verifierEnergie(kwhInjectes);
        return kwhInjectes * tauxPerte();
    }

    /**
     * @param kwhInjectes énergie injectée au départ
     * @return l'énergie qui arrive : kwhInjectes × (1 - tauxPerte())
     */
    public double energieLivree(double kwhInjectes) {
        verifierEnergie(kwhInjectes);
        return kwhInjectes * (1.0 - tauxPerte());
    }

    /**
     * Calcul inverse, nécessaire parce qu'une DEMANDE est exprimée en kWh LIVRÉS.
     *
     * @param kwhLivres énergie voulue à l'arrivée
     * @return l'énergie à injecter au départ : kwhLivres / (1 - tauxPerte())
     */
    public double energieAInjecter(double kwhLivres) {
        verifierEnergie(kwhLivres);
        if (kwhLivres == 0.0) {
            return 0.0;
        }
        double energieRestante = 1.0 - tauxPerte();
        return energieRestante == 0.0 ? Double.POSITIVE_INFINITY : kwhLivres / energieRestante;
    }

    /**
     * Énergie maximale injectable au départ sans dépasser la capacité résiduelle d'une ligne.
     * La capacité résiduelle de chaque ligne est convertie en énergie d'entrée en tenant compte
     * des pertes des lignes précédentes ; la plus contraignante limite le chemin.
     *
     * @param duree durée du pas
     * @return l'énergie maximale injectable au départ, en kWh (+infini pour un chemin vide)
     */
    public double capaciteResiduelleKwh(Duration duree) {
        validerDuree(duree);
        double energieRestante = 1.0;
        double capaciteInjectable = Double.POSITIVE_INFINITY;
        for (LigneElectrique ligne : lignes) {
            if (energieRestante > 0.0) {
                capaciteInjectable = Math.min(capaciteInjectable,
                        ligne.capaciteResiduelleKwh(duree) / energieRestante);
            }
            energieRestante *= 1.0 - ligne.tauxPerte();
        }
        return capaciteInjectable;
    }

    /**
     * Test sans effet de bord sur toutes les lignes.
     *
     * @param kwhInjectes énergie injectée au départ
     * @param duree       durée du pas
     * @throws CapaciteReseauDepasseeException dès qu'une ligne ne peut pas suivre
     *         (l'exception désigne la ligne saturée)
     */
    public void verifierCapacite(double kwhInjectes, Duration duree) throws CapaciteReseauDepasseeException {
        verifierEnergie(kwhInjectes);
        validerDuree(duree);
        double flux = kwhInjectes;
        for (LigneElectrique ligne : lignes) {
            ligne.verifierCapacite(flux, duree);
            flux *= 1.0 - ligne.tauxPerte();
        }
    }

    /**
     * Fait passer un flux : vérifie d'abord TOUTES les lignes, puis l'enregistre sur chacune
     * (en tenant compte des pertes cumulées avant chaque ligne). Tout ou rien : en cas
     * d'échec, aucune ligne n'est modifiée.
     *
     * @param kwhInjectes énergie injectée au départ
     * @param duree       durée du pas
     * @throws CapaciteReseauDepasseeException si une ligne est saturée
     */
    public void accepter(double kwhInjectes, Duration duree) throws CapaciteReseauDepasseeException {
        verifierCapacite(kwhInjectes, duree);
        double flux = kwhInjectes;
        for (LigneElectrique ligne : lignes) {
            ligne.accepter(flux, duree);
            flux *= 1.0 - ligne.tauxPerte();
        }
    }

    /** @return la zone de départ */
    public ZoneReseau depart() {
        return depart;
    }

    /** @return la zone d'arrivée */
    public ZoneReseau arrivee() {
        return arrivee;
    }

    /** @return une vue non modifiable des lignes, dans l'ordre */
    public List<LigneElectrique> lignes() {
        return Collections.unmodifiableList(lignes);
    }

    /** @return true si le chemin ne contient aucune ligne (départ == arrivée) */
    public boolean estVide() {
        return lignes.isEmpty();
    }

    private static void verifierEnergie(double kwh) {
        if (!Double.isFinite(kwh) || kwh < 0.0) {
            throw new IllegalArgumentException("L'énergie doit être finie et positive ou nulle.");
        }
    }

    private static void validerDuree(Duration duree) {
        if (duree == null || duree.isZero() || duree.isNegative()) {
            throw new IllegalArgumentException("La durée doit être strictement positive.");
        }
    }
}