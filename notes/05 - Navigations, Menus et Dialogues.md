# 05 - Navigations, Menus et Dialogues

> Cours #5 — « Navigation et interface avancée avec Compose » (semaine 5, 420-5C4).
> Sources : diapos `05-Navigation, Menus, Dialogues-A26`, démo `Demo_GestionFilms_NavigationMenuDialogues.md`, code final `DemoFilms` (dossier 06).

**Sommaire**

- Partie 1 — Théorie
  - 1.1 Navigation : concepts fondamentaux (NavController, NavHost, NavGraph, pile)
  - 1.2 Configuration des routes type-safe (`@Serializable`)
  - 1.3 Graphe de navigation : `composable<Route>`, `NavBackStackEntry`, `toRoute()`, `navigate()`, `popBackStack()`
  - 1.4 `popUpTo` et `launchSingleTop`
  - 1.5 Menus : `Scaffold`, `TopAppBar`, `DropdownMenu`, `NavigationBar`, `FloatingActionButton`
  - 1.6 Composants d'overlay : `AlertDialog`, `Dialog`, Bottom sheets, Popup
  - 1.7 Tableaux comparatifs, pièges, divergences diapos/démo
  - 1.8 Questions d'examen possibles
- Partie 2 — Pratique (ajout pas-à-pas dans un squelette)
  - Étapes 1 à 11 + checklist finale

---

## Partie 1 — Théorie

### 1.1 Navigation — concepts fondamentaux

*Source : diapos « Navigation – Concepts fondamentaux »*

- Jetpack Compose propose un concept de **navigation centralisée** entre les différentes fonctions Composable.

| Élément | Définition (selon le prof) | Utilité |
|---|---|---|
| **NavController** | Objet qui gère la navigation. | 1) Gérer la **pile d'écrans** ; 2) Exposer les fonctions permettant de se déplacer (`navigate()`, `popBackStack()`). |
| **NavHost** | Composable **conteneur qui affiche l'écran courant**. Il associe chaque « route » (identifiant d'un écran) à un composable précis. | À son instanciation, on lui fournit **le NavController** et **la destination de départ** (`startDestination`). |
| **NavGraph** | Le **graphe** qui cartographie **toutes les destinations possibles**. | Défini **à l'intérieur** du `NavHost` (le bloc `{ composable<...> { } }`). |
| **NavBackStackEntry** | Conserve l'**état de la destination courante**. | Sert à récupérer les arguments de la route via `toRoute()`. |
| **NavHostController** | Type du `navController` passé en paramètre à un composable `XxxNavHost` (code de la démo). | Typage du paramètre : `navController: NavHostController`. |
| **rememberNavController()** | Fonction qui crée (et retient) le `navController` dans le composable racine. | `val navController = rememberNavController()` |

Exemple de la diapo (instanciation du `NavHost` avec le `NavController` et la destination de départ) :
```kotlin
@Composable
fun DemoFilmsApp() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = FilmsRoute
    ) {
        ...
    }
}
```
*Source : diapo 004*

**Règle de structure du prof (à retenir mot pour mot) :**
> « Les composables d'écran ne doivent jamais dépendre directement de l'instance du NavController. »

Conséquence dans la démo : les écrans reçoivent des **lambdas** (`onDetailsClick: (Film) -> Unit`, `onBackClick: () -> Unit`, `onCreateClick`, `onFilmCreated`) et **c'est le `NavHost`** qui y place les appels `navController.navigate(...)` / `navController.popBackStack()`.

**Pile de navigation (back stack)** : la diapo insiste : « Il faut toujours garder en tête la pile de navigation lorsqu'on navigue dans notre application. » Chaque `navigate()` empile une destination ; `popBackStack()` dépile (retour).

### 1.2 Configuration des routes (Navigation Type-Safe)

*Source : diapos « Navigation – Configuration des routes » + démo §5*

- Avant de gérer la navigation, il faut **définir les différentes routes possibles**.
- **Depuis la version 2.8 (2024)**, Navigation Compose supporte la **navigation sûre au niveau du typage (Navigation Type-Safe)** à l'aide de **Kotlin Serialization**, **remplaçant l'utilisation historique des routes sous forme de chaînes de caractères**.
- Il faut donc ajouter au projet **deux librairies** : **Navigation Compose** et **Kotlin Serialization** (+ le plugin `kotlin.serialization`).

```toml
[versions]
...
navigationCompose = "2.8.8"
kotlinxSerialization = "1.7.3"

[libraries]
...
androidx-navigation-compose = { group = "androidx.navigation", name = "navigation-compose", version.ref = "navigationCompose" }
kotlinx-serialization-json = { group = "org.jetbrains.kotlinx", name = "kotlinx-serialization-json", version.ref = "kotlinxSerialization" }

[plugins]
kotlin-serialization = { id = "org.jetbrains.kotlin.plugin.serialization", version.ref = "kotlin" }
```
*Source : diapo 005 (`gradle/libs.versions.toml` — identique à la démo §3)*
- On définit :
  - des **`object`** pour les routes **statiques** (sans paramètre) ;
  - des **`data class`** pour les routes **recevant des informations en paramètre**.
- Chaque route est annotée **`@Serializable`** (import `kotlinx.serialization.Serializable`).
- Convention de nommage du prof : suffixe `Route` (`FilmsRoute`, `AboutRoute`, `DetailsRoute`, `CreateFilmRoute`).

```kotlin
import kotlinx.serialization.Serializable

@Serializable
object FilmsRoute

@Serializable
object AboutRoute

@Serializable
data class DetailsRoute(val idFilm: Int)
```
*Source : diapo 006 (= démo §5 — `ui/navigation/Routes.kt` ; le code final ajoute `@Serializable object CreateFilmRoute`)*

| Route statique | Route avec paramètre |
|---|---|
| `@Serializable object FilmsRoute` | `@Serializable data class DetailsRoute(val idFilm: Int)` |
| Navigation : `navController.navigate(FilmsRoute)` | Navigation : `navController.navigate(DetailsRoute(idFilm = film.id))` |
| Pas de lecture d'argument | Lecture : `backStackEntry.toRoute<DetailsRoute>()` / `val route: DetailsRoute = backStackEntry.toRoute()` |

