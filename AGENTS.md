# ACC — Contexte pour Codex

ACC est un projet portfolio de courtage d’assurance pour un cabinet fictif à Cotonou. La démo utilise des données synthétiques. L’architecture cible est un monolithe Spring Boot (Java 21, Maven, Flyway), React/Vite/TypeScript et PostgreSQL 17. L’API REST est sous `/api/v1`.

## Reprendre une tâche

- Commencer par [le contexte court](docs/PROJECT-CONTEXT.md), puis ouvrir les sections liées à la demande. Chercher les symboles et identifiants avec `rg` avant d’élargir la lecture.
- Pour l’état livré, vérifier le code, les migrations, les tests et [OpenAPI publié](docs/05-ux-api/openapi.yaml). Pour la cible, suivre les [décisions](docs/00-cadrage/06-key-decisions.md) et le document métier du parcours. Les checklists du plan décrivent le travail prévu.
- Réutiliser [les preuves béninoises et les références produit](docs/00-cadrage/11-product-evidence.md). Rechercher à nouveau lorsqu’une source est insuffisante, qu’une information doit être actualisée ou que la demande l’exige.
- Si une décision change, corriger son document de référence et les documents directement concernés. Reporter dans le contexte court uniquement les faits nécessaires à une reprise. Pour un travail interrompu, résumer en quelques lignes le résultat, la vérification effectuée et le prochain point concret.
