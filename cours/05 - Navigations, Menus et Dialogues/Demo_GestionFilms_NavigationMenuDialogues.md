# Démonstration progressive — Gestion de films
## De MVVM à la Navigation avec Menus et fenêtres de dialogues

**Objectif pédagogique :** faire évoluer progressivement une application Compose fonctionnelle afin de résoudre des problèmes concrets. À la fin, les étudiants comprennent pourquoi comment faire pour naviguer entre plusieurs pages et comment afficher des menus et des dialogues.

---

# 1. Ajout de fonctionnalités au Repository
Dans la classe Film.kt, on ajoute un identifiant :
```kotlin
data class Film(
    val id: Int,
    val titre: String,
    val annee: Int,
    val note: Double
)
```

---
# 2. Modification  de `IFilmRepository` et `FakeFilmRepository`
Dans IFilmRepository, on ajoute le code suivant :

```kotlin
suspend fun trouverFilm(id: Int): Film?

suspend fun supprimerFilm(id: Int)
```

---
Dans `FakeFilmRepository` :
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

On devra ensuite ajouter les id aux listes de `FakeFilmData`
On en profitera également pour changer le type pour des `mutableListOf`.

---

# 3. Importation de la librairie `Navigation Compose`
Dans libs.versions.toml :
```kotlin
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

Dans build.gradle (App) :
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
Synchroniser gradle.

---

# 4. Création d'un nouvel écran statique "À propos"
Créer un nouveau `Composable` dans `ui/screens/AboutScreen.kt` :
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

---
# 5. Création d'un gestionnaire pour l'application
Définissons des objets et classes de données annotés avec `@Serializable` pour définir nos routes.

Créer un fichier `ui/navigation/Routes.kt` :
```kotlin
import kotlinx.serialization.Serializable

@Serializable
object FilmsRoute

@Serializable
object AboutRoute

