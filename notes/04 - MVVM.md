# 04 - MVVM

> Sources : diapos `04-MVVM-A26` (S. Huot) + projet démo `DemoFilms` (`cours/06 - SQLite et Room/DemoFilms_extrait/DemoFilms`) + `00 - Guide de style du prof.md`.
> Quand les diapos et la démo divergent, **la démo fait foi** (signalé par ⚠️ *Divergence*).

**Sommaire**

- Partie 1 — Théorie
  1. État local et recomposition (`remember`, `mutableStateOf`)
  2. State hoisting (données ↓, événements ↑)
  3. Limites de la gestion d'état local
  4. Architecture MVVM : Model / View / ViewModel
  5. Avantages de MVVM et « pourquoi pas MVC ? »
  6. État d'un écran : UiState
  7. `StateFlow` / `MutableStateFlow` / `update` / `copy()` / `collectAsStateWithLifecycle()`
  8. `viewModelScope` et coroutines
  9. Repository (interface `I…`, `Fake…`, `Room…`)
  10. Création du ViewModel : `viewModel()`, `viewModelFactory { initializer { } }`, repository de l'`Application`
  11. Variante « flux » : `combine` + `stateIn`
  12. Séparation UI / logique (activity presque vide)
  13. Pièges + Questions d'examen possibles
- Partie 2 — Pratique
  - Recette pas à pas (dépendances → modèle → repository → UiState → ViewModel → Screen/Content → factory → navigation)
  - Variante `combine` + `stateIn` (MediaViewModel)
  - Formulaire avec validation (CreateFilmViewModel)
  - Checklist finale

---

## Partie 1 — Théorie

### 1. État local et recomposition

**Constat (diapos)** :
- Un composable est **une fonction** → il n'y a **pas de mémoire entre deux appels**.
- Avec Jetpack Compose, l'interface utilisateur est **le reflet direct d'un état**.
- Lorsque l'état observé est modifié, le processus de **recomposition** est appelé (la fonction est ré-exécutée).

Pour qu'un composable conserve une valeur entre deux compositions, deux concepts :

| Concept | Rôle (diapos) |
|---|---|
| `remember` | **Conserver** les valeurs pendant les recompositions. |
| `mutableStateOf` | Rendre la valeur **observable** par Compose (un changement → recomposition). |

Exemple des diapos (le compteur) :

```kotlin
var compteur by remember {
    mutableStateOf(0)
}
```

```kotlin
Column {
    Text("Compteur : $compteur")

    Button(
        onClick = {
            compteur++
        }
    ) {
        Text("Ajouter")
    }
}
```
*Source : diapo 004* — `compteur` est une variable d'état déclarée avec `var ... by remember { mutableStateOf(0) }`. Chaque clic fait `compteur++` → l'état change → recomposition → le `Text` affiche la nouvelle valeur.

Exemple réel dans la démo (état purement visuel : menu ouvert/fermé) :

```kotlin
// Force donc une recomposition si la valeur change.
var menuOuvert by remember { mutableStateOf(false) }
```
*Source : `ui/screens/MediaScreen.kt` (MediaTopAppBar)*

```kotlin
var afficherConfirmation by remember { mutableStateOf(false) }
```
*Source : `ui/screens/MediaDetailsScreen.kt`*

> ⚠️ **Piège (diapos)** : cette solution est **semi-fonctionnelle** : le compteur (exemple des diapos) est **réinitialisé lorsque l'activity est détruite** (ex. rotation).
> - `remember` sans `mutableStateOf` → la valeur est gardée mais Compose ne se recompose pas quand elle change.
> - `mutableStateOf` sans `remember` → la valeur est recréée à chaque recomposition (retour à la valeur initiale).
> - Imports nécessaires avec `by` : `androidx.compose.runtime.getValue` et `androidx.compose.runtime.setValue`.

**Usage dans la démo** : `remember { mutableStateOf() }` n'est utilisé **que pour de l'état d'UI éphémère** (menu déroulant ouvert, dialogue de confirmation affiché). Les **données** de l'écran sont dans le ViewModel.

### 2. State hoisting

Objectif : rendre un composable **le plus réutilisable possible** → le rendre **stateless** et l'isoler autant que possible de toute logique métier.

Principe (diapos) :
- **Les données descendent** du composant parent vers le composant enfant.
- **Les événements remontent** du composant enfant vers le composant parent.

« Ce concept devra **toujours** être appliqué afin de conserver une structure constante et adéquate. »

> Note : c'est ce qu'on appelle couramment le **flux de données unidirectionnel** (UDF). Le terme « UDF » n'apparaît **pas** dans les diapos ; elles parlent de *state hoisting* (données ↓ / événements ↑). Dans la démo, la chaîne complète est : `ViewModel` → `uiState` → `XxxScreen` → `XxxContent` (données ↓) ; clic → lambda `onXxx` → méthode du `ViewModel` (événements ↑).

Exemple démo — `MediaContent` est stateless : il reçoit l'état et une lambda.

```kotlin
@Composable
private fun MediaContent(
    uiState: MediaUiState,
    //Ajout du modifier
    modifier: Modifier = Modifier,
    onDetailsClick: (Film) -> Unit
) { ... }
```
*Source : `ui/screens/MediaScreen.kt`*

| | Stateful (`XxxScreen`) | Stateless (`XxxContent`, `MediaCard`…) |
|---|---|---|
| Possède/obtient l'état | Oui (`viewModel`, `collectAsStateWithLifecycle`) | Non, reçoit `uiState` / valeurs en paramètres |
| Événements | Les relaie au ViewModel / à la navigation | Les remonte via des lambdas (`onXxxClick`) |
| Réutilisable / prévisualisable | Peu | Oui (`@Preview` avec `FakeFilmData`) |
| Visibilité dans la démo | `fun` publique | souvent `private fun` |

### 3. Limites de la gestion d'état local

Il ne suffit pas d'utiliser `remember { mutableStateOf(...) }` pour gérer l'état d'un élément affiché. Limites (diapos) :

| Limite | Explication |
|---|---|
| **Perte de données lors de la rotation d'écran** | Les données en mémoire (`remember`) sont détruites lorsque l'activité est recréée. |
| **Couplage fort** | Si l'écran gère les appels réseau/BD, l'UI devient une classe illisible et impossible à tester. |
| **Incohérence** | Gérer plusieurs variables d'état indépendantes (chargement, données affichées, erreurs) mène à des états incohérents. |

