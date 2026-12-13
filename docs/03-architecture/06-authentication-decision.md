# Authentification du portail ACC

**Décision D-010 · 13 décembre 2026.** La branche `feature/auth-connexion-session` applique la session serveur au premier parcours de connexion. Le [contrat OpenAPI](../05-ux-api/openapi.yaml) décrit les routes disponibles.

## Mécanisme cible

| Option | Apport | Coût pour ACC |
|---|---|---|
| JWT d’accès et cookie de renouvellement | Format Bearer pour plusieurs types de clients et durée de vie courte de l’accès | Deux identifiants, renouvellement concurrent, clés de signature et consultation de la session pour la révocation immédiate |
| Session serveur avec cookie opaque | Un seul identifiant de session, révocation immédiate et droits vérifiés à la source | Dépôt de sessions et protection CSRF des écritures |
| Fournisseur OIDC | Fédération et intégration avec les politiques d’identité d’une organisation | Fournisseur, intégration et administration supplémentaires |

Retenir la **session serveur avec cookie opaque** pour le portail React et Spring sur la même origine. PostgreSQL héberge les sessions pour garder la révocation et la vérification des comptes accessibles après redémarrage. Utiliser les mécanismes standard de Spring Security pour la session, sa rotation à l’authentification et la protection CSRF des écritures de la SPA. Réexaminer OIDC si un cabinet exige l’intégration à son fournisseur d’identité ou si un deuxième client justifie une autre stratégie.

## Garanties attendues

- En HTTPS, utiliser un cookie de session `Secure`, `HttpOnly` et `SameSite=Lax`, sans attribut `Domain`. Le jeton CSRF est distinct du cookie d’authentification. Les requêtes GET ne modifient pas les données métier. Réponses authentifiées avec `Cache-Control: no-store` pour les données sensibles.
- Expiration après 8 h d’inactivité et limite absolue de 12 h pour le scénario ACC. Invalider la session à la déconnexion et révoquer les sessions concernées après un changement de mot de passe, de rôle ou une désactivation. Calculer le rôle et les droits sur le dossier côté serveur.
- Réponses de connexion et de réinitialisation génériques. Limiter les tentatives et exposer un signal interne de suivi. Les invitations et réinitialisations utilisent des liens à usage unique et à durée bornée. La cible retient Argon2id pour les nouveaux mots de passe avec un coût mesuré. Recalculer le hachage BCrypt à la prochaine connexion valide lors du passage à la cible. Évaluer la MFA des comptes privilégiés avant l’usage réel.
- Tester l’expiration, la révocation, la séparation des portefeuilles, l’absence ou l’invalidité du jeton CSRF et les mutations impliquant le dernier administrateur actif.

## Transition

Flyway crée les tables Spring Session et révoque les anciennes sessions JWT dans la migration `V2__server_sessions.sql`. Les comptes et leurs hachages restent en base. Les personnes connectées à l’ancien prototype doivent se reconnecter. React obtient le jeton CSRF auprès de `GET /api/v1/auth/csrf` avant la connexion ou la déconnexion. La connexion remplace la session anonyme par une nouvelle session et change le jeton CSRF associé.

[OWASP · Sessions](https://cheatsheetseries.owasp.org/cheatsheets/Session_Management_Cheat_Sheet.html) · [OWASP · Mots de passe](https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html) · [OWASP · Autorisation](https://cheatsheetseries.owasp.org/cheatsheets/Authorization_Cheat_Sheet.html) · [Spring Security · CSRF](https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html)
