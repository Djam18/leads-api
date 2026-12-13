# Reprendre le projet ACC

ACC transforme les réponses reçues de plusieurs assureurs en proposition de courtage. Le MVP couvre les comptes, les prospects et relances, le comparatif de devis et son approbation, le PDF client, le tableau de bord et l’import Excel. L’émission de polices, les sinistres et l’encaissement sont hors périmètre. Interface en français, montants entiers en XOF et dates métier en `Africa/Porto-Novo`.

## État de reprise · 13 décembre 2026

- **Base d’intégration `develop`** : socle Spring Boot et dossier de conception. **Prototype `feature/connexion`** : React, routes de connexion JWT et migration d’identité. Le [guide local](04-setup-technique/local.md) décrit PostgreSQL, Mailpit et les deux modes de démarrage.
- **Conçu** : le parcours de courtage et les choix d’exploitation de la démo sont documentés. La dernière revue a vérifié les liens locaux et les blocs Markdown des documents modifiés. Les tests applicatifs et l’exercice de restauration restent à vérifier dans leurs lots.
- **Prochain parcours à montrer** : [W-02, administration des comptes](05-ux-api/wireframes/W-02-utilisateurs.html), invitation et contrôle des droits. La [session serveur](03-architecture/06-authentication-decision.md) est la cible. Le JWT reste le mécanisme du prototype. Le [guide de démo](10-deploiement/05-demo-portfolio.md) décrit le mode local à 0 FCFA.
- **Pour reprendre l’implémentation** : situer le lot demandé dans le [plan MVP](superpowers/plans/2026-12-13-implementation-mvp.md), puis comparer ses exigences au code de la branche active et au contrat du prototype. L’administration des comptes, les invitations et les réinitialisations complètent le lot de connexion.
- **Pour un usage avec des données réelles** : les validations du cabinet, les formalités et les choix d’hébergement figurent dans les [notes de conformité](08-securite-conformite/02-compliance-notes.md).

## Où chercher selon la tâche

| Sujet | Documents de référence |
|---|---|
| Décision ou question en suspens | [Décisions D-001 à D-010](00-cadrage/06-key-decisions.md) · [Points ouverts](00-cadrage/07-open-points.md) |
| Pourquoi le design est plausible au Bénin | [Preuves publiques consultées le 13 décembre 2026](00-cadrage/11-product-evidence.md) · [Conformité en cas d’usage réel](08-securite-conformite/02-compliance-notes.md) |
| Devis, approbation, PDF, relances ou import | [Conception des parcours](03-architecture/05-workflow-design.md) · [États](02-modelisation/03-state-machines.md) · [Droits](02-modelisation/04-access-matrix.md) |
| Schéma, API ou test | [Données cibles](02-modelisation/01-data-dictionary.md) · [API cible](05-ux-api/04-api-contract.md) · [API du prototype](05-ux-api/openapi.yaml) · [Cas de test](07-tests/02-test-plan.md) |
| Exécuter, déployer ou restaurer | [Démarrage local](04-setup-technique/local.md) · [Topologie](03-architecture/04-deployment-topology.md) · [Reprise](10-deploiement/03-backup-restore.md) |

Les faits publics, les choix du cabinet fictif et les validations encore ouvertes se distinguent dans leurs documents respectifs. Mettre à jour la date et les trois ou quatre lignes de reprise lorsque l’état livré ou le prochain lot change. Consigner les décisions et leurs preuves à leur emplacement de référence pour éviter de recopier l’historique dans ce fichier.
