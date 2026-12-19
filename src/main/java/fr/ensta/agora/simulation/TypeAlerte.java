package fr.ensta.agora.simulation;

/** Catégories d'alertes que la simulation peut signaler à l'interface. */
public enum TypeAlerte {
    /** Un transformateur ou une ligne est saturé : une transaction a été rejetée (REJETEE_RESEAU). */
    SURCHARGE,
    /** Un équipement est en panne ou délivre une valeur incohérente. Réservé : rien ne la déclenche encore. */
    PANNE_EQUIPEMENT,
    /** Un membre a été écarté du pas car son contrat est expiré ou absent. */
    CONTRAT_DEFAUT
}