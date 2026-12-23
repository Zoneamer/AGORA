package fr.ensta.agora.equipement;

import fr.ensta.agora.commun.Montant;
import fr.ensta.agora.reseau.ConditionsEnvironnementales;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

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
    private Instant debutProgrammeInitial;
    private Duration decalageMaxProgramme;
    private Duration dureeCycle;

    /**
     * @param id                identifiant unique
     * @param puissanceNominale puissance pendant le cycle, en kW
     * @param dureeCycle        durée d'un cycle complet, strictement positive
     * @throws IllegalArgumentException si dureeCycle est nulle ou négative
     */
    protected ApplianceProgrammable(String id, double puissanceNominale, Duration dureeCycle) {
        super(id, puissanceNominale);
        Objects.requireNonNull(dureeCycle, "La durée du cycle ne peut pas être null.");
        if (dureeCycle.isZero() || dureeCycle.isNegative()) {
            throw new IllegalArgumentException("La durée du cycle doit être strictement positive.");
        }
        this.dureeCycle = dureeCycle;
        this.actif = true;
        this.debutProgramme = null;
        this.debutProgrammeInitial = null;
        this.decalageMaxProgramme = null;
    }

    /**
     * Calcule la part du cycle qui tombe dans le pas [conditions.instant(), + duree[,
     * puis la multiplie par la puissance. Vaut 0 si l'appareil est désactivé ou hors cycle.
     */
    @Override
    public double consommerEnergie(ConditionsEnvironnementales conditions, Duration duree) {
        Objects.requireNonNull(conditions, "Les conditions ne peuvent pas être null.");
        if (!actif) {
            enHeures(duree);
            return 0.0;
        }
        return energieDansLePas(conditions.instant(), duree);
    }

    /** Même calcul que consommerEnergie, mais sans tenir compte de actif (ce qu'il voudrait consommer). */
    @Override
    public double besoinEnergie(ConditionsEnvironnementales conditions, Duration duree) {
        Objects.requireNonNull(conditions, "Les conditions ne peuvent pas être null.");
        return energieDansLePas(conditions.instant(), duree);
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
        Objects.requireNonNull(prixActuel, "Le prix actuel ne peut pas être null.");
        Objects.requireNonNull(prixSeuil, "Le seuil de prix ne peut pas être null.");
        Objects.requireNonNull(decalageMax, "Le décalage ne peut pas être null.");
        if (decalageMax.isNegative()) {
            throw new IllegalArgumentException("Le décalage maximal ne peut pas être négatif.");
        }
        if (debutProgramme == null || decalageMax.isZero() || prixActuel.compareTo(prixSeuil) <= 0) {
            return false;
        }
        if (decalageMaxProgramme == null) {
            debutProgrammeInitial = debutProgramme;
            decalageMaxProgramme = decalageMax;
        }
        Instant limite = debutProgrammeInitial.plus(decalageMaxProgramme);
        if (!debutProgramme.isBefore(limite)) {
            return false;
        }
        Instant nouveauDebut = debutProgramme.plus(decalageMax);
        debutProgramme = nouveauDebut.isAfter(limite) ? limite : nouveauDebut;
        return true;
    }

    /**
     * Teste si un cycle est en cours pendant tout ou partie d'un pas.
     *
     * @param debutPas début du pas
     * @param duree    durée du pas
     * @return true si [debutProgramme, debutProgramme + dureeCycle[ chevauche le pas
     */
    protected boolean enCycle(Instant debutPas, Duration duree) {
        Objects.requireNonNull(debutPas, "Le début du pas ne peut pas être null.");
        enHeures(duree);
        if (debutProgramme == null || duree.isZero()) {
            return false;
        }
        Instant finPas = debutPas.plus(duree);
        Instant finCycle = debutProgramme.plus(dureeCycle);
        return debutProgramme.isBefore(finPas) && finCycle.isAfter(debutPas);
    }

    @Override
    public void activer() {
        actif = true;
    }

    @Override
    public void desactiver() {
        actif = false;
    }

    @Override
    public boolean estActif() {
        return actif;
    }

    @Override
    public void reprogrammer(Instant nouveauDebut) {
        if (nouveauDebut == null) {
            throw new IllegalArgumentException("Le début du programme ne peut pas être null.");
        }
        debutProgramme = nouveauDebut;
        debutProgrammeInitial = nouveauDebut;
        decalageMaxProgramme = null;
    }

    /** @return la durée d'un cycle complet */
    public Duration dureeCycle() {
        return dureeCycle;
    }

    /** @return le début du cycle programmé, ou null si rien n'est prévu */
    public Instant debutProgramme() {
        return debutProgramme;
    }

    protected final void effacerProgramme() {
        debutProgramme = null;
        debutProgrammeInitial = null;
        decalageMaxProgramme = null;
    }

    private double energieDansLePas(Instant debutPas, Duration duree) {
        Objects.requireNonNull(debutPas, "Le début du pas ne peut pas être null.");
        if (!enCycle(debutPas, duree)) {
            return 0.0;
        }
        Instant debutEffectif = debutPas.isAfter(debutProgramme) ? debutPas : debutProgramme;
        Instant finPas = debutPas.plus(duree);
        Instant finCycle = debutProgramme.plus(dureeCycle);
        Instant finEffective = finPas.isBefore(finCycle) ? finPas : finCycle;
        return puissanceNominale() * enHeures(Duration.between(debutEffectif, finEffective));
    }
}
