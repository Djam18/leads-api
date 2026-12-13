# Plan d’implémentation du MVP ACC

**Objectif** — Permettre au cabinet de gérer ses prospects, suivre ses relances, comparer et approuver des offres, exporter les devis et mesurer la conversion.

**Architecture proposée** — Un monolithe Spring Boot, organisé par domaine, expose une API REST à une application React. PostgreSQL porte les contraintes d’intégrité, Flyway gère le schéma et Spring applique les règles métier et d’accès. En déploiement, Caddy sert l’interface et redirige l’API sur la même origine.

**Socle documenté** — Java 21, Spring Boot et Maven, PostgreSQL 17, React/Vite/TypeScript, Caddy et un Compose facultatif pour les cloneurs. En local, Java et Vite tournent sur le poste, avec PostgreSQL et le SMTP sur les ports déjà publiés.

**Références** — [Charte](../../00-cadrage/05-project-charter.md), [règles métier](../../00-cadrage/10-business-rules.md), [backlog](../../01-specification/02-backlog-mvp.md), [exigences transversales](../../01-specification/04-non-functional-requirements.md), [contrat API](../../05-ux-api/04-api-contract.md), [Definition of Done](../../06-developpement/definition-of-done.md).

## Point de départ dans le dépôt

- [Le module Maven](../../../api/pom.xml) contient les dépendances Spring et JaCoCo. JaCoCo produit un rapport, et le seuil de couverture reste à configurer.
- [Le socle Testcontainers](../../../api/src/test/java/bj/acc/api/AbstractIntegrationTest.java) existe. [Le test de démarrage](../../../api/src/test/java/bj/acc/api/ApiApplicationTests.java) n’en hérite pas et [la CI](../../../.github/workflows/ci.yml) démarre aussi un service PostgreSQL.
- Vérification locale du 13 décembre 2026. `./mvnw -o -B verify` atteint le test de démarrage, puis échoue à la création du contexte Spring avec `Failed to determine a suitable driver class`. Le fichier `src/test/resources/application.yml` porte le même nom que la configuration principale et ne définit pas de connexion. Le placer dans le profil `test` et raccorder le test de démarrage à la connexion Testcontainers dans le premier lot.
- Au démarrage du plan, le dépôt contenait le squelette Spring Boot. Le premier lot ajoute une migration d’identité, le parcours de connexion React et son contrat OpenAPI.
- Le point de départ était la branche `develop`. Le premier lot se fait sur `feature/connexion`, conformément au [guide Git](../../04-setup-technique/branching.md), qui prévoit des branches courtes. La branche distante `master` contient un backend multitenant distinct. L’intégration des deux historiques reste une décision de projet avant une PR de livraison.

## Organisation proposée

| Emplacement | Responsabilité |
|---|---|
| `api/src/main/java/bj/acc/api/auth`, `users` | Sessions, invitations, comptes et rôles. |
| `api/src/main/java/bj/acc/api/prospects`, `followups` | Fiches, propriété, doublons, historique et relances. |
| `api/src/main/java/bj/acc/api/quotes`, `pdf` | Offres, transitions, commissions internes et document client. |
| `api/src/main/java/bj/acc/api/dashboard`, `imports`, `audit` | Agrégats, lots d’import et événements d’audit. |
| `api/src/main/resources/db/migration` | Migrations SQL numérotées, ajoutées au fil des incréments. |
| `api/src/test/java/bj/acc/api` | Tests unitaires par domaine, tests API avec PostgreSQL 17. |
| `front/src/features/` et `front/src/api/` | Composants, hooks, types par fonctionnalité et client API commun. |
| `docs/05-ux-api/openapi.yaml` | Contrat des routes livrées, servi par l’application et mis à jour dans le même commit que chaque changement d’API. |

## Contrats communs

- API sous `/api/v1`. Erreur publique avec `code`, `message` en français et `details` lorsque nécessaire. Listes paginées avec `items`, `total`, `page`, `per_page`.
- Dates ISO 8601. Horloge injectable et dates métier en `Africa/Porto-Novo` pour les échéances et le changement d’année. Montants en XOF entiers, stockés en `bigint`.
- Quatre rôles, contrôlés côté serveur. Appliquer le périmètre de propriété sur chaque lecture, liste et écriture. L’interface suit les permissions pour rendre les parcours compréhensibles.
- Transactions sur les mutations métier et leurs événements d’audit. Journal en ajout seul, accès restreint et rétention de 12 mois selon NFR-15. Aucune donnée médicale collectée.
- Écrans en français, navigation clavier et WCAG 2.1 niveau A au minimum. Cibles documentées de 15 utilisateurs simultanés, recherche sous 500 ms pour 1 000 prospects et devis avec PDF en moins de 10 minutes.
- Par incrément, écrire le test de la règle concernée, vérifier son échec initial, implémenter le parcours, puis exécuter les vérifications. Mettre à jour le contrat API et le plan de tests à chaque lot, préparer la démo sur staging et consigner la recette. Appliquer le seuil de 70 % au code métier déjà livré avant de fermer l’incrément. Faire des commits atomiques par changement vérifiable.

