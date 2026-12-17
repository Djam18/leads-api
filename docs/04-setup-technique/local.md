---
title: Démarrage local ACC
version: 0.1
status: in review
date: 2026-12-13
author: Developer
audience: Developers
---

# Développement local

Les wireframes [W-01 Connexion](../05-ux-api/wireframes/W-01-connexion.html) et [W-02 Utilisateurs](../05-ux-api/wireframes/W-02-utilisateurs.html) s’ouvrent directement dans le navigateur.

## Utiliser PostgreSQL et Mailpit déjà disponibles

Prérequis pour les deux applications. Java 21 et Node.js 22.23.3, la version de `.nvmrc` utilisée en CI. Avec nvm, exécuter `nvm install` puis `nvm use` depuis le dépôt.

| Composant | Adresse locale |
|---|---|
| Interface Vite | http://127.0.0.1:5173 |
| API Spring Boot | http://127.0.0.1:8080 |
| PostgreSQL | `127.0.0.1:5432`, base `leads_dev`, rôle `leads` |
| Mailpit | SMTP `127.0.0.1:1025`, boîte http://localhost:8025 |

Créer ou compléter un fichier d’environnement local ignoré par Git à partir de [l’exemple](../../.env.example). Renseigner les variables PostgreSQL existantes et `ACC_ADMIN_PASSWORD` avec au moins 12 caractères. Le fichier `.env` est compatible s’il utilise les clés de l’exemple. Pour conserver un fichier PostgreSQL existant, configurer l’authentification dans un fichier local distinct, par exemple `.env.acc`, et le charger après `.env`. Sur un schéma vide, Flyway initialise la base. L’application crée le premier compte admin si les paramètres d’amorçage sont renseignés et qu’aucun utilisateur n’existe.

Depuis la racine, `./scripts/dev.sh` lance Spring Boot et Vite avec les services PostgreSQL et Mailpit locaux. Utiliser `./scripts/dev.sh api` ou `./scripts/dev.sh front` pour les lancer séparément. Arrêter les processus avec `Ctrl+C`.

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

