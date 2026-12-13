# Supervision cible

Calculer l’objectif de disponibilité de 99 % sur le mois civil, pendant les créneaux de service en heure de Cotonou. Le scénario de démo retient lundi à vendredi de 07 h 30 à 18 h 30 et samedi de 07 h 30 à 12 h 30. Une sonde externe exécute toutes les minutes un parcours HTTPS de lecture protégé sur une fiche synthétique. Le SLI est la part des sondes attendues qui réussissent dans le délai de deux secondes. Les mesures manquantes et les interruptions de maintenance en créneau de service consomment le budget. Conserver les résultats bruts du mois.

| Signal | Alerte initiale | Première action |
|---|---|---|
| Lecture protégée indisponible | Deux échecs de sonde consécutifs | Vérifier depuis un autre point et ouvrir le [runbook](02-runbook.md). |
| Taux d’erreur API et latence | Suivre les erreurs et la p95 par route, vérifier le volume d’échantillons | Corréler avec le déploiement, les logs structurés et le pool PostgreSQL. |
| Disque, pool et travail de fond | Disque > 80 %, saturation persistante du pool, ou tâche SMTP en échec définitif | Identifier la ressource en cause et vérifier les traitements concurrents. |
| Sauvegarde | Dernière copie vérifiée âgée de 24 h ou plus | Relancer la sauvegarde et vérifier le résultat hors hôte. |

Les journaux d’exploitation contiennent des identifiants de corrélation, routes normalisées, temps et résultats. Les données de dossier, jetons et coordonnées restent dans leur périmètre applicatif. Tester la réception d’une alerte et désigner un contact avant ouverture réelle.
