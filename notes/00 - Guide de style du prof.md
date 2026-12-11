# Guide de style du prof (tiré du projet démo `DemoFilms`)

Source : `cours/06 - SQLite et Room/DemoFilms_extrait/DemoFilms`. C'est la référence pour **toute** partie pratique.

## 1. Organisation des paquets

```
cstjean.mobile2.<nomapp>/
├── <NomApp>Application.kt      // classe Application : database + repository (by lazy)
├── MainActivity.kt             // enableEdgeToEdge() + setContent { Theme { App() } }
├── data/                       // modèles métier (data class Film)
├── database/                   // Room : XxxEntity, XxxDao, XxxDatabase, XxxMappers
├── repository/                 // IXxxRepository (interface) + FakeXxxRepository + RoomXxxRepository
├── viewmodel/                  // XxxUiState.kt + XxxViewModel.kt (un couple par écran)
└── ui/
    ├── <NomApp>App.kt          // Scaffold + NavigationBar + NavHost
    ├── navigation/Routes.kt    // routes @Serializable
    ├── screens/                // XxxScreen.kt
    ├── components/             // composables réutilisables (MediaCard, BtnDetails)
    └── theme/                  // Color.kt, Theme.kt, Type.kt
```

## 2. Nommage

- Noms **en français** pour le métier : `chargerFilms()`, `observerFilms()`, `trouverFilm(id)`, `supprimerFilm(id)`, `ajouterFilm(film)`, `modifierTitre(titre)`, `creerFilm(onSuccess)`, `selectionnerFilm(film)`, `trierParTitre()`.
- Champs d'état : `isLoading`, `isSaving`, `erreur: String?`, `erreurTitre: String?`.
- Interface de repository préfixée `I` : `IFilmRepository`.
- Routes suffixées `Route` : `FilmsRoute`, `DetailsRoute(val idFilm: Int)`.

## 3. UiState

```kotlin
data class MediaDetailsUiState(
    val film: Film? = null,
    val isLoading: Boolean = false,
    val erreur: String? = null
)
```
Toujours une `data class` avec **valeurs par défaut**, dans `viewmodel/XxxUiState.kt`. Pour un formulaire : les champs sont des `String` (ce que l'usager tape) + un `erreurChamp: String?` par champ.

## 4. ViewModel

```kotlin
class MediaDetailsViewModel(
    private val repository: IFilmRepository = FakeFilmRepository(),
    private val idFilm: Int
) : ViewModel() {

    private val _uiState = MutableStateFlow(MediaDetailsUiState())
    val uiState = _uiState.asStateFlow()

    init {
        chargerFilm()
    }

    private fun chargerFilm() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val film = repository.trouverFilm(idFilm)
                _uiState.update { it.copy(film = film, isLoading = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, erreur = e.message) }
            }
        }
    }
}
```
- `_uiState` privé (`MutableStateFlow`) / `uiState` public (`asStateFlow()`).
- Modifications avec `_uiState.update { it.copy(...) }`.
- Travail asynchrone dans `viewModelScope.launch { try { } catch (e: Exception) { } }`.
- Variante « flux » (liste observée depuis Room) : `combine(repository.observerFilms().catch { ... }, _triOption, ...) { ... MediaUiState(...) }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5000), initialValue = MediaUiState(isLoading = true))`.
- Validation de formulaire dans le ViewModel (`isBlank()`, `toIntOrNull()`), puis callback `onSuccess()`.

## 5. Injection du repository (sans Hilt)

```kotlin
class DemoFilmsApplication : Application() {
    val database by lazy { FilmDatabase.getInstance(this) }
    val repository by lazy { RoomFilmRepository(database.filmDao()) }
}
```
(+ `android:name=".DemoFilmsApplication"` dans le manifeste)

Dans le NavHost :
```kotlin
val app = LocalContext.current.applicationContext as DemoFilmsApplication
val repository = app.repository
...
viewModel = viewModel(factory = viewModelFactory {
    initializer { MediaViewModel(repository) }
})
```

## 6. Écrans Compose

- `XxxScreen(modifier: Modifier = Modifier, viewModel: XxxViewModel = viewModel(), onXxxClick: ... = { })` : **stateful**, fait `val uiState by viewModel.uiState.collectAsStateWithLifecycle()`, contient le `Scaffold` (topBar, floatingActionButton).
- `private fun XxxContent(uiState: XxxUiState, modifier: Modifier = Modifier, callbacks...)` : **stateless**, reçoit l'état et des lambdas.
- Gestion des états :
```kotlin
when {
    uiState.isLoading -> { Column(modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) { CircularProgressIndicator() } }
    uiState.erreur != null -> { ... Text("Erreur : ${uiState.erreur}") }
    else -> { MediaList(uiState.films, modifier, onDetailsClick) }
}
```
- Le `modifier` reçu est réutilisé (`modifier.padding(innerPadding)`).
- Références de fonction : `onTitreChange = viewModel::modifierTitre`.
- `OutlinedTextField(value, onValueChange, label, isError = uiState.erreurX != null, supportingText = { uiState.erreurX?.let { Text(it) } })`.
- Les `@Preview` utilisent les données de `FakeFilmData` et le thème de l'app.

## 7. Navigation (type-safe)

```kotlin
@Serializable object FilmsRoute
@Serializable data class DetailsRoute(val idFilm: Int)

NavHost(navController, startDestination = FilmsRoute, modifier = modifier) {
    composable<DetailsRoute> { backStackEntry ->
        val route: DetailsRoute = backStackEntry.toRoute()
        ...
    }
}
navController.navigate(DetailsRoute(idFilm = film.id))
navController.popBackStack()
```
Barre du bas : `NavigationBarItem(selected = currentDestination?.hasRoute<FilmsRoute>() == true, ...)` avec `popUpTo<FilmsRoute>` + `launchSingleTop = true`.

## 8. Room

- `@Entity(tableName = "films") data class FilmEntity(@PrimaryKey(autoGenerate = true) val id: Int = 0, ...)`
- `@Dao interface FilmDao` : lectures observées → `Flow<List<...>>` ; écritures → `suspend fun`.
- `@Database(entities = [...], version = 1, exportSchema = false) abstract class FilmDatabase : RoomDatabase()` avec singleton `getInstance(context)` (`@Volatile private var INSTANCE`, `synchronized(this)`, `Room.databaseBuilder(context.applicationContext, ..., "films_database.db").build().also { INSTANCE = it }`).
- Mappers en fonctions d'extension : `FilmEntity.toModel()` et `Film.toEntity()`.

## 9. Gradle

Catalogue de versions `gradle/libs.versions.toml` + `implementation(libs.xxx)` ; plugins `kotlin.serialization` (navigation) et `google.devtools.ksp` (Room : `ksp(libs.androidx.room.compiler)`).