| Ancienne façon (historique) | Façon du cours (≥ 2.8) |
|---|---|
| Routes = **chaînes de caractères** | Routes = **objets / data class `@Serializable`** |
| Pas de vérification de type | **Type-safe** : erreurs détectées à la compilation, argument typé (`Int`) |

### 1.3 Définir le graphe de navigation

*Source : diapos « Navigation – Définir le graphe de navigation » + démo §5, §8*

- On utilise un composable **`NavHost`** pour définir le graphe de navigation (**NavGraph**).
- Chaque destination : **`composable<NomDeLaRoute> { ... }`**.
- **`NavBackStackEntry`** : conserve l'état de la destination courante.
  - **`toRoute()`** : « Extrait et sérialise automatiquement l'objet transmis » (diapo). La démo précise : « l'extension `toRoute<DetailsRoute>()` pour extraire automatiquement les arguments typés à partir du `NavBackStackEntry` ». (Import : `androidx.navigation.toRoute`.)
- **`navController`** :
  - **`popBackStack()`** : permet de **revenir à l'écran précédent**. Évite ainsi de **cumuler des instances dans la pile** (au lieu de re-naviguer vers l'écran précédent).
  - **`navigate()`** : permet de définir une navigation (ex. : lorsqu'on clique sur le bouton détails).

```kotlin
NavHost(
    navController = navController,
    startDestination = FilmsRoute
) {
    composable<AboutRoute> {
        AboutScreen()
    }

    composable<FilmsRoute> {
        MediaScreen(onDetailsClick = { film ->
            // Instanciation directe de la route avec son argument
            navController.navigate(DetailsRoute(idFilm = film.id))
        })
    }

    composable<DetailsRoute> { backStackEntry ->
        // Extraction typée et automatique de l'argument via toRoute()
        val route: DetailsRoute = backStackEntry.toRoute()

        MediaDetailsScreen(
            idFilm = route.idFilm,
            onBackClick = { navController.popBackStack() }
        )
    }
}
```
*Source : diapo 007 (identique à la démo §8)*

Lecture du code de la diapo (lien avec les puces) :

| Élément du code | Puce correspondante de la diapo |
|---|---|
| `NavHost(...) { composable<...> { } }` | Le `NavHost` définit le graphe (NavGraph). |
| `composable<DetailsRoute> { backStackEntry -> ... }` | `NavBackStackEntry` : état de la destination courante. |
| `backStackEntry.toRoute()` | Extrait l'objet `DetailsRoute` transmis → `route.idFilm`. |
| `navController.navigate(DetailsRoute(idFilm = film.id))` | `navigate()` au clic sur le bouton détails. |
| `onBackClick = { navController.popBackStack() }` | `popBackStack()` : retour sans cumuler d'instances. |

**Destination courante (pour la barre du bas)** — *source : démo §13 / code final `DemoFilmsApp.kt`* :
- `navController.currentBackStackEntryAsState()` → état observé de l'entrée courante (déclenche une recomposition quand on navigue).
- `backStackEntry?.destination` → destination courante.
- `currentDestination?.hasRoute<FilmsRoute>() == true` → « Vérification typée de la destination active » (import `androidx.navigation.NavDestination.Companion.hasRoute`).

**Passage du `idFilm` au ViewModel** (diapo 011 « Menus – Exemple – TopBar », annotations) :
1. « Récupération de l'identifiant fourni en paramètre et transfert au constructeur du ViewModel » → `viewModel(factory = viewModelFactory { initializer { MediaDetailsViewModel(idFilm = idFilm ?: 0) } })`.
2. « Utilisation du composable de menu » → `topBar = { MediaDetailsTopAppBar(...) }`.
3. « Chargement du contenu avec transfert du padding » → `MediaDetailsContent(uiState, modifier.padding(innerPadding))`.

(Code complet de la diapo 011 : voir 1.5 « TopAppBar — exemple de la diapo ».)

Pourquoi une **factory** ? Le `MediaDetailsViewModel` a un paramètre de constructeur (`idFilm`) ; `viewModel()` sans factory ne saurait pas quelle valeur lui passer. `viewModelFactory { initializer { ... } }` indique comment le construire.

### 1.4 NavController — `popUpTo` et `launchSingleTop`

*Source : diapo « Navigation – NavController – popUpTo »*

- On gère entre autres le retour en arrière avec `popBackStack()`.
- Problème : « Comment gérer un raccourci vers une page directement à partir d'un menu toujours affiché ? » (ex. : barre du bas).

| Option | Définition (diapo) | Exemple (démo §13) |
|---|---|---|
| **`popUpTo<NomDeLaRoute>`** | Si la page où l'on souhaite aller est **déjà dans la pile**, **videra la pile jusqu'à celle-ci**. Utile lorsqu'il est possible de naviguer plus loin dans la structure à partir de cette page. | `popUpTo<FilmsRoute> { inclusive = true }` |
| **`launchSingleTop = true`** | **Évite de superposer plusieurs fois une même destination** sur la pile de navigation. | `launchSingleTop = true` |
| `inclusive` (dans le bloc de `popUpTo`) | Apparaît dans le code de la diapo 008 (`inclusive = true`) mais n'est pas défini dans le texte. *(Précision : `true` = retire aussi la route ciblée de la pile ; `false` = la garde.)* | Diapo + démo : `inclusive = true` ; code final : `inclusive = false` ⚠️ |

```kotlin
navController.navigate(FilmsRoute) {
    popUpTo<FilmsRoute> { inclusive = true }
    launchSingleTop = true
}
```
*Source : diapo 008 (= démo §13 ; code final : `inclusive = false`)*

| `popBackStack()` | `navigate(X)` | `navigate(X) { popUpTo<X>; launchSingleTop = true }` |
|---|---|---|
| Dépile → écran précédent | Empile X | Vide la pile jusqu'à X et n'empile pas un doublon |
| Bouton « Retour », après suppression ou création | Aller aux détails, au formulaire | Raccourcis d'un menu toujours affiché (barre du bas) |

### 1.5 Menus

*Source : diapos « Menus », « Menus – Autres exemples » + démo §9–13*

#### Scaffold
- Composable qui fournit des **emplacements pour les éléments structurels standards** d'un écran :
  - barre supérieure : **`topBar`** ;
  - barre inférieure : **`bottomBar`** ;
  - bouton d'action flottant : **`floatingActionButton`**.
- **Important** : il faut **transférer le padding intérieur** (`innerPadding`) au composable gérant l'affichage.
  - Sinon, **le contenu risque de se retrouver caché derrière le menu**.
  - Il faut donc s'assurer que **nos fonctions composables puissent recevoir un `Modifier` en paramètre** (`modifier: Modifier = Modifier`) et le réutiliser (`modifier.fillMaxSize()`, `modifier.padding(innerPadding)`).
- La démo retire l'ancien `contentPadding = PaddingValues(top = 45.dp)` : « Ce padding ne sera plus nécessaire avec le menu ».

#### TopAppBar
- `title = { Text("Films") }` ; `navigationIcon = { IconButton(...) { Icon(Icons.AutoMirrored.Filled.ArrowBack, ...) } }` (flèche de retour) ; `actions = { ... }` (icônes à droite : menu `MoreVert`, `Delete`).
- Nécessite **`@OptIn(ExperimentalMaterial3Api::class)`** sur la fonction qui l'utilise (présent dans la démo §11 et le code final ; **la diapo 011 ne l'affiche pas** — ne montre que `@Composable`).