## Décisions à confirmer au moment de l’incrément concerné

| Avant | Écart dans la documentation | Proposition de travail |
|---|---|---|
| Authentification | NFR-14 fixe 8 h d’inactivité et US-02 demande une invalidation serveur immédiate. | JWT d’accès de 15 min lié à une session révocable. Stocker l’empreinte du refresh token, le faire tourner à chaque renouvellement, et révoquer la session à la déconnexion. Vérifier le statut de la session sur les requêtes protégées. |
| Prospects et relances | BR-09 impose un contrôle des doublons et US-05 demande d’afficher la fiche trouvée. BR-06 limite les fiches accessibles. | Retourner une alerte générique sans identifiant ni coordonnées si le doublon appartient à un autre portefeuille. Confirmer la normalisation avec des exemples clients et le fichier historique avant de figer OP-09. |
| Prospects et export CSV | La matrice autorise le responsable commercial à supprimer et exporter, tandis que les notes de conformité et NFR-20 décrivent l’admin pour ces opérations. | Réserver provisoirement ces deux actions à l’admin. Valider aussi le périmètre d’un assistant et le moment où un propriétaire peut être réattribué. |
| Devis | Le compte rendu donne `QT-2027-0001`, tandis que BR-01 et le dictionnaire donnent `QT2027-0001`. | Partir de BR-01 et figer le format dans le test, la migration et le contrat avant la première émission. |
| Devis | BR-03, la matrice et le diagramme divergent sur les acteurs et sur le lien entre approbation et envoi. La base de calcul du seuil avec plusieurs offres reste à préciser. | Soumettre si la prime brute annuelle maximale dépasse 1 000 000 XOF. Faire approuver par `sales_manager`, consigner l’approbation sur la révision, puis effectuer un envoi explicite par un rôle habilité. Rejeter une demande d’approbation en revenant au brouillon. Toute modification pertinente avant envoi invalide l’approbation. Confirmer avec le métier le seuil multi-offres, les acteurs et le traitement d’un devis déjà envoyé. |
| Devis et PDF | OP-10 propose une configuration assureur × branche. Le PDF exige des coordonnées du prospect et la classification exclut les données sensibles des PDF externes. | Configurer les taux par paire et conserver le taux et le montant appliqués au devis. Faire valider la liste minimale des champs prospect autorisés et les mentions avant la recette PDF. |
| Tableau de bord | US-24 définit accepté / envoyé par mois et gestionnaire sans découpage temporel détaillé. | Rattacher chaque devis au mois de son premier envoi et au propriétaire lors de cet envoi. Les acceptations ultérieures actualisent la cohorte. Afficher « — » si le dénominateur vaut zéro. |

## Modes de développement

- Sur le poste, utiliser `leads_dev` avec le rôle `leads` du PostgreSQL existant. Publier l’API et Vite sur des ports locaux et joindre Mailpit par `127.0.0.1:1025`. Faire tourner les tests d’intégration sur une base distincte déjà disponible via `ACC_TEST_DB_URL`.
- Pour un nouveau clone, `compose.yaml` fournit une pile de démonstration avec PostgreSQL 17 et Mailpit. En CI, Testcontainers fournit une base isolée. Lancer les builds de livraison sur la CI ou dans la pile Compose du clone.
- Les travaux de connexion se limitent à l’amorçage du premier compte, l’ouverture, la restauration, la consultation et la révocation d’une session. L’invitation par e-mail, la réinitialisation et l’administration des comptes complètent l’incrément d’authentification.

## 0. Rendre le socle reproductible

