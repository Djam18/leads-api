# Plan de vérification du design

Scénarios cibles pour les lots concernés. Renseigner le résultat et la version dans le rapport de tests après exécution.

| Scénario | Résultat attendu |
|---|---|
| Session serveur et CSRF | Une connexion valide remplace la session anonyme. Un jeton CSRF absent ou invalide reçoit 403. La déconnexion, la durée absolue et l’inactivité mettent fin à la session. La réinitialisation, la désactivation et le changement de rôle révoquent les sessions concernées. |
| Administration des comptes | Inviter, activer, changer un rôle et désactiver un compte. Vérifier que le dernier admin actif reste protégé et qu’un compte non admin ne peut exécuter les actions. |
| Doublon béninois | Les formes nationale et internationale ont la même clé. Le mode historique transforme un ancien numéro béninois à huit chiffres. Hors portefeuille, le résultat ne divulgue aucun identifiant ni champ. |
| Écritures concurrentes sur coordonnées | Deux créations concurrentes avec la même clé et sans dérogation ne créent qu’un prospect. L’import réutilise cette règle. |
| Numérotation de devis | Des créations concurrentes restent uniques. La première création de l’année civile à Cotonou démarre une nouvelle séquence. |
| Approbation | 1 000 000 XOF exactement dispense d’approbation. Une offre à 1 000 001 XOF la déclenche même si elle n’est pas recommandée. Tester aussi auto-approbation, session sans droit et changement concurrent de révision. |
| Préparation, envoi et expiration | Une préparation seule ne compte pas dans le tableau de bord. Deux confirmations de la même préparation donnent un seul envoi. Vérifier l’échéance de la première offre et une acceptation concurrente avec l’expiration. |
| Document client | Extraire le texte du PDF et vérifier les champs publics. Utiliser des valeurs de commission distinctives et vérifier leur absence, ainsi que l’absence des notes internes. Les téléchargements du PDF final rendent les mêmes octets. |
| Commission et cohorte | L’offre acceptée fixe assiette et taux. Une nouvelle configuration conserve l’estimation passée. Une acceptation tardive alimente le mois du premier envoi, sous le propriétaire enregistré à cet envoi. |
| Import | Un fichier mêlant lignes valides et invalides produit un rapport repérable par ligne. Un rejeu concurrent du même fichier et du même mode produit un lot unique. Une panne avant validation de la transaction ne laisse aucun lot partiellement écrit. |
| Performance et résilience | Charger 1 000 prospects et utiliser un profil de 15 utilisateurs simultanés avec recherche et consultation pendant un import de 900 lignes. Relever latence p95, débit, erreurs et saturation. Tester le chargement initial en 3G simulée au p90. Rejouer le parcours PDF et calculer séparément le temps de saisie. |
| Reprise | Restaurer la démo sur un nouvel hôte à partir de la copie hors hôte. Mesurer l’âge du dernier état restauré et la durée jusqu’à la réussite des parcours critiques. |

Relier ces cas aux US et BR du lot lors de l’implémentation. Voir les [exigences non fonctionnelles](../01-specification/04-non-functional-requirements.md) et la [recette](../09-recette/01-uat-plan.md).

## Connexion

| Niveau | Cas automatisés |
|---|---|
| Amorçage | Base vide, normalisation de l’adresse, hachage Argon2id, configuration absente ou invalide, relance sans modification du compte, base contenant déjà un utilisateur. |
| Migration | Passage d’une base V1 peuplée à V2, conservation du compte et du hachage, révocation de l’ancienne session JWT. |
| API et PostgreSQL | Validation des saisies, erreur générique, verrouillage à cinq échecs, limite de 15 minutes, audit, migration BCrypt à la connexion, CSRF, restauration et révocation de session, expiration absolue et par inactivité. |
| Droits et révocation | Révocation après changement de rôle ou de mot de passe, désactivation et archivage. |
| Navigateur | Affichage et masquage du mot de passe, refus de connexion et formulaire encore utilisable, connexion, rechargement et déconnexion. |

Exécuter les tests Spring avec `mvn verify` dans `api/`. Le [guide local](../04-setup-technique/local.md) décrit l’exécution des tests navigateur avec un compte de test.

## W-02 · Administration des comptes

| Niveau | Cas automatisés |
|---|---|
| API et PostgreSQL | Liste filtrée et paginée, validation, doublons, invitation, livraison avec reprise bornée, réémission, activation, expiration et usage unique, réinitialisation, révocation, déverrouillage, désactivation et réactivation. |
| Droits et concurrence | Accès anonyme et non administrateur, CSRF manquant, protection du dernier administrateur sous mutations concurrentes, consommation concurrente d’un même lien. |
| Navigateur et SMTP | Invitation réelle dans Mailpit, remplacement du lien, activation, droits du compte activé, gestion du rôle et du statut, déverrouillage et réinitialisation, recherche sans résultat, navigation mobile, accès direct et rechargement de la page 2, filtres conservés, contrôles d’accessibilité Axe du registre et du formulaire. |

## Prospects · US‑05 à US‑09

| Niveau | Cas automatisés |
|---|---|
| API et PostgreSQL | Création, recherche et pagination sur 1 000 fiches, édition, version obsolète, historique, notes datées, effectifs santé, archivage et contenu de l’export CSV. |
| Droits et concurrence | Accès par portefeuille, affectation d’un assistant, export et archivage réservés à l’administrateur, CSRF, normalisation des coordonnées, masquage des doublons hors portefeuille, dérogation auditée et créations concurrentes. |
| Navigateur | Création, édition, persistance de la note après rechargement, dérogation, attribution, téléchargement CSV et archivage. Rechargement direct de la page 2, récupération d’un lien de pagination périmé et contrôle Axe du registre mobile. |
| Seed et export asynchrone | Seed rejouable avec conservation des modifications et archives. Demande d’export dédupliquée, contrôle CSRF, état persistant au rechargement, cloisonnement par administrateur, expiration du CSV, reprise après expiration du verrou et échec après trois tentatives. |
