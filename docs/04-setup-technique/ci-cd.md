# CI/CD

Le [workflow GitHub Actions](../../.github/workflows/ci.yml) s’exécute sur les PR vers `develop`, sur les pushs vers `develop` et sur déclenchement manuel.

## Intégration continue

- **API.** Java 21 et `./mvnw -B verify`. Testcontainers fournit PostgreSQL 17. Les rapports Maven et JaCoCo sont joints à l’exécution.
- **Frontend.** Node.js selon `.nvmrc`, `npm ci`, `npm run lint` et `npm run build`. Playwright exécute les scénarios Chromium sur une pile Compose isolée, avec le premier compte amorcé par l’API et les courriels de test capturés par Mailpit. La pile et ses volumes de test sont supprimés en fin de job.

Les modifications d’API mettent à jour le contrat OpenAPI et les tests fonctionnels qui couvrent le changement. Suivre le seuil JaCoCo de 70 % sur la logique métier livrée. Dès le lot PDF, vérifier dans le document les champs publics attendus et l’absence des valeurs de commission.

## Livraison continue

Après validation de la CI sur un push vers `develop`, le workflow publie les images `ghcr.io/djam18/leads-api-backend:<commit>` et `ghcr.io/djam18/leads-api-frontend:<commit>`. La publication utilise le jeton GitHub du job. Choisir la même révision, ou les digests correspondants, pour les deux services lors de la promotion.

Le déploiement de la démo suit la [procédure de déploiement](../10-deploiement/01-deployment-procedure.md) et le test de restauration. Aucune cible d’hébergement n’est configurée dans GitHub Actions.