**TopAppBar — exemple de la diapo** (écran de détails) :
```kotlin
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
*Source : diapo 011 (gauche)*

```kotlin
@Composable
fun MediaDetailsScreen(
    modifier: Modifier = Modifier,
    idFilm: Int?,
    onBackClick: () -> Unit,
    viewModel: MediaDetailsViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                MediaDetailsViewModel(idFilm = idFilm ?: 0)
            }
        }
    )
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            MediaDetailsTopAppBar(
                //Nous gérons déjà cette fonctionnalité.
                onBackClick = onBackClick,
                onDeleteClick = {
                    /** TODO : Suppression **/
                }
            )
        }
    ) { innerPadding ->
        MediaDetailsContent(uiState, modifier.padding(innerPadding))
    }
}
```
*Source : diapo 011 (droite) — étape intermédiaire : la suppression est un `TODO`, complétée avec l'`AlertDialog` aux diapos 016-017 (voir 1.6).*

#### DropdownMenu / DropdownMenuItem
- Menu déroulant (dans la démo : tri de la liste par titre / par note).
- Il faut renseigner la propriété **`expanded`** qui indique **si le menu est ouvert ou non**.
- Mécanique (diapo) : **Menu fermé → Clic sur le menu → Recomposition → Menu ouvert → Sélection d'une option → Recomposition → ...**
- Implémentation : un état local `var menuOuvert by remember { mutableStateOf(false) }` (« Force donc une recomposition si la valeur change »). `IconButton(onClick = { menuOuvert = true })`, `onDismissRequest = { menuOuvert = false }`, et chaque `DropdownMenuItem(onClick = { menuOuvert = false; ... })`.

#### NavigationBar / NavigationBarItem (bottomBar)
- Raccourcis vers la liste des films et la page « À propos ».
- `NavigationBarItem(selected = ..., onClick = ..., icon = { Icon(...) }, label = { Text(...) })`.
- `selected` calculé avec `currentDestination?.hasRoute<XxxRoute>() == true`.

#### FloatingActionButton
- Emplacement `floatingActionButton` du `Scaffold` (code final : bouton `Icons.Default.Add` → `onCreateClick`).

**Les 3 exemples de menus annoncés par la diapo (et faits dans la démo) :**

| Écran | Menu | Rôle |
|---|---|---|
| Liste de films (`MediaScreen`) | `topBar` + `DropdownMenu` | Changer la façon de trier |
| Détails (`MediaDetailsScreen`) | `topBar` (`navigationIcon` + `actions`) | Retour + supprimer un film |
| Toute l'application (`DemoFilmsApp`) | `bottomBar` (`NavigationBar`) | Raccourcis Films / À propos |

### 1.6 Dialogues — composants d'overlay

*Source : diapos « Composants d'overlay »*

- Plusieurs façons d'afficher une boîte **par-dessus le contenu actuel** : **Dialogs**, **Bottom Sheets**, **Popups**.
- En Compose, **un dialogue n'est pas une nouvelle Activity, ni un Fragment**. C'est plutôt **un composable spécial géré dans une sous-fenêtre**.

| Composant | Définition (diapo) | Quand l'utiliser |
|---|---|---|
| **AlertDialog** | Messages avec option **confirmer / annuler**. Boutons configurables. « Plutôt clé en main comme solution. » | Valider / confirmer une information (ex. : suppression). |
| **Dialog** | Personnalisable. | Quand le **formulaire est plus complexe**. |
| **Bottom sheet — Modal** | Fenêtre superposée dans le bas, **au-dessus de tout l'écran avec un fond assombri**. | Choix contextuels, actions secondaires rapides. |
| **Bottom sheet — Persistant** | Section **présente en permanence** (comme Google Maps). **Ne bloque pas** l'interface principale. Utiliser **`BottomSheetScaffold`**. | Contenu toujours visible. |
| **Popup** | « Fonction popup » (package `androidx.compose.ui.window`) ; dans le code de la diapo : `Popup(...) { }`. | Afficher une **infobulle au-dessus d'un élément**. |

> Seul **`AlertDialog`** est codé dans la démo. Les diapos montrent aussi un exemple de code pour **`Dialog`** (diapo 018) et **`Popup`** (diapo 021). Pour les **bottom sheets**, la diapo 020 ne montre **aucun code** (seulement une capture de Google Maps).

#### AlertDialog (diapos 016-017)

**Paramètres utilisés par le prof** : `onDismissRequest`, `title`, `text`, `confirmButton`, `dismissButton` (boutons = `TextButton`).

```kotlin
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
*Source : diapo 016 (gauche)*

```kotlin
MediaDetailsContent(uiState, modifier.padding(innerPadding))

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
```
*Source : diapo 016 (droite) — dans le contenu du `Scaffold` de `MediaDetailsScreen`*

**Rendu (capture diapo 017)** : boîte arrondie avec le titre « Supprimer le film? », le texte « Voulez-vous vraiment supprimer ce film? » et, en bas à droite, deux boutons texte : **« Annuler »** (`dismissButton`, à gauche) puis **« Supprimer »** (`confirmButton`, à droite).

