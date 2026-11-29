# SmartDesk — Diagrammes UML2 v1 (FR)

Huit fichiers PlantUML indépendants, traduction de la référence v1. Destination : `docs/uml/v1/`.

## Hypothèses conservées
- Trois acteurs humains ; Gemini est un système externe.
- Six Design Patterns : Factory Method, Builder, Adapter, Facade, State et Strategy.
- Quatre états connus : OUVERT, EN_COURS, RESOLU, FERME ; réouverture depuis RESOLU. Une discussion ultérieure mentionne cinq états et sept tables sans les nommer. Cette version conserve les quatre états et six concepts persistants connus.
- Les permissions d’affectation, fermeture et réouverture, le caractère facultatif de l’analyse IA, son intégration synchrone et le chemin REST restent provisoires.
- Le diagramme de communication utilise des liens numérotés entre objets, approximation de la notation UML2 dans PlantUML.
- Le diagramme de classes est conceptuel et non un schéma relationnel exhaustif. La stratégie manuelle est une implémentation candidate.
- Le déploiement représente Docker Compose local et la publication GHCR, non un déploiement automatisé en production.
- Les identifiants conceptuels sont traduits en français sans accents ; les noms GoF et les produits restent dans leur forme officielle. Aucun choix métier n’a été modifié.
- Les huit fichiers et leurs délimiteurs ont été vérifiés. Le rendu PlantUML n’a pas été testé, faute de moteur local.

Rendu local : `plantuml -charset UTF-8 -tsvg *.puml`.
