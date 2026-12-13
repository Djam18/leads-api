# Procédure cible de déploiement

## Préparation

Identifier les images par version ou digest, vérifier la CI et effectuer le parcours de vérification en staging. Conserver la version d’application précédente. Produire une sauvegarde préalable et vérifier le manifeste et sa somme de contrôle. Prévoir une fenêtre de maintenance sur la cible à une seule instance.

## Déploiement

1. Arrêter les écritures sur la cible et préparer les nouvelles images et la configuration.
2. Démarrer la nouvelle version de l’API. La configuration Spring Boot exécute les migrations Flyway au démarrage. Attendre la fin de la migration et l’état prêt avant de rouvrir le trafic.
3. Vérifier la connexion, une lecture protégée et les parcours des lots déployés. Depuis le lot PDF, vérifier un document de démonstration préparé.
4. Enregistrer version, durée de l’interruption, résultat des vérifications et référence de sauvegarde.

## Retour arrière

Si le nouveau schéma reste compatible, remettre la version précédente de l’application puis vérifier les parcours. Pour une évolution incompatible, séparer l’ajout, la migration des données et le retrait de l’ancien schéma en plusieurs versions. Une restauration est une reprise de données distincte. Avant de l’engager, déterminer quelles écritures postérieures au point choisi seraient perdues, puis suivre le [plan de reprise](03-backup-restore.md).