**Affichage conditionnel** : le dialogue n'est composé que si un état booléen est vrai :
`var afficherConfirmation by remember { mutableStateOf(false) }` → `if (afficherConfirmation) { ConfirmDeleteDialog(...) }`. Fermer = remettre l'état à `false` (dans `onConfirm` ET `onDismiss`).

#### Dialog personnalisé (diapos 018-019)

```kotlin
@Composable
fun CustomFormDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth().padding(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Formulaire sur mesure", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(value = "", onValueChange = {}, label = { Text("Nom") })
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                    Text("Valider")
                }
            }
        }
    }
}
```
*Source : diapo 018*

**Rendu (capture diapo 019)** : boîte arrondie contenant le titre « Formulaire sur mesure », un champ texte encadré « Nom » et un bouton plein « Valider » aligné à droite.

| `AlertDialog` | `Dialog` |
|---|---|
| Emplacements prédéfinis : `title`, `text`, `confirmButton`, `dismissButton` | **Aucune structure imposée** : on fournit tout le contenu dans le bloc `{ }` |
| Apparence de boîte fournie | On construit soi-même la boîte (`Surface` avec `shape`, `tonalElevation`, `modifier`) |
| Messages confirmer / annuler | Formulaire plus complexe (ex. `OutlinedTextField` + `Button`) |
| Les deux reçoivent `onDismissRequest` | |

#### Bottom sheets (diapo 020)

**Capture de la diapo** : fiche Google Maps « Cégep de Saint-Jean-sur-Richelieu » affichée dans un panneau en bas de l'écran (poignée en haut, boutons Directions / Call / Share / Save, photos), la carte restant visible au-dessus → illustration du bottom sheet **persistant**. Aucun code n'est fourni dans la diapo.

#### Popup (diapo 021)

```kotlin
Popup(
    alignment = Alignment.TopEnd,
    offset = IntOffset(x = 0, y = -150), // Décalage direct en pixels
    onDismissRequest = { /* ... */ }
) {
    // Contenu du Popup
}
```
*Source : diapo 021*

- `alignment` : position du popup par rapport à son parent (`Alignment.TopEnd`).
- `offset` : décalage **en pixels** (`IntOffset`) ; `y = -150` le remonte au-dessus de l'élément.
- `onDismissRequest` : appelé quand on demande la fermeture.

**Capture de la diapo 021** : une infobulle « Genre : Action / Durée : 120 min » s'affiche au-dessus de la carte du film « Dune » (Année : 2021, ★ 7.0, bouton « Détails »).

### 1.7 Pièges et divergences

**Pièges**
- Oublier `@Serializable` sur une route → la navigation type-safe ne fonctionne pas (et oublier le plugin `kotlin.serialization`).
- Oublier de transférer `innerPadding` → contenu caché sous la `TopAppBar`/`NavigationBar`.
- Écran qui reçoit le `navController` → viole la règle du prof ; passer des lambdas.
- Re-naviguer vers l'écran précédent au lieu de `popBackStack()` → instances cumulées dans la pile.
- Raccourcis de barre du bas sans `launchSingleTop`/`popUpTo` → doublons dans la pile.
- `DropdownMenuItem.onClick` sans `menuOuvert = false` → le menu reste ouvert.
- Dialogue : oublier `afficherConfirmation = false` dans `onDismiss` → impossible de fermer.
- `TopAppBar` sans `@OptIn(ExperimentalMaterial3Api::class)` → erreur de compilation (API expérimentale).
- `Icons.Default.Movie` n'existe que dans **`material-icons-extended`** (présent dans le `build.gradle.kts` final, `implementation(libs.androidx.compose.material.icons.extended)`).
- `MediaDetailsViewModel` avec paramètre `idFilm` → nécessite `viewModelFactory { initializer { ... } }`.
- `Dialog` (≠ `AlertDialog`) n'a ni `title` ni `confirmButton` : dans l'exemple du prof, c'est une `Surface` (`shape`, `tonalElevation`) qui dessine la boîte et le `Button` appelle lui-même `onDismiss`.
- `Popup` : l'`offset` est un `IntOffset` **en pixels** (pas en `dp`) — commentaire de la diapo 021.

**Divergences diapos / démo / code final (on suit la démo)**

