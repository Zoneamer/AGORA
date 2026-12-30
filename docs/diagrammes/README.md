# Diagrammes de classes AGORA-ÉNERGIE

Les diagrammes sont écrits en PlantUML et reflètent les classes de production de `src/main/java`.
Les classes de test ne sont pas représentées. Les relations en pointillés indiquent principalement
une dépendance ou l'implémentation d'une interface ; les losanges noirs signalent une composition
explicitement possédée par son conteneur.

## Index

| Fichier | Périmètre |
| --- | --- |
| `00-vue-generale.puml` | Classes pivot et dépendances entre sous-systèmes |
| `01-membres-contrats.puml` | Membres, comptes, contrats, offres et tarification |
| `02-equipements.puml` | Hiérarchie des équipements et capacités |
| `03-marche.puml` | Carnet d'ordres, appariements, stratégies et transactions |
| `04-reseau.puml` | Zones, lignes, chemins, météo et réseau externe |
| `05-simulation.puml` | Orchestration, horloge, résultats, alertes et indicateurs |
| `06-interfaces.puml` | Point d'entrée, CLI et interface graphique JavaFX |
| `07-exceptions.puml` | Hiérarchie des exceptions métier |

## Rendu

Avec PlantUML installé, depuis ce répertoire, générer des images PNG avec :

```text
plantuml -tpng *.puml
```

Pour ne produire qu'un diagramme, remplacer `*.puml` par son nom de fichier. Les sources `.puml`
restent les artefacts de référence et peuvent être prévisualisées dans un IDE doté du support PlantUML.