**Solution préconisée par Google : structure Model-View-ViewModel.**

### 4. Architecture MVVM

**Définition** : structure qui permet de **séparer clairement** l'affichage visuel (View), la logique qui gère les données (ViewModel) et les données elles-mêmes (Model).
**Objectif** : rendre l'application plus facile à **maintenir**, à **tester** et à **faire évoluer**, en évitant de tout mélanger au même endroit.

```
 View (Composables)  ──événements──▶  ViewModel  ──demande──▶  Model (Repository → BD / API / fichiers)
        ▲                                │                         │
        └──────── uiState (StateFlow) ◀──┴──────── données ◀───────┘
```

Schéma des diapos (« ARCHITECTURE MVVM (Model-View-ViewModel) », source : Gemini) — *Source : diapo 010* :

| VUE (View) | ⇄ | VIEWMODEL | ⇄ | MODÈLE (Model) |
|---|---|---|---|---|
| Affiche l'interface utilisateur. | ViewModel → Vue : **Expose l'état (State) / Mises à jour** | Gère l'état de l'UI (State). | Modèle → ViewModel : **Données** | Gère la logique métier et les données. |
| Réagit aux événements utilisateur. | Vue → ViewModel : **Événements utilisateur / Actions** | Traite la logique de présentation. | ViewModel → Modèle : **Requête de données** ; retour : **Données / Flux** | Provient de bases de données, API réseau, dépôts (Repositories). |
| Lit l'état d'UI exposé par le ViewModel. | | **N'a pas de référence à la Vue.** | | |

#### Model
Couche qui englobe **la définition des données** et **la mécanique permettant de les récupérer et de les modifier**. Exemples :
- Classes de données (ex. `Film.kt`)
- Les **repositories** permettant d'obtenir / modifier les données à partir de : bases de données, fichiers, API, etc.

Dans la démo : `data/Film.kt`, `repository/IFilmRepository.kt`, `FakeFilmRepository.kt`, `RoomFIlmRepository.kt`, `database/…`.

#### View
- Représente principalement **ce que l'on voit** (l'interface graphique).
- Rôle : **afficher** les informations à l'écran et **détecter** ce que fait l'utilisateur.
- **Elle ne prend aucune décision.**
- Exemples (diapos) : `FilmCard.kt`, `FilmScreen.kt`, `MainActivity.kt`, etc.
  ⚠️ *Divergence* : dans la démo, ces fichiers s'appellent `MediaCard.kt`, `MediaScreen.kt` (+ `MediaDetailsScreen.kt`, `CreateFilmScreen.kt`, `DemoFilmsApp.kt`).

#### ViewModel
Couche ajoutée qui fait **le pont entre la Vue et le Modèle**. Tâches (diapos) :
- **Reçoit les actions de l'utilisateur** venant de la vue → c'est dans cette couche que sont **gérés les événements**.
- **Récupère** les informations nécessaires du modèle.
- **Prépare et fournit** les données dans un format prêt à être affiché par la vue.
- Est le **gardien et gestionnaire de l'état de l'interface** (via un **UiState**).
- Normalement **un ViewModel par écran** d'affichage.
- **Important : chaque classe hérite de la classe `ViewModel`** (`androidx.lifecycle.ViewModel`).
- Schéma diapo 010 : le ViewModel **n'a pas de référence à la Vue** (c'est la Vue qui lit l'état qu'il expose).

| Couche | Contient | Ne doit PAS contenir | Démo |
|---|---|---|---|
| Model | data class, repository, accès BD/API/fichiers | composables, état d'écran | `Film`, `IFilmRepository`, `RoomFilmRepository` |
| View | composables, Activity | logique métier, appels BD/réseau, décisions | `MediaScreen`, `MediaCard`, `MainActivity` |
| ViewModel | UiState, gestion des événements, appels au repository | composants graphiques (`Composable`, `Context` d'UI) | `MediaViewModel`, `MediaDetailsViewModel`, `CreateFilmViewModel` |

### 5. Avantages de MVVM — et pourquoi pas MVC ?

Avantages (diapos) :
- **Autonomie de l'affichage** : la Vue se contente de « réagir » automatiquement quand les données du ViewModel changent.
- **Survie aux rotations** : l'interface se redessine, mais **le ViewModel reste intact en mémoire** sans perdre le travail en cours.
- **Code propre et testable** : comme le ViewModel **ne contient aucun composant graphique**, il est très simple de tester sa logique de manière automatisée.

**Pourquoi pas MVC ?**
- L'**Activity jouerait deux rôles** : la vue **et** le contrôleur.
- Même en créant une couche supplémentaire pour le contrôleur, il devient difficile d'interagir avec les Activity puisqu'elles ont **leur propre cycle de vie**.
- À la **rotation d'écran**, le fait de **détruire l'Activity** rendra difficile la conservation de l'état des données.

| | MVC (Android) | MVVM |
|---|---|---|
| Rôle de l'Activity | Vue + contrôleur | Presque vide : charge un composable |
| Rotation | Activity détruite → état perdu | ViewModel survit → état conservé |
| Testabilité | Difficile (lié au cycle de vie) | ViewModel testable sans UI |

### 6. État d'un écran — UiState

Avec le ViewModel, on peut conserver les données **au-delà de la vue** :
- On peut utiliser les **coroutines Kotlin** pour charger les données **sans affecter le Thread principal**.
- On peut utiliser la portée **`viewModelScope`** pour lier les données au **cycle de vie du ViewModel**.

**Que conserver comme état ?** Instinctivement les données de la BD — vrai, mais on va plus loin : **l'état de l'écran associé** (données + validations en cours + tout autre état possible : chargement, erreurs, etc.).

**Chaque écran devrait avoir deux classes associées : un `UiState` et un `ViewModel`.**

Champs de l'exemple des diapos : `films` (données à afficher), `isLoading` (écran en chargement), `errorMessage` (message d'erreur possiblement généré par une exception).
⚠️ *Divergence* : la démo nomme ce champ **`erreur`** (pas `errorMessage`) et la classe `MediaUiState` (diapos : `FilmsUiState`). Suivre la démo.

Code des diapos :