@Serializable
data class DetailsRoute(val idFilm: Int)
```

Créer le `NavHost` initial dans `ui/DemoFilmsApp.kt` :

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

Dans `MainActivity`:
```kotlin
setContent {
    DemoFilmsTheme {
        //MediaScreen()
        DemoFilmsApp()
    }
}
```

---
# 6. Création d'un écran de détails
Commençons par `MediaDetailsUiState` :
```kotlin
data class MediaDetailsUiState(
    val film: Film? = null,
    val isLoading: Boolean = false,
    val erreur: String? = null
)
```

Suivi de `MediaDetailsViewModel`:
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

Et finalement l'écran :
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

---
# 7. Ajustement de `MediaScreen` pour permettre la navigation jusqu'à `DetailsFilmScreen`

Il faudra ajouter un nouveau paramètre sous forme de fonction.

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
---
# 8. Ajustement de la navigation avec le `Type Safety`
Nous utilisons l'extension `toRoute<DetailsRoute>()` pour extraire automatiquement les arguments typés à partir du `NavBackStackEntry`.

Dans `DemoFilmsApp.kt` :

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

---
# 9. Adapter `MediaScreen.kt` pour propager le modifier
Dans les prochaines étapes, nous allons ajouter une barre de menu à l'aide du `Composable` `Scaffold`. Si on souhaite éviter que le contenu d'une page se superpose à la barre de menu, il faudra propager le padding.

```kotlin
@Composable
fun MediaScreen(
    //Ajout du modifier
    modifier: Modifier = Modifier,
    viewModel: MediaViewModel = viewModel(),
    onDetailsClick: (Film) -> Unit = { }
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    MediaContent(
        uiState = uiState,
        //On renvoie le modifier à MediaContent
        modifier = modifier,
        onDetailsClick = { film ->
            viewModel.selectionnerFilm(film)
            onDetailsClick(film)
        }
    )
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

---
# 10. Ajout d'une barre de menu pour permettre différents tri dans la liste de films.

```kotlin
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaScreen(
    modifier: Modifier = Modifier,
    viewModel: MediaViewModel = viewModel(),
    onDetailsClick: (Film) -> Unit = { }
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var menuOuvert by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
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
                                viewModel.trierParTitre()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Trier par note") },
                            onClick = {
                                menuOuvert = false
                                viewModel.trierParNote()
                            }
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        MediaContent(
            uiState = uiState,
            //Transfert du padding à FilmContent
            modifier = modifier.padding(innerPadding),
            onDetailsClick = { film ->
                viewModel.selectionnerFilm(film) 
                onDetailsClick(film)
            }
        )
    }
}
```

Pour que ça fonctionne, il faudra assurément ajuster le modèle `MediaViewModel`:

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

Pour que ce soit plus propre, notre menu devrait être transféré dans un `Composable` :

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

---
# 11. Ajout d'un menu dans l'écran `MediaDetailsScreen` pour le retour et la suppression.

Ajoutons tout d'abord dans `MediaDetailsScreen.kt` un menu `Composable` pour le menu :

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

Puis intégrons ce menu à l'aide de `Scaffold` dans le `Composable` `MediaDetailsScreen` :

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

# 12. Gestion de la suppression avec confirmation par dialogue
La première étape sera de créer une fonction `Composable` pour afficher une boîte de dialogue lorsque l'utilisateur supprime un film :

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

Il faudra ensuite modifier `MediaDetailsScreen` pour intégrer appeler cette méthode lorsque requis :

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

---
# 13. Intégration d'une barre dans le bas de l'application.

Pour bien séparer le menu et la gestion de la navigation, commençons par transféréer la logique de navigation dans un nouveau `Composable` :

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

Puis nous pourrons intégrer le `bottomBar` et `GestionFilmsNavHost` dans le `Composable` `DemoFilmsApp`:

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



---
# 14. Ajout d'un formulaire de création de films

À vous de jouer maintenant pour l'ajout d'un formulaire de création de films. Je vous fournis dans les prochaines étapes les `composable` pour l'affichage, le `UiState`, le `ViewModel` et les méthodes à ajouter au `reporitory`.

Vous devez donc intégrer le tout pour ensuite :
- ajouter la route correspondant au formulaire;
- intégrer cette destination au `NavHost`;
- ajouter un `FloatingActionButton` dans `MediaScreen`;
- déclencher la navigation vers le formulaire à partir du bouton;
- gérer le retour vers la liste après la création du film.

## 14.1 Création du `CreateFilmUiState`

Créer un fichier `viewmodel/CreateFilmUiState.kt` :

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

Les champs `annee` et `note` sont des `String` dans l'état de l'interface, puisque les valeurs proviennent directement de champs de texte.

## 14.2 Le `CreateFilmViewModel`

Le `ViewModel` conserve les données du formulaire, effectue la validation et demande au repository de créer le film.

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

> Le `ViewModel` ne décide pas comment le formulaire est affiché et ne fait pas directement de navigation. Il expose plutôt une fonction `onSuccess` qui permet à l'écran de décider quoi faire après une création réussie.

## 14.3 Le formulaire `CreateFilmScreen`

Créer le `Composable` suivant :

```kotlin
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
```

## 14.4 Le contenu du formulaire

```kotlin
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

        OutlinedTextField(
            value = uiState.annee,
            onValueChange = onAnneeChange,
            label = { Text("Année") },
            isError = uiState.erreurAnnee != null,
            supportingText = {
                uiState.erreurAnnee?.let {
                    Text(it)
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = uiState.note,
            onValueChange = onNoteChange,
            label = { Text("Note") },
            isError = uiState.erreurNote != null,
            supportingText = {
                uiState.erreurNote?.let {
                    Text(it)
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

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

## 14.5 Ajout de la création dans le repository

Pour que le `ViewModel` puisse créer le film, ajouter la fonction suivante dans `IFilmRepository` :

```kotlin
suspend fun ajouterFilm(film: Film)
```

Puis l'implémenter dans `FakeFilmRepository` :

```kotlin
override suspend fun ajouterFilm(film: Film) {
    withContext(Dispatchers.IO) {
        delay(500.milliseconds)

        val nouvelId =
            (FakeFilmData.fullList.maxOfOrNull { it.id } ?: 0) + 1

        FakeFilmData.fullList.add(
            film.copy(id = nouvelId)
        )
    }
}
```