| Point | Démo (suivie) | Code final `DemoFilms` |
|---|---|---|
| `popUpTo<FilmsRoute>` | `{ inclusive = true }` | `{ inclusive = false }` |
| Versions | `navigationCompose = "2.8.8"`, `kotlinxSerialization = "1.7.3"` | `"2.10.2"`, `"1.11.0"` |
| ViewModel dans le NavHost | `MediaDetailsScreen(idFilm = route.idFilm, ...)` (factory par défaut dans l'écran) | Factory passée depuis le NavHost avec `repository` (ajout du cours 06 Room) |
| `AboutScreen` | `Text("DemoFilms")` | `Text(stringResource(R.string.app_name))` |
| Nom du NavHost | Texte §13 dit « `GestionFilmsNavHost` » mais le code s'appelle `DemoFilmsNavHost` | `DemoFilmsNavHost` |
| Diapo « NavHost » | « route (une chaîne de caractères) » | Routes = objets `@Serializable` (type-safe) |
| `MediaDetailsTopAppBar` | Diapo 011 : seulement `@Composable` ; démo §11 : `@OptIn(ExperimentalMaterial3Api::class)` + `@Composable` | Avec `@OptIn` (le garder) |
| Suppression (détails) | Diapo 011 : `onDeleteClick = { /** TODO : Suppression **/ }` ; diapo 016 / démo §12 : `afficherConfirmation = true` + `ConfirmDeleteDialog` | Version avec dialogue |

### 1.8 Questions d'examen possibles

1. **Quels sont les deux rôles du NavController ?** → Gérer la pile d'écrans et exposer les fonctions permettant de se déplacer (`navigate()`, `popBackStack()`).
2. **Qu'est-ce qu'un NavHost ? Que faut-il lui fournir ?** → Conteneur qui affiche l'écran courant et associe chaque route à un composable ; on lui fournit le `navController` et la `startDestination`.
3. **Différence NavHost / NavGraph ?** → Le NavHost est le composable conteneur ; le NavGraph est le graphe de toutes les destinations, défini à l'intérieur du NavHost.
4. **Quelle règle de structure le prof impose-t-il ?** → Les composables d'écran ne doivent jamais dépendre directement du NavController (on passe des lambdas).
5. **Qu'apporte Navigation 2.8 ?** → La navigation type-safe via Kotlin Serialization, qui remplace les routes en chaînes de caractères.
6. **Quelles librairies/plugin ajouter ?** → `navigation-compose`, `kotlinx-serialization-json`, plugin `org.jetbrains.kotlin.plugin.serialization`.
7. **`object` ou `data class` pour une route ?** → `object` pour une route statique ; `data class` pour une route avec paramètres.
8. **Rôle de `NavBackStackEntry` et `toRoute()` ?** → Conserve l'état de la destination courante ; `toRoute()` en extrait l'objet route typé (ex. `idFilm`).
9. **Pourquoi `popBackStack()` plutôt que `navigate(FilmsRoute)` pour revenir ?** → Revient à l'écran précédent sans cumuler d'instances dans la pile.
10. **À quoi sert `popUpTo<Route>` ?** → Si la page est déjà dans la pile, vide la pile jusqu'à celle-ci (raccourci depuis un menu toujours affiché).
11. **À quoi sert `launchSingleTop = true` ?** → Éviter de superposer plusieurs fois la même destination sur la pile.
12. **Quels emplacements le Scaffold offre-t-il ?** → `topBar`, `bottomBar`, `floatingActionButton`.
13. **Que faut-il faire avec `innerPadding` et pourquoi ?** → Le transférer au contenu (`modifier.padding(innerPadding)`), sinon le contenu est caché derrière le menu ; les composables doivent accepter un `Modifier`.
14. **Comment gérer l'ouverture d'un DropdownMenu ?** → Propriété `expanded` liée à un état `remember { mutableStateOf(false) }` ; clic → `true` → recomposition → menu ouvert ; sélection/dismiss → `false` → recomposition.
15. **AlertDialog vs Dialog ?** → AlertDialog : confirmer/annuler, clé en main, boutons configurables ; Dialog : personnalisable pour un formulaire plus complexe.
16. **Un dialogue Compose est-il une Activity ou un Fragment ?** → Non : c'est un composable spécial géré dans une sous-fenêtre.
17. **Bottom sheet modal vs persistant ?** → Modal : au-dessus de tout avec fond assombri (actions rapides) ; persistant : toujours présent, ne bloque pas l'interface, via `BottomSheetScaffold`.
18. **À quoi sert un Popup ?** → Afficher une infobulle au-dessus d'un élément.
19. **Comment savoir quel item de la barre du bas est sélectionné ?** → `navController.currentBackStackEntryAsState()` → `destination?.hasRoute<FilmsRoute>() == true`.
20. **Comment passer `idFilm` à un ViewModel ?** → `viewModel(factory = viewModelFactory { initializer { MediaDetailsViewModel(idFilm = idFilm ?: 0) } })`.
21. **Écrire le `NavHost` complet de la diapo 007** (3 destinations : `AboutRoute`, `FilmsRoute` avec `navigate(DetailsRoute(idFilm = film.id))`, `DetailsRoute` avec `toRoute()` et `popBackStack()`).
22. **Que contient `libs.versions.toml` pour la navigation ?** → versions `navigationCompose = "2.8.8"`, `kotlinxSerialization = "1.7.3"` ; librairies `androidx-navigation-compose` et `kotlinx-serialization-json` ; plugin `kotlin-serialization` (`org.jetbrains.kotlin.plugin.serialization`, `version.ref = "kotlin"`).
23. **Dans une `TopAppBar`, où placer la flèche de retour et le bouton supprimer ?** → Retour dans `navigationIcon` (`Icons.AutoMirrored.Filled.ArrowBack`) ; supprimer dans `actions` (`Icons.Default.Delete`).
24. **Dans un `AlertDialog`, quel bouton est `confirmButton` et lequel est `dismissButton` ?** → « Supprimer » → `confirmButton` (appelle `onConfirm`) ; « Annuler » → `dismissButton` (appelle `onDismiss`) ; `onDismissRequest = onDismiss` (clic hors du dialogue / retour).
25. **Que fait `onConfirm` dans l'écran de détails ?** → `viewModel.supprimerFilm()`, `afficherConfirmation = false`, puis `onBackClick()` (retour à la liste).
26. **Écrire un `Dialog` personnalisé avec un formulaire** → `Dialog(onDismissRequest = onDismiss) { Surface(shape = MaterialTheme.shapes.large, tonalElevation = 6.dp, ...) { Column { Text; OutlinedTextField; Spacer; Button(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) } } }`.
27. **Quels paramètres a `Popup` dans l'exemple du prof ?** → `alignment = Alignment.TopEnd`, `offset = IntOffset(x = 0, y = -150)` (en pixels), `onDismissRequest` ; le contenu va dans le bloc `{ }`.
28. **Quel exemple réel illustre un bottom sheet persistant ?** → Google Maps (fiche d'un lieu dans le bas, la carte reste utilisable).

---

## Partie 2 — Pratique

> Ordre suivi : la démo du prof. Les imports viennent du code final `DemoFilms` (utile sans Internet).

### Étape 1 — Dépendances Gradle

`gradle/libs.versions.toml` :
```toml
[versions]
...
navigationCompose = "2.8.8"
kotlinxSerialization = "1.7.3"

[libraries]
...
androidx-navigation-compose = { group = "androidx.navigation", name = "navigation-compose", version.ref = "navigationCompose" }
kotlinx-serialization-json = { group = "org.jetbrains.kotlinx", name = "kotlinx-serialization-json", version.ref = "kotlinxSerialization" }

[plugins]
kotlin-serialization = { id = "org.jetbrains.kotlin.plugin.serialization", version.ref = "kotlin" }
```
*Source : diapo 005 = démo §3 (code final : `navigationCompose = "2.10.2"`, `kotlinxSerialization = "1.11.0"` — garder les versions déjà présentes dans le squelette si elles existent)*

`app/build.gradle.kts` :
```kotlin
plugins {
    ...
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    ...
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.serialization.json)
}
```
*Source : démo §3*

Si on utilise `Icons.Default.Movie` (barre du bas), il faut aussi les icônes étendues :
```toml
androidx-compose-material-icons-extended = { group = "androidx.compose.material", name = "material-icons-extended"}
```
```kotlin
implementation(libs.androidx.compose.material.icons.extended)
```
*Source : code final `libs.versions.toml` / `app/build.gradle.kts`*

➡ **Synchroniser Gradle.**

### Étape 2 — (Pré-requis données) id + trouver/supprimer dans le repository

`Film` doit avoir un `id` :
```kotlin
data class Film(
    val id: Int,
    val titre: String,
    val annee: Int,
    val note: Double
)
```
*Source : démo §1*

`IFilmRepository` :
```kotlin
suspend fun trouverFilm(id: Int): Film?

suspend fun supprimerFilm(id: Int)
```
*Source : démo §2*

`FakeFilmRepository` :
```kotlin
override suspend fun trouverFilm(id: Int): Film? =
    withContext(Dispatchers.IO) {

        delay(1000.milliseconds)

        FakeFilmData.fullList
            .firstOrNull { it.id == id }
    }

override suspend fun supprimerFilm(id: Int) {
    withContext(Dispatchers.IO) {
        val film = FakeFilmData.fullList.firstOrNull { it.id == id }
        if (film != null) {
            FakeFilmData.fullList.remove(film)
        } else {
            throw Exception("Film introuvable")
        }
    }
}
```
*Source : démo §2 (ajouter les id dans `FakeFilmData` et passer les listes en `mutableListOf`)*

### Étape 3 — Écran statique « À propos »

`ui/screens/AboutScreen.kt` :
```kotlin
@Composable
fun AboutScreen() {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("DemoFilms")
        Text("Application de démonstration")
    }
}
```
*Source : démo §4*

### Étape 4 — Routes (`ui/navigation/Routes.kt`)

```kotlin
package cstjean.mobile2.demofilms.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
object FilmsRoute

@Serializable
object AboutRoute

@Serializable
data class DetailsRoute(val idFilm: Int)

@Serializable
object CreateFilmRoute
```
*Source : code final `Routes.kt` (= démo §5 + `CreateFilmRoute` de l'exercice §14)*

### Étape 5 — NavHost initial + MainActivity

`ui/DemoFilmsApp.kt` :
```kotlin
@Composable
fun DemoFilmsApp() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = FilmsRoute
    ) {
        composable<FilmsRoute> {
            MediaScreen()
        }
        composable<AboutRoute> {
            AboutScreen()
        }
    }
}
```
*Source : démo §5 (NavHost = diapo 004)*

`MainActivity` :
```kotlin
setContent {
    DemoFilmsTheme {
        //MediaScreen()
        DemoFilmsApp()
    }
}
```
*Source : démo §5*

### Étape 6 — Écran de détails : UiState + ViewModel avec paramètre

`viewmodel/MediaDetailsUiState.kt` :
```kotlin
data class MediaDetailsUiState(
    val film: Film? = null,
    val isLoading: Boolean = false,
    val erreur: String? = null
)
```
*Source : démo §6*

`viewmodel/MediaDetailsViewModel.kt` :
```kotlin
class MediaDetailsViewModel(
    private val repository: IFilmRepository = FakeFilmRepository(),
    private val idFilm: Int
) : ViewModel() {

    private val _uiState =
        MutableStateFlow(MediaDetailsUiState())

    val uiState =
        _uiState.asStateFlow()

    init {
        chargerFilm()
    }

    fun supprimerFilm() {
        viewModelScope.launch {
            repository.supprimerFilm(idFilm)
        }
    }

    private fun chargerFilm() {

        viewModelScope.launch {

            _uiState.update {
                it.copy(isLoading = true)
            }

            try {

                val film =
                    repository.trouverFilm(idFilm)

                _uiState.update {
                    it.copy(
                        film = film,
                        isLoading = false
                    )
                }

            } catch (e: Exception) {

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        erreur = e.message
                    )
                }
            }
        }
    }
}
```
*Source : démo §6*

`ui/screens/MediaDetailsScreen.kt` (version de base, avant menu) — le `viewModel` est créé avec **`viewModelFactory`** pour lui passer `idFilm` :
```kotlin
@Composable
fun MediaDetailsScreen(
    modifier: Modifier = Modifier,
    idFilm: Int?,
    onBackClick: () -> Unit,
    viewModel: MediaDetailsViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                MediaDetailsViewModel(idFilm = idFilm ?: 0) 
                // ou gerez le null selon vos besoins
            }
        }
    )
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    MediaDetailsContent(uiState, modifier)
}

@Composable
private fun MediaDetailsContent(
    uiState: MediaDetailsUiState,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when {
            uiState.isLoading -> {
                CircularProgressIndicator()
            }

            uiState.erreur != null -> {
                Text(
                    text = uiState.erreur,
                    color = MaterialTheme.colorScheme.error
                )
            }

            else -> {
                if (uiState.film == null) {
                    Text(
                        text = "Film introuvable!",
                        color = MaterialTheme.colorScheme.error
                    )
                } else {
                    MediaDetails(
                        uiState.film.titre,
                        uiState.film.annee,
                        uiState.film.note
                    )
                }
            }
        }
    }
}

@Composable
private fun MediaDetails(
    titre: String,
    annee: Int,
    note: Double
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = titre,
            style = MaterialTheme.typography.headlineMedium
        )
        Text(
            "Année : ${annee}",
            style = MaterialTheme.typography.bodyLarge
        )
        Text(
            "Note : ${note}/10",
            style = MaterialTheme.typography.bodyLarge
        )
    }
}
```
*Source : démo §6*

Imports utiles (factory) :
```kotlin
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
```
*Source : code final `MediaDetailsScreen.kt`*

### Étape 7 — Lambda de navigation dans l'écran de liste

L'écran ne connaît **pas** le `navController` : il reçoit `onDetailsClick`.
```kotlin
@Composable
fun MediaScreen(
    viewModel: MediaViewModel = viewModel(),
    onDetailsClick: (Film) -> Unit = { }
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    
    MediaContent(
        uiState = uiState,
        onDetailsClick = { film ->
            // On conserve l'action locale dans le ViewModel
            viewModel.selectionnerFilm(film)
            // On déclenche la navigation
            onDetailsClick(film)             
        }
    )
}
```
*Source : démo §7 (propager ensuite `onDetailsClick` jusqu'à `MediaList` → `MediaCard(..., onDetailsClick = { onDetailsClick(film) })`, voir démo §9)*

### Étape 8 — NavHost type-safe avec argument (`DetailsRoute(idFilm)` + `toRoute()`)

```kotlin
NavHost(
    navController = navController,
    startDestination = FilmsRoute
) {
    composable<AboutRoute> {
        AboutScreen()
    }

    composable<FilmsRoute> {
        MediaScreen(onDetailsClick = { film ->
            // Instanciation directe de la route avec son argument
            navController.navigate(DetailsRoute(idFilm = film.id))
        })
    }

    composable<DetailsRoute> { backStackEntry ->
        // Extraction typée et automatique de l'argument via toRoute()
        val route: DetailsRoute = backStackEntry.toRoute()

        MediaDetailsScreen(
            idFilm = route.idFilm,
            onBackClick = { navController.popBackStack() }
        )
    }
}
```
*Source : diapo 007 = démo §8*

### Étape 9 — Propager le `modifier` + menu dans la TopAppBar (liste, tri)

9a. Chaque composable d'affichage reçoit et réutilise `modifier` (`MediaScreen` → `MediaContent` → `MediaList`) :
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
```
*Source : démo §9*

9b. Méthodes de tri dans `MediaViewModel` :
```kotlin
fun trierParTitre() {
    _uiState.update {
        it.copy(
            films = it.films.sortedBy { film -> film.titre }
        )
    }
}

fun trierParNote() {
    _uiState.update {
        it.copy(
            films = it.films.sortedByDescending { film -> film.note }
        )
    }
}
```
*Source : démo §10*

9c. `Scaffold` + `TopAppBar` + `DropdownMenu` extrait dans un composable (version finale propre) :
```kotlin
@Composable
fun MediaScreen(
    modifier: Modifier = Modifier,
    viewModel: MediaViewModel = viewModel(),
    onDetailsClick: (Film) -> Unit = { }
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            MediaTopAppBar(
                onSortByTitle = { viewModel.trierParTitre() },
                onSortByRating = { viewModel.trierParNote() }
            )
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
*Source : démo §10 (version refactorisée)*

Imports (code final `MediaScreen.kt`) :
```kotlin
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
```
*Source : code final `MediaScreen.kt`*

### Étape 10 — Menu des détails (retour + supprimer) et dialogue de confirmation

10a. TopAppBar des détails (`navigationIcon` + `actions`) :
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
*Source : diapo 011 = démo §11 (la diapo omet `@OptIn`)*

10b. Dialogue de confirmation (`AlertDialog`) :
```kotlin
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
*Source : diapo 016 (gauche) = démo §12*

10c. Intégration dans `MediaDetailsScreen` (Scaffold + état local du dialogue + appel au ViewModel) :
```kotlin
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaDetailsScreen(
    modifier: Modifier = Modifier,
    idFilm: Int?,
    onBackClick: () -> Unit,
    viewModel: MediaDetailsViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                MediaDetailsViewModel(idFilm = idFilm ?: 0) 
            }
        }
    )
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // Simple variable indiquant si la boîte de dialogue est affichée.
    var afficherConfirmation by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            MediaDetailsTopAppBar(
                onBackClick = onBackClick,
                onDeleteClick = {
                    // On peut demander la confirmation
                    afficherConfirmation = true
                }
            )
        }
    ) { innerPadding ->
        MediaDetailsContent(uiState, modifier.padding(innerPadding))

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
    }
}
```
*Source : démo §12*

> Remarque : dans la démo, l'état « dialogue affiché » est un **état local `remember`** dans l'écran, **pas** un champ du `UiState`. La suppression elle-même passe par le ViewModel (`viewModel.supprimerFilm()` → `repository.supprimerFilm(idFilm)` dans `viewModelScope.launch`), puis retour via `onBackClick()` (= `popBackStack()` dans le NavHost).

Imports (code final `MediaDetailsScreen.kt`) :
```kotlin
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
```
*Source : code final `MediaDetailsScreen.kt`*

### Étape 11 — Barre de navigation du bas (`NavigationBar`) + NavHost séparé

11a. Extraire le graphe dans `DemoFilmsNavHost` (reçoit `navController` + `modifier`) :
```kotlin
 @Composable
