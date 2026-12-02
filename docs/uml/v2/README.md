# SmartDesk — UML2 v2 (FR)

Sources tirées du cahier des charges v2.0 (sections 02–10, décisions D-001 à D-034). La version v2 comprend les huit sources PlantUML ci-dessous et conserve les valeurs techniques des enums en anglais.

| Fichier | Diagramme |
|---|---|
| [01-cas-utilisation-v2.puml](01-cas-utilisation-v2.puml) | Cas d’utilisation |
| [02-classes-v2.puml](02-classes-v2.puml) | Classes |
| [03-etats-transitions-v2.puml](03-etats-transitions-v2.puml) | États et transitions |
| [04-activite-v2.puml](04-activite-v2.puml) | Activité |
| [05-sequence-v2.puml](05-sequence-v2.puml) | Séquence |
| [06-communication-v2.puml](06-communication-v2.puml) | Communication |
| [07-composants-v2.puml](07-composants-v2.puml) | Composants |
| [08-deploiement-v2.puml](08-deploiement-v2.puml) | Déploiement |

## Statut de validation

Le diagramme d’états décrit les états autorisés du ticket. Les autres scénarios sont des vues synthétiques et ne remplacent ni les contrats PL/SQL, ni les règles de sécurité, ni les tests. Le diagramme de classes reste conceptuel pour les attributs, signatures et multiplicités qui ne sont pas figés dans le cahier.

Les changements apportés aux issues #3 à #13 ont précisé les frontières transactionnelles, les notifications, la reprise d’analyse, les opérations d’administration et la livraison CI. Les décisions détaillées sont tracées dans les ADR et dans la [matrice D-001–D-034 / CA-01–CA-11](../../traceability/decision-acceptance-matrix.md). Ces diagrammes ne doivent pas être qualifiés de conformes à l’implémentation tant qu’ils n’ont pas été comparés aux packages, migrations et services effectivement livrés.

Aucun rendu PlantUML n’a pu être exécuté dans l’environnement de travail : un exécutable ou JAR PlantUML n’y est pas installé. La syntaxe et le rendu visuel des huit fichiers restent donc **non vérifiés** et bloquent l’acceptation CA-10 et la publication v1.0.0. Conserver v1 comme historique; ne modifier une décision gelée qu’après validation explicite.

## Six patterns approuvés (D-022)

Builder (construction de la requête IA), Factory Method (création des notifications), Adapter (intégration Gemini derrière `TicketAnalyzer`), Facade (orchestration d’analyse), State (cycle de vie du ticket), Observer (réaction aux événements applicatifs). Les références de code et tests figurent dans `docs/architecture/design-patterns.md` et la matrice de traçabilité.
