# Topologie cible

Le clone local est décrit dans le [guide de démarrage](../04-setup-technique/local.md). La cible d’hébergement du portfolio utilise un VPS et Docker Compose, avec des données synthétiques. Pour un cabinet réel, la localisation de tous les prestataires dépend du [dossier de conformité](../08-securite-conformite/02-compliance-notes.md).

```mermaid
flowchart LR
    U[Navigateur] -->|HTTPS| C[Caddy et fichiers React]
    M[Sonde externe] -->|HTTPS| C
    C -->|API même origine| A[Spring Boot]
    A --> P[(PostgreSQL 17)]
    A --> S[SMTP]
    P --> B[Sauvegarde chiffrée hors hôte]
```

- DNS pointe vers Caddy, qui termine TLS et sert les ressources React. Spring et PostgreSQL restent sur le réseau interne. Les fichiers statiques versionnés peuvent être mis en cache longtemps. Les réponses authentifiées et PDF sont privées et utilisent `Cache-Control: no-store`.
- L’interface et l’API partagent la même origine. Actuator et Swagger sont réservés aux contrôles internes de production. La sonde externe teste depuis l’extérieur un parcours de disponibilité avec des données synthétiques et un compte à privilèges limités. La vitalité mesure le processus. La disponibilité de l’API inclut PostgreSQL. Une défaillance SMTP déclenche une alerte sur la livraison des courriels de compte.
- Le VPS est un point unique de défaillance. L’objectif initial est une restauration testée sur un hôte neuf en quatre heures, à partir d’une copie âgée au plus de vingt-quatre heures. Planifier une interruption de maintenance tant qu’une seule instance sert le trafic.
- Le budget de référence est 30 000 XOF par mois. Évaluer l’offre VPS, le domaine, le stockage et le courriel ensemble avant tout engagement. Réexaminer le dimensionnement si le profil de charge ne tient pas ou si le temps de restauration mesuré dépasse l’objectif.

Voir [CI/CD](../04-setup-technique/ci-cd.md), [mise en service](../10-deploiement/01-deployment-procedure.md) et [supervision](../10-deploiement/04-monitoring.md).
