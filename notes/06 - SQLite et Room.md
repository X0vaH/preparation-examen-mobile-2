# 06 - SQLite et Room

> Fiche d'étude — cours 420-5C4 « Mobile 2 », semaine 6 (« Persistance locale – SQLite et Room »).
> Sources : diapos du prof (`_texte_pdf/06-SQLite et Room-A26.txt`), démo pas-à-pas (`Demo_GestionFilms_SQLite_Room.md`), projet final `DemoFilms`.

**Sommaire**

- Partie 1 — Théorie
  1. Persistance des données (où elle se place dans MVVM, librairies)
  2. SQLite
  3. Room et l'ORM
  4. Entity (+ séparation modèle/entité, mappers)
  5. DAO (@Query, @Insert, @Update, @Delete, Flow vs suspend, InvalidationTracker)
  6. Database (singleton, @Volatile, synchronized)
  7. Liaison des composants (Repository, classe Application, ViewModels)
  8. Migrations
  9. Database Inspector
  10. Tableaux comparatifs, pièges, divergences diapos/démo
  11. Questions d'examen possibles
- Partie 2 — Pratique (étapes 0 à 13 + checklist)

---

## Partie 1 — Théorie

### 1. Persistance des données

**Contexte (diapos).** Jusqu'ici, l'app (Compose + navigation + MVVM) utilisait une **fausse base de données** (`FakeFilmRepository` / `FakeFilmData`). Ce cours intègre une **base de données locale sur le téléphone** avec **SQLite** et **Room**.

**Où se situe la persistance dans l'architecture ? Règles à retenir (diapos, mot pour mot ou presque) :**

- La persistance **ne doit pas être connue de Compose**.
- Le **ViewModel ne devrait pas écrire du SQL**.
- Le **Repository reste l'abstraction** utilisée par le reste de l'application.
- **Room devient l'implémentation réelle** de notre source de données locale.

**Chaîne d'appel (diapos) :** `View → ViewModel → Repository → Room Database → DAO → Entities`

**Librairies à importer (diapos) :**

| Librairie | Rôle |
|---|---|
| `room-runtime` | Bibliothèque principale de Room. Fournit l'API d'abstraction au-dessus de SQLite. |
| `room-compiler` | Générateur de code SQL **au moment de la compilation**. |
| `room-ktx` | Support des **Coroutines / Flows** Kotlin. |
| `google-devtools-ksp` | **Compilateur d'annotations Kotlin** (KSP), utilisé par `room-compiler`. |

> Piège : `room-compiler` ne s'ajoute **pas** avec `implementation(...)` mais avec `ksp(...)`. Et le plugin KSP doit être déclaré dans `plugins { }` du module app.

### 2. SQLite

- **Définition :** moteur de base de données **relationnelle embarqué**, créé en **2000**.
  - À l'origine pour un projet de la **U.S. Navy** sur des navires de guerre.
  - Objectif : moteur SQL **autonome, embarqué, sans serveur et sans configuration**.
