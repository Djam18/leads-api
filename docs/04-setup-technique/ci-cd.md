# CI/CD

Sur `develop`, la CI vérifie le backend avec Maven Wrapper et un service PostgreSQL 16. La CI de `feature/connexion` ajoute le build frontend. Le workflow versionné de chaque branche décrit ses étapes effectivement automatisées. [Workflow CI](../../.github/workflows/ci.yml)

## Cible par incrément

- API avec Java 21 et `./mvnw -B verify` depuis `api/`. Les tests d’intégration utilisent PostgreSQL 17, Testcontainers en CI et Flyway. La couverture JaCoCo vise 70 % de la logique métier livrée.
- Frontend avec `npm ci` et `npm run build` depuis `front/`. Étendre avec les scénarios d’interface correspondant à l’incrément.
- Le changement d’API met à jour le contrat publié et les tests fonctionnels dans le même changement. Dès le lot PDF, extraire le texte du PDF généré et vérifier les données publiques attendues ainsi que l’absence des valeurs de commission.
- Publier des images immuables identifiées par le commit. Promouvoir la même version de staging vers la démo après les vérifications et consigner la version précédente. Exécuter les migrations Flyway selon la [procédure](../10-deploiement/01-deployment-procedure.md).