- [ ] Faire passer `cd api && ./mvnw -B verify` sur Java 21 en local et en CI. Raccorder le test de démarrage au socle Testcontainers et retenir une seule source PostgreSQL pour les tests d’intégration. Aligner le fichier de profil de test sur son activation.
- [ ] Vérifier le chargement de Flyway. Activer le contrôle JaCoCo à 70 % sur les classes métier dès leur première livraison. Documenter le démarrage local, les variables d’environnement et le SMTP de développement.
- [ ] Isoler les valeurs de développement dans un profil dédié et exiger les secrets en production. Corriger les références CI/CD à `mypy` et `alembic` au moment d’aligner ces procédures.
- **Validation** — Un nouvel environnement peut lancer l’API et les vérifications. Un test d’intégration utilise PostgreSQL 17, Flyway et la validation Hibernate.

## 1. Authentification et utilisateurs · US-01 à US-04

- [ ] Créer `V1__identity.sql` pour utilisateurs, sessions et audit, avec amorçage du premier admin. Ajouter les jetons à usage unique dans la migration du lot invitations et réinitialisation.
- [ ] Exposer `POST /auth/login`, `/auth/refresh`, `/auth/logout` et `GET /auth/session` dans le premier lot. Ajouter les opérations d’invitation et de réinitialisation, `/users` et l’action de déverrouillage. Implémenter le verrouillage au cinquième échec pour 15 minutes. Tester la consommation unique des jetons, le renouvellement concurrent et la révocation après déconnexion, désactivation ou changement de rôle. Protéger transactionnellement le dernier admin actif.
- [ ] Initialiser `front/` avec Vite et TypeScript. Livrer la connexion, la déconnexion et l’administration des comptes. Versionner le premier OpenAPI. Lancer le build frontend, son analyse statique et `devibe-scan front`.
- **Validation** — Un admin invite un utilisateur, la personne active son compte, se connecte et accède à son écran. Un rôle sans permission reçoit 403 et un accès révoqué reçoit 401.

## 2. Prospects · US-05 à US-09

- [ ] Ajouter la migration prospects, détails santé minimaux et notes datées. Centraliser la normalisation et le contrôle des doublons pour les créations et le futur import. Indexer la recherche et protéger la décision de création contre les soumissions concurrentes.
- [ ] Exposer la liste filtrée, la création, la fiche, l’édition, l’historique, les notes et la suppression logique selon les droits confirmés. Créer le prospect en `new` et auditer les modifications. Ajouter le CSV pour le rôle validé.
- [ ] Livrer liste, formulaire et fiche. Tester le 403 entre portefeuilles, un doublon invisible, deux créations simultanées et le dépassement explicite. Vérifier la recherche sur 1 000 fiches.
- **Validation** — Un gestionnaire crée, retrouve et modifie une fiche, voit son historique et peut traiter une alerte doublon dans son périmètre.

## 3. Pipeline et relances · US-10 à US-12

- [ ] Ajouter la migration des relances et établir les transitions de prospect sur le modèle documenté. Exposer la planification, l’achèvement et la liste des retards par gestionnaire. Brancher les transitions dépendantes d’un devis aux événements de l’incrément 4.
- [ ] Livrer un tableau par statut avec une action accessible au clavier. Livrer la planification et la liste des retards. Déterminer le retard à partir de la date locale et de l’absence d’achèvement. Tester la frontière entre aujourd’hui et hier ainsi que l’isolation par propriétaire.
- **Validation** — Un gestionnaire planifie puis termine une relance. Le responsable voit les retards par gestionnaire.

## 4. Devis, offres et approbation · US-13 à US-20

- [ ] Ajouter assureurs, offres, devis, compteur par année, approbation et taux assurant une paire unique assureur × branche. Générer le numéro en transaction et vérifier son unicité sous concurrence et au changement d’année. Initialiser la validité à 30 jours calendaires.
- [ ] Exposer la création et l’édition du brouillon, la saisie manuelle des offres, la recommandation et les actions distinctes de soumission, d’approbation, de refus et d’envoi. Vérifier que l’offre recommandée appartient au devis. Autoriser le suivi des résultats et expirer les devis envoyés au-delà de leur validité via une tâche quotidienne idempotente.
- [ ] Auditer les transitions dans la même transaction. Tester les seuils de 1 000 000 et 1 000 001 XOF, une approbation devenue obsolète après modification, une tentative d’envoi par un assistant et les courses entre édition et approbation. Appliquer les filtres de rôle aux commissions et stocker les valeurs retenues.
- [ ] Livrer le comparatif, la recommandation, l’autosauvegarde toutes les 60 secondes et la file d’approbation. Rendre visibles les conflits de version afin qu’un brouillon ancien n’écrase pas une modification récente.
- **Validation** — Un gestionnaire compare trois offres, recommande l’une d’elles et envoie le devis après approbation si le seuil l’exige. L’historique présente les actions effectuées.

