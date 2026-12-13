# Direction visuelle ACC

**Référence portfolio · 13 décembre 2026.** Le portail sert à retrouver des dossiers, comparer des propositions et vérifier qui a approuvé quoi. Une hiérarchie lisible, du texte explicite et des repères stables priment sur la décoration. La palette de référence reprend l’écran de connexion existant et l’étend aux premiers wireframes.

| Rôle visuel | Couleur | Usage |
|---|---|---|
| En-tête `--navy` | `#102C42` | Identité du cabinet et navigation stable. Texte blanc. |
| Arrière-plan `--paper` | `#F2F5F7` | Appui neutre derrière formulaires et listes. |
| Texte principal | `#142C3E` | Texte sur fond clair. |
| Action `--action` | `#174B6D` | Bouton principal et liens sur fond clair. Bouton avec texte blanc. |
| Accent `--signal` | `#F4AA71` | Filet d’identité et repère secondaire accompagné d’un libellé. |
| Texte secondaire `--muted` | `#506576` | Information complémentaire sur fond clair. |
| Erreur cible | `#7D2424` | Texte d’erreur sur fond clair et action de récupération. |

Une couleur d’état est associée à un texte, par exemple « Actif », « Invitation en attente » ou « Échec de livraison ». Vérifier le contraste des paires et les états de focus dans chaque écran implémenté. Viser AA pour le contraste des composants de la démo. [WCAG](https://www.w3.org/WAI/WCAG22/quickref/)

## Typographie, disposition et composants

- Police système avec Segoe UI en tête et taille de corps de 16 px. Titres alignés à gauche sur les écrans de gestion. Montants en XOF affichés en français, colonnes numériques alignées à droite.
- Espacements de référence de 4, 8, 16, 24 et 32 px. Les listes placent les critères et l’action principale au-dessus des résultats. Sur un écran étroit, les commandes se replient et le panneau d’action passe sous la liste.
- Premiers composants à documenter à partir de W-01 et W-02 : bouton, champ, champ mot de passe, message d’erreur, tableau de comptes, statut et confirmation. Pour chacun, montrer le libellé, le focus, l’état désactivé, le chargement et l’erreur selon les cas. Vérifier les noms accessibles, la navigation au clavier et la visibilité du focus.
- Employer les mêmes verbes entre maquette, code et démo, par exemple « Inviter un utilisateur » puis « Envoyer l’invitation ». Les messages expliquent l’action possible et les états restent compréhensibles sur petit écran.

Le CSS du prototype, dans `front/src/styles.css` sur `feature/connexion`, est la référence pour ce qui y est implémenté. Les [wireframes](01-wireframes.md) documentent les dispositions à discuter. Quand une maquette Penpot introduit un nouveau rôle visuel ou un composant, reporter le choix ici et relier le fichier à la story du lot.
