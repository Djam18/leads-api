# Démarrage local ACC

## Choisir le parcours

| Checkout | Ce qu’il contient | Ce qu’on peut vérifier |
|---|---|---|
| `develop` | Socle Spring Boot et documentation cible. | Démarrage du backend avec PostgreSQL, état Actuator et wireframes HTML. |
| `feature/connexion` | Prototype React, API de connexion JWT, migration Flyway d’identité et pile Compose. | Se connecter, consulter son compte, recharger la session et se déconnecter. |

Le choix de branche change les commandes disponibles. La [session serveur opaque](../03-architecture/06-authentication-decision.md) est la cible de conception.

## Socle sur `develop`

Java 21, PostgreSQL joignable et Maven Wrapper dans `api/`. Utiliser une base de développement dédiée. Fournir les variables `DB_URL`, `DB_USERNAME` et `DB_PASSWORD` depuis l’environnement local, puis démarrer :

```bash
cd api
./mvnw spring-boot:run
```

Le socle expose la [santé Actuator](http://localhost:8080/actuator/health) et configure Swagger UI. La vérification Maven utilise sa propre configuration de test. La [CI sur develop](../../.github/workflows/ci.yml) lance `verify` sur Java 21 avec un service PostgreSQL 16. PostgreSQL 17 est la cible du projet et le choix du prototype. Le passage de la CI à cette version suit l’intégration du premier parcours.

Les wireframes [W-01 Connexion](../05-ux-api/wireframes/W-01-connexion.html) et [W-02 Utilisateurs](../05-ux-api/wireframes/W-02-utilisateurs.html) s’ouvrent directement dans le navigateur.

## Démo complète depuis `feature/connexion`

Dans un checkout qui contient le prototype, utiliser Java 21, Node.js 22.12 ou supérieur dans la série 22, PostgreSQL 17 et Mailpit. Le [guide de démo](../10-deploiement/05-demo-portfolio.md) précise les données à préparer.

- **Avec Compose** : copier `.env.compose.example` vers `.env.compose` et remplir les paramètres locaux, dont le secret JWT et le compte initial de démonstration. Lancer `docker compose --env-file .env.compose up --build` depuis la racine. Par défaut, l’application et Mailpit sont disponibles sur `127.0.0.1:8080` et `127.0.0.1:18025`.
- **Avec les services du poste** : utiliser `.env.example` comme référence sur cette branche et fournir les paramètres PostgreSQL, `JWT_SECRET` et `ACC_ADMIN_PASSWORD`. Charger les variables avant de lancer `./mvnw spring-boot:run` depuis `api/`. Dans un autre terminal, lancer `npm ci` puis `npm run dev` depuis `front/`. Vite redirige `/api` vers Spring. Ouvrir `127.0.0.1:5173`. Pour le protocole HTTP de développement local uniquement, régler `AUTH_SECURE_COOKIE=false`.
- **Pour les tests du prototype** : lancer `./mvnw verify` depuis `api/`. Le prototype peut utiliser Testcontainers ou une base de test dédiée via `ACC_TEST_DB_URL`, `ACC_TEST_DB_USERNAME` et `ACC_TEST_DB_PASSWORD`. Utiliser une base distincte de la base de démonstration.

Le [contrat OpenAPI de référence](../05-ux-api/openapi.yaml) décrit la version JWT du prototype.
