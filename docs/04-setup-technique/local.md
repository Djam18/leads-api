---
title: Démarrage local ACC
version: 0.1
status: in review
date: 2026-12-13
author: Developer
audience: Developers
---

# Développement local

## Utiliser PostgreSQL et Mailpit déjà disponibles

Prérequis pour les deux applications. Java 21 et Node.js 22.12 ou supérieur dans la série 22.

| Composant | Adresse locale |
|---|---|
| Interface Vite | http://127.0.0.1:5173 |
| API Spring Boot | http://127.0.0.1:8080 |
| PostgreSQL | `127.0.0.1:5432`, base `leads_dev`, rôle `leads` |
| Mailpit | SMTP `127.0.0.1:1025`, boîte http://localhost:8025 |

Créer ou compléter un fichier d’environnement local ignoré par Git à partir de [l’exemple](../../.env.example). Renseigner les variables PostgreSQL existantes, `JWT_SECRET` avec une valeur aléatoire d’au moins 32 octets et `ACC_ADMIN_PASSWORD` avec au moins 12 caractères. Le fichier `.env` est compatible s’il utilise les clés de l’exemple. Pour conserver un fichier PostgreSQL existant, configurer l’authentification dans un fichier local distinct, par exemple `.env.acc`, et le charger après `.env`. Sur un schéma vide, Flyway initialise la base. L’application crée le premier compte admin si les paramètres d’amorçage sont renseignés et qu’aucun utilisateur n’existe.

Dans un premier terminal, depuis la racine du projet, charger le ou les fichiers locaux nécessaires avant de démarrer Java.

```bash
set -a
. ./.env
# Si les paramètres d’authentification sont dans un fichier distinct
[ ! -f ./.env.acc ] || . ./.env.acc
set +a
cd api
./mvnw spring-boot:run
```

Dans un second terminal, depuis la racine.

```bash
cd front
npm ci
npm run dev
```

Ouvrir [l’interface locale](http://127.0.0.1:5173) puis se connecter avec le compte amorcé. Vite redirige `/api` vers Spring Boot. Le réglage `AUTH_SECURE_COOKIE=false` convient aux essais HTTP sur le poste. Sous HTTPS, conserver `true`.

[Swagger UI](http://127.0.0.1:8080/swagger-ui.html) affiche le [contrat versionné](../05-ux-api/openapi.yaml). Ajouter ou modifier les opérations, les schémas et les exemples dans le même lot que le code.

Pour exécuter les tests avec le serveur PostgreSQL existant, charger `ACC_TEST_DB_URL`, `ACC_TEST_DB_USERNAME` et `ACC_TEST_DB_PASSWORD` pour une base de test distincte, puis lancer `./mvnw verify` dans `api/`. Sans URL de test, la suite utilise Testcontainers comme en CI. Vérifier la connexion SMTP avec `MAIL_HEALTH_ENABLED=true` dans la configuration locale. La première version de la connexion n’envoie pas de courriel. Les invitations et les réinitialisations arrivent dans le lot suivant.

## Clone avec Docker Compose

Copier [l’exemple Compose](../../.env.compose.example) vers `.env.compose` et renseigner le mot de passe de la base, le secret JWT et le mot de passe du premier compte. Depuis la racine du clone.

```bash
docker compose --env-file .env.compose up --build
```

La pile de démonstration publie l’application sur http://127.0.0.1:8080 et Mailpit sur http://127.0.0.1:18025. Le PostgreSQL du clone reste interne au réseau Compose. Ajuster `COMPOSE_HTTP_PORT` ou `COMPOSE_MAILPIT_UI_PORT` si ces ports sont occupés.

## Historique des versions

| Version | Date | Auteur | Changement |
|---|---|---|---|
| 0.1 | 2026-12-13 | Developer | Documenter le premier parcours et les deux modes de démarrage. |