Ouvrir [l’interface locale](http://127.0.0.1:5173) puis se connecter avec le compte amorcé. Vite redirige `/api` vers Spring Boot. Pour un essai sans Compose, utiliser le mot de passe du compte local. Sur une base amorcée avec `.env.acc`, il s’agit de la valeur `ACC_ADMIN_PASSWORD` utilisée lors du premier démarrage. Modifier cette valeur après l’amorçage ne change pas le mot de passe enregistré. Le réglage `AUTH_SECURE_COOKIE=false` convient aux essais HTTP sur le poste. Sous HTTPS, conserver `true`.

Si le portail affiche un format de réponse inattendu, vérifier le relais avec `curl -i http://127.0.0.1:5173/api/v1/auth/session`. Sans session, la réponse attendue est `401 application/json`. Si le port renvoie la page HTML du portail, arrêter le processus Vite actif dans son terminal et relancer `npm --prefix front run dev` depuis la racine.

[Swagger UI](http://127.0.0.1:8080/swagger-ui.html) affiche le [contrat versionné](../05-ux-api/openapi.yaml). Ajouter ou modifier les opérations, les schémas et les exemples dans le même lot que le code.

Les requêtes d’exécution du registre se trouvent dans `api/src/main/resources/sql/prospects`. Le dépôt Java les charge à l’initialisation et lie les paramètres avec `JdbcClient`. Les migrations Flyway restent dans `db/migration`. Swagger UI est servi par springdoc et Maven copie son contrat dans `target/classes/static`. L’application React est dans `front`.

Pour exécuter les tests avec le serveur PostgreSQL existant, charger `ACC_TEST_DB_URL`, `ACC_TEST_DB_USERNAME` et `ACC_TEST_DB_PASSWORD` pour une base de test distincte, puis lancer `./mvnw verify` dans `api/`. Sans URL de test, la suite utilise Testcontainers comme en CI. Vérifier la connexion SMTP avec `MAIL_HEALTH_ENABLED=true` dans la configuration locale. Les invitations et réinitialisations sont envoyées à Mailpit dans la démo.

## Clone avec Docker Compose

Copier [l’exemple Compose](../../.env.compose.example) vers `.env.compose` et renseigner le mot de passe de la base et celui du premier compte. Depuis la racine du clone.

```bash
docker compose --env-file .env.compose up --build
```

La pile de démonstration publie l’application sur http://127.0.0.1:8080 et Mailpit sur http://127.0.0.1:18025. Le PostgreSQL du clone reste interne au réseau Compose. Ajuster `COMPOSE_HTTP_PORT` ou `COMPOSE_MAILPIT_UI_PORT` si ces ports sont occupés.

## Tester W‑02 avec Mailpit

Générer une clé Base64 avec `openssl rand -base64 32` et renseigner `ACCOUNT_LINK_SECRET` dans `.env.acc` ou `.env.compose`. Conserver la même clé entre les redémarrages. Après un changement de clé, réémettre les liens des courriels encore en attente. Les liens déjà remis restent valables jusqu’à leur expiration ou leur remplacement. `ACCOUNT_LINK_ORIGIN` désigne le portail accessible au destinataire, par défaut `http://127.0.0.1:5173` avec Vite et le port HTTP exposé avec Compose. `ACCOUNT_MAIL_FROM` configure l’expéditeur.

Après connexion avec l’administrateur, ouvrir **Administrer les comptes**, puis **Inviter un utilisateur**. Ouvrir le lien dans une autre fenêtre depuis Mailpit. Le registre indique l’état du dernier envoi et permet de relancer un lien expiré ou un envoi en échec.

## Remplir la base de démo W‑02

Sur une base de développement avec un administrateur actif, démarrer l’API une fois avec `ACC_DEMO_ACCOUNTS=true`. Flyway prépare le schéma avant l’insertion. Le jeu ajoute 54 adresses `demo-01@acc.test` à `demo-54@acc.test` et couvre les quatre statuts. À 20 comptes par page, le registre dispose de trois pages. Un nouveau lancement préserve les comptes déjà présents et leurs modifications. Les verrouillages de la fixture expirent après 15 minutes, comme en utilisation normale.

```bash
set -a
. ./.env
[ ! -f ./.env.acc ] || . ./.env.acc
set +a
cd api
ACC_DEMO_ACCOUNTS=true ./mvnw spring-boot:run
```

`ACC_DEMO_ACCOUNT_PASSWORD` définit le mot de passe des comptes actifs au moment de leur création. Sans ce paramètre, le jeu utilise un mot de passe aléatoire. Pour Compose, renseigner les mêmes variables dans `.env.compose` et recréer le service API. La CI active le jeu de données sur sa base jetable.

## Remplir le registre des prospects

Sur une base de développement, arrêter l’API et la relancer avec le jeu de démo. Depuis la racine du dépôt.

```bash
set -a
. ./.env
[ ! -f ./.env.acc ] || . ./.env.acc
set +a
cd api
ACC_DEMO_ACCOUNTS=true ACC_DEMO_PROSPECTS=true ./mvnw spring-boot:run
```

Flyway applique les migrations, puis le jeu ajoute 54 prospects fictifs sur plusieurs branches et les distribue entre les gestionnaires actifs. Les fichiers SQL sont dans `api/src/main/resources/db/seed/prospects`. Le jeu est désactivé par défaut et un redémarrage conserve les fiches déjà présentes, modifiées ou archivées. Un gestionnaire actif suffit pour utiliser uniquement `ACC_DEMO_PROSPECTS=true`.

Dans le portail Vite, ouvrir [Prospects](http://127.0.0.1:5173/prospects) avec le compte admin pour voir les trois pages. Rechercher `Adèle`, ouvrir une fiche et actualiser la page pour vérifier le maintien de la session et de la route.

Avec ce même compte, cliquer sur **Exporter en CSV**. La migration V5 crée la file PostgreSQL. Le processus Spring prend en charge un export à la fois et le registre affiche le lien lorsque le CSV est prêt. Le téléchargement est réservé à l’administrateur qui l’a demandé et reste disponible une heure. Le CSV est limité à 8 Mio.

## Tester les parcours dans le navigateur

Avec Spring et Vite démarrés et un compte de test actif, lancer ces commandes depuis la racine. Les tests utilisent le compte de `.env.acc` pour le parcours de connexion et créent le navigateur à la demande.

```bash
set -a
. ./.env.acc
set +a
cd front
npm ci
npx playwright install chromium --only-shell
npm run test:e2e
```

Définir `ACC_E2E_URL` sur l’adresse du portail si elle diffère du port 5173. Définir `ACC_MAILPIT_URL` si Mailpit écoute ailleurs que sur `http://127.0.0.1:8025`, par exemple `http://127.0.0.1:18025` avec Compose. Exécuter la suite navigateur sur une base de test dont le compte amorcé est le seul administrateur actif et dont les jeux de démo comptes et prospects sont chargés.

## Historique des versions

| Version | Date | Auteur | Changement |
|---|---|---|---|
| 0.1 | 2026-12-13 | Developer | Documenter le premier parcours et les deux modes de démarrage. |

## Tester le pipeline et les relances

Redémarrer l’API avec `ACC_DEMO_ACCOUNTS=true ACC_DEMO_PROSPECTS=true` comme pour le registre. Flyway applique V6. Le jeu ajoute quatre relances aux prospects de démonstration qui ont leur identifiant stable. Ouvrir `/prospects/pipeline` et utiliser un compte gestionnaire propriétaire pour changer un statut, ouvrir une fiche, planifier une relance et la terminer. Avec un compte responsable ou admin, ouvrir `/prospects/relances` pour vérifier les retards et le filtre par gestionnaire.
