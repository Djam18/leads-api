# ACC — Conception d’une application de courtage

Projet portfolio situé à Cotonou. Agossou Courtage & Conseil, ses utilisateurs, ses volumes et sa recette constituent un scénario fictif. La démo utilise des données synthétiques. Sur `develop`, le dépôt contient le socle Spring Boot et la conception. Le premier parcours de connexion est disponible dans le prototype `feature/connexion`.

Pour reprendre une tâche dans une nouvelle discussion, partir du [contexte court](PROJECT-CONTEXT.md).

## Comprendre le produit

1. Lire le [contexte béninois et les références produit](00-cadrage/11-product-evidence.md).
2. Suivre un devis de la demande du prospect jusqu’à la réponse client dans la [conception des parcours](03-architecture/05-workflow-design.md).
3. Examiner les [règles métier](00-cadrage/10-business-rules.md), les [transitions](02-modelisation/03-state-machines.md), les [données](02-modelisation/01-data-dictionary.md) et les [droits](02-modelisation/04-access-matrix.md).
4. Consulter le [contrat cible](05-ux-api/04-api-contract.md), le [contrat du prototype](05-ux-api/openapi.yaml) et le [plan de tests](07-tests/02-test-plan.md).
5. Voir la [topologie cible](03-architecture/04-deployment-topology.md), le [démarrage local](04-setup-technique/local.md) et le [plan de reprise](10-deploiement/03-backup-restore.md).

Les prochaines livraisons s’appuient sur la [décision d’authentification](03-architecture/06-authentication-decision.md), les [wireframes](05-ux-api/01-wireframes.md), le [guide de développement frontend](04-setup-technique/frontend-workflow.md) et le [guide de démonstration](10-deploiement/05-demo-portfolio.md).

Les décisions du scénario sont consignées dans le [registre des décisions](00-cadrage/06-key-decisions.md). Les validations dépendant d’un cabinet ou d’un environnement réel figurent dans les [points ouverts](00-cadrage/07-open-points.md).