private fun DemoFilmsNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = FilmsRoute,
        modifier = modifier
    ) {
        composable<AboutRoute> {
            AboutScreen()
        }

        composable<FilmsRoute> {
            MediaScreen(onDetailsClick = { film ->
                navController.navigate(DetailsRoute(idFilm = film.id))
            })
        }

        composable<DetailsRoute> { backStackEntry ->
            val route: DetailsRoute = backStackEntry.toRoute()

            MediaDetailsScreen(
                idFilm = route.idFilm,
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}
```
*Source : démo §13*

11b. `DemoFilmsApp` avec `Scaffold(bottomBar = { NavigationBar { ... } })` :
```kotlin
@Composable
fun DemoFilmsApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    // Vérification typée de la destination active
                    selected = currentDestination?.hasRoute<FilmsRoute>() == true,
                    onClick = {
                        navController.navigate(FilmsRoute) {
                            popUpTo<FilmsRoute> { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    icon = { Icon(Icons.Default.Movie, contentDescription = "Films") },
                    label = { Text("Films") }
                )
                NavigationBarItem(
                    selected = currentDestination?.hasRoute<AboutRoute>() == true,
                    onClick = {
                        navController.navigate(AboutRoute) {
                            launchSingleTop = true
                        }
                    },
                    icon = { Icon(Icons.Default.Info, contentDescription = "À propos") },
                    label = { Text("À propos") }
                )
            }
        }
    ) { innerPadding ->
        DemoFilmsNavHost(
            navController = navController,
            modifier = Modifier.padding(innerPadding)
        )
    }
}
```
*Source : démo §13 (code final : `popUpTo<FilmsRoute> { inclusive = false }`)*

Imports (code final `DemoFilmsApp.kt`) :
```kotlin
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
```
*Source : code final `DemoFilmsApp.kt`*

### Étape 12 (exercice §14 de la démo) — Nouvelle destination avec FAB (formulaire de création)

Ce que demande la démo : ajouter la route, l'intégrer au `NavHost`, ajouter un `FloatingActionButton` dans `MediaScreen`, déclencher la navigation et revenir à la liste après création. Solution présente dans le code final :

Dans `MediaScreen` (nouveau paramètre + emplacement `floatingActionButton`) :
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
*Source : code final `MediaScreen.kt`*

Dans le NavHost (extrait, version cours 06 avec `repository` injecté par factory) :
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

        composable<DetailsRoute> { backStackEntry ->
            val route: DetailsRoute = backStackEntry.toRoute()

            MediaDetailsScreen(
                idFilm = route.idFilm,
                viewModel = viewModel(
                    factory = viewModelFactory {
                        //Création du ViewModel en passant le repository au constructeur
                        initializer { MediaDetailsViewModel(repository, route.idFilm) }
                    }),
                onBackClick = { navController.popBackStack() }
            )
        }

        composable<CreateFilmRoute> {
            CreateFilmScreen(
                viewModel = viewModel(
                    factory = viewModelFactory {
                        //Création du ViewModel en passant le repository au constructeur
                        initializer { CreateFilmViewModel(repository) }
                    }),
                onBackClick = { navController.popBackStack() },
                onFilmCreated = {
                    navController.popBackStack()
                }
            )
        }
```
*Source : code final `DemoFilmsApp.kt` (`repository` vient de `val app = LocalContext.current.applicationContext as DemoFilmsApplication` — cours 06). Sans Room (cours 05), on peut garder `viewModel()` par défaut et seulement ajouter `onCreateClick = { navController.navigate(CreateFilmRoute) }` + `composable<CreateFilmRoute> { CreateFilmScreen(onBackClick = { navController.popBackStack() }, onFilmCreated = { navController.popBackStack() }) }` // (ajout : liaison selon le style du prof)*