## 5. PDF client · US-21 et US-22

- [ ] Exposer `GET /quotes/{id}/pdf` avec contrôle du rôle et de la propriété. Refuser les devis incomplets avec `QUOTE_INCOMPLETE`. Fournir à OpenPDF une projection dédiée contenant uniquement les champs validés pour le document.
- [ ] Afficher en-tête, comparatif, recommandation et mentions approuvées. Tester le texte extrait d’un PDF dont le devis contient taux et montant de commission. Vérifier les champs attendus, l’absence du libellé et des valeurs de commission dans le contenu, ainsi que le refus pour fiche incomplète.
- **Validation** — Le gestionnaire peut prévisualiser et télécharger le PDF. Le contrôle automatique de BR-04 passe pour chaque route qui peut servir un PDF.

## 6. Tableau de bord · US-23 et US-24

- [ ] Exposer `GET /dashboard/volumes` et `GET /dashboard/conversion` aux rôles prévus. Utiliser les dates de création, d’envoi et d’acceptation enregistrées pour calculer les indicateurs PostgreSQL.
- [ ] Livrer les vues mensuelles et par gestionnaire. Vérifier une acceptation le mois suivant, un changement de propriétaire, un mois sans envoi et un devis expiré.
- **Validation** — Une série de devis préparée à l’avance produit les volumes et le taux attendus, vérifiables à la main.

## 7. Import Excel · US-25

- [ ] Confirmer les colonnes et la règle d’affectation du propriétaire sur un échantillon anonymisé. Exposer `POST /imports/prospects` à l’admin. Réutiliser les règles de création et de doublons, y compris entre lignes du même lot.
- [ ] Contrôler le lot avant insertion. Enregistrer une empreinte unique du fichier, les lignes insérées et le rapport dans la même transaction. Lors d’une nouvelle soumission du même fichier, restituer le rapport du lot existant. Inclure numéro de ligne et raison pour chaque anomalie.
- [ ] Livrer l’écran d’import et le rapport. Tester ~900 lignes, un fichier illisible, les doublons, le rejeu, deux imports identiques simultanés et la reprise après échec transactionnel.
- **Validation** — Chaque ligne est importée ou expliquée. Un second envoi du fichier produit le même rapport.

## 8. Recette, exploitation et livraison

- [ ] Déployer sur staging dès le premier parcours complet. Pour la production, créer les images de l’API et du frontend, configurer Compose et Caddy, exécuter Flyway avant la promotion et tester le retour à l’image précédente sur une migration compatible. Vérifier le parcours de connexion après déploiement.
- [ ] Configurer HTTPS, supervision, alertes et sauvegardes quotidiennes chiffrées hors site avec 30 jours de rétention. Tester une restauration sur staging et vérifier les objectifs de perte maximale de 24 h et de reprise de 4 h.
- [ ] Faire valider les points OP-01 et OP-02 de conformité, les champs exportables et les procédures de gestion des données avant l’usage de données réelles. Vérifier les exigences non fonctionnelles sur staging, les parcours clavier et la revue visuelle avec `devibe-scan`.
- [ ] Exécuter les sept scénarios de [recette](../../09-recette/01-uat-plan.md), consigner les résultats et recueillir la validation prévue. Compléter les manuels utilisateur et admin, les contacts d’exploitation et le dossier de passation.
- **Validation** — Le lancement est conditionné par la recette, le contrôle BR-04, un exercice de restauration et la validation des points de conformité ouverts.

## Cas à protéger en priorité

| Cas | Incrément et résultat attendu |
|---|---|
| Jeton d’accès présenté après déconnexion | 1 · La session révoquée entraîne un 401. |
| Prospect dupliqué dans un autre portefeuille | 2 · Alerte générique, sans données de la fiche trouvée. |
| Attribution de numéros simultanée autour du 1er janvier | 4 · Numéros uniques et séquence distincte pour la nouvelle année. |
| Offre modifiée après approbation | 4 · La version modifiée doit être approuvée avant tout envoi au-dessus du seuil. |
| Relance ou répétition concurrente du même import | 7 · Un lot et un rapport, aucune insertion en double. |

**Premier lot à exécuter** — Socle reproductible et migration identité, puis appel de connexion testé avec PostgreSQL. Enchaîner avec le parcours React et l’administration des comptes pour obtenir une première démo utilisable.