- Données organisées en **tables, lignes et colonnes** (comme d'habitude).
- Base **locale** : **aucune connexion réseau** nécessaire.
- Intégré nativement dans Android **depuis la version 1.0 (septembre 2008)**.
- Android fournit les API SQLite, mais leur utilisation directe demande **davantage de code**.

**Avant Room : l'API `SQLiteOpenHelper`.** Le développeur devait :

- écrire **manuellement** les requêtes SQL sous forme de **chaînes de caractères** ;
- gérer **lui-même la création des tables** ;
- **parser manuellement les objets `Cursor`** ;
- gérer le **multithreading**.

→ « En résumé, c'était très propice aux **erreurs à l'exécution**. »

### 3. Room et l'ORM

- **Room** : bibliothèque lancée par **Google en 2017**.
- Objectif : **ne pas remplacer SQLite**, mais en **moderniser l'accès** avec une **couche d'abstraction supplémentaire (ORM)**.
- **ORM (Object-Relational Mapping)** : outil de programmation qui sert de **pont entre un code orienté objet et une base de données relationnelle**.

**Fonctionnalités principales d'un ORM (diapos) :**

| Fonctionnalité | Explication |
|---|---|
| Mappage de structures | Chaque **classe** devient une **table**, chaque **propriété/attribut** devient une **colonne**. |
| Génération de SQL | Traduit les opérations de code (`save()`, `delete()`, `update()`) en requêtes SQL (`INSERT`, `DELETE`, `UPDATE`). |
| Conversion de types | Convertit les types SQL (ex. `VARCHAR`, `INTEGER`) vers les types du langage (ex. `String`, `Int`, `Boolean`). |

**Architecture de Room — 3 composantes :**

| Composante | Annotation | Rôle |
|---|---|---|
| **Entity** | `@Entity` | Représente une **table** de la BD. |
| **DAO** (Data Access Object) | `@Dao` | Définit les **méthodes d'accès aux données** (CRUD). |
| **Database** | `@Database` | **Point d'entrée principal** vers la BD SQLite. |

### 4. Entity

- Une **data class** annotée `@Entity`. Annotations importantes :
  - le **nom de la table** : `@Entity(tableName = "films")` ;
  - la **clé primaire** : `@PrimaryKey(autoGenerate = true)`.
- **Valeur par défaut de 0** sur l'id (`val id: Int = 0`) : permet de **ne pas avoir à fournir de valeur** ; Room/SQLite génère l'id (autoGenerate).
- Emplacement : diapos → package `database/local` ; **démo/projet → package `database/`** (on suit la démo).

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
*Source : DemoFilms — `database/FilmEntity.kt` (identique à l'étape 2 de la démo et au code de la diapo 012)*

#### Séparation modèle / entité + mappers

- **Erreur à éviter (diapos) :** utiliser directement les classes d'entité comme **modèle de données de l'UI**.
- La **logique métier** doit rester dans une **classe séparée** (ici `data/Film.kt`), même si elle est très semblable à l'entité.
  - Permet d'utiliser des **enum** ou d'ajouter des **méthodes membres** aux objets.
- On fournit des **méthodes d'extension** pour convertir facilement : `FilmEntity.toModel()` et `Film.toEntity()`.
- Emplacement : diapos → fichier `FilmMapper` dans un package `data` ; **démo/projet → `database/FilmMappers.kt`** (on suit la démo).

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
*Source : diapo 013 (identique au contenu de `database/FilmMappers.kt` de DemoFilms)*

| | `Film` (modèle) | `FilmEntity` (entité) |
|---|---|---|
| Package | `data/` | `database/` |
| Annotations Room | aucune | `@Entity`, `@PrimaryKey` |
| Utilisé par | UI, ViewModel, Repository (interface) | DAO, Database, RoomFilmRepository (interne) |
| id | `val id: Int` (pas de défaut) | `val id: Int = 0` (autoGenerate) |

### 5. DAO (Data Access Object)

- **Interface** annotée `@Dao` où on définit les méthodes de **lecture et d'écriture** à la BD.
- On décrit les opérations avec des **annotations Room** :

| Annotation | Utilité |
|---|---|
| `@Query("...")` | Les **requêtes** (SELECT, mais aussi `DELETE ... WHERE`). Paramètres liés avec `:nomParam`. |
| `@Insert` | Les **ajouts**. `onConflict = OnConflictStrategy.REPLACE` → si la clé primaire existe déjà, la ligne est remplacée. |
| `@Update` | Les **modifications** (repère la ligne par sa clé primaire). |
| `@Delete` | Les **suppressions** (reçoit l'entité ; repère par clé primaire). |

- **Un DAO par entité** en général.
- Emplacement : diapos → `database/local` ; démo/projet → `database/`.

**Retour d'une requête (`@Query` SELECT) :** une entité, une liste d'entités, **ou un flux réactif (`Flow`)**. Avantage de Room : il peut **observer la table** et **émettre une nouvelle liste** sans rafraîchissement manuel.

| Signature | Comportement | Exemple DemoFilms |
|---|---|---|
| `fun ...(): Flow<List<FilmEntity>>` (pas `suspend`) | Flux **réactif** : réémet à chaque changement de la table | `obtenirTousLesFilms()` |
| `fun ...(id): Flow<FilmEntity?>` | Observe **un** élément | `observerParId(id)` |
| `suspend fun ...(): List<FilmEntity>` | Lecture **ponctuelle** (une seule fois), dans une coroutine | `chargerTousLesFilms()` |
| `suspend fun ...(id): FilmEntity?` | Lecture ponctuelle, `null` si introuvable | `trouverParId(id)` |
| `suspend fun` + `@Insert/@Update/@Delete` | **Écritures** dans une coroutine | `insererFilm`, `modifierFilm`, `supprimerFilm` |

> Règle (guide de style) : lectures observées → `Flow<...>` ; écritures → `suspend fun`. Une fonction qui retourne un `Flow` n'est **pas** `suspend`.

**Le « magique » du flux réactif — `InvalidationTracker` (diapos) :**

1. Room installe des **déclencheurs (triggers) SQLite** sur la table observée.
2. Lors d'un `UPDATE`, `INSERT` ou `DELETE` sur cette table, l'**`InvalidationTracker`** est notifié que la table a changé.
3. L'`InvalidationTracker` signale à **tous les `Flow` ou `LiveData` actifs** qui dépendent de cette table qu'ils doivent se rafraîchir.
4. Room **réexécute la requête SQL complète en arrière-plan** et **émet le nouveau résultat** dans le `Flow`.

→ Rôle de l'`InvalidationTracker` : **signaler que des données ne sont plus à jour**.

> Note : la diapo titre la section « @SELECT », mais l'annotation Room réelle est `@Query` (il n'existe pas d'annotation `@Select` dans le code du prof).
>
> Les images de code des diapos 015 (@SELECT) et 017 (@Insert/@Update/@Delete) sont vides à l'extraction : le code du DAO de référence reste celui du projet DemoFilms (Partie 2, étape 4).

### 6. Database

- Classe annotée `@Database` : **point d'entrée central** et **pont** entre l'application et la BD SQLite locale.
- Rôles : **indiquer les entités**, **indiquer la version du schéma**, **exposer les DAO**.
- Caractéristiques :
  - **abstraite** (`abstract class`) ;
  - **hérite de `RoomDatabase`** ;
  - implémente le patron **Singleton**.
- Pourquoi un singleton ? L'instanciation d'un `RoomDatabase` est **très lourde en ressources**.
- **`synchronized(this)`** : garantit le **verrouillage (Mutex)** pour la gestion des threads (un seul thread crée l'instance).
- **`@Volatile`** : force que toute écriture dans `INSTANCE` soit **immédiatement visible par tous les autres threads** dans la mémoire RAM principale.
- `exportSchema = false` dans la démo (pas d'export du schéma ; voir Migrations).
- `Room.databaseBuilder(context.applicationContext, FilmDatabase::class.java, "films_database.db").build()` crée la BD (nom du fichier : `films_database.db`).
- On utilise `context.applicationContext` (et non une Activity) pour que la BD vive aussi longtemps que l'application.
- Le code de la diapo 019 est **identique** à `database/FilmDatabase.kt` de DemoFilms (voir Partie 2, étape 5).

### 7. Liaison des composants

Une fois Entity/DAO/Database définis, il reste (diapos) :

1. Créer un **nouveau Repository** utilisant la BD (`RoomFilmRepository`).
2. Rendre la BD et le repository **disponibles dès le lancement** de l'application (classe `Application`).
3. Ajuster les **ViewModels** : passage du Repository en paramètre à la création + utilisation d'un **StateFlow réactif** pour la liste.

#### 7.1 RoomFilmRepository

- Implémente `IFilmRepository` en utilisant un `FilmDao`.
- **C'est ici que les entités sont converties** en objets du modèle et vice-versa (`toModel()` / `toEntity()`).
- **Un DAO par entité**, mais **un Repository par module / groupe de fonctionnalités liées**.
- Le reste de l'app (ViewModels) ne dépend que de l'**interface** `IFilmRepository` → on peut passer de `FakeFilmRepository` à `RoomFilmRepository` sans toucher aux ViewModels.
- Le code de la diapo 022 est **identique** au corps de `RoomFilmRepository` de DemoFilms (Partie 2, étape 7 ; la diapo omet `package` et imports).

#### 7.2 Classe Application

- Android lance déjà une classe **`Application`** au démarrage d'une app.
- On crée une **classe dérivée** (`DemoFilmsApplication : Application()`) qui expose `database` et `repository` avec **`by lazy`** (créés à la première utilisation, une seule fois).
- On **modifie le manifeste** : `android:name=".DemoFilmsApplication"` dans `<application>` pour remplacer la classe lancée au démarrage.

Version des diapos (projet nommé « GestionFilms » dans les diapos) :

```kotlin
class GestionFilmsApplication : Application() {
    val database by lazy { FilmDatabase.getInstance(this) }
    val repository by lazy { RoomFilmRepository(database.filmDao()) }
}
```
*Source : diapo 023*

```xml
<application
    android:name=".GestionFilmsApplication"
    // ...
</application>
```
*Source : diapo 023 (extrait du manifeste ; le `// ...` est tel quel dans la diapo et représente les autres attributs/balises)*

#### 7.3 Ajustements aux ViewModels

- **Injection de dépendance** du Repository dans le ViewModel (sans Hilt), à partir de l'endroit où on définit la **navigation** (`DemoFilmsNavHost`).
- On récupère le repository via le **contexte de l'application** : `LocalContext.current.applicationContext as DemoFilmsApplication`.
- On instancie le ViewModel avec `viewModel(factory = viewModelFactory { initializer { MediaViewModel(repository) } })`.

Version des diapos :

```kotlin
@Composable
private fun GestionFilmsNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    // Récupération du repository à partir du contexte de l'application
    val context = LocalContext.current
    val app = context.applicationContext as GestionFilmsApplication
    val repository = app.repository

    // ...
}
```
*Source : diapo 024*

```kotlin
composable<FilmsRoute> {
    FilmsScreen(
        viewModel = viewModel(
            factory = viewModelFactory {
                initializer {
                    FilmsViewModel(repository)
                }
            }
        ),
        onDetailsClick = { film ->
            navController.navigate(
                DetailsRoute(idFilm = film.id)
            )
        },
        onCreateClick = {
            navController.navigate(CreateFilmRoute)
        }
    )
}
```
*Source : diapo 025*

```kotlin
composable<DetailsRoute> { backStackEntry ->
    val route: DetailsRoute = backStackEntry.toRoute()

    FilmDetailsScreen(
        idFilm = route.idFilm,
        viewModel = viewModel(
            factory = viewModelFactory {
                initializer {
                    FilmDetailsViewModel(repository, route.idFilm)
                }
            }
        ),
        onBackClick = {
            navController.popBackStack()
        }
    )
}
```
*Source : diapo 025 — un ViewModel avec plusieurs paramètres reçoit le repository **et** l'id de la route dans l'`initializer`.*
- **Observation d'un flux** : avant, nos écrans se mettaient à jour « par chance » car ils partageaient la même liste en mémoire (« code un peu biaisé ») ; avec une BD, ce n'est plus le cas → on observe le `Flow` de Room.
- **`combine`** : combine plusieurs flux ; génère un **UiState en lecture seule** dès qu'un des flux change. Dans `MediaViewModel` : liste du repository + option de tri (`enum class TriOption { AUCUN, TITRE, NOTE }`) + film sélectionné (+ message d'erreur dans la démo).
- **`stateIn`** transforme le `Flow` en `StateFlow` :

| Paramètre | Valeur DemoFilms | Signification (diapos) |
|---|---|---|
| `scope` | `viewModelScope` | Portée de la coroutine. |
| `started` | `SharingStarted.WhileSubscribed(5000)` | Met en **pause l'écoute de la BD** si l'écran n'est plus visible pendant **plus de 5 secondes**. |
| `initialValue` | `MediaUiState(isLoading = true)` | État de départ **pendant que Room charge la première liste**. |

- Les autres fonctions (`trierParTitre()`, `selectionnerFilm()`...) ne font que **changer la valeur des `MutableStateFlow`**, ce qui **force la mise à jour** de l'état.

Version des diapos (3 flux combinés, **sans** `.catch` ni `_errorMessage`) :

```kotlin
enum class TriOption {
    AUCUN,
    TITRE,
    NOTE
}
```
*Source : diapo 027*

```kotlin
private val _triOption = MutableStateFlow(TriOption.AUCUN)

private val _filmSelectionne = MutableStateFlow<Film?>(null)
```
*Source : diapo 027*

```kotlin
val uiState: StateFlow<FilmsUiState> = combine(
    repository.observerFilms(),
    _triOption,
    _filmSelectionne
) { films, tri, selectionne ->

    // Application du tri selon l'option active
    val filmsTries = when (tri) {
        TriOption.TITRE -> films.sortedBy { it.titre }
        TriOption.NOTE -> films.sortedByDescending { it.note }
        TriOption.AUCUN -> films
    }

    FilmsUiState(
        films = filmsTries,
        filmSelectionne = selectionne,
        isLoading = false,
        errorMessage = null
    )
}.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = FilmsUiState(isLoading = true)
)
```
*Source : diapo 028*

```kotlin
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
```
*Source : diapo 029*
- `.catch { e -> ... emit(emptyList()) }` sur le flux du repository : capture l'erreur, la met dans `_errorMessage` et émet une liste vide pour ne pas casser le `combine`.

| | ViewModel « classique » (MediaDetailsViewModel, CreateFilmViewModel) | ViewModel « flux » (MediaViewModel) |
|---|---|---|
| État | `private val _uiState = MutableStateFlow(...)` + `uiState = _uiState.asStateFlow()` | `val uiState: StateFlow<...> = combine(...) {...}.stateIn(...)` |
| Mise à jour | `_uiState.update { it.copy(...) }` | changer un `MutableStateFlow` source (`_triOption.value = ...`) ou la BD |
| Données du repo | appel `suspend` ponctuel dans `viewModelScope.launch { try/catch }` | `repository.observerFilms()` (Flow) |
| Rafraîchissement auto après INSERT/DELETE | Non | **Oui** (InvalidationTracker) |

### 8. Migrations

- Après la création de la BD, toute **modification future de la structure** se fait par **migrations**.
- Idée : gérer les modifications **par incréments** pour éviter de toujours **recréer la structure** → **minimise les risques de perte de données**.
- **Deux façons** avec Room :

| Type | Quand | Exemples (diapos) |
|---|---|---|
| **Automatique** (auto-migration) | Aucune décision à prendre | Ajout d'une colonne **nullable** ou avec **valeur par défaut**, ajout d'une **table**, suppression d'une colonne |
| **Manuelle** (script) | Une décision est requise | **Renommer** une colonne (Room ne sait pas si c'est un renommage ou une suppression), **changer le type** d'une colonne, **séparer une colonne en deux** |

- Règle : **système hybride** — si possible auto-migration, sinon script manuel.
- Les migrations se gèrent dans la classe **`@Database`**.
- **Important : ne jamais modifier la structure directement dans la base de données.**
- **Exemple « ajouter une colonne `realisateur` optionnelle »** (auto-migration) :
  1. Modifier l'entité, la classe de logique, les ViewModels et les Composables.
  2. Ajouter dans `build.gradle (App)` une configuration pour que les scripts de migration soient générés dans un **répertoire `Schemas`**.
  3. Déclarer l'auto-migration dans la classe `@Database` (et monter la `version`).
- **Exemple « renommer la colonne en `nomRealisateur` »** (manuelle) :
  1. Dans un package **`database/migrations`**, ajouter le script **`Migration2To3.kt`**.
  2. Regrouper les migrations dans un tableau dans **`AllMigrations.kt`** (même package) pour ne pas devoir les spécifier une par une.
  3. Dans la classe `@Database`, appeler **`addMigrations()`** **juste avant `build()`**.

#### 8.1 Code des diapos — auto-migration (ajout de `realisateur`)

Configuration dans `build.gradle (App)` pour générer les schémas dans un répertoire `schemas` :

```kotlin
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}
```
*Source : diapo 033*

Dans la classe `@Database` :

```kotlin
@Database(
    entities = [FilmEntity::class],
    // Changement de version de la base de données pour déclencher la migration
    version = 2,
    // Déclaration des migrations simples gérées automatiquement par Room
    autoMigrations = [
        AutoMigration(from = 1, to = 2)
    ],
    exportSchema = true
)
```
*Source : diapo 034*

À retenir :
- La `version` passe de **1 à 2** : c'est le changement de version qui **déclenche** la migration.
- `autoMigrations = [AutoMigration(from = 1, to = 2)]` déclare la migration automatique.
- `exportSchema` passe de `false` à **`true`** : Room doit exporter les schémas (dans le dossier configuré par `room.schemaLocation`) pour pouvoir comparer v1 et v2.

#### 8.2 Code des diapos — migration manuelle (renommer en `nomRealisateur`)

`database/migrations/Migration2To3.kt` :

```kotlin
/**
 * Migration de la V2 vers la V3 :
 * Renommage de la colonne 'realisateur' en 'nomRealisateur' dans la table 'films'.
 */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "ALTER TABLE films RENAME COLUMN realisateur TO nomRealisateur"
        )
    }
}
```
*Source : diapo 035*

`database/migrations/AllMigrations.kt` :

```kotlin
val TOUTES_LES_MIGRATIONS_MANUELLES: Array<Migration> = arrayOf(
    MIGRATION_2_3
)
```
*Source : diapo 036*

Classe `@Database` finale (version 3) :

```kotlin
@Database(entities = [FilmEntity::class], version = 3,
    autoMigrations = [AutoMigration(from = 1, to = 2)], exportSchema = true)
abstract class FilmDatabase : RoomDatabase() {
    abstract fun filmDao(): FilmDao

    companion object {
        @Volatile private var INSTANCE: FilmDatabase? = null

        fun getInstance(context: Context): FilmDatabase =
            INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext, FilmDatabase::class.java,
                    "filmsdemotest_database.db"
                )
                .addMigrations(*TOUTES_LES_MIGRATIONS_MANUELLES)
                .build().also { INSTANCE = it }
            }
    }
}
```
*Source : diapo 037*

À retenir :
- Une migration manuelle = un objet **`Migration(ancienneVersion, nouvelleVersion)`** qui redéfinit **`migrate(db: SupportSQLiteDatabase)`** et exécute du SQL avec **`db.execSQL("...")`**.
- `version = 3` ; l'auto-migration 1→2 **reste déclarée** (les migrations s'enchaînent : 1→2 auto, 2→3 manuelle).
- `addMigrations(*TOUTES_LES_MIGRATIONS_MANUELLES)` : l'**opérateur de décomposition `*`** (spread) passe le contenu du tableau comme liste d'arguments (`vararg`).
- `addMigrations(...)` est placé **entre `databaseBuilder(...)` et `build()`**.
- Le nom du fichier BD dans cette diapo est `filmsdemotest_database.db` (≠ `films_database.db` dans DemoFilms).

### 9. Database Inspector

- Pendant l'exécution de l'app, la fenêtre **« App Inspection »** d'Android Studio permet de **vérifier les données** de la BD. Le bouton se trouve dans la **barre de menu de gauche**.

**Capture de la diapo 039 (description) :**

- En haut : appareil/processus sélectionné (`Pixel 10 - Emul > cstjean.mobile2.demofilms`).
- Onglets : **Database Inspector**, Network Inspector, Background Task Inspector.
- Panneau gauche « Databases » : `filmsdemotest_database.db` → table `films` avec ses colonnes et types SQLite, plus la table interne **`room_master_table`** (créée par Room).
- Panneau droit : contenu de la table `films`, case **« Live updates »** (rafraîchissement en direct) et bouton d'actualisation.

| Colonne | Type SQLite affiché | Type Kotlin |
|---|---|---|
| `id` (clé) | `INTEGER, NOT NULL` | `Int` |
| `titre` | `TEXT, NOT NULL` | `String` |
| `annee` | `INTEGER, NOT NULL` | `Int` |
| `note` | `REAL, NOT NULL` | `Double` |
| `nomRealisateur` | `TEXT` (nullable) | `String?` |

Ligne affichée : `1 | Interstellar | 2010 | 5.0 | NULL` → la colonne ajoutée par migration vaut **`NULL`** pour les lignes existantes (colonne nullable), et elle porte bien le nom **`nomRealisateur`** après la migration 2→3. Le tableau illustre aussi la **conversion de types** de l'ORM (`Double` → `REAL`, `String` → `TEXT`).

### 10. Pièges et divergences

**Pièges fréquents**

- Oublier `android:name=".DemoFilmsApplication"` dans le manifeste → `ClassCastException` au cast `applicationContext as DemoFilmsApplication`.
- Oublier `alias(libs.plugins.google.devtools.ksp)` ou utiliser `implementation` au lieu de `ksp` pour `room-compiler` → le code Room n'est pas généré.
- Utiliser `FilmEntity` dans l'UI au lieu de `Film` (violation de la séparation).
- Mettre `suspend` sur une fonction qui retourne `Flow` (inutile/incorrect) ; ou oublier `suspend` sur une écriture.
- Créer la BD plusieurs fois (pas de singleton) → très coûteux.
- `@Entity(tableName = "films")` : les `@Query` doivent utiliser **ce** nom (`FROM films`).
- `id = 0` lors de la création d'un `Film` (`CreateFilmViewModel`) : avec `autoGenerate = true`, Room attribue l'id.
- Le ViewModel ne doit **pas** dépendre de `RoomFilmRepository` mais de **`IFilmRepository`**.
- Ne jamais modifier la structure de la BD à la main : passer par une migration et augmenter `version`.
- Auto-migration avec `exportSchema = false` ou sans le bloc `ksp { arg("room.schemaLocation", ...) }` → Room n'a pas les schémas à comparer (diapos 033-034 : `exportSchema = true`).
- Oublier le `*` dans `addMigrations(*TOUTES_LES_MIGRATIONS_MANUELLES)` (le paramètre est un `vararg`, on lui passe un `Array`).
- Retirer l'ancienne `AutoMigration(from = 1, to = 2)` en ajoutant la migration 2→3 : elle doit rester (diapo 037).

**Divergences diapos / démo (on suit la démo)**

| Point | Diapos | Démo / projet DemoFilms |
|---|---|---|
| Package entité/DAO/Database | `database/local` | `database/` |
| Mappers | `FilmMapper` dans package `data` | `database/FilmMappers.kt` |
| Version KSP | — | démo `.md` : `ksp = "2.2.10-2.0.2"` ; projet final : `ksp = "2.3.12"` (dépend de la version de Kotlin du projet) |
| Titre section | « @SELECT » | annotation réelle `@Query` |
| Noms des classes (diapos 023-029) | `GestionFilmsApplication`, `GestionFilmsNavHost`, `FilmsScreen`/`FilmsViewModel`/`FilmsUiState`, `FilmDetailsScreen`/`FilmDetailsViewModel` | `DemoFilmsApplication`, `DemoFilmsNavHost`, `MediaScreen`/`MediaViewModel`/`MediaUiState`, `MediaDetailsScreen`/`MediaDetailsViewModel` |
| `combine` du ViewModel de liste | 3 flux (repo, tri, sélection), sans `.catch` ; champ `errorMessage = null` | 4 flux (+ `_errorMessage`), `.catch { ... emit(emptyList()) }` ; champ `erreur` |
| Version / schéma | migrations : `version = 3`, `exportSchema = true`, fichier `filmsdemotest_database.db` | `version = 1`, `exportSchema = false`, fichier `films_database.db` |

Autres remarques sur le projet : le fichier s'appelle `RoomFIlmRepository.kt` (faute de frappe, la classe est bien `RoomFilmRepository`) ; `FakeFilmRepository.ajouterFilm` est un `TODO("Not yet implemented")` ; le `build.gradle.kts` racine ne déclare **pas** le plugin ksp (seul le module app l'applique) ; la démo `.md` s'arrête à l'étape 9 (le `CreateFilmViewModel` et l'écran de création viennent du projet).

### 11. Questions d'examen possibles

1. **Qu'est-ce que SQLite ?** Un moteur de BD relationnelle embarqué, autonome, sans serveur, sans configuration (créé en 2000), intégré à Android depuis la 1.0 ; données locales, sans réseau.
2. **Qu'est-ce que Room et remplace-t-il SQLite ?** Bibliothèque de Google (2017), un ORM qui ajoute une couche d'abstraction au-dessus de SQLite ; il ne le remplace pas, il en modernise l'accès.
3. **Qu'est-ce qu'un ORM ? Ses 3 fonctionnalités ?** Pont entre code objet et BD relationnelle : mappage classes→tables / propriétés→colonnes, génération du SQL, conversion de types.
4. **Problèmes de `SQLiteOpenHelper` ?** SQL en chaînes, création des tables à la main, parsing des `Cursor`, multithreading à gérer → erreurs à l'exécution.
5. **Les 3 composantes de Room ?** Entity (table), DAO (méthodes d'accès CRUD), Database (point d'entrée).
6. **Rôle de chaque librairie ?** `room-runtime` (API principale), `room-compiler` (génère le code à la compilation, via `ksp`), `room-ktx` (coroutines/Flow), KSP (compilateur d'annotations).
7. **Pourquoi `val id: Int = 0` avec `@PrimaryKey(autoGenerate = true)` ?** Pour ne pas avoir à fournir l'id ; Room le génère à l'insertion.
8. **Pourquoi séparer `Film` et `FilmEntity` ?** L'UI ne doit pas connaître la persistance ; la classe métier peut avoir des enum/méthodes ; conversion par fonctions d'extension `toModel()`/`toEntity()`.
9. **Différence entre `fun obtenirTousLesFilms(): Flow<List<FilmEntity>>` et `suspend fun chargerTousLesFilms(): List<FilmEntity>` ?** Le premier est un flux réactif qui réémet à chaque changement de la table ; le second lit une seule fois dans une coroutine.
10. **Comment Room sait-il qu'il doit réémettre un Flow ?** Triggers SQLite sur la table → `InvalidationTracker` notifié lors d'INSERT/UPDATE/DELETE → signale aux Flow/LiveData actifs → Room réexécute la requête et émet le résultat.
11. **Que fait `OnConflictStrategy.REPLACE` ?** Si une ligne avec la même clé primaire existe, elle est remplacée par la nouvelle.
12. **Pourquoi la classe Database est-elle un singleton ? Rôle de `@Volatile` et `synchronized` ?** Instanciation très lourde. `@Volatile` : écriture de `INSTANCE` visible immédiatement par tous les threads ; `synchronized` : verrou (mutex) pour qu'un seul thread crée l'instance.
13. **Quelles sont les 3 caractéristiques de la classe `@Database` ?** Abstraite, hérite de `RoomDatabase`, singleton ; elle déclare les entités, la version et expose les DAO.
14. **Où convertit-on entités ↔ modèles ?** Dans le Repository (`RoomFilmRepository`).
15. **Combien de DAO / de Repository ?** Un DAO par entité ; un Repository par module / groupe de fonctionnalités.
16. **Pourquoi une classe `Application` ? Que faut-il modifier en plus ?** Pour créer BD et repository dès le lancement (`by lazy`) ; ajouter `android:name=".DemoFilmsApplication"` dans le manifeste.
17. **Comment le ViewModel reçoit-il le repository ?** Injection par constructeur via `viewModel(factory = viewModelFactory { initializer { MediaViewModel(repository) } })`, le repository étant obtenu de `LocalContext.current.applicationContext as DemoFilmsApplication`.
18. **À quoi sert `combine` ? et les 3 paramètres de `stateIn` ?** Combiner plusieurs flux en un UiState en lecture seule recalculé à chaque changement. `scope` = portée ; `started = WhileSubscribed(5000)` = pause de l'écoute si l'écran n'est plus visible > 5 s ; `initialValue` = état pendant le premier chargement.
19. **Migration automatique vs manuelle ?** Auto : aucune décision (ajout colonne nullable/avec défaut, ajout table, suppression colonne). Manuelle : décision requise (renommer, changer type, séparer une colonne). On privilégie l'auto ; manuelle via `Migration2To3.kt`, `AllMigrations.kt`, `addMigrations()` avant `build()`.
20. **Comment vérifier le contenu de la BD pendant l'exécution ?** Fenêtre **App Inspection** (Database Inspector) d'Android Studio, barre de gauche.
21. **Quelles règles de persistance dans MVVM ?** Compose ne connaît pas la persistance ; le ViewModel n'écrit pas de SQL ; le Repository reste l'abstraction ; Room est l'implémentation réelle.
22. **Quelle configuration Gradle faut-il ajouter avant une auto-migration ?** `ksp { arg("room.schemaLocation", "$projectDir/schemas") }` dans `build.gradle (App)` (diapo 033), et `exportSchema = true` dans `@Database`.
23. **Écrire l'annotation `@Database` pour une auto-migration de la v1 à la v2.** `@Database(entities = [FilmEntity::class], version = 2, autoMigrations = [AutoMigration(from = 1, to = 2)], exportSchema = true)` (diapo 034). C'est le changement de `version` qui déclenche la migration.
24. **Écrire une migration manuelle qui renomme `realisateur` en `nomRealisateur`.** `val MIGRATION_2_3 = object : Migration(2, 3) { override fun migrate(db: SupportSQLiteDatabase) { db.execSQL("ALTER TABLE films RENAME COLUMN realisateur TO nomRealisateur") } }` (diapo 035).
25. **Comment enregistrer plusieurs migrations manuelles ?** Les regrouper dans `val TOUTES_LES_MIGRATIONS_MANUELLES: Array<Migration> = arrayOf(MIGRATION_2_3)` (`AllMigrations.kt`), puis `.addMigrations(*TOUTES_LES_MIGRATIONS_MANUELLES)` juste avant `.build()` ; le `*` décompose le tableau en `vararg` (diapos 036-037).
26. **Après la migration 2→3, quelles valeurs ont `version` et `autoMigrations` ?** `version = 3` ; `autoMigrations = [AutoMigration(from = 1, to = 2)]` est conservée (diapo 037).
27. **Pourquoi la colonne `nomRealisateur` vaut-elle `NULL` pour Interstellar dans le Database Inspector ?** La colonne ajoutée est optionnelle (nullable) : les lignes existantes reçoivent `NULL` (diapo 039).
28. **Quels types SQLite correspondent à `Int`, `String`, `Double` ?** `INTEGER`, `TEXT`, `REAL` (visible dans le Database Inspector, diapo 039). Une propriété non nullable donne `NOT NULL`.
29. **Comment créer un ViewModel qui a besoin du repository ET d'un id de route ?** `initializer { FilmDetailsViewModel(repository, route.idFilm) }` après `val route: DetailsRoute = backStackEntry.toRoute()` (diapo 025).

---

## Partie 2 — Pratique

Objectif : ajouter Room dans un projet squelette qui a déjà un modèle (`data/Xxx.kt`), une interface `IXxxRepository`, un `FakeXxxRepository`, des ViewModels et une navigation. Remplacer `Film`/`films` par l'entité de l'examen. Tout le code ci-dessous est celui de **DemoFilms** (package `cstjean.mobile2.demofilms`).

### Étape 0 — Point de départ : le modèle et l'interface du repository

```kotlin
package cstjean.mobile2.demofilms.data

data class Film(
    val id: Int,
    val titre: String,
    val annee: Int,
    val note: Double
)
```
*Source : DemoFilms — `data/Film.kt`*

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
*Source : DemoFilms — `repository/IFilmRepository.kt`*

> Si le squelette n'a pas `observerFilms(): Flow<...>`, l'ajouter à l'interface (et au Fake) : c'est ce qui permet la liste réactive.

### Étape 1 — `gradle/libs.versions.toml`

```toml
[versions]
...
room = "2.8.5"
ksp = "2.3.12"

[libraries]
...
androidx-room-runtime = { group = "androidx.room", name = "room-runtime", version.ref = "room" }
androidx-room-compiler = { group = "androidx.room", name = "room-compiler", version.ref = "room" }
androidx-room-ktx = { group = "androidx.room", name = "room-ktx", version.ref = "room" }

[plugins]
...
google-devtools-ksp = { id = "com.google.devtools.ksp", version.ref = "ksp" }
```
*Source : DemoFilms — `gradle/libs.versions.toml` (extraits ; le projet a `kotlin = "2.4.20"`) — identique au code de la diapo 005 (room `2.8.5`, ksp `2.3.12`)*

> Divergence : la démo `.md` indique `ksp = "2.2.10-2.0.2"`, le projet final et la diapo 005 `ksp = "2.3.12"`. La version de KSP doit être compatible avec la version de Kotlin du squelette : garder celle fournie par le prof/squelette ou celle que propose Android Studio.

### Étape 2 — `app/build.gradle.kts`

```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.google.devtools.ksp)
}

...

dependencies {
    ...
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    ...
}
```
*Source : DemoFilms — `app/build.gradle.kts` (extraits) — mêmes lignes que la diapo 005 (`alias(libs.plugins.google.devtools.ksp)`, 2 × `implementation`, 1 × `ksp`)*

Le `build.gradle.kts` racine du projet n'est pas modifié :

```kotlin
// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
}
```
*Source : DemoFilms — `build.gradle.kts`*

→ **Sync Gradle** (« Sync Now »).

### Étape 3 — Entity : `database/FilmEntity.kt`

```kotlin
package cstjean.mobile2.demofilms.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "films")
data class FilmEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val titre: String,
    val annee: Int,
    val note: Double
)
```
*Source : DemoFilms — `database/FilmEntity.kt`*

### Étape 4 — DAO : `database/FilmDao.kt`

```kotlin
package cstjean.mobile2.demofilms.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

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
*Source : DemoFilms — `database/FilmDao.kt`*

### Étape 5 — Database (singleton) : `database/FilmDatabase.kt`

```kotlin
package cstjean.mobile2.demofilms.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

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
*Source : DemoFilms — `database/FilmDatabase.kt` (identique à la diapo 019)*

### Étape 6 — Mappers : `database/FilmMappers.kt`

```kotlin
package cstjean.mobile2.demofilms.database

import cstjean.mobile2.demofilms.data.Film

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
*Source : DemoFilms — `database/FilmMappers.kt`*

### Étape 7 — Repository Room : `repository/RoomFilmRepository.kt`

```kotlin
package cstjean.mobile2.demofilms.repository

import cstjean.mobile2.demofilms.data.Film
import cstjean.mobile2.demofilms.database.FilmDao
import cstjean.mobile2.demofilms.database.toEntity
import cstjean.mobile2.demofilms.database.toModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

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
*Source : DemoFilms — `repository/RoomFIlmRepository.kt` (nom de fichier avec faute de frappe dans le projet) ; corps de classe identique à la diapo 022*

> Attention à l'import `kotlinx.coroutines.flow.map` : dans `observerFilms()`, le premier `.map` est celui du **Flow**, le second est le `map` des **List** de Kotlin.

### Étape 8 — Classe Application : `DemoFilmsApplication.kt` (à la racine du package)

```kotlin
package cstjean.mobile2.demofilms

import android.app.Application
import cstjean.mobile2.demofilms.database.FilmDatabase
import cstjean.mobile2.demofilms.repository.RoomFilmRepository
import kotlin.getValue

class DemoFilmsApplication : Application() {
    val database by lazy { FilmDatabase.getInstance(this) }
    val repository by lazy { RoomFilmRepository(database.filmDao()) }
}
```
*Source : DemoFilms — `DemoFilmsApplication.kt`*

### Étape 9 — Manifeste : `app/src/main/AndroidManifest.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:tools="http://schemas.android.com/tools">

    <application
        android:name=".DemoFilmsApplication"
        android:allowBackup="true"
        android:dataExtractionRules="@xml/data_extraction_rules"
        android:fullBackupContent="@xml/backup_rules"
        android:icon="@mipmap/ic_launcher"
        android:label="@string/app_name"
        android:roundIcon="@mipmap/ic_launcher_round"
        android:supportsRtl="true"
        android:theme="@style/Theme.DemoFilms">
        <activity
            android:name=".MainActivity"
            android:exported="true"
            android:label="@string/app_name"
            android:theme="@style/Theme.DemoFilms"
            android:windowSoftInputMode="adjustResize">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />

                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>

</manifest>
```
*Source : DemoFilms — `AndroidManifest.xml` (la seule ligne ajoutée est `android:name=".DemoFilmsApplication"`)*

> Si l'examen demande aussi des appels réseau (API), il faudra en plus la permission INTERNET (voir la fiche du cours sur les API) — non utilisée dans DemoFilms.

### Étape 10 — Injection du repository dans les ViewModels (NavHost) : `ui/DemoFilmsApp.kt`

Récupérer le repository **au début** de `DemoFilmsNavHost()`, puis le passer à chaque ViewModel via `viewModelFactory`.

```kotlin
package cstjean.mobile2.demofilms.ui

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
import androidx.compose.ui.platform.LocalContext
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
import cstjean.mobile2.demofilms.DemoFilmsApplication
import cstjean.mobile2.demofilms.ui.navigation.FilmsRoute
import cstjean.mobile2.demofilms.ui.navigation.AboutRoute
import cstjean.mobile2.demofilms.ui.navigation.CreateFilmRoute
import cstjean.mobile2.demofilms.ui.navigation.DetailsRoute
import cstjean.mobile2.demofilms.ui.screens.AboutScreen
import cstjean.mobile2.demofilms.ui.screens.CreateFilmScreen
import cstjean.mobile2.demofilms.ui.screens.MediaDetailsScreen
import cstjean.mobile2.demofilms.ui.screens.MediaScreen
import cstjean.mobile2.demofilms.viewmodel.CreateFilmViewModel
import cstjean.mobile2.demofilms.viewmodel.MediaDetailsViewModel
import cstjean.mobile2.demofilms.viewmodel.MediaViewModel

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
                            popUpTo<FilmsRoute> { inclusive = false }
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
        composable<AboutRoute> {
            AboutScreen()
        }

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

    }
}
```
*Source : DemoFilms — `ui/DemoFilmsApp.kt`*

Routes utilisées :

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
*Source : DemoFilms — `ui/navigation/Routes.kt`*

### Étape 11 — ViewModels

#### 11.a — ViewModel de liste qui observe le Flow (`combine` + `stateIn`)

```kotlin
package cstjean.mobile2.demofilms.viewmodel

import cstjean.mobile2.demofilms.data.Film

data class MediaUiState(
    val films: List<Film> = emptyList(),
    val filmSelectionne: Film? = null,
    val isLoading: Boolean = false,
    val erreur: String? = null
)
```
*Source : DemoFilms — `viewmodel/MediaUiState.kt`*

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
*Source : DemoFilms — `viewmodel/MediaViewModel.kt` (identique à l'étape 9 de la démo ; certains imports comme `FakeFilmRepository`, `asStateFlow`, `update`, `launch` sont inutilisés)*

> Sans tri/sélection, la version minimale garde le même patron : `combine(repository.observerXxx().catch { ... }, _errorMessage) { ... }.stateIn(...)`.
#### 11.b — ViewModel de détails + suppression

```kotlin
package cstjean.mobile2.demofilms.viewmodel

import cstjean.mobile2.demofilms.data.Film

data class MediaDetailsUiState(
    val film: Film? = null,
    val isLoading: Boolean = false,
    val erreur: String? = null
)
```
*Source : DemoFilms — `viewmodel/MediaDetailsUiState.kt`*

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
*Source : DemoFilms — `viewmodel/MediaDetailsViewModel.kt`*

#### 11.c — ViewModel d'ajout (formulaire)

```kotlin
package cstjean.mobile2.demofilms.viewmodel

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
*Source : DemoFilms — `viewmodel/CreateFilmUiState.kt`*

```kotlin
package cstjean.mobile2.demofilms.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cstjean.mobile2.demofilms.data.Film
import cstjean.mobile2.demofilms.repository.FakeFilmRepository
import cstjean.mobile2.demofilms.repository.IFilmRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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
*Source : DemoFilms — `viewmodel/CreateFilmViewModel.kt` (`id = 0` → Room génère l'id grâce à `autoGenerate = true`)*

### Étape 12 — Écrans

L'écran de liste **ne change pas** avec Room : il collecte toujours `viewModel.uiState` avec `collectAsStateWithLifecycle()`. Grâce au `Flow`, après un ajout ou une suppression (puis `popBackStack()`), la liste se met à jour **toute seule**.

#### 12.a — Liste : `ui/screens/MediaScreen.kt`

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
*Source : DemoFilms — `ui/screens/MediaScreen.kt` (sans les imports ni la `@Preview`)*

Imports nécessaires (extrait du même fichier) :

```kotlin
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cstjean.mobile2.demofilms.data.Film
import cstjean.mobile2.demofilms.viewmodel.MediaUiState
import cstjean.mobile2.demofilms.viewmodel.MediaViewModel
import cstjean.mobile2.demofilms.ui.components.MediaCard
```
*Source : DemoFilms — `ui/screens/MediaScreen.kt`*

#### 12.b — Détails + suppression avec dialogue : `ui/screens/MediaDetailsScreen.kt` (extrait)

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
    var afficherConfirmation by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            MediaDetailsTopAppBar(
                //Nous gérons déjà cette fonctionnalité.
                onBackClick = onBackClick,
                onDeleteClick = {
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
```
*Source : DemoFilms — `ui/screens/MediaDetailsScreen.kt` (sans imports ni le composable `MediaDetails` qui affiche titre/année/note via `stringResource`)*

#### 12.c — Formulaire d'ajout : `ui/screens/CreateFilmScreen.kt`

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
*Source : DemoFilms — `ui/screens/CreateFilmScreen.kt` (sans les imports)*

Imports nécessaires :

```kotlin
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cstjean.mobile2.demofilms.viewmodel.CreateFilmUiState
import cstjean.mobile2.demofilms.viewmodel.CreateFilmViewModel
```
*Source : DemoFilms — `ui/screens/CreateFilmScreen.kt`*

#### 12.d — Si le squelette n'a pas de méthode « modifier » dans le repository

Le DAO de la démo possède `@Update suspend fun modifierFilm(film: FilmEntity)`, mais `IFilmRepository` ne l'expose pas. Si l'examen demande une modification, ajouter la méthode au même format que les autres :

```kotlin
// (ajout : liaison selon le style du prof)
// Dans IFilmRepository :
suspend fun modifierFilm(film: Film)

// Dans RoomFilmRepository :
override suspend fun modifierFilm(film: Film) {
    filmDao.modifierFilm(film.toEntity())
}
```

### Étape 13 — Si l'examen demande une migration (recette d'après les diapos 033 à 037)

**A. Ajouter une colonne optionnelle (auto-migration 1 → 2)**

1. Ajouter la propriété **nullable** partout : `XxxEntity`, modèle `Xxx`, mappers (`toModel`/`toEntity`), ViewModels, Composables.
2. Dans `app/build.gradle.kts`, ajouter le bloc (diapo 033) puis **Sync** :

```kotlin
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}
```
*Source : diapo 033*

3. Dans la classe `@Database` : `version = 2`, `autoMigrations = [AutoMigration(from = 1, to = 2)]`, `exportSchema = true` (code complet : Partie 1, §8.1, diapo 034).

**B. Renommer une colonne (migration manuelle 2 → 3)**

1. Renommer la propriété dans l'entité (et le reste du code).
2. Créer `database/migrations/Migration2To3.kt` avec `val MIGRATION_2_3 = object : Migration(2, 3) { override fun migrate(db: SupportSQLiteDatabase) { db.execSQL("ALTER TABLE <table> RENAME COLUMN <ancien> TO <nouveau>") } }` (diapo 035).
3. Créer `database/migrations/AllMigrations.kt` : `val TOUTES_LES_MIGRATIONS_MANUELLES: Array<Migration> = arrayOf(MIGRATION_2_3)` (diapo 036).
4. Dans la classe `@Database` : `version = 3` (garder l'auto-migration 1→2) et ajouter `.addMigrations(*TOUTES_LES_MIGRATIONS_MANUELLES)` **juste avant** `.build()` (code complet : Partie 1, §8.2, diapo 037).
5. Lancer l'app et vérifier dans **App Inspection → Database Inspector** que la colonne est renommée et que les données sont conservées.

Imports à prévoir (les diapos ne les montrent pas ; Android Studio les propose avec Alt+Entrée) :

```kotlin
// (ajout : imports non montrés dans les diapos)
import androidx.room.AutoMigration
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
```

### Checklist finale

- [ ] `libs.versions.toml` : versions `room` + `ksp`, 3 librairies Room, plugin `google-devtools-ksp`.
- [ ] `app/build.gradle.kts` : `alias(libs.plugins.google.devtools.ksp)` + `implementation(room.runtime)`, `implementation(room.ktx)`, **`ksp(room.compiler)`** → **Sync**.
- [ ] `database/XxxEntity.kt` : `@Entity(tableName = "...")`, `@PrimaryKey(autoGenerate = true) val id: Int = 0`.
- [ ] `database/XxxDao.kt` : `@Dao interface` ; lecture observée `Flow<List<XxxEntity>>` (sans `suspend`) ; écritures `suspend` ; `@Query` utilise le bon nom de table ; `:id` pour les paramètres.
- [ ] `database/XxxDatabase.kt` : `@Database(entities = [...], version = 1, exportSchema = false)`, `abstract class ... : RoomDatabase()`, `abstract fun xxxDao()`, singleton `getInstance` (`@Volatile`, `synchronized`, `Room.databaseBuilder(...).build().also { INSTANCE = it }`).
- [ ] `database/XxxMappers.kt` : `XxxEntity.toModel()` et `Xxx.toEntity()`.
- [ ] `repository/RoomXxxRepository.kt` : `class RoomXxxRepository(private val xxxDao: XxxDao) : IXxxRepository` ; conversion avec les mappers ; `observerXxx()` avec `kotlinx.coroutines.flow.map`.
- [ ] `<NomApp>Application.kt` : `database by lazy { XxxDatabase.getInstance(this) }`, `repository by lazy { RoomXxxRepository(database.xxxDao()) }`.
- [ ] `AndroidManifest.xml` : `android:name=".<NomApp>Application"` dans `<application>`.
- [ ] NavHost : `val app = LocalContext.current.applicationContext as <NomApp>Application` ; `val repository = app.repository` ; chaque écran : `viewModel(factory = viewModelFactory { initializer { XxxViewModel(repository) } })`.
- [ ] ViewModel de liste : `combine(repository.observerXxx().catch { ... }, ...) { ... }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), XxxUiState(isLoading = true))`.
- [ ] ViewModels d'ajout/suppression : `viewModelScope.launch { try { repository.ajouterXxx(...) ; onSuccess() } catch (e: Exception) { ... } }`, `id = 0` à la création.
- [ ] Écran : `val uiState by viewModel.uiState.collectAsStateWithLifecycle()` ; `when { isLoading / erreur != null / else }`.
- [ ] Tester : ajouter un élément → retour à la liste mise à jour automatiquement ; fermer/rouvrir l'app → données conservées ; vérifier dans **App Inspection**.
