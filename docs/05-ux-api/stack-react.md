# Stack React ACC

Le [manifest](../../front/package.json) et le [lockfile](../../front/package-lock.json) fixent les versions installées. Node `>=22.22.0 <23` est la cible du dépôt. Le socle conserve Vite, React, React Router et TanStack Query. Les ajouts se font au premier lot qui les utilise.

## Packages

| Catégorie | Package et statut | Rôle et choix | Usage ACC |
|---|---|---|---|
| Rendu | `react`, `react-dom` · existants | Bibliothèque et moteur DOM du portail déjà livré | Écrans par rôle et composants métier |
| Build | `vite`, `typescript` · existants | Conservent le build statique et le contrôle des types en CI | Proxy local vers Spring et compilation du portail |
| Types | `@types/react`, `@types/react-dom` · existants | Types de développement compatibles avec le React du dépôt | Événements, formulaires et points de montage |
| Navigation | `react-router` · existant | Routes imbriquées et recherche dans l’URL sur le routeur déjà en place | Fiche, devis et filtres restaurables après retour |
| Données serveur | `@tanstack/react-query` · existant | Cache et invalidations via le client existant | Portefeuilles, file d’approbation, état de l’export CSV |
| HTTP | `fetch` natif via [http.ts](../../front/src/api/http.ts) | Centralise cookie, CSRF et erreurs avec le code existant | Mêmes conventions pour sessions et mutations |
| UI | HTML sémantique et CSS du projet · sans package | Contrôles adaptés aux planches, réutilisation des styles ACC | Boutons, tableaux, champs, dialogues natifs, états |
| Icônes | `lucide-react` · existant | Jeu déjà utilisé, import icône par icône | Téléchargement et édition, avec nom accessible |
| Formulaires | `react-hook-form` · à ajouter au devis | Gère champs répétables, valeurs modifiées et erreurs locales | Offres du devis et état de sauvegarde. [API des champs répétables](https://react-hook-form.com/docs/usefieldarray) |
| Validation | `zod` · à ajouter au devis | Schémas typés aux frontières des formulaires complexes | Primes entières, dates et conditions de complétude |
| Intégration des formulaires | `@hookform/resolvers` · à ajouter avec Zod | Utilise l’adaptateur maintenu pour reporter les erreurs de schéma par champ | Normalisation et validation d’un brouillon avant enregistrement. [Intégrations React Hook Form](https://react-hook-form.com/integrations) |
| Contrats | `openapi-typescript` · option dev | Génère les types à partir du contrat publié avec une CLI | Éviter la dérive des types de prospects, relances et devis. [Documentation CLI](https://github.com/openapi-ts/openapi-typescript/blob/main/docs/cli.md) |
| Graphiques | `recharts` · option au lot pilotage | Déclinaisons React par série et navigation des points. Garder un tableau pour lire les valeurs exactes. | Volumes mensuels, avec chargement différé. [Accessibilité Recharts](https://github.com/recharts/recharts/blob/main/storybook/stories/API/Accessibility.mdx) |
| Scénarios navigateur | `@playwright/test` · existant | Garde les scénarios de bout en bout dans la suite du dépôt | Contrôle des droits, conflit de révision, préparation puis confirmation de l’envoi |
| Accessibilité | `@axe-core/playwright` · existant | Contrôles axe dans la même suite | Champs, contrastes, noms accessibles et vues d’erreur |
| Lint | `eslint`, `@eslint/js`, `typescript-eslint`, `eslint-plugin-react-hooks` · existants | Gardent la configuration du dépôt et les règles de hooks | Vérification des nouveaux écrans et hooks |
| Dates et textes | `Intl` natif · sans package | API native, zéro catalogue de langue supplémentaire pour le français | Montants XOF en français, timestamps en `Africa/Porto-Novo`, dates métier ISO sans conversion UTC |
| Animation | CSS · sans package | Transitions brèves avec `prefers-reduced-motion` | Focus, ouverture de volet et confirmation |

Redux Toolkit et Zustand feraient doublon pour les usages recensés. Les données serveur, filtres et saisies ont respectivement pour propriétaire Query, l’URL et le formulaire. Axios doublerait la couche HTTP. MUI, shadcn/ui et un moteur de grille ne sont pas dans le socle. Le serveur prend en charge XLSX et PDF. `xlsx`, `pdfjs-dist` ou une bibliothèque de glisser-déposer n’ont pas de cas requis pour ces planches. Vitest est une option si les tests unitaires des fonctions pures justifient une suite dédiée.

## Démarrage

Depuis la racine, lancer `npm --prefix front ci`, puis `npm --prefix front run dev` avec le backend du [guide local](../04-setup-technique/local.md). Le lot Devis ajoute les dépendances ci-dessous. Résoudre et consigner ensemble les versions dans le lockfile au moment de l’intégration.

```bash
npm --prefix front install --save-exact react-hook-form zod @hookform/resolvers
npm --prefix front run build
npm --prefix front run lint
npm --prefix front run test:e2e
```

## Mise en œuvre par écran

- Réutiliser `front/src/api` et l’organisation `front/src/features`. Séparer page, formulaire, hooks de requête et de mutation, types et CSS. Charger devis, dashboard et import à l’ouverture des routes.
- Préserver les routes publiées. Proposer des liens directs vers la fiche, le devis, la file et le rapport. Les panneaux transitoires reviennent au déclencheur après fermeture. Les capacités serveur priment sur les menus visibles.
- Borner les invalidations par utilisateur, dossier, révision et filtre. Annuler les recherches supplantées. Après modification versionnée, traiter 409 en présentant la version courante et la saisie locale. Réutiliser l’identifiant métier lors d’un rejeu explicite.
- Garder le cookie de session et les données privées hors du stockage navigateur persistant. Purger les caches privés à la déconnexion. Déléguer les dates limites, le seuil d’approbation, les commissions, la transition des états et les projections au serveur.
- Recetter chaque planche au clavier et en affichage étroit, puis avec les fixtures du dépôt. Pour le comparatif, conserver associations lignes et colonnes et limiter le défilement horizontal au tableau. Tester les actions avec autorisations négatives et les conflits de version. Mesurer le chargement sur le profil 3G de NFR-01.

## Tests, performance et qualité de livraison

La [CI actuelle](../../.github/workflows/ci.yml) installe depuis le lockfile, lance ESLint et le build, puis exécute Playwright sur Chromium avec la pile Docker. Les scénarios existants sont dans [front/e2e](../../front/e2e). Les ajouts ci-dessous complètent ce socle.

| Domaine | Ajout proposé | Déclencheur et usage ACC |
|---|---|---|
| Tests unitaires | `vitest` et `@vitest/coverage-v8` | Dès le lot Devis. Tester la conversion des saisies XOF, les validations de formulaires et la présentation d’une erreur depuis une réponse API. Mesurer les branches métier selon NFR-24. Les décisions d’approbation et de commission restent testées côté Spring. [Couverture Vitest](https://vitest.dev/guide/coverage.html) |
| Tests de composants | `@testing-library/react`, `@testing-library/user-event` et `jsdom` | Au premier formulaire complexe. Tester l’ajout d’une offre, le focus d’erreur et la conservation de la saisie après conflit. Interroger par rôle et libellé. Tester le focus réel et les dialogues dans Playwright. [Interactions Testing Library](https://testing-library.com/docs/user-event/intro/) · [Environnements Vitest](https://vitest.dev/guide/features) |
| Simulation réseau | `page.route()` dans Playwright, `msw` optionnel | Simuler un 409 ou un délai côté navigateur pour les états difficiles à reproduire. Ajouter MSW lorsque des fixtures HTTP doivent servir à plusieurs suites ou à un catalogue de composants. Garder une suite critique avec Spring et PostgreSQL. |
| Contrat et E2E | OpenAPI + Playwright existant | Vérifier par API les droits et les projections, puis en navigateur les actions et messages. Étendre Playwright à Firefox, WebKit et Chrome mobile émulé pour la recette NFR-23. Garder un passage sur Safari et Chrome Android réels. |
| Accessibilité et rendu | Axe, clavier et captures Playwright ciblées | Recetter comparatif, dialogue, import et états d’erreur. Capturer quelques écrans stables avec fixtures maîtrisées. Les captures et axe sont complétés par une revue du focus, des annonces et du défilement. |
| Performance | `@lhci/cli` et analyse du build Vite | Établir un relevé sur connexion, registre et comparatif avec build de production et fixtures. Surveiller octets JS initiaux, nombre de requêtes et affichage du contenu utile. Fixer les seuils de CI après plusieurs mesures stables. [Configuration Lighthouse CI](https://github.com/GoogleChrome/lighthouse-ci/blob/main/docs/configuration.md) |
| Architecture du code | ESLint typé ciblé et génération OpenAPI | Évaluer `no-floating-promises` et `no-misused-promises` autour des mutations. Appliquer aux nouveaux modules après mesure du temps de lint. Quand un type OpenAPI est généré et versionné, ajouter une vérification de dérive en CI. |
| Formatage | `prettier` · optionnel | Préférer une configuration partagée si les revues accumulent des écarts de style. Isoler l’éventuel reformatage massif. |
| Catalogue UI | Storybook ou shadcn/ui selon le besoin | Storybook documente les variantes lorsqu’il existe un noyau partagé. Évaluer shadcn/ui pour les primitives de dialogue et de menu quand plusieurs parcours en bénéficient, avec les tokens et l’apparence ACC. |
| Exploitation | Rapports CI et observabilité frontend ciblée | Joindre trace et capture en échec avec des fixtures synthétiques. Si un besoin de suivi en production se confirme, vérifier la redaction des URL et des événements, puis collecter seulement route normalisée, version, résultat et durée. |

### Ordre d’adoption

1. **Lot Devis.** Ajouter Vitest avec une suite courte et réutiliser Playwright pour le conflit de révision, le refus d’auto-approbation et l’envoi confirmé. Après préparation, contrôler que le PDF exclut la commission et que son téléchargement rend les mêmes octets. Réutiliser les scripts lint et build en CI.
2. **Avant la recette.** Ajouter un passage multi-navigateurs ciblé et établir une référence de performance en production. Mesurer séparément le chargement sur le profil 3G de NFR-01, le p95 API de la recherche sur 1 000 prospects (NFR-02) et la durée du parcours devis jusqu’au PDF (NFR-03). Le score Lighthouse sert au suivi des régressions, avec une mesure chronométrée dédiée aux objectifs métier.
3. **Quand le besoin apparaît.** Ajouter les outils de simulation, catalogue, formatage et suivi si le flux de revue ou l’exploitation le justifie. Conserver les tests de droits et de transitions serveur, notamment avec des doutes sur l’affectation ou des actions concurrentes.

Pour le premier budget, prendre les mesures sur le build réel et conserver le navigateur, le profil réseau, les fixtures et les conditions de cache avec le rapport. Vérifier particulièrement le chargement différé des routes Devis, Import et Pilotage, les requêtes par colonne du pipeline et l’annulation des recherches devenues obsolètes. Garder l’[outillage de suivi du projet](../10-deploiement/04-monitoring.md) comme référence pour les mesures d’exploitation.
