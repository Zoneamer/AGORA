package fr.ensta.agora.reseau;

import java.time.Instant;

/**
 * Source de la météo de chaque zone. La simulation ignore d'où vient la donnée
 * (formules, fichier CSV, service en ligne) : on change d'implémentation sans toucher au reste.
 */
public interface FournisseurMeteo {

    /**
     * @param zone    la zone concernée (la météo est locale)
     * @param instant début du pas, en UTC
     * @return les conditions de cette zone à cet instant, jamais null
     */
    ConditionsEnvironnementales conditionsPour(ZoneReseau zone, Instant instant);
}