```kotlin
// Représente l'état complet de l'écran Films
data class FilmsUiState(
    val films: List<Film> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val filmSelectionne: Film? = null
)
```
*Source : diapo 017* (le 4e champ `filmSelectionne` n'est pas cité dans le texte de la diapo, mais il est dans le code).

Équivalent dans la démo :

```kotlin
data class MediaUiState(
    val films: List<Film> = emptyList(),
    val filmSelectionne: Film? = null,
    val isLoading: Boolean = false,
    val erreur: String? = null
)
```
*Source : `viewmodel/MediaUiState.kt`*

```kotlin
data class MediaDetailsUiState(
    val film: Film? = null,
    val isLoading: Boolean = false,
    val erreur: String? = null
)
```
*Source : `viewmodel/MediaDetailsUiState.kt`*

```kotlin
data class CreateFilmUiState(
    val titre: String = "",
    val annee: String = "",
    val note: String = "",
    val erreurTitre: String? = null,
    val erreurAnnee: String? = null,
    val erreurNote: String? = null,
    val isSaving: Boolean = false,
    val erreur: String? = null
)
```
*Source : `viewmodel/CreateFilmUiState.kt`*

Règles (style du prof) :
- Toujours une **`data class`** (pour `copy()`) avec **valeurs par défaut** pour tous les champs (`MutableStateFlow(XxxUiState())`).
- Propriétés **`val`** (immuables) : on ne modifie jamais un état, on en crée un nouveau avec `copy()`.
- Formulaire : champs en **`String`** (ce que l'usager tape, même pour `annee`/`note`) + un `erreurChamp: String?` par champ.
- Un **seul objet d'état** au lieu de plusieurs variables indépendantes → règle la limite « incohérence ».

### 7. StateFlow, MutableStateFlow, update, copy, collectAsStateWithLifecycle

Rappel cours 3 : on a testé un **`Flow`** pour simuler le chargement lent d'une liste de films. Ici, au lieu de recevoir successivement des films, on reçoit successivement **des états de l'écran**.
- On utilise un **`StateFlow`** pour stocker l'état de l'écran.
- Ce flux permet d'**enchaîner une série d'états** qui mettent à jour l'UI. Ex. : *En cours de chargement → Affichage de la liste de films → Affichage du film sélectionné → Erreur → …*
- **Compose observe le StateFlow** représentant l'état de l'écran ; il suffit donc de **mettre à jour cet état pour forcer une recomposition**.

Mise à jour :
- Dès que l'état est modifié, appeler la fonction **`update`** et modifier la donnée impliquée.
- Comme la classe d'état est une `data class`, on crée facilement un **nouvel état à partir du précédent** avec **`copy()`**.
- L'état est **modifiable à l'intérieur** de la classe (**`MutableStateFlow`**) mais **uniquement en lecture à l'extérieur**.

Code des diapos :

```kotlin
private val _uiState =
    MutableStateFlow(FilmsUiState())

val uiState: StateFlow<FilmsUiState> =
    _uiState.asStateFlow()
```
*Source : diapo 019*

Même chose dans la démo (type implicite) :

```kotlin
private val _uiState = MutableStateFlow(CreateFilmUiState())

val uiState = _uiState.asStateFlow()
```
*Source : `viewmodel/CreateFilmViewModel.kt`*

Mise à jour avec `update` + `copy()` dans les diapos (début de `chargerFilms`) :

```kotlin
private fun chargerFilms() {
    viewModelScope.launch {

        _uiState.update {
            it.copy(
                isLoading = true
            )
        }

        try {
            val films = repository.chargerFilms()

            _uiState.update {
                it.copy(
                    films = films,
                    isLoading = false
                )
            }

        } catch (e: Exception) {
```
*Source : diapo 020 (image tronquée après le `catch` ; version complète diapo 024, voir §8)*

```kotlin
_uiState.update {
    it.copy(
        titre = titre,
        erreurTitre = null
    )
}
```
*Source : `viewmodel/CreateFilmViewModel.kt` (`modifierTitre`)*

| | `MutableStateFlow` (`_uiState`) | `StateFlow` (`uiState`) |
|---|---|---|
| Visibilité | `private` (dans le ViewModel) | public (lu par la View) |
| Accès | lecture **et** écriture (`update`, `.value =`) | **lecture seule** |
| Création | `MutableStateFlow(XxxUiState())` | `_uiState.asStateFlow()` ou `… .stateIn(...)` |
| Qui l'utilise | le ViewModel | l'écran (`collectAsStateWithLifecycle()`) |

Note : le texte de la diapo 020 dit « en lecture à l'extérieur (**Flow**) », mais le code des diapos (019, 023) et la diapo « En résumé » exposent bien un **`StateFlow`** : `val uiState: StateFlow<FilmsUiState> = _uiState.asStateFlow()`. La démo fait de même (`asStateFlow()` ou type explicite `StateFlow<MediaUiState>`). Retenir **StateFlow**.

| | `Flow` | `StateFlow` |
|---|---|---|
| Valeur courante | Non | Oui, toujours une valeur (`.value`) |
| Valeur initiale | Non requise | Obligatoire (`MutableStateFlow(XxxUiState())` / `initialValue`) |
| Usage dans la démo | Repository : `observerFilms(): Flow<List<Film>>` (Room) | ViewModel : état de l'écran |

`update { }` vs `.value =` : la démo utilise `_uiState.update { it.copy(...) }` pour l'UiState (modifie à partir de l'état précédent `it`), et `.value = ` pour de simples `MutableStateFlow` d'un seul champ (`_triOption.value = TriOption.TITRE` dans `MediaViewModel`).

**Observation côté View** : pour observer un StateFlow dans Compose **de manière efficace et sécurisée vis-à-vis du cycle de vie Android**, on utilise **`collectAsStateWithLifecycle()`**.

```kotlin
val uiState by viewModel.uiState.collectAsStateWithLifecycle()
```
*Source : `ui/screens/MediaScreen.kt`* — import : `androidx.lifecycle.compose.collectAsStateWithLifecycle` (+ `androidx.compose.runtime.getValue` pour `by`).

Exemple complet des diapos (écran stateful) :

```kotlin
// Stateful Screen : Reçoit le ViewModel et observe l'état
@Composable
fun FilmsScreen(
    viewModel: FilmsViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    FilmsContent(
        uiState = uiState,
        onDetailsClick = viewModel::selectionnerFilm
    )
}
```
*Source : diapos 021 et 025* — l'événement est passé par **référence de fonction** (`viewModel::selectionnerFilm`).

### 8. viewModelScope et coroutines

- `viewModelScope` : portée de coroutines **liée au cycle de vie du ViewModel** (import `androidx.lifecycle.viewModelScope`).
- `viewModelScope.launch { }` lance le travail asynchrone (appels `suspend` au repository) sans bloquer le thread principal.
- Le repository fait le travail lourd sur `Dispatchers.IO` (`withContext(Dispatchers.IO)` ou `.flowOn(Dispatchers.IO)` dans `FakeFilmRepository`).
- Modèle du chargement (diapos « En résumé ») : `isLoading` mis à **true** au départ (affiche une progression) → chargement terminé : la liste est mise à jour et `isLoading` passe à **false** → un mécanisme de gestion d'erreur permet d'afficher l'erreur.

```kotlin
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
```
*Source : `viewmodel/MediaDetailsViewModel.kt`* (appelée depuis `init { chargerFilm() }`)

Le même patron dans les diapos : `FilmsViewModel.chargerFilms()` (code complet en Partie 2, Étape 4). Dans le `catch`, les diapos posent `isLoading = false, errorMessage = e.message` (*Source : diapo 024*).

### 9. Repository

Partie du **Model** qui permet d'obtenir / modifier les données (BD, fichiers, API…). Le ViewModel dépend de l'**interface**, pas de l'implémentation → on peut échanger Fake ↔ Room ↔ API sans toucher au ViewModel.

```kotlin
interface IFilmRepository {
    suspend fun chargerFilms(): List<Film>
    fun observerFilms(): Flow<List<Film>>

    suspend fun trouverFilm(id: Int): Film?

    suspend fun supprimerFilm(id: Int)

    suspend fun ajouterFilm(film: Film)
}
```
*Source : `repository/IFilmRepository.kt`*

| Implémentation | Utilité |
|---|---|
| `FakeFilmRepository` | Données en mémoire (`FakeFilmData.fullList`) avec `delay(...)` pour simuler la latence ; valeur par défaut des constructeurs de ViewModel ; previews/tests. |
| `RoomFilmRepository` (fichier `RoomFIlmRepository.kt`) | Vraie BD Room (cours 06), créé dans `DemoFilmsApplication`. |

- Lecture ponctuelle → `suspend fun` (ex. `trouverFilm`). Lecture observée en continu → `fun ...(): Flow<...>` (ex. `observerFilms`).

### 10. Création du ViewModel (factory) et injection du repository

- `viewModel()` (import `androidx.lifecycle.viewmodel.compose.viewModel`) obtient le ViewModel **lié à l'écran** : il est créé une fois et **réutilisé après une rotation** (c'est ce qui permet la survie aux changements de configuration).
- `viewModel()` sans factory ne fonctionne que si le ViewModel a un constructeur **sans paramètre obligatoire** (ex. `CreateFilmViewModel(repository = FakeFilmRepository())` a une valeur par défaut).
- Dès que le constructeur reçoit des paramètres (repository réel, `idFilm`…), on passe une **factory** : `viewModelFactory { initializer { XxxViewModel(...) } }` (imports `androidx.lifecycle.viewmodel.viewModelFactory` et `androidx.lifecycle.viewmodel.initializer`).
- Le repository vient de la classe **`Application`** (un seul repository pour toute l'app, sans Hilt) :

```kotlin
class DemoFilmsApplication : Application() {
    val database by lazy { FilmDatabase.getInstance(this) }
    val repository by lazy { RoomFilmRepository(database.filmDao()) }
}
```
*Source : `DemoFilmsApplication.kt`* (+ `android:name=".DemoFilmsApplication"` dans `AndroidManifest.xml`)

```kotlin
val context = LocalContext.current
val app = context.applicationContext as DemoFilmsApplication
val repository = app.repository
...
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
```
*Source : `ui/DemoFilmsApp.kt`*

| Façon d'obtenir le VM | Quand | Exemple démo |
|---|---|---|
| `viewModel()` | Constructeur sans paramètre obligatoire | défaut de `MediaScreen(viewModel: MediaViewModel = viewModel())` |
| `viewModel(factory = viewModelFactory { initializer { … } })` | Paramètres (repository, id…) | `MediaViewModel(repository)`, `MediaDetailsViewModel(repository, route.idFilm)` |
| `XxxViewModel()` direct | **Jamais** dans un composable : nouveau VM à chaque recomposition, ne survit pas à la rotation | — |

### 11. Variante « flux » : `combine` + `stateIn`

Quand la source est un `Flow` observé (Room), `MediaViewModel` n'a **pas** de `_uiState` : il **combine** le `Flow` du repository avec des `MutableStateFlow` locaux (tri, sélection, erreur), puis le transforme en `StateFlow` avec `stateIn`.
- `combine(f1, f2, …) { v1, v2, … -> XxxUiState(...) }` : recalcule l'état dès qu'un des flux émet.
- `.catch { e -> … emit(emptyList()) }` : intercepte l'erreur du flux.
- `.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5000), initialValue = MediaUiState(isLoading = true))` : convertit en `StateFlow` ; `initialValue` = état affiché avant la première émission (chargement) ; `WhileSubscribed(5000)` garde le flux actif 5 s après la disparition du dernier observateur.
(Code complet en Partie 2.)

### 12. Séparation UI / logique

- Après avoir appliqué ces principes, **les activities devraient être pratiquement vides**.
- L'activity charge un **Composable** qui pourra lire **son propre ViewModel**.
- Toute la logique, l'état et les cas d'erreur sont gérés dans le ViewModel, **testable indépendamment de l'interface**.
- « En résumé — View » : dans l'interface, on **précise la classe de ViewModel associée**, puis on **récupère l'état de l'écran** et on crée l'affichage à partir de celui-ci.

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
*Source : `MainActivity.kt`*

### 13. Pièges à retenir

- `_uiState` doit être **`private`** ; exposer `uiState = _uiState.asStateFlow()` (sinon la View peut modifier l'état → viole MVVM).
- Oublier `copy()` (ou rendre l'UiState non-`data class`) → impossible de créer facilement le nouvel état.
- Oublier de remettre `isLoading = false` dans **le `try` ET le `catch`** → spinner infini.
- Appeler le chargement depuis le composable au lieu du bloc **`init`** du ViewModel → rechargé à chaque recomposition.
- `MediaViewModel(private val repository: IFilmRepository)` n'a **pas** de valeur par défaut → `viewModel()` sans factory plante ; la factory est obligatoire.
- `FakeFilmRepository.ajouterFilm` = `TODO("Not yet implemented")` → lance `NotImplementedError` (une `Error`, **pas** une `Exception`) : le `catch (e: Exception)` de `creerFilm` ne l'attrape pas. Avec le Fake, l'écran de création plante ; il faut le repository Room (ou implémenter `ajouterFilm` dans le Fake).
- Dans `creerFilm`, on lit `val state = _uiState.value` **avant** les validations ; les messages d'erreur sont posés avec `update`.
- `supprimerFilm()` de `MediaDetailsViewModel` n'a pas de `try/catch` (le Fake lance `Exception("Film introuvable")` si absent).
- Le ViewModel ne doit contenir **aucun composable** ; la View ne doit **prendre aucune décision** (pas d'appel repository dans un composable).
- `collectAsStateWithLifecycle()` (lifecycle-aware) plutôt qu'une collecte manuelle.

### Questions d'examen possibles

1. **Pourquoi un composable perd-il ses valeurs entre deux appels ?** C'est une fonction : pas de mémoire entre deux appels ; il faut `remember` + `mutableStateOf`.
2. **Rôle de `remember` vs `mutableStateOf` ?** `remember` conserve la valeur pendant les recompositions ; `mutableStateOf` la rend observable (déclenche la recomposition).
3. **Limite de `remember { mutableStateOf() }` ?** Valeur perdue quand l'activity est recréée (rotation) ; couplage fort ; états incohérents.
4. **Qu'est-ce que le state hoisting ?** Rendre le composable stateless : les données descendent du parent à l'enfant, les événements remontent de l'enfant au parent.
5. **Définir MVVM et son objectif.** Séparer affichage (View), logique (ViewModel) et données (Model) pour faciliter maintenance, tests, évolution.
6. **Que contient le Model ?** Les classes de données (ex. `Film`) et les repositories (BD, fichiers, API…).
7. **Rôle de la View ?** Afficher et détecter les actions de l'usager ; ne prend aucune décision.
8. **Quatre tâches du ViewModel ?** Recevoir les actions (événements), récupérer les données du modèle, les préparer pour l'affichage, garder/gérer l'état de l'UI (UiState).
9. **Combien de ViewModels ? De quelle classe héritent-ils ?** Normalement un par écran ; héritent de `ViewModel`.
10. **Trois avantages de MVVM ?** Autonomie de l'affichage, survie aux rotations, code propre et testable.
11. **Pourquoi pas MVC sur Android ?** L'Activity serait vue + contrôleur ; son cycle de vie complique tout ; détruite à la rotation → état difficile à conserver.
12. **Qu'est-ce qu'un UiState ? Champs typiques ?** `data class` représentant l'état complet d'un écran : données (`films`), `isLoading`, `erreur` (diapos : `errorMessage`).
13. **Pourquoi `data class` pour l'UiState ?** Pour créer un nouvel état à partir du précédent avec `copy()`.
14. **Différence `MutableStateFlow` / `StateFlow` ?** Mutable = privé, modifiable dans le ViewModel ; StateFlow = public, lecture seule pour la View (`asStateFlow()`).
15. **Comment mettre à jour l'état ?** `_uiState.update { it.copy(champ = valeur) }` → nouvelle émission → recomposition.
16. **Comment la View observe-t-elle l'état ?** `val uiState by viewModel.uiState.collectAsStateWithLifecycle()` (efficace et sûr pour le cycle de vie).
17. **À quoi sert `viewModelScope` ?** Portée de coroutines liée au cycle de vie du ViewModel ; charger les données sans bloquer le thread principal.
18. **Pourquoi une factory (`viewModelFactory { initializer { } }`) ?** Pour construire un ViewModel qui reçoit des paramètres (repository, id) tout en laissant `viewModel()` le conserver entre recompositions/rotations.
19. **D'où vient le repository dans la démo ?** De `DemoFilmsApplication` (`by lazy`), récupéré via `LocalContext.current.applicationContext as DemoFilmsApplication`.
20. **À quoi ressemble l'Activity en MVVM ?** Pratiquement vide : `setContent { Theme { App() } }` ; toute la logique est dans les ViewModels.
21. **Dans l'exemple du compteur (diapo 004), que se passe-t-il au clic sur « Ajouter » ? Pourquoi est-ce « semi-fonctionnel » ?** `compteur++` modifie l'état → recomposition → `Text("Compteur : $compteur")` est mis à jour ; mais le compteur revient à sa valeur initiale quand l'activity est détruite (rotation).
22. **Selon le schéma MVVM (diapo 010), qu'est-ce qui circule entre les couches ?** Vue → ViewModel : événements utilisateur / actions ; ViewModel → Vue : état exposé (State) / mises à jour ; ViewModel → Modèle : requête de données ; Modèle → ViewModel : données / flux.
23. **Le ViewModel a-t-il une référence à la Vue ?** Non (diapo 010) : il expose l'état, la Vue le lit.
24. **Écrire la déclaration de l'état dans un ViewModel.** `private val _uiState = MutableStateFlow(FilmsUiState())` puis `val uiState: StateFlow<FilmsUiState> = _uiState.asStateFlow()` (diapo 019).
25. **Écrire `selectionnerFilm(film)` dans le ViewModel.** `_uiState.update { it.copy(filmSelectionne = film) }` (diapo 023).
26. **Différence entre `FilmsScreen` et `FilmsContent` (diapos 021/025) ?** `FilmsScreen` est *stateful* : reçoit le ViewModel (`= viewModel()`) et observe l'état avec `collectAsStateWithLifecycle()` ; `FilmsContent` est *stateless* : reçoit uniquement `uiState` et émet des événements (`onDetailsClick`).
27. **Que signifie `onDetailsClick = viewModel::selectionnerFilm` ?** Une référence de fonction : le clic sur un film appelle directement `selectionnerFilm(film)` du ViewModel (événement qui remonte).
28. **Quel `when` affiche l'écran selon l'état ?** `isLoading` → `CircularProgressIndicator` centré ; `errorMessage != null` → `Text("Erreur : …")` ; sinon → la liste (`FilmsList(uiState.films, onDetailsClick)`).

---

## Partie 2 — Pratique

> Convention : `Xxx` = nom de votre entité/écran. Les gabarits génériques (non présents tels quels dans la démo) sont marqués `// (ajout : liaison selon le style du prof)`. Les blocs « démo » sont copiés tels quels.

### Étape 0 — Dépendances Gradle

Dans la démo (catalogue `gradle/libs.versions.toml`) :

```toml
[versions]
lifecycleRuntimeKtx = "2.11.0"
lifecycleViewmodelCompose = "2.11.0"

[libraries]
androidx-lifecycle-runtime-ktx = { group = "androidx.lifecycle", name = "lifecycle-runtime-ktx", version.ref = "lifecycleRuntimeKtx" }
androidx-lifecycle-viewmodel-compose = { group = "androidx.lifecycle", name = "lifecycle-viewmodel-compose", version.ref = "lifecycleViewmodelCompose" }
```
*Source : `gradle/libs.versions.toml` (extrait)*

```kotlin
dependencies {
    ...
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    ...
}
```
*Source : `app/build.gradle.kts` (extrait)*

> Après modification : **Sync Now**. Si le squelette a déjà ces lignes, ne rien ajouter. (La démo n'a pas de ligne `lifecycle-runtime-compose` explicite ; `collectAsStateWithLifecycle` y est importé de `androidx.lifecycle.compose` avec ces dépendances.)

### Étape 1 — Modèle (`data/Xxx.kt`)

```kotlin
package cstjean.mobile2.demofilms.data

data class Film(
    val id: Int,
    val titre: String,
    val annee: Int,
    val note: Double
)
```
*Source : `data/Film.kt`*

### Étape 2 — Repository : interface + Fake (`repository/`)

```kotlin
package cstjean.mobile2.demofilms.repository

import cstjean.mobile2.demofilms.data.Film
import kotlinx.coroutines.flow.Flow

interface IFilmRepository {
    suspend fun chargerFilms(): List<Film>
    fun observerFilms(): Flow<List<Film>>

    suspend fun trouverFilm(id: Int): Film?

    suspend fun supprimerFilm(id: Int)

    suspend fun ajouterFilm(film: Film)
}
```
*Source : `repository/IFilmRepository.kt`*

```kotlin
package cstjean.mobile2.demofilms.repository

import cstjean.mobile2.demofilms.data.Film
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.milliseconds

class FakeFilmRepository : IFilmRepository {
    override suspend fun chargerFilms(): List<Film> = withContext(Dispatchers.IO) {
        delay(3000.milliseconds)
        FakeFilmData.fullList
    }

    override fun observerFilms(): Flow<List<Film>> = flow {
        emit(FakeFilmData.fullList.take(3))
        delay(2000.milliseconds)
        emit(FakeFilmData.fullList)
    }.flowOn(Dispatchers.IO)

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

    override suspend fun ajouterFilm(film: Film) {
        TODO("Not yet implemented")
    }

}

object FakeFilmData {
    val fullList = mutableListOf(
        Film(1, "The Shawshank Redemption", 1994, 9.3),
        Film(2, "The Godfather", 1972, 9.2),
        Film(3, "The Dark Knight", 2008, 9.0),
        // ... (10 films au total dans la démo)
        Film(10, "Forrest Gump", 1994, 8.8)
    )
}
```
*Source : `repository/FakeFilmRepository.kt` (liste abrégée)*

Gabarit pour un nouvel élément :

```kotlin
// (ajout : liaison selon le style du prof)
interface IXxxRepository {
    suspend fun chargerXxxs(): List<Xxx>
    suspend fun trouverXxx(id: Int): Xxx?
}

// (ajout : liaison selon le style du prof)
class FakeXxxRepository : IXxxRepository {
    override suspend fun chargerXxxs(): List<Xxx> = withContext(Dispatchers.IO) {
        delay(1000.milliseconds)
        FakeXxxData.fullList
    }

    override suspend fun trouverXxx(id: Int): Xxx? = withContext(Dispatchers.IO) {
        FakeXxxData.fullList.firstOrNull { it.id == id }
    }
}
```

### Étape 3 — UiState (`viewmodel/XxxUiState.kt`)

```kotlin
package cstjean.mobile2.demofilms.viewmodel

import cstjean.mobile2.demofilms.data.Film

data class MediaDetailsUiState(
    val film: Film? = null,
    val isLoading: Boolean = false,
    val erreur: String? = null
)
```
*Source : `viewmodel/MediaDetailsUiState.kt`*

```kotlin
// (ajout : liaison selon le style du prof)
data class XxxUiState(
    val xxxs: List<Xxx> = emptyList(),
    val isLoading: Boolean = false,
    val erreur: String? = null
)
```

### Étape 4 — ViewModel (`viewmodel/XxxViewModel.kt`)

Modèle de référence (chargement ponctuel au démarrage via `init`) :

```kotlin
package cstjean.mobile2.demofilms.viewmodel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cstjean.mobile2.demofilms.repository.FakeFilmRepository
import cstjean.mobile2.demofilms.repository.IFilmRepository
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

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
*Source : `viewmodel/MediaDetailsViewModel.kt`*

Version des diapos (liste de films, `_uiState` + `update`, repository Fake par défaut → `viewModel()` sans factory suffit) :

```kotlin
// FilmsViewModel – Partie 1/2
class FilmsViewModel(
    private val repository: IFilmRepository = FakeFilmRepository()
) : ViewModel() {

    private val _uiState =
        MutableStateFlow(FilmsUiState())

    val uiState: StateFlow<FilmsUiState> =
        _uiState.asStateFlow()

    init {
        chargerFilms()
    }

    fun selectionnerFilm(film: Film) {
        _uiState.update {
            it.copy(
                filmSelectionne = film
            )
        }

        println("Film sélectionné: ${film.titre}")
    }

    // ↓ La classe se poursuit à la diapositive suivante...
```
*Source : diapo 023*

```kotlin
// ↑ Suite de FilmsViewModel – Partie 2/2

    private fun chargerFilms() {
        viewModelScope.launch {

            _uiState.update {
                it.copy(
                    isLoading = true
                )
            }

            try {
                val films = repository.chargerFilms()

                _uiState.update {
                    it.copy(
                        films = films,
                        isLoading = false
                    )
                }

            } catch (e: Exception) {

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.message
                    )
                }
            // (accolades fermantes coupées dans l'image)
```
*Source : diapo 024*

⚠️ *Divergence* : dans les diapos, `selectionnerFilm` modifie `filmSelectionne` via `_uiState.update { it.copy(...) }` ; dans la démo (`MediaViewModel`, variante `combine`), c'est `_filmSelectionne.value = film`. Les deux affichent `println("Film sélectionné: ${film.titre}")`.

Gabarit liste :

```kotlin
// (ajout : liaison selon le style du prof)
class XxxViewModel(
    private val repository: IXxxRepository = FakeXxxRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(XxxUiState())
    val uiState = _uiState.asStateFlow()

    init {
        chargerXxxs()
    }

    private fun chargerXxxs() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val xxxs = repository.chargerXxxs()
                _uiState.update { it.copy(xxxs = xxxs, isLoading = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, erreur = e.message) }
            }
        }
    }
}
```

### Étape 5 — Écran : `XxxScreen` (stateful) + `XxxContent` (stateless)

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
```
*Source : `ui/screens/MediaScreen.kt`*

Version des diapos (écran stateless, sans `modifier`, champ `errorMessage`) :

```kotlin
// Stateless Screen : Reçoit uniquement l'état et émet des événements
@Composable
fun FilmsContent(
    uiState: FilmsUiState,
    onDetailsClick: (Film) -> Unit
) {
    when {
        uiState.isLoading -> {

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator()
                // Text("Chargement des films...")
            }
        }

        uiState.errorMessage != null -> {
            Text("Erreur : ${uiState.errorMessage}")
        }

        else -> {
            FilmsList(uiState.films, onDetailsClick)
        }
    }
}
```
*Source : diapo 025* (avec `FilmsScreen` stateful, voir §7). Différences avec la démo : la démo ajoute un paramètre `modifier` transmis au contenu, met le `Text` d'erreur dans une `Column` centrée, et rend `MediaContent` `private`.

Imports clés de l'écran (tirés de la démo) :

```kotlin
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
```
*Source : `ui/screens/MediaScreen.kt`*

Variante détails : la valeur par défaut du paramètre `viewModel` utilise déjà une factory (car `idFilm` est obligatoire) :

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
    ...
}
```
*Source : `ui/screens/MediaDetailsScreen.kt`*

### Étape 6 — Créer le ViewModel avec la factory et le repository de l'Application

```kotlin
@Composable
private fun DemoFilmsNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val app = context.applicationContext as DemoFilmsApplication
    val repository = app.repository

    NavHost(
        navController = navController,
        startDestination = FilmsRoute,
        modifier = modifier
    ) {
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
        ...
    }
}
```
*Source : `ui/DemoFilmsApp.kt`*

Imports nécessaires (démo) :

```kotlin
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cstjean.mobile2.demofilms.DemoFilmsApplication
```
*Source : `ui/DemoFilmsApp.kt`*

Gabarit pour le nouvel écran :

```kotlin
// (ajout : liaison selon le style du prof)
// 1) Routes.kt
@Serializable
object XxxRoute

// 2) DemoFilmsNavHost
composable<XxxRoute> {
    XxxScreen(
        viewModel = viewModel(
            factory = viewModelFactory {
                initializer { XxxViewModel(repository) }
            })
    )
}
```

> Si le squelette n'a **pas** de classe Application avec repository, utiliser le défaut du constructeur (`repository: IXxxRepository = FakeXxxRepository()`) et `viewModel()` tout court. Si on ajoute une classe Application : `android:name=".XxxApplication"` dans `<application>` du manifeste.

### Variante A — `combine` + `stateIn` (MediaViewModel)

À utiliser quand le repository expose un `Flow` (Room) et qu'on veut combiner avec des états locaux (tri, sélection).

```kotlin
package cstjean.mobile2.demofilms.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cstjean.mobile2.demofilms.data.Film
import cstjean.mobile2.demofilms.repository.FakeFilmRepository
import cstjean.mobile2.demofilms.repository.IFilmRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class TriOption { AUCUN, TITRE, NOTE }

class MediaViewModel(private val repository: IFilmRepository) : ViewModel() {
    // On conserve l'état du tri et du film sélectionné dans des StateFlow locaux
    private val _triOption = MutableStateFlow(TriOption.AUCUN)
    private val _filmSelectionne = MutableStateFlow<Film?>(null)
    private val _errorMessage = MutableStateFlow<String?>(null)

    // On combine le Flow de Room avec nos états locaux de tri et de sélection
    val uiState: StateFlow<MediaUiState> = combine(
        repository.observerFilms().catch { e ->
            _errorMessage.value = e.message
            emit(emptyList())
        },
        _triOption,
        _filmSelectionne,
        _errorMessage
    ) { films, tri, selectionne, error ->

        // Application du tri selon l'option active
        val filmsTries = when (tri) {
            TriOption.TITRE -> films.sortedBy { it.titre }
            TriOption.NOTE -> films.sortedByDescending { it.note }
            TriOption.AUCUN -> films
        }

        MediaUiState(
            films = filmsTries,
            filmSelectionne = selectionne,
            isLoading = false,
            erreur = error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MediaUiState(isLoading = true)
    )

    fun selectionnerFilm(film: Film) {
        _filmSelectionne.value = film
        println("Film sélectionné: ${film.titre}")
    }

    fun trierParTitre() {
        _triOption.value = TriOption.TITRE
    }

    fun trierParNote() {
        _triOption.value = TriOption.NOTE
    }
}
```
*Source : `viewmodel/MediaViewModel.kt`*

Points clés : pas de `_uiState` ni d'`init` ; pas de valeur par défaut au repository → **factory obligatoire** ; les actions modifient un petit `MutableStateFlow` (`.value =`) et `combine` recalcule l'état automatiquement.

| | `_uiState` + `update` (MediaDetails / CreateFilm) | `combine` + `stateIn` (Media) |
|---|---|---|
| Source | appel `suspend` ponctuel | `Flow` observé en continu |
| Chargement | `init { charger() }` + `isLoading` true/false | `initialValue = XxxUiState(isLoading = true)` |
| Erreur | `try/catch` dans `viewModelScope.launch` | `.catch { e -> … emit(emptyList()) }` |
| Exposition | `_uiState.asStateFlow()` | `StateFlow<XxxUiState>` via `stateIn` |

### Variante B — Formulaire avec validation (CreateFilmViewModel)

UiState : voir `CreateFilmUiState` (Partie 1, §6).

```kotlin
class CreateFilmViewModel(
    private val repository: IFilmRepository = FakeFilmRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreateFilmUiState())

    val uiState = _uiState.asStateFlow()

    fun modifierTitre(titre: String) {
        _uiState.update {
            it.copy(
                titre = titre,
                erreurTitre = null
            )
        }
    }

    fun modifierAnnee(annee: String) {
        _uiState.update {
            it.copy(
                annee = annee,
                erreurAnnee = null
            )
        }
    }

    fun modifierNote(note: String) {
        _uiState.update {
            it.copy(
                note = note,
                erreurNote = null
            )
        }
    }

    fun creerFilm(onSuccess: () -> Unit) {
        val state = _uiState.value

        var formulaireValide = true

        if (state.titre.isBlank()) {
            _uiState.update { it.copy(erreurTitre = "Le titre est obligatoire") }
            formulaireValide = false
        }

        if (state.annee.isBlank()) {
            _uiState.update { it.copy(erreurAnnee = "L'année est obligatoire") }
            formulaireValide = false
        }

        if (state.note.isBlank()) {
            _uiState.update { it.copy(erreurNote = "La note est obligatoire") }
            formulaireValide = false
        }

        if (!formulaireValide) return

        val annee = state.annee.toIntOrNull()
        val note = state.note.toDoubleOrNull()

        if (annee == null) {
            _uiState.update {
                it.copy(erreurAnnee = "L'année doit être un nombre")
            }
            return
        }

        if (note == null) {
            _uiState.update {
                it.copy(erreurNote = "La note doit être un nombre")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, erreur = null) }

            try {
                repository.ajouterFilm(
                    Film(
                        id = 0,
                        titre = state.titre,
                        annee = annee,
                        note = note
                    )
                )

                onSuccess()

            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        erreur = e.message
                    )
                }
            }
        }
    }
}
```
*Source : `viewmodel/CreateFilmViewModel.kt`*

Écran du formulaire (références de fonction + `isError`/`supportingText`) :

```kotlin
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateFilmScreen(
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit,
    onFilmCreated: () -> Unit,
    viewModel: CreateFilmViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Nouveau film") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Retour"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        CreateFilmContent(
            uiState = uiState,
            modifier = modifier.padding(innerPadding),
            onTitreChange = viewModel::modifierTitre,
            onAnneeChange = viewModel::modifierAnnee,
            onNoteChange = viewModel::modifierNote,
            onSaveClick = {
                viewModel.creerFilm(onFilmCreated)
            }
        )
    }
}

