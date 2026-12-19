package fr.ensta.agora.membre;

import static org.junit.jupiter.api.Assertions.fail;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests de MembreCommunaute (via un ProsommateurResidentiel, la classe est abstraite) :
 * bilan net, arbitrage des stockages, historique, offres manuelles, rattachements, Contrepartie.
 * Utiliser des équipements factices (classes de test) dont le bilan est fixé à l'avance.
 */
class MembreCommunauteTest {

    @BeforeEach
    void preparer() {
        // TODO : créer un membre, des équipements factices (+4 kWh, -1 kWh) et une batterie factice
        //        dont arbitrer() est observable. Créer des ConditionsEnvironnementales de test.
    }

    // ----- Bilan net -----

    /** GIVEN équipements +4 et -1 kWh, WHEN bilanNet, THEN +3 kWh (somme algébrique, sans instanceof). */
    @Test
    void bilanNetEstLaSommeDesBilans() { fail("À implémenter"); }

    /** GIVEN aucun équipement, WHEN bilanNet, THEN 0. */
    @Test
    void bilanNetSansEquipementEstNul() { fail("À implémenter"); }

    /** GIVEN autres équipements = +3 kWh et une batterie, WHEN bilanNet, THEN le stockage a été appelé via arbitrer(+3, ...) et le résultat est le résidu renvoyé par la batterie. */
    @Test
    void lesStockagesArbitrentApresLesAutresEquipements() { fail("À implémenter"); }

    /** GIVEN bilanNet, THEN un relevé de production et de consommation est ajouté à l'Historique. */
    @Test
    void bilanNetEcritDansLHistorique() { fail("À implémenter"); }

    /** GIVEN bilanNet appelé deux fois dans le même pas, THEN l'état (niveau de batterie, historique) a changé deux fois : méthode non idempotente, appelée UNE fois par pas par Agora. Test de documentation du comportement. */
    @Test
    void bilanNetNEstPasIdempotent() { fail("À implémenter"); }

    /** GIVEN équipement désactivé (Pilotable), WHEN bilanNet, THEN sa contribution est nulle. */
    @Test
    void unEquipementDesactiveNeContribuePas() { fail("À implémenter"); }

    // ----- Équipements -----

    /** GIVEN ajouterEquipement(e), THEN e fait partie des équipements du membre. */
    @Test
    void ajouterEquipement() { fail("À implémenter"); }

    /** GIVEN ajouterEquipement(null), THEN exception. */
    @Test
    void ajouterEquipementNullRefuse() { fail("À implémenter"); }

    /** GIVEN le même équipement ajouté deux fois, THEN refus (ou ignoré). À décider en équipe. */
    @Test
    void ajouterLeMemeEquipementDeuxFois() { fail("À implémenter"); }

    // ----- Offres manuelles (Negociable) -----

    /** GIVEN une Offre valide, WHEN proposerOffre, THEN elle apparaît dans offresEnAttente(). */
    @Test
    void proposerOffreMetEnAttente() { fail("À implémenter"); }

    /** GIVEN une offre de vente supérieure à ce que le membre peut produire, WHEN proposerOffre, THEN OffreInvalideException. */
    @Test
    void proposerOffreIncoherenteEstRefusee() { fail("À implémenter"); }

    /** GIVEN une offre en attente, WHEN retirerOffre, THEN elle disparaît. */
    @Test
    void retirerOffre() { fail("À implémenter"); }

    /** GIVEN retirerOffre d'une offre inconnue, THEN pas de corruption de la liste (exception ou ignoré). À décider en équipe. */
    @Test
    void retirerUneOffreInconnue() { fail("À implémenter"); }

    /** GIVEN plusieurs offres en attente, WHEN viderOffresEnAttente, THEN la liste est vide. */
    @Test
    void viderOffresEnAttente() { fail("À implémenter"); }

    /** WHEN on modifie la liste renvoyée par offresEnAttente(), THEN l'état interne est protégé. */
    @Test
    void offresEnAttenteProtegees() { fail("À implémenter"); }

    // ----- Rattachements -----

    /** GIVEN definirZone(z), THEN zone() renvoie z. */
    @Test
    void definirZone() { fail("À implémenter"); }

    /** GIVEN un membre jamais rattaché, WHEN zone(), THEN null ou exception explicite. À décider en équipe. */
    @Test
    void zoneNonDefinie() { fail("À implémenter"); }

    /** GIVEN setContrat(c), THEN contrat() renvoie c. */
    @Test
    void setContrat() { fail("À implémenter"); }

    // ----- Contrepartie -----

    /** GIVEN solde 10 €, WHEN crediter(2 €), THEN le compte du membre vaut 12 € (délégation à Compte). */
    @Test
    void crediterDelegueAuCompte() { fail("À implémenter"); }

    /** GIVEN débit dépassant le découvert autorisé, WHEN debiter, THEN SoldeInsuffisantException propagée. */
    @Test
    void debiterPropageLExceptionDuCompte() { fail("À implémenter"); }

    /** WHEN identifiant(), THEN identique à l'id passé à la construction. */
    @Test
    void identifiantEstConserve() { fail("À implémenter"); }

    /** GIVEN id null ou vide, WHEN construction, THEN exception. */
    @Test
    void constructeurRefuseUnIdVide() { fail("À implémenter"); }
}