# Authentification du portail ACC

**Décision de conception cible · 13 décembre 2026.** Le prototype sur `feature/connexion` utilise le mécanisme décrit dans la première section. Sur `develop`, cette décision et le contrat de référence documentent la transition avant intégration du parcours. Le passage à la cible sera livré et testé dans un lot d’implémentation distinct, avant la première livraison publique de l’incrément.

## Connexion disponible sur `feature/connexion`

React garde un JWT d’accès de 15 minutes en mémoire. Le cookie `acc_refresh` transporte le jeton opaque de renouvellement et le serveur change sa valeur à chaque renouvellement réussi. Chaque requête protégée vérifie le JWT et consulte la session PostgreSQL. Les opérations qui manipulent le cookie exigent l’en-tête `X-ACC-Client` dans le périmètre du prototype. Voir le [contrat de référence](../05-ux-api/openapi.yaml).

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

Adapter React, Spring et OpenAPI dans le même lot. Préserver les utilisateurs et les hachages existants. Déployer d’abord le stockage de session et vérifier la migration Flyway avec un compte existant. À la bascule de la démo, révoquer les anciennes sessions et demander une reconnexion explicite. Documenter le retrait du contrat de renouvellement avant la première livraison publique. Si une version a déjà des consommateurs externes, prévoir une période de compatibilité et une notification avant de retirer une route publiée.

[OWASP · Sessions](https://cheatsheetseries.owasp.org/cheatsheets/Session_Management_Cheat_Sheet.html) · [OWASP · Mots de passe](https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html) · [OWASP · Autorisation](https://cheatsheetseries.owasp.org/cheatsheets/Authorization_Cheat_Sheet.html) · [Spring Security · CSRF](https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html)
