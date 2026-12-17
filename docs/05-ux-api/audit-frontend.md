# Audit frontend ACC

Relevé du 15 décembre 2026 sur `feature/quote-drafts`. Le [contexte de reprise](../PROJECT-CONTEXT.md), les [stories](../01-specification/01-user-stories.md), les [personas](../01-specification/03-personas.md), les [critères](../01-specification/05-acceptance-criteria.md), les [états](../02-modelisation/03-state-machines.md), les [droits](../02-modelisation/04-access-matrix.md), les [décisions](../00-cadrage/06-key-decisions.md), le [parcours](../03-architecture/05-workflow-design.md), le [plan de tests](../07-tests/02-test-plan.md) et [OpenAPI](openapi.yaml) servent à confronter le périmètre cible à la branche.

## Écarts relevés avant conception

| Priorité | Constat et preuve | Conséquence pour la conception |
|---|---|---|
| Haute | US-01 prévoit un tableau de bord après connexion. [App.tsx](../../front/src/App.tsx) montre actuellement le panneau du compte à la racine, y compris pour la direction. | Accueil par rôle à préciser. |
| Haute | L’ancien inventaire W-03 à W-05 et W-09 à W-10 omettait les assistants et les admins. La matrice leur permet de travailler selon leurs affectations et droits. Le registre et les brouillons existent déjà dans le code. | Inclure les variantes de droits et les liens profonds interdits. |
| Haute | La matrice autorise l’admin à soumettre un devis, alors que la machine et le parcours réservent cette action au chargé et au responsable. La matrice réserve l’approbation au responsable distinct du soumissionnaire. | Arbitrage requis sur la soumission admin. Voir hypothèse H2. |
| Haute | Le [contrat narratif](04-api-contract.md) prévoit un PATCH global pour les relances et des routes globales pour les devis. OpenAPI publie une réalisation imbriquée par prospect, avec une action de clôture de relance. Les brouillons numérotés et la modification de validité existent. Les étapes ultérieures restent à contractualiser. | Câbler les écrans au contrat publié par lot. |
| Moyenne | [ProspectWorkspace.tsx](../../front/src/features/prospects/ProspectWorkspace.tsx) marque toujours « Prospects » comme page courante, y compris sur Pipeline et Retards. | Calculer `aria-current` à partir de la route active. |
| Moyenne | [QuoteDraftPanel.tsx](../../front/src/features/prospects/QuoteDraftPanel.tsx) regroupe les erreurs de lecture, création et édition et partage l’état de mutation entre toutes les lignes. | Donner un message et une reprise à l’action concernée. |
| Moyenne | [PipelineBoard.tsx](../../front/src/features/prospects/PipelineBoard.tsx) lance une requête par colonne et propose les deux transitions manuelles initiales au chargé. Le contexte court annonce le pipeline et les relances comme prochain incrément alors que ces vues existent dans la branche. | Documenter les transitions ultérieures et mesurer le coût sur 3G. |
| Moyenne | Le [catalogue d’erreurs](05-error-messages.md) est initial. Le message d’approbation parle d’envoi alors que l’approbation conditionne déjà la préparation. L’invite de doublon suppose une fiche accessible. La validation du PDF repose dans le texte sur la couleur rouge. | Prévoir des variantes contextuelles et des erreurs liées aux champs. |
| Moyenne | Les droits incluent assureurs, barèmes et journal global, absents de l’ancien inventaire. US-19 et US-20 étaient également absentes de ce dernier. CSV, affectation, archivage et liens de compte n’avaient pas chacun de vue recensée. | Inclure vues et sous-flux, avec référence métier lorsqu’il manque une story dédiée. |
| Faible | `per_page` est donné comme propriété de réponse dans les conventions du contrat, alors que le registre documente `perPage`. Le sommaire UX annonçait Figma et les notes de maquette Penpot. | Distinguer paramètres et propriétés. Retenir les maquettes HTML locales pour cette livraison. |

`devibe-scan front` a analysé 34 fichiers et relevé 0 occurrence. Ce résultat ne couvre ni le comportement ni l’accessibilité.

## Ambiguïtés et hypothèses de maquette

| Réf. | Information à confirmer | Hypothèse utilisée |
|---|---|---|
| H1 | Accueil du chargé et de l’assistant après connexion (US-01). | Le chargé ouvre le pipeline et l’assistant ouvre son registre. Direction et responsable ouvrent les volumes. |
| H2 | Soumission admin et périmètre précis des actions de relance selon le rôle. | Soumission par chargé et responsable. Retards en lecture pour le responsable et l’admin, conformément à la navigation existante. Actions de relance selon réponses de l’API. |
| H3 | OP-04, classeur réel et traitement synchrone ou asynchrone après mesure. | Modèle de démo défini par le parcours, état d’attente compatible avec les deux modes. |
| H4 | OP-06, logo et charte définitifs. | Identité textuelle ACC et palette du guide existant. |
| H5 | Contrat du journal global, attributs modifiables des assureurs, versionnement des taux, canaux d’envoi et traitement de l’autosauvegarde en conflit. | Filtres et champs minimaux, journal en lecture seule, aucun canal ou état de mutation activé en production avant publication du contrat correspondant. |
| H6 | Le périmètre exact de l’aperçu brouillon par rôle et les valeurs admises pour une fenêtre de pilotage. | Aperçu filigrané pour chargé et responsable. Sélecteur de mois et ventilation prévue par les contrats futurs. |

OP-01 et OP-02 concernent un usage réel. OP-03 reste une hypothèse de charge. OP-05 et OP-07 sont fixés pour la démo. OP-08 à OP-11 relèvent des décisions publiées.
