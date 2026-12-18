# ACC Visual Direction

**Portfolio reference · December 13, 2026.** The portal helps users find records, compare proposals and verify approvals. Use a clear hierarchy, explicit labels and stable cues. The reference palette starts with the existing sign-in screen and extends it to the first wireframes.

| Visual Role | Color | Use |
|---|---|---|
| Header `--navy` | `#102C42` | Firm identity and persistent navigation. White text. |
| Background `--paper` | `#F2F5F7` | Neutral surface behind forms and lists. |
| Primary text | `#142C3E` | Text on a light background. |
| Action `--action` | `#174B6D` | Primary button and links on light backgrounds. Use white button text. |
| Accent `--signal` | `#F4AA71` | Brand rule and secondary cue with a label. |
| Secondary text `--muted` | `#506576` | Supporting information on a light background. |
| Error | `#7D2424` | Error text on a light background and a recovery action. |

Pair status colors with text, such as “Actif”, “Invitation en attente” or “Échec de livraison”. Check color contrast and focus states on each implemented screen. Aim for AA contrast for demo components. [WCAG](https://www.w3.org/WAI/WCAG22/quickref/)

## Typography, Layout and Components

- Use a system font with Segoe UI preferred and 16 px body text. Align headings left on administration screens. Format XOF amounts in French and right-align numeric columns.
- Use spacing of 4, 8, 16, 24 and 32 px. Place filters and the primary list action above results. At narrow widths, wrap controls and move the action panel below the list.
- Start with the W-01 and W-02 button, input, password field, error message, accounts table, status and confirmation components. Show the label, focus, disabled, loading and error states as applicable. Verify accessible names, keyboard navigation and focus visibility.
- Keep verbs consistent across mockups, code and demo, such as “Inviter un utilisateur” followed by “Envoyer l’invitation”. Explain how to act on messages and keep status clear on small screens.

The current [CSS](../../front/src/styles.css) is the reference for implemented styles. The [wireframes](01-wireframes.md) document layouts for review. Record new visual roles or components here and link the panel to its story.

## HTML Mockups

The [mockups](02-mockups.md) use the reference palette. They add `#FFF1EF` for errors, `#E9F2F9` for pending states and `#E8F5EF` for success, each with a label. Focus uses a `#006998` outline on light surfaces. Navigation retains the navy header. Page titles range from 26 to 36 px, dense labels stay at 14 px or larger, and controls are at least 44 px high.

The comparison aligns criteria in shared rows and identifies the recommended offer in its column header. On narrow screens, keep the page in one column and scroll the table within its own region. Use one column for forms. Associate errors with their inputs, announce mutation outcomes, and restore focus when a dialog closes.
