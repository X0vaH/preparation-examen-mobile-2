# 02 - Jetpack Compose

> Cours #2 (diapos « Introduction Jetpack Compose », S. Huot) + code Compose de référence du projet démo **DemoFilms**.
> Plan de cours : semaine 2-3 « Jetpack Compose », semaine 4 « Jetpack Compose avancé », semaine 5 « Navigation et interface avancée avec Compose ».

**Sommaire**

- Partie 1 — Théorie
  1. Structure d'un projet Android Studio Kotlin
  2. Impératif vs déclaratif
  3. Et les fragments ?
  4. Structure d'une application Compose (paquets, point d'entrée)
  5. `@Composable`, composition, recomposition
  6. Composables de base : `Text`, `Button`, `Image`, `Icon`
  7. Conteneurs : `Column`, `Row`, `Box`
  8. `Card`
  9. `LazyColumn` + `items`
  10. `Modifier` (catégories, ordre d'enchaînement)
  11. `@Preview`
  12. État : `remember` + `mutableStateOf`
  13. Éléments vus dans la démo : `Scaffold`, `TopAppBar`, `FloatingActionButton`, `Surface`, `DropdownMenu`, `AlertDialog`, `CircularProgressIndicator`, `OutlinedTextField`
  14. Thème Material 3 (`Color.kt`, `Theme.kt`, `Type.kt`)
  15. Ressources texte (`stringResource`)
  16. Les 7 bonnes pratiques (+ écran stateful / contenu stateless)
  17. Divergences diapos ↔ démo
  18. Questions d'examen possibles
- Partie 2 — Pratique : construire un écran dans un squelette

---

## Partie 1 — Théorie

### 1. Structure d'un projet Android Studio Kotlin

| Élément (vue Android) | Contenu / rôle |
|---|---|
| `manifests` | `AndroidManifest.xml` : déclare les composants essentiels (activités, services), les **permissions** (Internet, caméra) et la configuration globale. |
| `kotlin+java` | Code source par **paquets** : logique métier, classes, composants d'interface, tests unitaires et d'intégration. |
| `res` | Ressources non-code : images/icônes (`drawable`), interfaces XML (`layout`), chaînes, couleurs et thèmes (`values`), médias (`raw`). |
| `ui.theme` | (Projets Compose) configuration du thème visuel : couleurs, typographies, formes, règles `MaterialTheme`. |
| `keepRules` | `proguard-rules.pro` (règles R8) : classes/méthodes à **ne pas** optimiser, obfusquer ou supprimer en version **Release**. |
| Gradle Scripts (Project) | `build.gradle.kts` racine : dépôts, dépendances globales, plugins communs à tout le projet. |
| Gradle Scripts (Module :app) | `build.gradle.kts` du module : paramètres propres à l'app (SDK cible, version, dépendances de bibliothèques externes). |

Capture de la diapo 003 : le gabarit **« Empty Activity »** de l'assistant de création de projet d'Android Studio (vignette : écran de téléphone avec barre d'application verte et logo Jetpack Compose), c'est-à-dire le modèle de projet Kotlin + Jetpack Compose utilisé dans le cours. *Source : diapo 003*

Capture de l'arborescence (vue Android) d'un projet neuf `demostruct` :

```
app
├── manifests
│   └── AndroidManifest.xml
├── kotlin+java
│   ├── cstjean.mobile2.demostruct
│   │   ├── ui.theme
│   │   │   ├── Color.kt
│   │   │   ├── Theme.kt
│   │   │   └── Type.kt
│   │   └── MainActivity.kt
│   ├── cstjean.mobile2.demostruct (androidTest)
│   └── cstjean.mobile2.demostruct (test)
├── res
│   ├── drawable
│   ├── mipmap
│   ├── values
│   └── xml
└── keepRules
Gradle Scripts
├── build.gradle.kts (Project: demostruct)
├── build.gradle.kts (Module :app)
├── gradle.properties (Project Properties)
├── gradle-wrapper.properties (Gradle Version)
├── libs.versions.toml (Version Catalog "libs")
├── local.properties (SDK Location)
└── settings.gradle.kts (Project Settings)
```
*Source : diapo 004 (capture d'écran)*

- Dans un projet Compose neuf, `res` ne contient **pas de dossier `layout`** (drawable, mipmap, values, xml seulement) : l'UI est en Kotlin. Le texte de la diapo mentionne `layout` de façon générale.
- Les tests sont dans deux paquets distincts : `(androidTest)` (tests instrumentés) et `(test)` (tests unitaires).
- `libs.versions.toml` = **catalogue de versions** (`libs`) utilisé par les `build.gradle.kts` (`libs.androidx...`).

**Piège** : ne pas confondre le `build.gradle.kts` **projet** (plugins/dépôts globaux) et celui du **module :app** (où l'on ajoute les `implementation(...)`).

### 2. Approche impérative vs déclarative

- **Impérative** (Mobile 1, XML + code) : on décrit **comment** modifier l'interface **étape par étape** quand l'état change. Positionnement précis dans le XML, `findViewById`, écouteurs, mise à jour manuelle des vues. Réutilisation via **fragments**. Possible en Java comme en Kotlin.
- **Déclarative** (Compose, ce cours) : on décrit **ce que l'interface doit être pour un état donné** (le **quoi** plutôt que le **comment**). Code d'interface écrit **directement en Kotlin**, **plus de XML**. Le système **régénère** (recompose) l'interface quand l'état change.

| | Impératif (XML) | Déclaratif (Compose) |
|---|---|---|
| Langage d'UI | XML + Java/Kotlin | Kotlin seulement |
| Mise à jour | Manuelle (`counterText.text = ...`) | Automatique (recomposition quand l'état change) |
| Accès aux vues | `findViewById<TextView>(R.id.counterText)` | Aucun : on appelle des fonctions |
| Activité | `AppCompatActivity` + `setContentView(R.layout...)` | `ComponentActivity` + `setContent { ... }` |
| Réutilisation | Fragments | Fonctions composables |

Exemple impératif :

```kotlin
class MainActivity : AppCompatActivity() {
    private var count = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val counterText = findViewById<TextView>(R.id.counterText)
        val button = findViewById<Button>(R.id.incrementButton)

        // Manipulation explicite : on écoute le clic et on modifie la vue manuellement
        button.setOnClickListener {
            count++
            counterText.text = "Compteur : $count"
        }
    }
}
```
*Source : diapo 02, « Exemple de programmation impérative »*

Exemple déclaratif équivalent :

```kotlin
@Composable
fun CounterScreen() {
    var count by remember { mutableStateOf(0) }

    Column {
        Text(text = "Compteur : $count")

        Button(onClick = { count++ }) {
            Text("Incrémenter")
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            // 2. Appel du composable importé
            CounterScreen()
        }
    }
}
```
*Source : diapo 02, « Exemple de programmation déclarative »* (dans la diapo le fichier s'appelle `ui/screens/CounterScreen.kt` mais le `package` indiqué est `...ui.components` — incohérence de la diapo.)

### 3. Et les fragments ?

- Les fragments **existent toujours**, mais Google les présente comme une technologie de l'**ancienne approche (impérative)** à éliminer à terme.
- Puisque les composables peuvent être construits pour être **réutilisés**, il n'y a plus de raison de garder les fragments — **à condition** de respecter les bonnes pratiques (section 16).

### 4. Structure d'une application Compose

- Les **Activity** dans le paquet principal, ex. `cstjean.mobile2.monprojet`.
- Les **composantes** (éléments réutilisables) dans `...ui.components`.
- Les **écrans complets** dans `...ui.screens`.
- Éventuellement des paquets pour les **data class** et les **viewmodel**.
- Le **point d'entrée demeure l'Activity**, via **`setContent`**. Tout ce qui est dans `setContent` est constitué de **fonctions composables**.

Dans la démo :

```kotlin
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DemoFilmsTheme {
                DemoFilmsApp()
            }
        }
    }
}
```
*Source : DemoFilms MainActivity.kt*

Arborescence de la démo (paquet `cstjean.mobile2.demofilms`) : `data/`, `repository/`, `viewmodel/`, `ui/DemoFilmsApp.kt`, `ui/navigation/`, `ui/screens/` (`MediaScreen`, `MediaDetailsScreen`, `CreateFilmScreen`, `AboutScreen`), `ui/components/` (`MediaCard`, `BtnDetails`), `ui/theme/` (`Color.kt`, `Theme.kt`, `Type.kt`). *Source : DemoFilms, guide de style §1*

### 5. `@Composable`

- Une **fonction composable** décrit **une portion de l'interface**.
- Elle doit être précédée de l'annotation **`@Composable`**.
- Elle ne peut être appelée **que depuis un contexte de composition** (une autre fonction `@Composable` ou `setContent { }`).
- Elle peut être **recomposée automatiquement** lorsque ses données changent.

**Pièges** : appeler un composable depuis une fonction normale (ex. `onClick`, `ViewModel`) → erreur de compilation. Une fonction composable ne « retourne » pas de vue : elle **émet** de l'UI (type de retour `Unit`). Nom en **PascalCase** (`MediaCard`, `MediaScreen`).

### 6. Composables de base

| Composable | Rôle | Exemple |
|---|---|---|
| `Text("...")` | Afficher du texte | `Text("Détails")` |
| `Button(onClick = {...}) { Text("...") }` | Bouton cliquable ; le **contenu** (souvent un texte) est passé en **lambda** | `Button(onClick = onClick) { Text("Détails") }` |
| `Image(painter = ..., contentDescription = ...)` | Affiche une image ; la description sert à l'**accessibilité** | `Image(painter = painterResource(id = R.drawable.ic_local_movies_24), contentDescription = "Affiche du film")` |
| `Icon(imageVector = ..., contentDescription = ...)` | Affiche une icône, **teintée automatiquement selon le thème** ; description pour l'accessibilité | `Icon(imageVector = Icons.Filled.Star, contentDescription = "Étoile", tint = Color(0xFFBD8328))` |

*Source : diapo 02, « Composable de base »*

**`Image` vs `Icon`** : `Image` affiche une ressource (`painterResource(id = R.drawable...)`) telle quelle ; `Icon` affiche un vecteur (`Icons.Filled.Star`, `Icons.Default.Add`…) teinté selon le thème (modifiable avec `tint`). Les deux exigent `contentDescription`.
**`Icons.Default` = `Icons.Filled`** (la démo utilise les deux écritures). Les icônes comme `Movie`, `Info` exigent la dépendance `material-icons-extended`. Les icônes « directionnelles » sont sous `Icons.AutoMirrored.Filled.ArrowBack`.

Autres boutons vus dans la démo : `IconButton(onClick = ...) { Icon(...) }` (bouton-icône dans une barre), `TextButton(onClick = ...) { Text(...) }` (boutons d'un `AlertDialog`).

### 7. Conteneurs (layouts de base) : `Column`, `Row`, `Box`

Au lieu de nombreux types de layouts (`GridLayout`, `TableLayout`, `RelativeLayout`…), on **imbrique** des éléments dans des conteneurs.

| Conteneur | Organisation | Cas d'usage |
|---|---|---|
| `Column` | Alignement **vertical**, de haut en bas | Listes simples, formulaires, empilement de textes |
| `Row` | Alignement **horizontal**, de gauche à droite | Barres d'outils, icône + texte côte à côte |
| `Box` | **Superposition** en profondeur (axe des Z) | Badge sur une icône, texte sur une image |

*Source : diapo 02*

```kotlin
Column {
    Text(titre, fontWeight = FontWeight.Bold)
    Text("Année : ${annee}")
    Row {
        Icon(
            imageVector = Icons.Filled.Star,
            contentDescription = "Évaluation (étoile)",
            tint = Color(0xFFBD8328),
            modifier = Modifier.size(15.dp)
                .align(Alignment.CenterVertically)
        )
        Text("${note}",
            modifier = Modifier.padding(start = 4.dp))
    }
    BoutonDetails(
        onClick = {
            println("Film : ${titre}")
        }
    )
}
```
*Source : diapo 02, « Conteneurs – layouts de base »*

Paramètres d'alignement utilisés dans la démo :

```kotlin
Column(
    modifier = Modifier.fillMaxSize(),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center
) { ... }
```
*Source : DemoFilms AboutScreen.kt*

- `verticalArrangement` (Column) : répartition **sur l'axe principal** (`Arrangement.Center`, `Arrangement.spacedBy(16.dp)`).
- `horizontalAlignment` (Column) : alignement **sur l'axe secondaire** (`Alignment.CenterHorizontally`).
- Dans une `Row`, un enfant peut s'aligner verticalement avec `Modifier.align(Alignment.CenterVertically)` ; dans une `Column`, un enfant avec `Modifier.align(Alignment.End)` (bouton « Créer » de `CreateFilmScreen`).

**Piège** : `Alignment.CenterVertically` n'existe que dans le scope d'une `Row`, `Alignment.CenterHorizontally` dans celui d'une `Column`.

### 8. `Card`

- Conteneur avec **élévation (ombre)** et **coins arrondis** par défaut.
- Sert à **regrouper visuellement un bloc de contenu** (ex. fiche de produit).
- On structure l'intérieur avec `Column`, `Row`, etc.
- Propriétés modifiables à l'initialisation :
  - `elevation = CardDefaults.cardElevation(defaultElevation = 15.dp)`
  - `shape = CutCornerShape(15.dp)`
  - `colors = CardDefaults.cardColors(containerColor = Color.LightGray)`

```kotlin
@Composable
fun ProductCard(film: Film) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 15.dp),
        shape = CutCornerShape(15.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.LightGray
        )
    ){
        Row(
        ){
            // Affiche du film
            Column {
                // Informations descriptives du film (titre, année, évaluation)
                // Bouton pour accéder aux détails du film
            }
        }
    }
}
```
*Source : diapo 02, « Conteneurs – Card »*

Rendu montré (diapo 017, capture) : une carte **gris pâle** aux **coins coupés en biseau** (effet de `CutCornerShape(15.dp)`), avec à gauche l'icône de pellicule (affiche), et à droite en colonne : **« Interstellar »** (gras), « Année : 2014 », une **étoile dorée** suivie de « 8.7 » (aucun libellé « Note : »), puis le bouton arrondi **« Détails »**. *Source : diapo 017*

Version réelle de la démo → voir `MediaCard` en Partie 2 (utilise `Modifier.shadow(elevation = 15.dp)` au lieu de `CardDefaults.cardElevation`, et pas de `colors`).

### 9. `LazyColumn` + `items`

- Ne charge **que les éléments visibles à l'écran** → évite de charger tous les éléments en mémoire quand la liste est très longue. (La diapo écrit « permet donc de charger tous les éléments » : coquille, le sens est *de ne pas* tous les charger.)
- Équivalent Compose du **`RecyclerView`** (Mobile 1), mais **sans Adapter ni XML** d'élément à répliquer : on fournit **la liste de données** et **le composable à afficher pour chaque case**.

```kotlin
@Composable
fun ListeFilms(films: List<Film>) {
    LazyColumn(
        contentPadding = PaddingValues(top = 45.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(16.dp)
    ){
        items(films) { film ->
            FilmCard(film)
        }
    }
}
```
*Source : diapo 02, « LazyColumn »*

Rendu montré (diapo 019, capture) : trois cartes identiques en structure, **empilées verticalement** avec un petit espace entre elles (`spacedBy(8.dp)`) : « Interstellar / Année : 2014 / ★ 8.0 », « The Matrix / Année : 1999 / ★ 9.0 », « Dune / Année : 2021 / ★ 7.0 », chacune avec son bouton « Détails ». → **un seul composable de carte, répété pour chaque élément de la liste** par `items`. *Source : diapo 019*

| | `Column` | `LazyColumn` | `RecyclerView` (Mobile 1) |
|---|---|---|---|
| Éléments composés | Tous | Seulement les visibles | Seulement les visibles (recyclage) |
| Défilement | Non (sauf modifier de défilement) | Oui, intégré | Oui |
| Code requis | Boucle / enfants directs | `items(liste) { ... }` | Adapter + ViewHolder + XML d'item |
| Usage | Peu d'éléments, formulaires | Listes longues/dynamiques | Ancienne approche |

**Pièges** : `items` doit être importé (`androidx.compose.foundation.lazy.items`) sinon la version avec `Int` est choisie → erreur de type. `contentPadding` = marge **à l'intérieur** de la zone défilante ; `Modifier.padding` = marge autour du composant. Dans la démo, le `contentPadding = PaddingValues(top = 45.dp)` est **commenté** car le `Scaffold`/`TopAppBar` gère déjà l'espace (« Ce padding ne sera plus nécessaire avec le menu »).

### 10. `Modifier`

Définition du prof : un **singleton** qui permet de créer des **décorateurs** pour des composables **sans en modifier l'implémentation**. Il définit principalement :

1. **Dimensionnement et espacement** : largeur, hauteur, padding.
2. **Rendu visuel et découpe** : arrière-plan, bordures, élévation, transparence, clipping.
3. **Alignement et positionnement** : alignement vertical/horizontal, décalage.
4. **Événements et accessibilité** : zone cliquable, défilement.

| Catégorie | Modificateurs clés | Effet |
|---|---|---|
| Dimensions | `.fillMaxWidth()`, `.size(50.dp)`, `.height(100.dp)` | Taille : toute la largeur ou taille fixe |
| Espaces | `.padding(16.dp)` | Espace autour / à l'intérieur |
| Style visuel | `.background(Color.Blue)`, `.clip(CircleShape)`, `.border(...)` | Fond, découpe de forme, bordure |
| Interactions | `.clickable { ... }`, `.scrollable(...)` | Réagit aux gestes |
| Alignement | `.align(Alignment.CenterHorizontally)` | Déplace le composant dans son parent |

*Source : diapo 02.* Aussi vus dans la démo : `.fillMaxSize()`, `.shadow(elevation = 15.dp)`, `.padding(start = 4.dp)`, `.padding(innerPadding)`.

**L'ordre d'enchaînement compte** :

```kotlin
Text(                              Text(
    text = "Cliquez ici",              text = "Cliquez ici",
    modifier = Modifier                modifier = Modifier
        .padding(16.dp)                    .clickable { }
        .clickable { }                     .padding(16.dp)
)                                  )
```
*Source : diapo 02, « Modifier »* — Le prof conclut : (gauche) padding **avant** `clickable` → « toute la zone est cliquable » ; (droite) `clickable` **puis** padding → « seul le texte est cliquable ».
⚠️ Ce sont **les conclusions de la diapo** ; c'est ce qu'il faut répondre à l'examen. Retenir le principe : **chaque modificateur s'applique au résultat des précédents**, donc inverser l'ordre change le résultat.

**Pièges** : `dp` pour les dimensions, `sp` pour les tailles de texte (`Type.kt`). Un composable réutilisable doit **recevoir** un `modifier: Modifier = Modifier` et l'appliquer sur son élément racine (`modifier.fillMaxSize()`) — ne pas repartir de `Modifier` sinon on perd ce que l'appelant a passé (ex. le `innerPadding` du `Scaffold`).

### 11. `@Preview`

- Une fonction annotée **`@Preview`** (et `@Composable`) affiche un **rendu dans l'éditeur sans lancer l'émulateur**.
- Avantages : réduit l'attente pour valider l'UI ; permet de voir de **petites portions** (composables réutilisables) ; permet de valider différents **scénarios** (état particulier, mode sombre, langues, tailles d'écran).
- **Plusieurs `@Preview`** possibles dans un même fichier, et plusieurs annotations sur une même fonction.

Paramètres vus : `showBackground = true`, `showSystemUi = true`, `name = "..."`, `uiMode = AndroidUiModes.UI_MODE_NIGHT_YES` (mode sombre).

```kotlin
@Preview(showBackground = true, name = "Fiche d'un film")
@Composable
fun FilmCardPreview() {
    GestionFilmsTheme {
        FilmCard(FakeFilmData.fullList[0])
    }
}

@Preview(showBackground = true,
    showSystemUi = true,
    name = "Liste avec deux films")
@Preview(name = "Liste avec fond sombre",
    uiMode = AndroidUiModes.UI_MODE_NIGHT_YES,
    showBackground = true)
@Composable
fun FilmsListPreviewBasic() {
    GestionFilmsTheme {
        FilmsList(FakeFilmData.basicList)
    }
}
```
*Source : diapo 02, « @Preview »* (`FakeFilmData.basicList` n'existe pas dans DemoFilms : seulement `fullList`.)

Rendus dans le panneau d'aperçu (diapo 024, 3 captures) — chaque aperçu est **titré par son `name`, suivi du nom de la fonction** quand il est seul :

| Titre affiché | Effet des paramètres |
|---|---|
| « Fiche d'un film - FilmCardPreview » | Une seule carte (Interstellar / 2014 / ★ 8.0) sur fond (`showBackground = true`). |
| « Liste avec deux films » | `showSystemUi = true` → l'aperçu affiche la **barre d'état du téléphone** (heure « 15:00 », icônes Wi-Fi/batterie) ; deux cartes (Interstellar 2014, The Matrix 1999). |
| « Liste avec fond sombre » | `uiMode = UI_MODE_NIGHT_YES` → **thème sombre** : fond et cartes foncés, textes clairs, bouton « Détails » bleu pâle. Mêmes deux films. |

→ Les deux `@Preview` empilés sur `FilmsListPreviewBasic` produisent **deux aperçus distincts** de la même fonction. *Source : diapo 024*

**Pièges** : envelopper l'aperçu dans le **thème de l'app** (`DemoFilmsTheme { }`) pour avoir les bonnes couleurs ; une preview ne peut pas recevoir de paramètres → on passe des **données factices** (`FakeFilmData`) et des lambdas vides/`println`. On prévisualise de préférence le composable **stateless** (ex. `MediaList`), pas l'écran qui crée un ViewModel.

### 12. État : `remember` + `mutableStateOf`

```kotlin
var count by remember { mutableStateOf(0) }
```
*Source : diapo 02, CounterScreen*

- `mutableStateOf(valeur)` : crée un **état observable** ; quand sa valeur change, les composables qui le lisent sont **recomposés**.
- `remember { }` : **conserve** la valeur entre les recompositions (sinon elle serait recréée à chaque recomposition, donc remise à 0).
- `by` (délégation) : on lit/écrit `count` directement (au lieu de `count.value`). Requiert les imports `androidx.compose.runtime.getValue` et `setValue` (la diapo importe `androidx.compose.runtime.*`).

Utilisation dans la démo — état **local d'UI** seulement (menu ouvert, dialogue affiché) :

```kotlin
// Force donc une recomposition si la valeur change.
var menuOuvert by remember { mutableStateOf(false) }
```
*Source : DemoFilms MediaScreen.kt (MediaTopAppBar)*

```kotlin
var afficherConfirmation by remember { mutableStateOf(false) }
```
*Source : DemoFilms MediaDetailsScreen.kt*

| | `remember { mutableStateOf() }` | `viewModel.uiState.collectAsStateWithLifecycle()` |
|---|---|---|
| Où vit l'état | Dans le composable | Dans le ViewModel (`StateFlow`) |
| Pour quoi | État d'UI éphémère (menu, dialogue) | Données de l'écran (liste, chargement, erreur) |
| Survit à une rotation | Non | Oui (le ViewModel survit) |

**Pièges** : `var` (pas `val`) avec `by` pour pouvoir modifier ; oublier `remember` → l'état est réinitialisé ; mettre des données métier dans `remember` au lieu du ViewModel.

**State hoisting (remonter l'état)** — le terme n'apparaît pas dans les diapos, mais c'est le patron des bonnes pratiques 2-3 et de la démo : le composable **ne possède pas** l'état ; il **reçoit la valeur en paramètre** et **signale les événements par des lambdas**. Ex. `MediaTopAppBar(onSortByTitle: () -> Unit, ...)`, `CreateFilmContent(uiState, onTitreChange: (String) -> Unit, ...)`, `MediaCard(titre, annee, note, onDetailsClick)`. → composable **stateless**, réutilisable et prévisualisable.

### 13. Composables vus dans la démo

| Composable | Rôle | Paramètres utilisés |
|---|---|---|
| `Scaffold` | Squelette d'écran Material : place barre du haut, barre du bas, FAB, et donne `innerPadding` au contenu | `topBar = { }`, `bottomBar = { }`, `floatingActionButton = { }`, contenu `{ innerPadding -> }` |
| `TopAppBar` | Barre du haut (exige `@OptIn(ExperimentalMaterial3Api::class)`) | `title = { Text(...) }`, `navigationIcon = { IconButton {...} }`, `actions = { ... }` |
| `FloatingActionButton` | Bouton d'action flottant (ex. ajouter) | `onClick`, contenu `Icon(Icons.Default.Add, ...)` |
| `NavigationBar` / `NavigationBarItem` | Barre de navigation du bas | `selected`, `onClick`, `icon`, `label` |
| `Surface` | Conteneur avec couleur de fond du thème | `modifier`, `color = MaterialTheme.colorScheme.background` |
| `DropdownMenu` / `DropdownMenuItem` | Menu déroulant (menu « ⋮ ») | `expanded`, `onDismissRequest` / `text`, `onClick` |
| `AlertDialog` | Boîte de confirmation | `onDismissRequest`, `title`, `text`, `confirmButton`, `dismissButton` |
| `CircularProgressIndicator` | Indicateur de chargement | — |
| `OutlinedTextField` | Champ de saisie | `value`, `onValueChange`, `label`, `isError`, `supportingText`, `modifier` |

**Piège `Scaffold`** : il faut **appliquer `innerPadding`** au contenu (`modifier.padding(innerPadding)`), sinon le contenu passe sous la `TopAppBar`/`NavigationBar`.

### 14. Thème Material 3

- `Color.kt` : constantes `Color(0xFF...)` (`Purple80`, `Purple40`…).
- `Theme.kt` : `DarkColorScheme = darkColorScheme(...)`, `LightColorScheme = lightColorScheme(...)` et la fonction `DemoFilmsTheme(darkTheme = isSystemInDarkTheme(), dynamicColor = true, content)` qui choisit le schéma (couleurs **dynamiques** sur Android 12+ = `Build.VERSION_CODES.S`) puis appelle `MaterialTheme(colorScheme, typography = Typography, content)`.
- `Type.kt` : `val Typography = Typography(bodyLarge = TextStyle(...))`.
- Utilisation : `MaterialTheme.colorScheme.error`, `MaterialTheme.colorScheme.background`, `MaterialTheme.typography.headlineMedium`, `MaterialTheme.typography.bodyLarge`.

```kotlin
@Composable
fun DemoFilmsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
```
*Source : DemoFilms ui/theme/Theme.kt*

**Piège** : avec `dynamicColor = true` sur Android 12+, vos couleurs `Purple40`… sont **ignorées** (couleurs tirées du fond d'écran). Bonne pratique 5 : utiliser le thème plutôt que des couleurs codées en dur (exception tolérée dans la démo : `tint = Color(0xFFBD8328)` de l'étoile).

### 15. Ressources texte

La démo n'écrit pas les textes en dur dans `MediaCard`/`BtnDetails` : `stringResource(R.string.txt_btndetails)`, `stringResource(R.string.txt_annee, annee)` avec `<string name="txt_annee">Année : %1$d</string>` et `<string name="txt_note">Note : %1$s</string>`. *Source : DemoFilms res/values/strings.xml.* (Les diapos, elles, écrivent `Text("Année : ${annee}")`.)

### 16. Les bonnes pratiques (diapo 02)

1. **Éviter de mettre toute l'interface dans un énorme composable** (découper : `MediaScreen` → `MediaTopAppBar`, `MediaContent`, `MediaList`, `MediaCard`, `BtnDetails`).
2. **Passer les données en paramètre** aux composables (`MediaCard(titre, annee, note, ...)`).
3. **Passer les actions sous forme de fonctions** (lambdas : `onDetailsClick: () -> Unit`).
4. **Utiliser des `Modifier` comme paramètres** → même composable, présentations différentes.
5. **Utiliser les thèmes** pour les couleurs et styles autant que possible.
6. **Séparer composables génériques et écrans** : `ui/components` (réutilisables dans plusieurs écrans) vs `ui/screens` (interfaces qui utilisent les composants génériques).
7. **Faire des `@Preview` pour chaque composant.**

(« Il y en aura d'autres à ajouter plus loin » : ViewModel/UiState, etc.)

Exemples de code des diapos :

**BP 2 — données en paramètre** :

```kotlin
@Composable
fun Film(titre: String) {
    Text(titre)
}
```
*Source : diapo 026*

**BP 3 — action sous forme de fonction** (le bouton ne sait pas *ce que* fait la suppression ; l'appelant fournit la lambda) :

```kotlin
@Composable
fun BoutonSupprimer(onClick: () -> Unit) {
    Button(onClick = onClick) {
        Text("Supprimer")
    }
}
```
*Source : diapo 026*

Appel côté parent (l'action réelle est passée en *trailing lambda*) :

```kotlin
BoutonSupprimer {
    supprimerFilm()
}
```
*Source : diapo 026*

**BP 4 — `Modifier` en paramètre** : déclaration avec valeur par défaut `Modifier`, puis transmission à l'élément interne :

```kotlin
@Composable
fun FilmItem(
    titre: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = titre,
        modifier = modifier
    )
}
```
*Source : diapo 027*

Appel : c'est l'**appelant** qui décide de la présentation :

```kotlin
FilmItem(
    titre = "Interstellar",
    modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp)
)
```
*Source : diapo 027*

À retenir du patron BP 4 : le paramètre s'appelle `modifier` (minuscule), il est de type `Modifier` avec la valeur par défaut `Modifier` (majuscule, le singleton vide) ; dans le corps, on passe `modifier` (le paramètre), **pas** `Modifier`.

Patron de la démo (guide de style §6) :

| | `XxxScreen` (public) | `XxxContent` (private) |
|---|---|---|
| Type | **Stateful** | **Stateless** |
| Reçoit | `modifier`, `viewModel`, callbacks de navigation | `uiState`, `modifier`, lambdas |
| Fait | `collectAsStateWithLifecycle()`, `Scaffold`, `when` sur l'état | Affichage pur |
| Preview | Non (dépend du ViewModel) | Oui, avec `FakeFilmData` |

### 17. Divergences diapos ↔ démo (suivre la démo)

| Diapo 02 | Démo DemoFilms (à suivre) |
|---|---|
| `FilmCard` / `ProductCard`, `BoutonDetails`, `FilmsList`/`ListeFilms` | `MediaCard`, `BtnDetails`, `MediaList` |
| `GestionFilmsTheme` | `DemoFilmsTheme` |
| `Card(elevation = CardDefaults.cardElevation(15.dp), colors = CardDefaults.cardColors(Color.LightGray))` | `Card(shape = CutCornerShape(15.dp), modifier = Modifier.fillMaxWidth().shadow(elevation = 15.dp))` |
| `FilmCard(film)` (reçoit l'objet) | `MediaCard(titre, annee, note, onDetailsClick)` (reçoit les champs) |
| `R.drawable.ic_local_movies_24` | `R.drawable.img_baseline_local_movies_100` |
| Textes en dur (`"Année : ${annee}"`) | `stringResource(R.string.txt_annee, annee)` |
| `LazyColumn(contentPadding = PaddingValues(top = 45.dp))` | ligne commentée (le `Scaffold` gère l'espace) |
| `FakeFilmData.basicList` | n'existe pas (seulement `fullList`) |
| Bonne pratique 4 : `Modifier` en paramètre | `MediaCard`/`BtnDetails` n'en prennent pas ; `MediaContent`/`MediaList`/`XxxScreen` oui |

### 18. Questions d'examen possibles

1. **Différence impératif / déclaratif ?** Impératif : on décrit *comment* modifier l'UI étape par étape (XML, `findViewById`, mise à jour manuelle). Déclaratif : on décrit *ce que* l'UI doit être pour un état ; le système recompose quand l'état change.
2. **Que contient `manifests` ? `res` ? `keepRules` ?** Manifeste (composants, permissions, config) ; ressources non-code (drawable, layout, values, raw) ; règles ProGuard/R8 pour la version Release.
3. **Différence entre les deux `build.gradle.kts` ?** Projet : dépôts, plugins communs. Module :app : SDK, version, dépendances.
4. **Que signifie `@Composable` et d'où peut-on l'appeler ?** Fonction qui décrit une portion d'UI ; appelable seulement depuis un contexte de composition ; recomposée quand ses données changent.
5. **Quel est le point d'entrée d'une app Compose ?** L'Activity (`ComponentActivity`), via `setContent { }`.
6. **Que deviennent les fragments ?** Ils existent encore mais sont considérés comme l'ancienne approche ; remplacés par des composables réutilisables.
7. **Column vs Row vs Box ?** Vertical / horizontal / superposition (axe Z) ; ex. formulaire / icône + texte / badge sur icône.
8. **À quoi sert une Card ? Trois propriétés modifiables ?** Regrouper visuellement un bloc ; `elevation`, `shape`, `colors`.
9. **Avantage de LazyColumn ? Différence avec RecyclerView ?** Ne compose que les éléments visibles ; pas d'Adapter ni de XML, on donne la liste + le composable par élément (`items`).
10. **Qu'est-ce qu'un Modifier ? 4 rôles ?** Décorateur sans modifier l'implémentation ; dimensions/espacement, rendu visuel, alignement/positionnement, événements/accessibilité.
11. **L'ordre des modifiers a-t-il de l'importance ?** Oui ; ex. `padding` puis `clickable` ≠ `clickable` puis `padding` (zone cliquable différente).
12. **Avantages de `@Preview` ?** Pas d'émulateur, valider de petites portions, tester des scénarios (état, mode sombre, langue, taille).
13. **Comment prévisualiser en mode sombre ?** `@Preview(uiMode = AndroidUiModes.UI_MODE_NIGHT_YES)`.
14. **Rôle de `remember` et `mutableStateOf` ?** `mutableStateOf` crée un état observable qui déclenche la recomposition ; `remember` le conserve entre recompositions.
15. **Image vs Icon ?** Image : ressource via `painterResource` ; Icon : vecteur teinté selon le thème. Les deux ont `contentDescription` pour l'accessibilité.
16. **Pourquoi passer `innerPadding` du Scaffold ?** Pour que le contenu ne soit pas caché sous les barres.
17. **Nommez 4 bonnes pratiques.** Petits composables ; données en paramètres ; actions en lambdas ; Modifier en paramètre ; thème ; components vs screens ; Preview pour chaque composant.
18. **Où placer un composable réutilisable ? un écran ?** `ui/components` ; `ui/screens`.
19. **Pourquoi passer `onDetailsClick: () -> Unit` à `MediaCard` plutôt que naviguer dedans ?** Le composant reste réutilisable et ignorant de la navigation ; c'est l'appelant qui décide de l'action.
20. **Pourquoi `Text` dans `Button` est-il passé entre accolades ?** Le contenu du bouton est une lambda composable (slot).
21. **Écrire un composable `FilmItem(titre)` qui respecte la bonne pratique 4, puis l'appeler en pleine largeur avec 16 dp de marge.** `fun FilmItem(titre: String, modifier: Modifier = Modifier) { Text(text = titre, modifier = modifier) }` ; appel `FilmItem(titre = "Interstellar", modifier = Modifier.fillMaxWidth().padding(16.dp))` (diapo 027).
22. **Écrire un bouton réutilisable dont l'action est fournie par l'appelant.** `fun BoutonSupprimer(onClick: () -> Unit) { Button(onClick = onClick) { Text("Supprimer") } }` ; appel : `BoutonSupprimer { supprimerFilm() }` (diapo 026).
23. **Quel est l'effet de `showSystemUi = true` dans un `@Preview` ?** L'aperçu affiche l'interface système du téléphone (barre d'état : heure, Wi-Fi, batterie) autour du composable (diapo 024).
24. **Que produit l'empilement de deux `@Preview` sur une même fonction ?** Deux aperçus distincts (ex. clair avec barre système + sombre) de la même fonction (diapo 024).
25. **Quelle forme donne `CutCornerShape(15.dp)` à une `Card` ?** Des coins coupés en biseau (et non arrondis comme par défaut) (diapo 017).
26. **Quels dossiers contient `res` dans un projet Compose neuf ? Où sont les fichiers de thème ?** `drawable`, `mipmap`, `values`, `xml` (pas de `layout`) ; `Color.kt`, `Theme.kt`, `Type.kt` dans le paquet `ui.theme` (diapo 004).
27. **À quoi sert `libs.versions.toml` ?** Catalogue de versions (« libs ») référencé par les `build.gradle.kts` (diapo 004).

---

## Partie 2 — Pratique

Objectif : ajouter dans un squelette un **écran de liste** complet (Scaffold + TopAppBar + FAB + LazyColumn de `MediaCard`) suivant le patron du prof. Adapter `Film`/`Media` au sujet de l'examen.

### Étape 1 — Dépendances Gradle (vérifier qu'elles existent)

`gradle/libs.versions.toml` (extraits pertinents) :

```toml
[versions]
activityCompose = "1.13.0"
kotlin = "2.4.20"
composeBom = "2026.09.00"
lifecycleViewmodelCompose = "2.11.0"
lifecycleRuntimeKtx = "2.11.0"

[libraries]
androidx-activity-compose = { group = "androidx.activity", name = "activity-compose", version.ref = "activityCompose" }
androidx-compose-bom = { group = "androidx.compose", name = "compose-bom", version.ref = "composeBom" }
androidx-compose-ui = { group = "androidx.compose.ui", name = "ui" }
androidx-compose-ui-graphics = { group = "androidx.compose.ui", name = "ui-graphics" }
androidx-compose-ui-tooling = { group = "androidx.compose.ui", name = "ui-tooling" }
androidx-compose-ui-tooling-preview = { group = "androidx.compose.ui", name = "ui-tooling-preview" }
androidx-compose-material3 = { group = "androidx.compose.material3", name = "material3" }
androidx-compose-material-icons-extended = { group = "androidx.compose.material", name = "material-icons-extended"}
androidx-lifecycle-runtime-ktx = { group = "androidx.lifecycle", name = "lifecycle-runtime-ktx", version.ref = "lifecycleRuntimeKtx" }
androidx-lifecycle-viewmodel-compose = { group = "androidx.lifecycle", name = "lifecycle-viewmodel-compose", version.ref = "lifecycleViewmodelCompose" }

[plugins]
android-application = { id = "com.android.application", version.ref = "agp" }
kotlin-compose = { id = "org.jetbrains.kotlin.plugin.compose", version.ref = "kotlin" }
```
*Source : DemoFilms gradle/libs.versions.toml*

`app/build.gradle.kts` :

```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    ...
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
```
*Source : DemoFilms app/build.gradle.kts (extrait)*

- `material-icons-extended` : nécessaire pour `Icons.Default.Movie`, etc.
- `ui-tooling-preview` + `debugImplementation(ui-tooling)` : nécessaires pour `@Preview`.
- `lifecycle-viewmodel-compose` : `viewModel()` dans un composable. `collectAsStateWithLifecycle` vient de `androidx.lifecycle.compose`.
- Après modification : **Sync Now**. Pas de permission au manifeste pour un écran Compose.

### Étape 2 — Modèle (`data/`)

```kotlin
package cstjean.mobile2.demofilms.data

data class Film(
    val id: Int,
    val titre: String,
    val annee: Int,
    val note: Double
)
```
*Source : DemoFilms data/Film.kt*

### Étape 3 — Repository + données factices (`repository/`)

```kotlin
interface IFilmRepository {
    suspend fun chargerFilms(): List<Film>
    fun observerFilms(): Flow<List<Film>>

    suspend fun trouverFilm(id: Int): Film?

    suspend fun supprimerFilm(id: Int)

    suspend fun ajouterFilm(film: Film)
}
```
*Source : DemoFilms IFilmRepository.kt*

```kotlin
class FakeFilmRepository : IFilmRepository {
    override suspend fun chargerFilms(): List<Film> = withContext(Dispatchers.IO) {
        delay(3000.milliseconds)
        FakeFilmData.fullList
    }
    ...
}

object FakeFilmData {
    val fullList = mutableListOf(
        Film(1, "The Shawshank Redemption", 1994, 9.3),
        Film(2, "The Godfather", 1972, 9.2),
        Film(3, "The Dark Knight", 2008, 9.0),
        ...
    )
}
```
*Source : DemoFilms FakeFilmRepository.kt (extrait)* — `FakeFilmData` sert aussi aux `@Preview`.

### Étape 4 — UiState (`viewmodel/MediaUiState.kt`)

```kotlin
data class MediaUiState(
    val films: List<Film> = emptyList(),
    val filmSelectionne: Film? = null,
    val isLoading: Boolean = false,
    val erreur: String? = null
)
```
*Source : DemoFilms MediaUiState.kt*

### Étape 5 — ViewModel (`viewmodel/MediaViewModel.kt`)

Version simple (chargement unique avec `chargerFilms()`), selon le patron du guide de style §4 :

```kotlin
// (ajout : liaison selon le style du prof — patron de MediaDetailsViewModel appliqué à chargerFilms())
class MediaViewModel(
    private val repository: IFilmRepository = FakeFilmRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(MediaUiState())
    val uiState = _uiState.asStateFlow()

    init {
        chargerFilms()
    }

    private fun chargerFilms() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val films = repository.chargerFilms()
                _uiState.update { it.copy(films = films, isLoading = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, erreur = e.message) }
            }
        }
    }

    fun selectionnerFilm(film: Film) {
        _uiState.update { it.copy(filmSelectionne = film) }
    }
}
```

(La démo finale utilise plutôt la variante « flux » `combine(repository.observerFilms()...).stateIn(...)` avec `trierParTitre()`/`trierParNote()` — voir notes ViewModel/Room. L'écran ci-dessous fonctionne avec l'une ou l'autre.)

### Étape 6 — Composants réutilisables (`ui/components/`)

`BtnDetails.kt` :

```kotlin
@Composable
fun BtnDetails(
    onClick: () -> Unit
) {
    Button(
        onClick = onClick
    ) {
        Text(stringResource(R.string.txt_btndetails));
    }
}

@Preview(name = "Bouton détails")
@Composable
fun BtnDetailsPreview() {
    DemoFilmsTheme {
        BtnDetails(
            onClick = { System.out.println("Bouton Détails cliqué") }
        )
    }
}
```
*Source : DemoFilms BtnDetails.kt*

`MediaCard.kt` :

```kotlin
@Composable
fun MediaCard(
    titre: String,
    annee: Int,
    note: Double,
    onDetailsClick: () -> Unit
) {
    Card(
        shape = CutCornerShape(15.dp),
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation = 15.dp/*, shape = CutCornerShape(15.dp)*/)
    ) {
        Row(
            modifier = Modifier.padding(16.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_baseline_local_movies_100),
                contentDescription = stringResource(R.string.cd_affiche_du_film)
            )
            Column {
                Text(titre)
                Text(stringResource(R.string.txt_annee, annee))

                Row {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = stringResource(R.string.cd_evaluation_etoile),
                        tint = Color(0xFFBD8328),
                        modifier = Modifier
                            .size(15.dp)
                            .align(Alignment.CenterVertically)
                    )
                    Text(
                        stringResource(R.string.txt_note, note),
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }

                BtnDetails(
                    onClick = onDetailsClick
                )
            }
        }
    }
}

@Preview
@Composable
fun MediaCardPreview() {
    DemoFilmsTheme() {
        MediaCard(
            "Le Seigneur des Anneaux",
            2001,
            8.8,
            onDetailsClick = { System.out.println("Titre du film : Le Seigneur des Anneaux") })
    }
}
```
*Source : DemoFilms MediaCard.kt*

Chaînes requises dans `res/values/strings.xml` :

```xml
<string name="txt_btndetails">Détails</string>
<string name="txt_annee">Année : %1$d</string>
<string name="txt_note">Note : %1$s</string>
<string name="cd_evaluation_etoile">Évaluation (étoile)</string>
<string name="cd_affiche_du_film">Affiche du film</string>
```
*Source : DemoFilms strings.xml* (+ le drawable `img_baseline_local_movies_100` dans `res/drawable`, ou en créer un via *New > Vector Asset*.)

Imports clés de `MediaCard` : `androidx.compose.foundation.Image`, `androidx.compose.foundation.shape.CutCornerShape`, `androidx.compose.material.icons.Icons`, `androidx.compose.material.icons.filled.Star`, `androidx.compose.material3.Card`, `androidx.compose.ui.draw.shadow`, `androidx.compose.ui.res.painterResource`, `androidx.compose.ui.res.stringResource`, `androidx.compose.ui.unit.dp`.

### Étape 7 — Écran (`ui/screens/MediaScreen.kt`)

Écran **stateful** (Scaffold + TopAppBar + FAB) :

```kotlin
@Composable
fun MediaScreen(
    modifier: Modifier = Modifier,
    viewModel: MediaViewModel = viewModel(),
    onDetailsClick: (Film) -> Unit = { },
    onCreateClick: () -> Unit = { }
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            MediaTopAppBar(
                onSortByTitle = { viewModel.trierParTitre() },
                onSortByRating = { viewModel.trierParNote() }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onCreateClick
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Ajouter un film"
                )
            }
        }
    ) { innerPadding ->
        MediaContent(
            uiState = uiState,
            modifier = modifier.padding(innerPadding),
            onDetailsClick = { film ->
                viewModel.selectionnerFilm(film)
                onDetailsClick(film)
            }
        )
    }
}
```
*Source : DemoFilms MediaScreen.kt* (si votre ViewModel n'a pas de tri, utilisez une `TopAppBar` simple — voir plus bas.)

TopAppBar avec menu « ⋮ » (état local `remember`) :

```kotlin
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MediaTopAppBar(
    onSortByTitle: () -> Unit,
    onSortByRating: () -> Unit
) {
    // Force donc une recomposition si la valeur change.
    var menuOuvert by remember { mutableStateOf(false) }

    TopAppBar(
        title = { Text("Films") },
        actions = {
            IconButton(onClick = { menuOuvert = true }) {
                Icon(Icons.Default.MoreVert, contentDescription = "Menu")
            }
            DropdownMenu(
                expanded = menuOuvert,
                onDismissRequest = { menuOuvert = false }
            ) {
                DropdownMenuItem(
                    text = { Text("Trier par titre") },
                    onClick = {
                        menuOuvert = false
                        onSortByTitle()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Trier par note") },
                    onClick = {
                        menuOuvert = false
                        onSortByRating()
                    }
                )
            }
        }
    )
}
```
*Source : DemoFilms MediaScreen.kt*

TopAppBar simple avec bouton retour (écran secondaire) :

```kotlin
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MediaDetailsTopAppBar(
    onBackClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    TopAppBar(
        title = { Text("Détails") },
        navigationIcon = {
            IconButton(onClick = onBackClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Retour"
                )
            }
        },
        actions = {
            IconButton(onClick = onDeleteClick) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Supprimer"
                )
            }
        }
    )
}
```
*Source : DemoFilms MediaDetailsScreen.kt*

Contenu **stateless** avec gestion chargement / erreur / liste :

```kotlin
@Composable
private fun MediaContent(
    uiState: MediaUiState,
    //Ajout du modifier
    modifier: Modifier = Modifier,
    onDetailsClick: (Film) -> Unit
) {
    when {
        uiState.isLoading -> {
            Column(
                //On réutilise le modifier reçu en paramètre
                modifier = modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator()
            }
        }

        uiState.erreur != null -> {
            Column(
                //On réutilise le modifier reçu en paramètre
                modifier = modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Erreur : ${uiState.erreur}")
            }
        }

        else -> {
            //On transfère le modifier à FilmsList
            MediaList(uiState.films, modifier, onDetailsClick)
        }
    }
}

@Composable
private fun MediaList(
    films: List<Film>,
    //Ajout du modifier
    modifier: Modifier = Modifier,
    onDetailsClick: (Film) -> Unit
) {
    Surface(
        //On réutilise le modifier reçu en paramètre
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        LazyColumn(
            //Ce padding ne sera plus nécessaire avec le menu
            //contentPadding = PaddingValues(top = 45.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            items(films) { film ->
                MediaCard(
                    film.titre,
                    film.annee,
                    film.note,
                    onDetailsClick = { onDetailsClick(film) })
            }
        }
    }
}

@Preview(
    name = "Media List",
    showBackground = true
)
@Preview(
    uiMode = AndroidUiModes.UI_MODE_NIGHT_YES
)
@Composable
fun MediaListsPreview() {
    DemoFilmsTheme() {
        MediaList(FakeFilmData.fullList, onDetailsClick = { film ->
            System.out.println("Titre du film : ${film.titre}")
        })
    }
}
```
*Source : DemoFilms MediaScreen.kt*

Dialogue de confirmation (état local + `AlertDialog`) si demandé :

```kotlin
var afficherConfirmation by remember { mutableStateOf(false) }
...
if (afficherConfirmation) {
    ConfirmDeleteDialog(
        onConfirm = {
            // Action de suppression
            viewModel.supprimerFilm()
            afficherConfirmation = false
            // On revient à la liste de films
            onBackClick()
        },
        onDismiss = {
            // On ferme simplement le dialogue
            afficherConfirmation = false
        }
    )
}

@Composable
private fun ConfirmDeleteDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Supprimer le film?") },
        text = { Text("Voulez-vous vraiment supprimer ce film?") },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Supprimer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler")
            }
        }
    )
}
```
*Source : DemoFilms MediaDetailsScreen.kt*

Écran simple centré (sans ViewModel) :

```kotlin
@Composable
fun AboutScreen() {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(stringResource(R.string.app_name))
        Text(stringResource(R.string.scr_apropos_application_de_demonstration))
    }
}
```
*Source : DemoFilms AboutScreen.kt*

Imports clés de l'écran : `androidx.compose.foundation.lazy.LazyColumn`, **`androidx.compose.foundation.lazy.items`**, `androidx.compose.material3.*` (`Scaffold`, `TopAppBar`, `FloatingActionButton`, `ExperimentalMaterial3Api`…), `androidx.compose.runtime.getValue` / `setValue` / `remember` / `mutableStateOf`, `androidx.compose.ui.tooling.preview.Preview` / `AndroidUiModes`, `androidx.lifecycle.compose.collectAsStateWithLifecycle`, `androidx.lifecycle.viewmodel.compose.viewModel`.

### Étape 8 — Branchement

**Sans navigation** (écran unique) — `MainActivity` :

```kotlin
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DemoFilmsTheme {
                MediaScreen() // (ajout : liaison selon le style du prof — la démo appelle DemoFilmsApp())
            }
        }
    }
}
```
*Source : DemoFilms MainActivity.kt (adapté)* — fonctionne car `MediaViewModel` a un repository par défaut (`FakeFilmRepository()`) et `viewModel()` peut alors le créer sans factory.

**Avec navigation / Application** (démo finale) — dans le `NavHost` :

```kotlin
composable<FilmsRoute> {
    MediaScreen(
        viewModel = viewModel(
            factory = viewModelFactory {
                //Création du ViewModel en passant le repository au constructeur
                initializer { MediaViewModel(repository) }
            }),
        onDetailsClick = { film ->
            navController.navigate(DetailsRoute(idFilm = film.id))
        },
        // Nécessaire seulement si vous avez ajouté l'écran d'ajout de films
        onCreateClick = { navController.navigate(CreateFilmRoute) }
    )
}
```
*Source : DemoFilms DemoFilmsApp.kt* (détails de la navigation et de `DemoFilmsApplication` : voir notes Navigation / Room.)

### Checklist finale « à ne pas oublier »

- [ ] `buildFeatures { compose = true }` + plugin `kotlin.compose` + BOM `platform(libs.androidx.compose.bom)` ; **Sync**.
- [ ] `material-icons-extended` si icônes autres que de base ; `ui-tooling-preview` + `debugImplementation(ui-tooling)` pour les Preview.
- [ ] Chaque fonction d'UI annotée **`@Composable`** ; nom en PascalCase.
- [ ] `TopAppBar` → **`@OptIn(ExperimentalMaterial3Api::class)`**.
- [ ] `Scaffold { innerPadding -> ... modifier.padding(innerPadding) }` — ne pas ignorer `innerPadding`.
- [ ] Le `modifier` reçu est **réutilisé** sur l'élément racine (`modifier.fillMaxSize()`), pas `Modifier` neuf.
- [ ] `LazyColumn { items(liste) { item -> ... } }` avec import **`androidx.compose.foundation.lazy.items`**.
- [ ] `var x by remember { mutableStateOf(...) }` + imports `getValue`/`setValue` ; `var`, pas `val`.
- [ ] `val uiState by viewModel.uiState.collectAsStateWithLifecycle()` dans l'écran stateful seulement.
- [ ] `when { isLoading -> CircularProgressIndicator(); erreur != null -> Text(...); else -> liste }`.
- [ ] Données en paramètres, actions en lambdas (`onDetailsClick: () -> Unit`), aucune navigation à l'intérieur d'un composant.
- [ ] Composants réutilisables dans `ui/components`, écrans dans `ui/screens`.
- [ ] `contentDescription` sur chaque `Image`/`Icon` ; textes dans `strings.xml` (`stringResource`).
- [ ] Couleurs/styles via `MaterialTheme.colorScheme` / `MaterialTheme.typography`.
- [ ] Un `@Preview` par composant, enveloppé dans `DemoFilmsTheme { }`, avec `FakeFilmData`.
- [ ] `setContent { DemoFilmsTheme { ... } }` dans `MainActivity` (`ComponentActivity`).
