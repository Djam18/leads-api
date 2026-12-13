# Développer un incrément frontend

## Démarrage et boucle de travail

Le frontend exécutable est sur `feature/connexion`. Sur `develop`, les wireframes permettent de préparer le lot et la CI vérifie le backend. Les commandes frontend ci-dessous s’appliquent à un checkout qui contient `front/package.json`.

1. Choisir une story, son acteur et un résultat démontrable. Ouvrir le [wireframe](../05-ux-api/01-wireframes.md), le [guide UI](../05-ux-api/03-style-guide.md) et l’opération [OpenAPI de référence](../05-ux-api/openapi.yaml). Si l’opération est future, préciser son contrat cible avec le backend avant de coder.
2. Démarrer les services selon le [guide local](local.md). Dans `front/`, lancer `npm ci` puis `npm run dev`. Le prototype exécute `npm run build` en CI, avec un contrôle TypeScript.
3. Garder les composants, hooks et types par fonctionnalité. Mettre la logique HTTP dans `front/src/api/`. Conserver styles partagés et rôles visuels cohérents avec le guide, sans dupliquer le contrôle d’accès serveur. Traiter résultat, attente, état vide et erreur récupérable.
4. Vérifier le parcours au clavier et sur ordinateur et petit écran. Lancer `npm run typecheck`, `npm run build` et `devibe-scan front` quand l’outil est installé. Si une vérification manque, préciser ce qui a été exécuté et le blocage dans le journal du lot.

## Outillage par besoin

| Outil | Usage |
|---|---|
| Penpot et exports versionnés | Wireframes et prototype de la story, exemples d’états discutés et lien depuis l’inventaire. |
| Vite, TypeScript, npm, DevTools | Boucle locale et inspection des requêtes, du rendu et des erreurs. npm et son fichier de verrouillage restent la référence du dépôt. |
| OpenAPI et Swagger UI | Vérifier les charges utiles, les droits et les réponses attendues. Le contrat publié suit les opérations implémentées. |
| Playwright | Ajouter un parcours navigateur lorsque la fonctionnalité peut être démontrée de bout en bout. Vérifier un comportement visible et conserver la trace en cas d’échec. [Documentation](https://playwright.dev/docs/intro) |
| Vitest | Introduire lorsqu’une règle ou une interaction gagne à être vérifiée isolément. [Documentation](https://vitest.dev/guide/) |
| Lighthouse et vérification manuelle | Mesurer le chargement et repérer les problèmes d’accessibilité. Faire aussi un parcours clavier et vérifier l’ordre du focus. [Documentation](https://developer.chrome.com/docs/lighthouse/overview/) |
| Storybook | Introduire lorsqu’un catalogue d’états réutilisés devient utile. [Documentation](https://storybook.js.org/docs) |

Le build TypeScript est en place sur la branche du prototype. Playwright, Vitest et Storybook sont des choix proposés pour les futurs lots. Un catalogue partagé se justifie une fois que les mêmes champs, messages, boutons et tableaux servent plusieurs écrans.

## Preuve de progression

Terminer chaque lot avec l’écran, les opérations API, les migrations et les tests qui lui sont nécessaires. Relier le wireframe ou la capture, la version et le résultat vérifié au [journal de l’incrément](../06-developpement/README.md). Voir aussi le [guide de démo](../10-deploiement/05-demo-portfolio.md).
