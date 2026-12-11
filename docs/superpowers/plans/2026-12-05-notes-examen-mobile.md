# Notes d'examen Mobile 2 (420-5C4) — Plan

> **Pour les agents :** exécution par sous-agents (un sous-agent par dossier de cours), en parallèle.

**But :** produire un `.md` par dossier de cours (01–14 ; il n'y a pas de 08) avec une partie théorique et une partie pratique fidèles au prof.

**Architecture :** le texte des PDF est extrait dans `_texte_pdf/`. Les démos sont dans `cours/<dossier>/` (fichiers `.md` de démo et projets `_extrait`). Un guide de style commun (`notes/00 - Guide de style du prof.md`) fixe les conventions de code. Chaque sous-agent lit ses sources et écrit un seul fichier.

**Sources :** `cours/` (archive extraite), `_texte_pdf/*.txt`, `_texte_pdf/A2026_420-5C4-ST_SH.txt` (plan de cours).

## Contraintes globales

- Français. Aucun terme, aucune API ni aucun code inventé : tout vient des diapos, des démos ou du projet DemoFilms.
- Code conforme à `notes/00 - Guide de style du prof.md` (UiState data class, `_uiState`/`uiState`, `update { it.copy() }`, `viewModelScope.launch` + try/catch, Screen stateful + Content stateless, routes `@Serializable`, Application + `viewModelFactory`).
- Sortie : `notes/<nom exact du dossier>.md`.
- Structure : `# titre` → `## Partie 1 — Théorie` (définitions, concepts, comparaisons, pièges, questions d'examen possibles) → `## Partie 2 — Pratique` (dépendances Gradle/manifeste → modèle/data → repository → UiState → ViewModel → UI → branchement navigation/Application → checklist).

## Points à surveiller

1. Un dossier sans démo de code (01–04, 13, 14) : la partie pratique s'appuie sur le code des diapos et sur DemoFilms, jamais sur du code inventé.
2. Les démos `.md` peuvent être plus récentes que les diapos : en cas de conflit, suivre la démo et le signaler.
3. Les permissions (09, 10, 11, 12) : toujours indiquer la ligne du manifeste ET la demande à l'exécution si le cours le montre.
4. Les noms de dépendances et de versions sont copiés de la source, pas de mémoire.
5. Le code qui « relie » des morceaux (absent des sources) est marqué `// (ajout : liaison selon le style du prof)`.

---

### Tâche 1–13 : un fichier par dossier

Dossiers : 01 Intro + Kotlin · 02 Jetpack Compose · 03 Cycle de vie et programmation asynchrone · 04 MVVM · 05 Navigations, Menus et Dialogues · 06 SQLite et Room · 07 Migrations et API · 09 Services, tâches en arrière-plan et permissions · 10 Notifications et authentification · 11 Localisation et capteurs · 12 Intents implicites, deep links et sécurité · 13 Internationalisation et Accessibilité · 14 Débogage, performance et distribution.

- [ ] Lire le texte du PDF en entier, les démos du dossier, le guide de style.
- [ ] Écrire la partie théorique (chaque notion des diapos couverte).
- [ ] Écrire la partie pratique (étapes + code au style du prof).
- [ ] Auto-vérifier : chaque titre de diapo est couvert ; chaque bloc de code vient d'une source ou est marqué comme ajout.

### Tâche 14 : vérification

- [ ] Pour chaque fichier : présence des deux parties, couverture des diapos (échantillon), conformité au guide de style.
