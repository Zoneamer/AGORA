package fr.ensta.agora.equipement;

import fr.ensta.agora.commun.Montant;
import fr.ensta.agora.reseau.ConditionsEnvironnementales;

import java.time.Duration;
import java.time.Instant;

/**
 * Appareil qui fonctionne par cycles et dont le début peut être décalé
 * (chauffe-eau, lave-linge). Un cycle dure dureeCycle à partir de debutProgramme.
 * Le membre (ou Agora) peut le reprogrammer pour consommer quand l'énergie est abondante
 * ou moins chère, avant de devoir acheter.
 * Abstraite : seuls ChauffeEau et LaveLinge existent réellement.
 */
public abstract class ApplianceProgrammable extends EquipementConsommateur implements Pilotable {

    private boolean actif;
    private Instant debutProgramme;
    private Duration dureeCycle;

    /**
     * @param id                identifiant unique
     * @param puissanceNominale puissance pendant le cycle, en kW
     * @param dureeCycle        durée d'un cycle complet, strictement positive
     * @throws IllegalArgumentException si dureeCycle est nulle ou négative
     */
    protected ApplianceProgrammable(String id, double puissanceNominale, Duration dureeCycle) {
        super(id, puissanceNominale);
        // TODO : valider puis stocker ; actif = true ; debutProgramme = null (rien de prévu)
    }

    /**
     * Calcule la part du cycle qui tombe dans le pas [conditions.instant(), + duree[,
     * puis la multiplie par la puissance. Vaut 0 si l'appareil est désactivé ou hors cycle.
     */
    @Override
    public double consommerEnergie(ConditionsEnvironnementales conditions, Duration duree) {
        throw new UnsupportedOperationException();
    }

    /** Même calcul que consommerEnergie, mais sans tenir compte de actif (ce qu'il voudrait consommer). */
    @Override
    public double besoinEnergie(ConditionsEnvironnementales conditions, Duration duree) {
        throw new UnsupportedOperationException();
    }

    /**
     * Décale le cycle en fonction du prix : si le prix d'achat courant dépasse le seuil,
     * le début du cycle est repoussé (au plus de decalageMax), sinon rien ne change.
     *
     * @param prixActuel  prix d'achat à cet instant (€/kWh)
     * @param prixSeuil   prix au-delà duquel on préfère attendre
     * @param decalageMax décalage maximal autorisé
     * @return true si le cycle a été décalé
     */
    public boolean reprogrammerSelonPrix(Montant prixActuel, Montant prixSeuil, Duration decalageMax) {
        throw new UnsupportedOperationException();
    }

    /**
     * Teste si un cycle est en cours pendant tout ou partie d'un pas.
     *
     * @param debutPas début du pas
     * @param duree    durée du pas
     * @return true si [debutProgramme, debutProgramme + dureeCycle[ chevauche le pas
     */
    protected boolean enCycle(Instant debutPas, Duration duree) {
        throw new UnsupportedOperationException();
    }

    @Override
    public void activer() {
        // TODO : actif = true
    }

    @Override
    public void desactiver() {
        // TODO : actif = false
    }

    @Override
    public boolean estActif() {
        throw new UnsupportedOperationException();
    }

    @Override
    public void reprogrammer(Instant nouveauDebut) {
        // TODO : debutProgramme = nouveauDebut
    }

    /** @return la durée d'un cycle complet */
    public Duration dureeCycle() {
        throw new UnsupportedOperationException();
    }

    /** @return le début du cycle programmé, ou null si rien n'est prévu */
    public Instant debutProgramme() {
        throw new UnsupportedOperationException();
    }
}