> `CreateFilmUiState`, `CreateFilmViewModel` (`creerFilm(onSuccess)`) et `CreateFilmScreen` : voir démo §14.1–14.5. Le ViewModel « ne fait pas directement de navigation » : il appelle `onSuccess()` et c'est l'écran/NavHost qui décide (`popBackStack()`).

### Étape 13 (si demandé) — `Dialog` personnalisé et `Popup` (exemples des diapos, non intégrés à la démo)

Recette `Dialog` (formulaire) :
1. Créer un composable qui reçoit `onDismiss: () -> Unit`.
2. `Dialog(onDismissRequest = onDismiss) { ... }` ; dedans, une `Surface` (forme + élévation) puis une `Column` avec le contenu.
3. L'afficher comme l'`AlertDialog` : état local `var afficher by remember { mutableStateOf(false) }` + `if (afficher) { CustomFormDialog(onDismiss = { afficher = false }) }`. *(ajout : liaison selon le style du prof — même mécanique que `afficherConfirmation`)*

```kotlin
@Composable
fun CustomFormDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth().padding(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Formulaire sur mesure", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(value = "", onValueChange = {}, label = { Text("Nom") })
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                    Text("Valider")
                }
            }
        }
    }
}
```
*Source : diapo 018 (précision : import `androidx.compose.ui.window.Dialog`, et `androidx.compose.ui.window.Popup` pour la recette suivante)*

