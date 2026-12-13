# Plan de vérification du design

Scénarios cibles pour les lots concernés. Renseigner le résultat et la version dans le rapport de tests après exécution.

| Scénario | Résultat attendu |
|---|---|
| Session serveur et CSRF (cible) | Une écriture authentifiée avec un jeton CSRF valide est traitée. Sans jeton valide elle est refusée. La durée absolue et l’inactivité entraînent la déconnexion. La réinitialisation, la désactivation et le changement de rôle révoquent les sessions concernées. |
| Administration des comptes | Inviter, activer, changer un rôle et désactiver un compte. Vérifier que le dernier admin actif reste protégé et qu’un compte non admin ne peut exécuter les actions. |
| Session révoquée (prototype JWT) | Après déconnexion ou désactivation, un JWT de la session révoquée reçoit 401. Deux renouvellements concurrentiels du même jeton produisent un seul renouvellement valide. |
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
