# Démontrer ACC avec un budget logiciel de 0 FCFA

## Mode de référence

Depuis un checkout de `feature/connexion`, démarrer la pile **locale** décrite dans le [guide local](../04-setup-technique/local.md) avec PostgreSQL et Mailpit, via Compose ou les services du poste. Cette option réutilise la machine et la connexion disponibles. Elle permet de voir la vraie interface, les réponses de l’API, les écritures en base et les messages de test. L’instance de démonstration contient des données synthétiques et des comptes dédiés.

| Besoin | Option | Limite à consigner |
|---|---|---|
| Démonstration complète en rendez-vous | Pile locale, partage d’écran et boîte Mailpit | Démarrer avant le rendez-vous. Vérifier la version et les identifiants de démonstration. |
| Prototype consultable à distance | Penpot, export statique ou Cloudflare Pages pour une présentation | L’aperçu statique ne fait aucune écriture métier. Préciser les parcours simulés. [Tarifs Penpot](https://penpot.app/pricing) · [Limites Pages](https://developers.cloudflare.com/pages/platform/limits/) |
| Démo distante à évaluer | Un service Docker Render réunissant le frontend et l’API sous une origine, PostgreSQL Neon Free | Montage à valider par un essai. Render met le service gratuit en veille après 15 min sans trafic. Le plan Neon est soumis à quotas. Vérifier le démarrage, les connexions, la mémoire, HTTPS et la persistance. [Render Free](https://render.com/docs/free) · [Docker sur Render](https://render.com/docs/docker) · [Plans Neon](https://neon.com/pricing) |
| Tests automatisés et preuve de build | Workflow GitHub Actions existant | Les runners standard sont gratuits pour les dépôts publics. Les usages privés sont soumis aux conditions du plan. [Facturation GitHub Actions](https://docs.github.com/en/billing/concepts/product-billing/github-actions) |

Offres vérifiées sur les pages officielles le 13 décembre 2026. Pour un partage distant, isoler la base démo, fournir des comptes nominaux de test et garder les interfaces d’administration de l’infrastructure privées. Les objectifs de disponibilité du cabinet sont traités dans la [topologie cible](../03-architecture/04-deployment-topology.md).

## Préparer et consigner une démo

1. Identifier le commit, démarrer la pile et vérifier la connexion. Préparer uniquement les données synthétiques dont le scénario dépend. Rejouer le parcours au moins une fois.
2. Pour revenir à l’état de départ, utiliser une base de démonstration isolée et recharger les données du scénario correspondant à la version. Confirmer le nom de la base avant toute réinitialisation. Les jeux prêts à rejouer seront versionnés avec leurs lots.
3. Montrer le scénario normal et un refus attendu. Faire essayer le parcours à la personne qui évalue le lot si elle est disponible.
4. Dans le [journal de l’incrément](../06-developpement/README.md), consigner date, commit, mode de démo, étapes, résultat des vérifications, retour et décision. Associer une capture ou une courte vidéo d’un jeu synthétique si la démo est asynchrone.

## Première démo sur `feature/connexion`

La connexion et l’écran de compte sont démontrables dans le prototype. Sur `develop`, ouvrir les wireframes pour une revue de conception. Le [lot authentification](../06-developpement/increment-01-auth.md) décrit la connexion valide, la restauration de session et la déconnexion. Le prochain lot doit permettre à un admin d’inviter un utilisateur et de vérifier ses droits. Les [wireframes W-02](../05-ux-api/wireframes/W-02-utilisateurs.html) présentent ce parcours à l’état de proposition.