@Composable
private fun CreateFilmContent(
    uiState: CreateFilmUiState,
    modifier: Modifier = Modifier,
    onTitreChange: (String) -> Unit,
    onAnneeChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onSaveClick: () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        OutlinedTextField(
            value = uiState.titre,
            onValueChange = onTitreChange,
            label = { Text("Titre") },
            isError = uiState.erreurTitre != null,
            supportingText = {
                uiState.erreurTitre?.let {
                    Text(it)
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        // ... même chose pour annee (erreurAnnee) et note (erreurNote)

        Button(
            onClick = onSaveClick,
            enabled = !uiState.isSaving,
            modifier = Modifier.align(Alignment.End)
        ) {
            Text("Créer")
        }

        uiState.erreur?.let {
            Text(
                text = "Erreur : $it",
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}
```
*Source : `ui/screens/CreateFilmScreen.kt` (2 champs abrégés)*

Branchement dans le NavHost :

```kotlin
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
*Source : `ui/DemoFilmsApp.kt`*

Schéma de validation à retenir : (1) lire `_uiState.value` ; (2) champs vides → `isBlank()` → message + `formulaireValide = false` ; (3) `if (!formulaireValide) return` ; (4) conversions `toIntOrNull()` / `toDoubleOrNull()` → `null` = message + `return` ; (5) `viewModelScope.launch` : `isSaving = true`, `try { repository.ajouter…; onSuccess() } catch { isSaving = false, erreur = e.message }`. Chaque `modifierXxx` remet `erreurXxx = null`.

### Checklist finale

- [ ] `lifecycle-viewmodel-compose` présent dans `libs.versions.toml` + `implementation(libs.androidx.lifecycle.viewmodel.compose)` + Sync.
- [ ] `data/Xxx.kt` : `data class` avec `val`.
- [ ] `repository/IXxxRepository.kt` (préfixe `I`, fonctions `suspend` / `Flow`) + `FakeXxxRepository` (`withContext(Dispatchers.IO)`, `delay`).
- [ ] `viewmodel/XxxUiState.kt` : `data class`, valeurs par défaut, `isLoading`, `erreur: String?` (+ `erreurChamp` pour un formulaire).
- [ ] `viewmodel/XxxViewModel.kt` : `: ViewModel()`, `private val _uiState = MutableStateFlow(XxxUiState())`, `val uiState = _uiState.asStateFlow()`, `init { charger…() }`, `viewModelScope.launch { try { } catch (e: Exception) { } }`, `_uiState.update { it.copy(...) }`, `isLoading = false` dans try **et** catch.
- [ ] `ui/screens/XxxScreen.kt` : `XxxScreen(modifier, viewModel: XxxViewModel = viewModel(), onXxxClick = { })` avec `val uiState by viewModel.uiState.collectAsStateWithLifecycle()` + `Scaffold` ; `private fun XxxContent(uiState, modifier, callbacks)` avec `when { isLoading → CircularProgressIndicator ; erreur != null → Text ; else → contenu }`.
- [ ] Événements : lambdas / références `viewModel::modifierXxx` (aucune logique dans le composable).
- [ ] NavHost : `viewModel(factory = viewModelFactory { initializer { XxxViewModel(repository) } })` avec `repository` venant de `(LocalContext.current.applicationContext as XxxApplication).repository`.
- [ ] Route `@Serializable` ajoutée + `composable<XxxRoute> { }` si navigation.
- [ ] Imports : `getValue`, `collectAsStateWithLifecycle`, `viewModel`, `viewModelFactory`, `initializer`, `MutableStateFlow`, `asStateFlow`, `update`, `launch`, `viewModelScope`.
- [ ] Activity reste vide (`setContent { Theme { App() } }`).
- [ ] Tester une rotation : les données restent (ViewModel conservé).