Recette `Popup` (infobulle au-dessus d'un élément, ex. genre/durée au-dessus d'une `MediaCard` — capture diapo 021) :
```kotlin
Popup(
    alignment = Alignment.TopEnd,
    offset = IntOffset(x = 0, y = -150), // Décalage direct en pixels
    onDismissRequest = { /* ... */ }
) {
    // Contenu du Popup
}
```
*Source : diapo 021*

> Bottom sheets : aucune implémentation dans les diapos ni dans la démo (seulement la définition modal / persistant + `BottomSheetScaffold` pour le persistant).

### Checklist finale

- [ ] `libs.versions.toml` : `navigationCompose`, `kotlinxSerialization`, librairies `androidx-navigation-compose` + `kotlinx-serialization-json`, plugin `kotlin-serialization`.
- [ ] `app/build.gradle.kts` : `alias(libs.plugins.kotlin.serialization)` + 2 `implementation(...)` (+ `material.icons.extended` si `Icons.Default.Movie`). **Sync Gradle.**
- [ ] `ui/navigation/Routes.kt` : routes `@Serializable` (`object` statique, `data class` avec paramètre), suffixe `Route`.
- [ ] `DemoFilmsApp()` : `rememberNavController()`, `NavHost(navController, startDestination = FilmsRoute, modifier = modifier)`.
- [ ] Une entrée `composable<XxxRoute> { }` par écran ; argument lu avec `backStackEntry.toRoute()`.
- [ ] `MainActivity` appelle `DemoFilmsApp()` dans le thème.
- [ ] Écrans **sans** `navController` : lambdas `onDetailsClick`, `onBackClick`, `onCreateClick`.
- [ ] Navigation : `navController.navigate(DetailsRoute(idFilm = film.id))` ; retour `navController.popBackStack()`.
- [ ] ViewModel avec paramètre : `viewModel(factory = viewModelFactory { initializer { MediaDetailsViewModel(idFilm = idFilm ?: 0) } })`.
- [ ] Tous les composables d'affichage ont `modifier: Modifier = Modifier` et on passe `modifier.padding(innerPadding)`.
- [ ] `TopAppBar` dans `Scaffold(topBar = ...)` + `@OptIn(ExperimentalMaterial3Api::class)`.
- [ ] `DropdownMenu(expanded = menuOuvert, onDismissRequest = { menuOuvert = false })` ; chaque item remet `menuOuvert = false`.
- [ ] Détails : `navigationIcon` (ArrowBack) + `actions` (Delete).
- [ ] `AlertDialog` affiché si `afficherConfirmation` ; `onConfirm` : `viewModel.supprimerFilm()`, fermer, `onBackClick()` ; `onDismiss` : fermer.
- [ ] `NavigationBar` dans `Scaffold(bottomBar = ...)` ; `selected = currentDestination?.hasRoute<XxxRoute>() == true` ; `popUpTo<FilmsRoute> { ... }` + `launchSingleTop = true`.
- [ ] `DemoFilmsNavHost(navController, modifier = Modifier.padding(innerPadding))`.
- [ ] (Bonus) FAB `floatingActionButton` → `navigate(CreateFilmRoute)` ; après création `popBackStack()`.
