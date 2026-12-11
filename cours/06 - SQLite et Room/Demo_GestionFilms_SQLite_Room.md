# Démonstration progressive — Gestion de films
## De la Navigation avec Menus et fenêtres de dialogues à l'intégration de SQLite et Room

**Objectif pédagogique :** faire évoluer progressivement une application Compose fonctionnelle afin de résoudre des problèmes concrets. À la fin, les étudiants comprennent pourquoi comment faire pour intégrer et utiliser une base de données locale.

---

# 1. Modification des librairies pour inclure Room et SQLite
Dans libs.versions.toml :
```kotlin
[versions]
...
room = "2.8.5"
ksp = "2.2.10-2.0.2"

[libraries]
...
androidx-room-runtime = { group = "androidx.room", name = "room-runtime", version.ref = "room" }
androidx-room-compiler = { group = "androidx.room", name = "room-compiler", version.ref = "room" }
androidx-room-ktx = { group = "androidx.room", name = "room-ktx", version.ref = "room" }

[plugins]
google-devtools-ksp = { id = "com.google.devtools.ksp", version.ref = "ksp" }
```

Dans build.gradle (App) :
```kotlin
plugins {
    ...
    alias(libs.plugins.google.devtools.ksp)
}

dependencies {
    ...
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
}
```
Synchroniser gradle.

---

# 2. Création d'une entité `Film`
Créer une nouvelle classe `FilmEntity` dans `database/FilmEntity.kt` :
```kotlin
@Entity(tableName = "films")
data class FilmEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val titre: String,
    val annee: Int,
    val note: Double
)
```

---

# 3. Ajout des méthodes d'extension
Il faut ensuite créer des méthodes d'extension permettant de convertir une entité `FilmEntity` en objet `Film` et vice-versa.

Ajouter la classe `database\FilmMappers.kt`

```kotlin
fun FilmEntity.toModel(): Film {
    return Film(
        id = this.id,
        titre = this.titre,
        annee = this.annee,
        note = this.note
    )
}

fun Film.toEntity(): FilmEntity {
    return FilmEntity(
        id = this.id,
        titre = this.titre,
        annee = this.annee,
        note = this.note
    )
}
```

---

# 4. Création du DAO
L'étape suivante consiste à créer un <i>Data Access Object</i> pour la manipulation des données de la table `Films`.

Ajouter l'interface `database\FilmDao.kt`

```kotlin
@Dao
interface FilmDao {
    @Query("SELECT * FROM films ORDER BY titre ASC")
    fun obtenirTousLesFilms(): Flow<List<FilmEntity>>

    @Query("SELECT * FROM films WHERE id = :id")
    suspend fun trouverParId(id: Int): FilmEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insererFilm(film: FilmEntity)

    @Update
    suspend fun modifierFilm(film: FilmEntity)

    @Delete
    suspend fun supprimerFilm(film: FilmEntity)

    @Query("DELETE FROM films WHERE id = :id")
    suspend fun supprimerParId(id: Int)

    @Query("SELECT * FROM films WHERE id = :id")
    fun observerParId(id: Int): Flow<FilmEntity?>

    @Query("SELECT * FROM films ORDER BY titre ASC")
    suspend fun chargerTousLesFilms(): List<FilmEntity>
}
```

---

# 5. Création de la classe `@Database`

Ajouter le <i>singleton</i> `database/FilmDatabase.kt` 

```kotlin
@Database(entities = [FilmEntity::class], version = 1, exportSchema = false)
abstract class FilmDatabase : RoomDatabase() {

    abstract fun filmDao(): FilmDao

    companion object {
        @Volatile
        private var INSTANCE: FilmDatabase? = null

        fun getInstance(context: Context): FilmDatabase {
            return INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    FilmDatabase::class.java,
                    "films_database.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
```

---

# 6. Création du `RoomRepository`

Ajouter la classe `repository\RoomFilmRepository.kt`

```kotlin
class RoomFilmRepository(
    private val filmDao: FilmDao
) : IFilmRepository {
    override suspend fun chargerFilms(): List<Film> {
        return filmDao.chargerTousLesFilms().map { entity ->
            entity.toModel()
        }
    }

    override fun observerFilms(): Flow<List<Film>> {
        return filmDao.obtenirTousLesFilms().map { listeEntities ->
            listeEntities.map { entity -> entity.toModel() }
        }
    }

    override suspend fun trouverFilm(id: Int): Film? {
        return filmDao.trouverParId(id)?.toModel()
    }

    override suspend fun supprimerFilm(id: Int) {
        filmDao.supprimerParId(id)
    }

    override suspend fun ajouterFilm(film: Film) {
        filmDao.insererFilm(film.toEntity())
    }
}
```

---

# 7. Définir une classe `Application`

Il faut maintenant définir une classe dérivée de la classe `Application` pour créer notre base de données et notre `repository`dès le lancement de l'application.

Ajouter une classe `DemoFilmsApplication.kt` directement sous `cstjean.mobile2.demofilms` :

```kotlin
class DemoFilmsApplication : Application() {
    val database by lazy { FilmDatabase.getInstance(this) }
    val repository by lazy { RoomFilmRepository(database.filmDao()) }
}
```

Il faudra ensuite ajouter la ligne suivante au `AndroidManifest.xml` afin que la classe `DemoFilmApplication` remplace l'exécution de la classe `Application` au lancement de l'application.

Il faut ajouter la ligne suivante :

```xml
<application
    ...
    android:name=".DemoFilmsApplication"
    ...>
</application>
```

---

# 8. Injection de dépendance du `Repository` au `ViewModel`

On peut maintenant obtenir le repository <u><b>au début</b></u> de la fonction `DemoFilmsNavHost()` à l'aide du code suivant :

```kotlin
val context = LocalContext.current
val app = context.applicationContext as DemoFilmsApplication
val repository = app.repository
```

Il nous sera alors possible d'envoyer le repository aux différentes classe du `ViewModel` lors de la navigation :

```kotlin   
    //...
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
            onCreateClick = { navController.navigate(CreateFilmRoute) })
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

```

---

# 9. Refactorisation du `MediaViewModel`

Nous souhaitons maintenant éviter que notre liste de films ne soit pas réactive après l'ajout ou la suppression d'un film.

Nous allons donc générer un StateFlow, basé sur la combinaison de la liste de films, le filtre appliqué, le film sélectionné et le message d'erreur.

Remplacer le code de la classe par celui-ci :

```kotlin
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