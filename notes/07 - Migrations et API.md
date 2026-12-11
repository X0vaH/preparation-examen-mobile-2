# 07 - Migrations et API

> Cours 420-5C4 « Mobile 2 » — semaine 7 (« Communication réseau et API »).
> Sources : diapos `07-Migrations et API` (texte + code des diapos transcrit depuis les images : diapos 003-012 et 016-024), démos `1. demo_migration.md` et `2. demo_retrofit.md` (sources principales du code), projet `DemoFilms` du cours 06, rappel des diapos du cours 06 sur les migrations.
> Légende : *(source : …)* sous chaque bloc. `// (ajout : liaison selon le style du prof)` = code absent des sources, écrit dans le style du prof.

**Sommaire**
- Partie 1 — Théorie
  - 1. Migrations Room (pourquoi, auto vs manuelle, exportation du schéma, version, nouvelle entité, clé étrangère, relation, DAO, modèle, repository, `@Database`, Application)
  - 2. API avec Retrofit (Retrofit vs Ktor, dépendances, permission INTERNET, clé d'API / BuildConfig, DTO + sérialisation, interface de service, instance Retrofit, repository + `Result`, ViewModel, écran)
  - 3. Rappels HTTP / REST / JSON
  - 4. Tableaux de différences
  - 5. Pièges
  - 6. Questions d'examen possibles
- Partie 2 — Pratique
  - Recette A — Ajouter une migration Room
  - Recette B — Ajouter une API Retrofit dans un squelette

---

## Partie 1 — Théorie

### 1. Migrations Room

#### 1.1 Définition et utilité (rappel cours 06)
- Une **migration** = modification de la **structure** de la BD (tables, colonnes, clés) après sa création, gérée **par incréments** (version 1 → 2 → 3…) pour éviter de toujours recréer la structure.
- Utilité : **minimiser les risques de perte de données** des usagers quand l'app est mise à jour.
- C'est dans la classe annotée **`@Database`** qu'on gère les migrations.
- **Important (diapo) : ne jamais modifier la structure directement dans la base de données.**
- Chaque changement de structure ⇒ **incrémenter `version`** dans `@Database`.

#### 1.2 Deux façons de migrer (diapos cours 06)

| | Auto-migration (`AutoMigration`) | Migration manuelle (`Migration`) |
|---|---|---|
| Quand | Aucune **décision** à prendre | Une décision est requise |
| Exemples (diapo) | Ajout d'une **colonne nullable ou avec valeur par défaut**, ajout d'une **table**, suppression d'une colonne | **Renommer** une colonne (Room ne sait pas si c'est un renommage ou une suppression), **changer le type** d'une colonne, **séparer** une colonne en deux |
| Où | `autoMigrations = [AutoMigration(from = 1, to = 2)]` dans `@Database` | Script `database/migrations/Migration2To3.kt`, regroupé dans `database/migrations/AllMigrations.kt`, ajouté avec **`addMigrations()` juste avant `build()`** |
| Prérequis | `exportSchema = true` + `room.schemaLocation` (Room compare les JSON de schéma) | — |

**Règle du prof (système hybride)** : *si possible, on laisse l'auto-migration gérer ; sinon, on crée le script manuellement.*

#### 1.3 Exportation du schéma (étape 0 obligatoire pour l'auto-migration)
Dans `build.gradle.kts (app)`, ajouter la config KSP pour générer les schémas dans `app/schemas` :

```kotlin
...
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    ...
}
```
*(source : demo_migration.md §1 ; le bloc `ksp { ... }` est identique sur la diapo 003)*

Puis activer l'exportation dans `@Database` :

```kotlin
@Database(entities = [FilmEntity::class], version = 1, exportSchema = true)
```
*(source : demo_migration.md §1)*

- **Compiler le projet** ensuite. Vérifier que `app/schemas/.../1.json` existe.
- Le fichier JSON de chaque version sert à Room pour **calculer la différence** entre deux versions (auto-migration). Sans le `1.json` de la version de départ, impossible de générer `AutoMigration(from = 1, to = 2)`.
- Le projet de base (cours 06) avait `exportSchema = false` → à changer en `true`.

#### 1.4 Nouvelle entité (index, unicité)
- On peut ajouter des **index** (`indices`) pour optimiser les recherches.
- On peut spécifier une **contrainte d'unicité** (`unique = true`).
- Avec plusieurs entités : créer un package `database/entity` (y déplacer `FilmEntity`) et `database/dao` (y déplacer `FilmDao`).

#### 1.5 Clé étrangère (FK)
Pour ajouter une FK à une entité :
1. Ajouter la **propriété** (ex. `realisateurId: Long?` — nullable ⇒ auto-migration possible).
2. Préciser la FK dans l'**en-tête** `@Entity(foreignKeys = [ForeignKey(entity, parentColumns, childColumns, onDelete)])`.
3. Ajouter un **index** sur la colonne FK (`indices = [Index(value = ["realisateurId"])]`).
- `onDelete = ForeignKey.SET_NULL` : si le réalisateur est supprimé, `realisateurId` du film devient `null`.

#### 1.6 Classe de relation
- Facilite le chargement des deux entités liées (ex. `FilmEntity` + son `RealisateurEntity`).
- `@Embedded` = l'entité principale ; `@Relation(parentColumn, entityColumn)` = l'entité liée.
- Types de relations : **1 à 1**, **1 à N**, **N à N** (voir doc).
- Requête DAO qui retourne une relation ⇒ annoter **`@Transaction`** (plusieurs requêtes exécutées de façon atomique).
- ⚠ **Divergence** : diapo → package `database.local.relation` ; démo → `database/relation`. **Suivre la démo.**

#### 1.7 DAO
- **Un DAO par entité** (ex. `RealisateurDao`).
- `@Insert(onConflict = OnConflictStrategy.IGNORE)` retournant `Long` = id inséré (ou `-1` si ignoré).

#### 1.8 Modèle et mappers
- On évite de travailler directement avec les entités dans l'UI ⇒ ajuster le **modèle** (`data class Film` dans `data/`) et les **méthodes d'extension** (`toModel()`, `toEntity()`).

#### 1.9 Repository
- Ajouter les fonctions à l'**interface** (`IFilmRepository`) puis les **implémenter** (`RoomFilmRepository`; `FakeFilmRepository` avec `TODO("Not yet implemented")`).
- Le **nouveau DAO est passé au constructeur** du repository.
- ⚠ Diapo dit `IRepository`, démo/projet : `IFilmRepository`. **Suivre la démo.**

#### 1.10 Classe `@Database`
À ajuster pour : **la nouvelle migration** (et la nouvelle `version`), **la nouvelle entité** dans `entities`, **le nouveau DAO** (`abstract fun realisateurDao(): RealisateurDao`).

#### 1.11 Classe Application
- Obtenir le nouveau DAO depuis `@Database` et le fournir au repository lors de l'instanciation (`by lazy`).
- Ensuite : adapter **UiStates, ViewModels, Composables**.

---

### 2. API avec Retrofit

#### 2.1 Retrofit
- **Bibliothèque standard de référence Android** pour la communication réseau (utilisée depuis plus de 10 ans).
- **Transforme une interface en client HTTP grâce aux annotations** (`@GET`, `@Query`, …).
- **Sérialisation / désérialisation automatique JSON ↔ objets Kotlin.**
- **Prise en charge native des coroutines** (`suspend fun` dans l'interface).
- Alternative : **Ktor** (compatible **Kotlin Multiplatform**, courbe d'apprentissage plus ardue) — non utilisé dans le cours.

#### 2.2 Dépendances
Ajout dans `libs.versions.toml` puis `build.gradle (app)` : `retrofit` + `converter-kotlinx-serialization` (version `3.0.0`). Voir Recette B étape 1.

#### 2.3 Permission réseau
- `<uses-permission android:name="android.permission.INTERNET" />` dans `AndroidManifest.xml`.
- Permission de catégorie **« normale »** ⇒ **aucune demande** à l'usager au lancement (accordée à l'installation). Les permissions « dangereuses » seront vues plus tard.
- Oubli ⇒ exception réseau (`SecurityException`/échec de connexion) — l'appel échoue.

#### 2.4 Clé d'API (sécurité)
- **La clé ne doit jamais être visible directement dans le code** (diapo).
- Démo : clé dans `local.properties` (ignoré par git par défaut) → lue par Gradle → injectée dans `BuildConfig` (`buildConfigField`) avec `buildFeatures { buildConfig = true }` → utilisée via `BuildConfig.OMDBAPI_KEY`.
- API utilisée : **OMDb** (`https://www.omdbapi.com/`) — clé obtenue avec son courriel, **1000 requêtes/jour** en version gratuite.

#### 2.5 DTO (Data Transfer Object) et sérialisation
- **DTO = modélise la structure exacte du JSON renvoyé par l'API.**
- Les DTO et classes liées à l'API vont dans un package **`network`**.
- `@Serializable` (kotlinx.serialization) sur la classe ; `@SerialName("Title")` pour faire le lien entre le nom JSON et le nom de propriété Kotlin (français).
- Propriétés optionnelles : type nullable **avec valeur par défaut** (`String? = null`) ⇒ pas d'erreur si le champ est absent.
- Méthode d'extension pour passer du DTO à l'**entité** (`OmdbFilmDto.toEntity(...)`).

#### 2.6 Interface de service Retrofit
- Déclare les **routes de l'API REST** avec les **annotations HTTP**.
- `@GET("/")` : requête GET sur le chemin relatif à la `baseUrl`.
- `@Query("t") titre: String` : ajoute `?t=...` à l'URL.
- Fonctions **`suspend`** qui retournent directement le DTO.

#### 2.7 Instance Retrofit (singleton)
- `object RetrofitInstance` (singleton Kotlin) avec `BASE_URL`, un `Json { ignoreUnknownKeys = true }` et `val api: OmdbApiService by lazy { Retrofit.Builder()...create(...) }`.
- **ConverterFactory** = effectue la conversion **JSON ↔ objets Kotlin (DTO)**.
- `ignoreUnknownKeys = true` : ignore les champs JSON non déclarés dans le DTO (sinon exception, car OMDb renvoie beaucoup de champs).

#### 2.8 Intégration dans le Repository
- Le repository **n'est pas confiné à la BD** : il peut aussi appeler l'API.
- Le **service Retrofit est injecté dans le constructeur** du repository ; la classe **Application** le rend disponible (`val omdbApiService by lazy { RetrofitInstance.api }`).
- Méthode qui retourne **`Result<Unit>`** : **l'objet `Result` représente le succès ou l'échec** d'une opération ⇒ le ViewModel obtient le résultat et modifie l'UiState en conséquence (`onSuccess` / `onFailure`).
- Gestion d'erreurs (démo) :
  - `IOException` → problème réseau (« Veuillez vérifier votre connexion Internet. »)
  - `HttpException` → réponse HTTP d'erreur (`e.code()` = code de statut, ex. 401, 404, 500)
  - `Exception` → tout le reste (ex. erreur de désérialisation).
- ⚠ **Diapos vs démo** : les diapos 019, 022 et 023 montrent une version simplifiée (projet `GestionFilmsApplication`, repository `RoomFilmRepository(filmDao, apiService)` sans `RealisateurDao`, insertion directe `filmDao.insererFilm(dto.toEntity())`). La démo `DemoFilms` garde la FK réalisateur et réutilise `sauvegarderFilmAvecRealisateur`. Les deux versions sont dans la Recette B.

#### 2.9 ViewModel / UiState / Composables
- UiState : champs pour la saisie (`rechercheOmdb`) et l'état de chargement (`isSearching`).
- ViewModel : `viewModelScope.launch { ... repository.importerFilmDepuisApi(query, BuildConfig.OMDBAPI_KEY) ... }` puis `result.onSuccess { } .onFailure { }`.
- **`combine` accepte au maximum 5 flux** ⇒ la démo combine d'abord `_rechercheOmdb` et `_isSearching` en un `Pair` (`_rechercheState`) puis déstructure `(query, isSearching)`.
- Écran : composable dédié `BarreImportationApi` (OutlinedTextField + `CircularProgressIndicator` pendant la recherche + `IconButton` d'import).

---

### 3. Rappels HTTP / REST / JSON
*(Rappel général — non détaillé dans les diapos : « vous n'en êtes pas à votre première utilisation d'une API ».)*

| Verbe HTTP | Usage REST | Annotation Retrofit |
|---|---|---|
| GET | Lire une ressource | `@GET` (**vue en démo**) |
| POST | Créer | `@POST` (+ `@Body` pour l'objet envoyé en JSON) |
| PUT / PATCH | Remplacer / modifier partiellement | `@PUT` / `@PATCH` |
| DELETE | Supprimer | `@DELETE` |

| Annotation de paramètre | Effet | Exemple d'URL |
|---|---|---|
| `@Query("t")` (**démo**) | paramètre de requête | `/?t=Inception&apikey=...` |
| `@Path("id")` | remplace `{id}` dans le chemin | `@GET("films/{id}")` → `/films/12` |
| `@Body` | corps JSON de la requête (POST/PUT) | — |

| Code de statut | Signification |
|---|---|
| 2xx (200 OK, 201 Created) | Succès |
| 4xx (400 Bad Request, 401 Unauthorized — clé invalide, 404 Not Found) | Erreur côté client |
| 5xx (500 Internal Server Error) | Erreur côté serveur |

- Avec Retrofit + `suspend fun ... : Dto`, un code **non-2xx lance `HttpException`** ; une absence de réseau lance **`IOException`**.
- **JSON** : format texte clé/valeur (`{"Title": "Inception", "Year": "2010"}`) ; les nombres d'OMDb arrivent souvent en **String** (`"Year"`, `"imdbRating"`) ⇒ conversion `toIntOrNull()` / `toDoubleOrNull()` dans le mapper.
- ⚠ OMDb renvoie parfois `"N/A"` comme valeur ⇒ à filtrer.

---

### 4. Tableaux de différences

| DTO | Entité (Room) | Modèle (data) |
|---|---|---|
| `network/OmdbFilmDto` | `database/entity/FilmEntity` | `data/Film` |
| Structure exacte du **JSON** de l'API | Structure de la **table** SQLite | Ce que l'**UI/ViewModel** manipule |
| `@Serializable`, `@SerialName` | `@Entity`, `@PrimaryKey`, `@ForeignKey` | Aucune annotation |
| Mapper : `OmdbFilmDto.toEntity(realisateurId)` | Mappers : `FilmEntity.toModel()`, `Film.toEntity()` | — |

| Retrofit | Ktor |
|---|---|
| Standard Android, > 10 ans | Compatible Kotlin Multiplatform |
| Interface + annotations | Courbe d'apprentissage plus ardue |
| Utilisé dans le cours | Non vu |

| `IOException` | `HttpException` |
|---|---|
| Pas de connexion / délai réseau | Le serveur a répondu avec un code d'erreur |
| Message : vérifier la connexion Internet | `e.code()` donne le code HTTP |

| Permission normale | Permission dangereuse |
|---|---|
| Ex. `INTERNET` | Ex. localisation, caméra (vu plus tard) |
| Déclarée dans le manifeste seulement, aucune demande | Déclarée + demandée à l'exécution |

---

### 5. Pièges
1. Oublier **d'incrémenter `version`** après un changement d'entité ⇒ crash « Room cannot verify the data integrity ».
2. Oublier `exportSchema = true` / `room.schemaLocation` **ou de compiler** avant de modifier l'entité ⇒ pas de `1.json` ⇒ l'auto-migration 1→2 ne peut pas être générée.
3. Ajouter une colonne **non nullable sans valeur par défaut** ⇒ l'auto-migration ne sait pas quoi mettre dans les lignes existantes.
4. **Renommer** une colonne avec une auto-migration simple ⇒ Room croit à une suppression + ajout ⇒ perte de données ⇒ migration manuelle.
5. Oublier d'ajouter la nouvelle entité dans `entities = [...]` ou le nouveau DAO dans la classe `@Database`.
6. Oublier de passer le nouveau DAO / le service API au repository **dans la classe Application** (erreur de compilation sur le constructeur).
7. Oublier `FakeFilmRepository` : il implémente `IFilmRepository`, donc chaque nouvelle méthode doit y être ajoutée (`TODO("Not yet implemented")`) sinon ça ne compile pas.
8. Oublier la **permission INTERNET** ⇒ aucun appel ne passe.
9. `BASE_URL` **sans `/` final** ⇒ Retrofit lance une exception (`baseUrl must end in /`).
10. Oublier `ignoreUnknownKeys = true` ⇒ exception de désérialisation (OMDb renvoie plus de champs que le DTO).
11. Champ JSON mal nommé : les noms OMDb sont sensibles à la casse (`"Title"`, `"imdbRating"`) ⇒ utiliser `@SerialName` exact.
12. Clé d'API en dur dans le code ⇒ mauvaise pratique (diapo). Utiliser `local.properties` + `BuildConfig` ; activer `buildConfig = true` sinon `BuildConfig` n'existe pas.
13. Appeler une `suspend fun` hors coroutine ⇒ erreur de compilation ⇒ utiliser `viewModelScope.launch`.
14. `combine` > 5 flux ⇒ ne compile pas ⇒ regrouper des flux (démo : `_rechercheState`).
15. Dans la démo, une erreur d'import met `_errorMessage` ⇒ `MediaContent` affiche la branche `erreur` à la place de la liste (la barre reste visible au-dessus) ; `onRechercheOmdbChange` réinitialise l'erreur.

---

### 6. Questions d'examen possibles

1. **Qu'est-ce qu'une migration et pourquoi en faire ?** — Modification incrémentale de la structure de la BD entre deux versions ; évite de recréer la BD et minimise la perte de données des usagers.
2. **Auto-migration ou manuelle pour : ajouter une colonne nullable ? renommer une colonne ? ajouter une table ? changer un type ?** — Auto ; manuelle ; auto ; manuelle.
3. **Pourquoi le renommage exige-t-il une migration manuelle ?** — Room ne peut pas savoir s'il s'agit d'un renommage ou d'une suppression + ajout.
4. **Que faut-il configurer pour l'auto-migration ?** — `ksp { arg("room.schemaLocation", "$projectDir/schemas") }`, `exportSchema = true`, compiler pour générer `1.json`, puis `version = 2` + `autoMigrations = [AutoMigration(from = 1, to = 2)]`.
5. **Où ajoute-t-on les migrations manuelles ?** — Script dans `database/migrations` (ex. `Migration2To3.kt`), regroupé dans `AllMigrations.kt`, ajouté par `addMigrations()` juste avant `build()` dans `@Database`.
6. **Comment déclarer une clé étrangère ?** — Propriété (ex. `realisateurId: Long?`) + `foreignKeys = [ForeignKey(entity = RealisateurEntity::class, parentColumns = ["realisateurId"], childColumns = ["realisateurId"], onDelete = ForeignKey.SET_NULL)]` + index sur la colonne.
7. **Rôle de `@Embedded` / `@Relation` / `@Transaction` ?** — Inclure l'entité principale / charger l'entité liée par correspondance de colonnes / exécuter les requêtes de la relation de façon atomique.
8. **Qu'est-ce que Retrofit ? 3 avantages.** — Bibliothèque réseau standard Android : interface → client HTTP par annotations, (dé)sérialisation JSON automatique, support natif des coroutines.
9. **Alternative à Retrofit ?** — Ktor (Kotlin Multiplatform, plus complexe).
10. **Quelle permission pour utiliser une API ? Faut-il la demander à l'usager ?** — `android.permission.INTERNET` ; non, c'est une permission « normale ».
11. **Qu'est-ce qu'un DTO ? Où le placer ?** — Objet qui modélise la structure exacte du JSON de l'API ; package `network`.
12. **Rôle de `@SerialName` ?** — Associer le nom du champ JSON (ex. `"Title"`) à une propriété Kotlin au nom différent (`titre`).
13. **Rôle du ConverterFactory ? de `ignoreUnknownKeys` ?** — Convertir JSON ↔ objets Kotlin ; ignorer les champs JSON non déclarés dans le DTO.
14. **Pourquoi un `object` pour `RetrofitInstance` et `by lazy` ?** — Singleton : une seule instance de Retrofit pour toute l'app ; créée seulement au premier usage.
15. **Que représente `Result<Unit>` ?** — Le succès ou l'échec de l'opération ; le ViewModel réagit avec `onSuccess` / `onFailure` pour modifier l'UiState.
16. **Différence `IOException` / `HttpException` ?** — Problème de connexion / le serveur a répondu avec un code d'erreur (`e.code()`).
17. **Comment protéger la clé d'API ?** — La mettre dans `local.properties` (non versionné), la lire dans `build.gradle.kts` et l'injecter dans `BuildConfig` via `buildConfigField` (`buildConfig = true`).
18. **Que produit `@GET("/") suspend fun chercherFilm(@Query("t") titre: String, @Query("apikey") apiKey: String)` avec `BASE_URL = "https://www.omdbapi.com/"` ?** — `https://www.omdbapi.com/?t=<titre>&apikey=<clé>`.
19. **Pourquoi le repository reçoit-il le service API au constructeur ?** — Injection de dépendance manuelle (classe Application) : découplage, et le Fake peut être utilisé sans réseau.
20. **Pourquoi `combine` pose problème dans `MediaViewModel` ?** — Maximum 5 flux ; on combine les deux flux de recherche en un seul `Pair`.
21. **Qu'est-ce qui ne va pas dans `repository.importerFilmDepuisApi(query, "LaCléApi")` (diapo 024) ?** — La clé d'API est en dur dans le code ; il faut la sortir dans `local.properties` → `BuildConfig.OMDBAPI_KEY`.
22. **Compléter le `try/catch` de `importerFilmDepuisApi` (diapo 023).** — `try { val dto = apiService.chercherFilm(titre, apiKey); filmDao.insererFilm(dto.toEntity()); Result.success(Unit) }` puis `catch (e: IOException)` (réseau), `catch (e: HttpException)` (`e.code()`), `catch (e: Exception)` → `Result.failure(...)`. L'ordre va du plus spécifique au plus général.
23. **Où placer `<uses-permission>` dans le manifeste (diapo 017) ?** — Directement dans `<manifest>`, avant/à côté de `<application>`, jamais à l'intérieur.
24. **Que contient le `companion object` de `FilmDatabase` (diapo 011) ?** — `@Volatile private var INSTANCE: FilmDatabase? = null` et `getInstance(context)` qui retourne `INSTANCE ?: synchronized(this) { Room.databaseBuilder(context.applicationContext, FilmDatabase::class.java, "films_database.db").build().also { INSTANCE = it } }` (singleton thread-safe).
25. **Pourquoi la requête `"SELECT * FROM realisateurs " + "WHERE ..."` (diapo 008) a-t-elle une espace avant le guillemet ?** — Sinon la concaténation donne `realisateursWHERE` ⇒ SQL invalide (erreur à la compilation par Room).
26. **Pourquoi `@Index(value = ["nom"], unique = true)` sur `RealisateurEntity` ?** — Accélérer la recherche par nom et empêcher deux réalisateurs du même nom ; combiné à `OnConflictStrategy.IGNORE`, l'insertion d'un doublon retourne `-1`.

---

## Partie 2 — Pratique

### Recette A — Ajouter une migration Room (étape par étape)

**A1. Exporter le schéma** (si pas déjà fait) — `build.gradle.kts (app)` :

```kotlin
...
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    ...
}
```
*(source : demo_migration.md §1 ; bloc `ksp { ... }` identique diapo 003)*

```kotlin
@Database(entities = [FilmEntity::class], version = 1, exportSchema = true)
```
*(source : demo_migration.md §1 ; diapo 003 : « changer le champ exportSchema à true dans la classe @Database et compiler l'app »)*

➡ **Compiler** (Build > Make Project) **avant** toute modification d'entité ; vérifier `app/schemas/.../1.json`.

**A2. Nouvelle entité** — `database/entity/RealisateurEntity.kt` (déplacer aussi `FilmEntity` dans `database/entity`) :

```kotlin
@Entity(
    tableName = "realisateurs",
    indices = [Index(value = ["nom"], unique = true)]
)
data class RealisateurEntity(
    @PrimaryKey(autoGenerate = true)
    val realisateurId: Long = 0,
    val nom: String
)
```
*(source : demo_migration.md §3 ; identique diapo 004)*

**A3. Ajouter la FK à l'entité existante** :

```kotlin
@Entity(tableName = "films",
    foreignKeys = [
        ForeignKey(
            entity = RealisateurEntity::class,
            parentColumns = ["realisateurId"],
            childColumns = ["realisateurId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index(value = ["realisateurId"])]
)
data class FilmEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val titre: String,
    val annee: Int,
    val note: Double,
    // Nouvelle colonne
    val realisateurId: Long?
)
```
*(source : demo_migration.md §4 ; identique diapo 005, sans le commentaire `// Nouvelle colonne`)*

> Cas simple (ajout d'une colonne seulement) : ajouter une propriété **nullable** ou avec **valeur par défaut** à l'entité, c'est tout (ex. cours 11 : `afficheUrl` ajouté puis `AutoMigration(from = 2, to = 3)`).

**A4. Classe de relation** — `database/relation/FilmAvecRealisateur.kt` :

```kotlin
data class FilmAvecRealisateur(
    @Embedded val film: FilmEntity,
    @Relation(
        parentColumn = "realisateurId",
        entityColumn = "realisateurId"
    )
    val realisateur: RealisateurEntity?
)
```
*(source : demo_migration.md §5 ; identique diapo 006)*

**A5. Nouveau DAO** — `database/dao/RealisateurDao.kt` (déplacer `FilmDao` dans `database/dao`) :

```kotlin
@Dao
interface RealisateurDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insererRealisateur(realisateur: RealisateurEntity): Long

    @Query("SELECT * FROM realisateurs WHERE LOWER(nom) = LOWER(:nom) LIMIT 1")
    suspend fun getRealisateurParNom(nom: String): RealisateurEntity?
}
```
*(source : demo_migration.md §6)*

Même DAO tel qu'écrit sur la diapo (requête découpée en deux chaînes concaténées) :

```kotlin
@Dao
interface RealisateurDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insererRealisateur(
        realisateur: RealisateurEntity
    ): Long

    @Query(
        "SELECT * FROM realisateurs " +
        "WHERE LOWER(nom) = LOWER(:nom) LIMIT 1"
    )
    suspend fun getRealisateurParNom(
        nom: String
    ): RealisateurEntity?
}
```
*Source : diapo 008* — ⚠ l'espace à la fin de `"SELECT * FROM realisateurs "` est nécessaire pour que la concaténation donne une requête valide.

Et dans `FilmDao` :

```kotlin
@Transaction
@Query("SELECT * FROM films WHERE id = :filmId")
suspend fun getFilmAvecRealisateur(filmId: Int): FilmAvecRealisateur?

// On pourrait aussi obtenir tous les films avec leur réalisateur si on souhaite l'afficher dans la liste :
@Transaction
@Query("SELECT * FROM films")
fun obtenirTousLesFilmsAvecRealisateur(): Flow<List<FilmAvecRealisateur>>
```
*(source : demo_migration.md §7)*

**A6. Modèle + mappers** — `data/Film.kt` :

```kotlin
data class Film(
    val id: Int,
    val titre: String,
    val annee: Int,
    val note: Double,
    // Nouvelle propriété
    val nomRealisateur: String? = null
)
```
*(source : demo_migration.md §8 ; identique diapo 009, sans le commentaire)*

`database/FilmMappers.kt` (la démo écrit « FilmsMappers.kt » ; le fichier du projet s'appelle `FilmMappers.kt`) :

```kotlin
fun FilmEntity.toModel(): Film {
    return Film(
        id = this.id,
        titre = this.titre,
        annee = this.annee,
        note = this.note,
        // FilmEntity ne contient pas cette information
        nomRealisateur = null
    )
}

fun Film.toEntity(): FilmEntity {
    return FilmEntity(
        id = this.id,
        titre = this.titre,
        annee = this.annee,
        note = this.note,
        // Rien à extraire de Film vers ce champ 
        realisateurId = null
    )
}

//Nouveau mapping
fun FilmAvecRealisateur.toModel(): Film {
    return Film(
        id = this.film.id,
        titre = this.film.titre,
        annee = this.film.annee,
        note = this.film.note,
        nomRealisateur = this.realisateur?.nom
    )
}
```
*(source : demo_migration.md §8 ; la diapo 009 montre seulement `FilmAvecRealisateur.toModel()`, identique)*

**A7. Repository** — interface `IFilmRepository` :

```kotlin
suspend fun sauvegarderFilmAvecRealisateur(
    titre: String,
    annee: Int,
    note: Double,
    nomRealisateur: String
)

suspend fun getDetailsFilm(filmId: Int): Film?
```
*(source : demo_migration.md §9)*

`RoomFilmRepository` (nouveau DAO au constructeur + implémentations) :

```kotlin
class RoomFilmRepository(
    private val filmDao: FilmDao,
    // Nouveau DAO
    private val realisateurDao: RealisateurDao
) : IFilmRepository {
    // ...
}
```
*(source : demo_migration.md §9)*

```kotlin
override suspend fun sauvegarderFilmAvecRealisateur(
    titre: String,
    annee: Int,
    note: Double,
    nomRealisateur: String
) {
    val nomRealisateur = nomRealisateur.trim()

    val realisateurId: Long? = if (!nomRealisateur.isNullOrEmpty()) {
        // Le nom n'est pas vide : on cherche s'il existe ou on le crée
        val existant = realisateurDao.getRealisateurParNom(nomRealisateur)
        existant?.realisateurId ?: realisateurDao.insererRealisateur(RealisateurEntity(nom = nomRealisateur))
    } else {
        null
    }

    val nouveauFilm = FilmEntity(
        titre = titre,
        annee = annee,
        note = note,
        realisateurId = realisateurId
    )
    filmDao.insererFilm(nouveauFilm)
}

override suspend fun getDetailsFilm(filmId: Int): Film? {
    return filmDao.getFilmAvecRealisateur(filmId)?.toModel()
}
```
*(source : demo_migration.md §9 ; même code diapo 010, où l'elvis est simplement découpé sur plusieurs lignes : `existant?.realisateurId` / `?: realisateurDao.insererRealisateur(` / `RealisateurEntity(nom = nomRealisateur)` / `)`)*

`FakeFilmRepository` :

```kotlin
override suspend fun sauvegarderFilmAvecRealisateur(
    titre: String,
    annee: Int,
    note: Double,
    nomRealisateur: String
) {
    TODO("Not yet implemented")
}

override suspend fun getDetailsFilm(filmId: Int): Film? {
    TODO("Not yet implemented")
}
// (ajout : liaison selon le style du prof — la démo dit seulement « implémenter avec TODO("Not yet implemented") »)
```

**A8. Classe `@Database`** (entité + version + auto-migration + DAO) :

```kotlin
@Database(entities = [FilmEntity::class, RealisateurEntity::class],
    version = 2,
    autoMigrations = [
        AutoMigration(from = 1, to = 2)
    ],
    exportSchema = true)
```
*(source : demo_migration.md §10)*

```kotlin
abstract class FilmDatabase : RoomDatabase() {

    abstract fun filmDao(): FilmDao
    // Nouveau DAO
    abstract fun realisateurDao(): RealisateurDao

    // ...
}
```
*(source : demo_migration.md §10)*

Classe complète telle que montrée sur la diapo (avec le singleton `getInstance`) :

```kotlin
@Database(
    entities = [FilmEntity::class, RealisateurEntity::class],
    version = 2,
    autoMigrations = [
        AutoMigration(from = 1, to = 2)
    ],
    exportSchema = true
)
abstract class FilmDatabase : RoomDatabase() {

    abstract fun filmDao(): FilmDao
    abstract fun realisateurDao(): RealisateurDao

    companion object {
        @Volatile
        private var INSTANCE: FilmDatabase? = null

        fun getInstance(context: Context): FilmDatabase {
            return INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    FilmDatabase::class.java,
                    "films_database.db"
                )
                .build()
                .also { INSTANCE = it }
            }
        }
    }
}
```
*Source : diapo 011* — c'est dans ce `Room.databaseBuilder(...)` qu'on insérerait `.addMigrations(...)` avant `.build()` pour une migration manuelle (non montré dans ce cours).

Migration suivante : on **ajoute** à la liste, on ne remplace pas :

```kotlin
@Database(
    entities = [FilmEntity::class, RealisateurEntity::class],
    // Changement de version
    version = 3,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        // Nouvelle migration
        AutoMigration(from = 2, to = 3),
    ],
    exportSchema = true
)
```
*(source : cours 11, Demo capteurs.md §3)*

**A8-bis. Migration manuelle (renommage, changement de type…)** — les diapos du cours 06 décrivent : `database/migrations/Migration2To3.kt`, regroupement dans `database/migrations/AllMigrations.kt`, puis `addMigrations()` juste avant `build()`. **Aucune diapo du cours 07 ne montre ce code** (le cours 07 n'utilise que l'auto-migration). Squelette avec l'API Room standard, à garder comme ajout :

```kotlin
// database/migrations/Migration2To3.kt
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE films RENAME COLUMN realisateur TO nomRealisateur")
    }
}

// database/migrations/AllMigrations.kt
val ALL_MIGRATIONS = arrayOf(MIGRATION_2_3)

// FilmDatabase.getInstance(...)
Room.databaseBuilder(
    context.applicationContext,
    FilmDatabase::class.java,
    "films_database.db"
)
    .addMigrations(*ALL_MIGRATIONS)
    .build().also { INSTANCE = it }
// (ajout : liaison selon le style du prof — noms MIGRATION_2_3 / ALL_MIGRATIONS non confirmés par les sources)
```
- Imports : `androidx.room.migration.Migration`, `androidx.sqlite.db.SupportSQLiteDatabase`.
- Autres SQL utiles : `ALTER TABLE films ADD COLUMN realisateur TEXT` (ajout), `CREATE TABLE ...` (nouvelle table).
- `fallbackToDestructiveMigration()` (avant `build()`) : **non vu dans les sources** ; détruit et recrée la BD si aucune migration n'existe ⇒ **perte de données**, à éviter (contraire à l'objectif des migrations).

**A9. Application** :

```kotlin
class DemoFilmsApplication : Application() {
    val database by lazy { FilmDatabase.getInstance(this) }
    val repository by lazy { RoomFilmRepository(database.filmDao(), database.realisateurDao()) }
}
```
*(source : demo_migration.md §11 ; même code diapo 012, écrit sur plusieurs lignes : `val database by lazy {` / `FilmDatabase.getInstance(this)` / `}` et `RoomFilmRepository(` / `database.filmDao(),` / `database.realisateurDao()` / `)`)*

➡ **Lancer l'app et vérifier qu'il n'y a pas d'erreurs** (la BD est migrée au premier accès). Vérification possible avec le **Database Inspector**.

**A10. UiState / ViewModel / écran (création)** :

```kotlin
data class CreateFilmUiState(
    val titre: String = "",
    val annee: String = "",
    val note: String = "",
    // Nouveau champ optionnel donc pas de champ d'erreur
    val nomRealisateur: String = "",
    val erreurTitre: String? = null,
    val erreurAnnee: String? = null,
    val erreurNote: String? = null,
    val isSaving: Boolean = false,
    val erreur: String? = null
)
```
*(source : demo_migration.md §12)*

```kotlin
fun modifierNomRealisateur(nomRealisateur: String) {
    _uiState.update {
        it.copy(
            nomRealisateur = nomRealisateur
        )
    }
}

fun creerFilm(onSuccess: () -> Unit) {
    // ...
    viewModelScope.launch {
        _uiState.update { it.copy(isSaving = true, erreur = null) }

        try {
            repository.sauvegarderFilmAvecRealisateur(
                titre = state.titre,
                annee = annee,
                note = note,
                // Ajout du réalisateur
                nomRealisateur = state.nomRealisateur
            )

            onSuccess()

        } catch (e: Exception) {
            // ...
        }
    }
    // ...
}
```
*(source : demo_migration.md §12)*

Dans `CreateFilmContent` : nouveau paramètre `onNomRealisateurChange: (String) -> Unit` et :

```kotlin
// Nouveau champ
OutlinedTextField(
    value = uiState.nomRealisateur,
    onValueChange = onNomRealisateurChange,
    label = { Text("Nom du réalisateur") },
    modifier = Modifier.fillMaxWidth()
)
```
*(source : demo_migration.md §12)* — et dans `CreateFilmScreen` : `onNomRealisateurChange = viewModel::modifierNomRealisateur`.

**A11. Détails** — `MediaDetailsViewModel.chargerFilm()` appelle `repository.getDetailsFilm(idFilm)` au lieu de `trouverFilm` ; `MediaDetails(...)` reçoit `nomRealisateur: String? = null` et affiche :

```kotlin
// Nouveau champ
Text(
    "Réalisateur : ${nomRealisateur ?: "Inconnu"}",
    style = MaterialTheme.typography.bodyLarge
)
```
*(source : demo_migration.md §12)*

**Checklist A** : ☐ schemaLocation + exportSchema=true + compilé (1.json) ☐ entité(s) modifiée(s) (nullable/défaut) ☐ `version` +1 ☐ `AutoMigration(from, to)` ajoutée (ou `Migration` manuelle + `addMigrations`) ☐ entité dans `entities` ☐ DAO abstrait dans `@Database` ☐ mappers ☐ interface + Room + Fake repository ☐ Application ☐ UiState/VM/écran ☐ app lancée sans crash.

---

### Recette B — Ajouter une API Retrofit dans un squelette

Ordre : dépendances → (clé) → permission → DTO → mapper → interface de service → `RetrofitInstance` → repository → Application → UiState → ViewModel → écran → factory.

**B1. Dépendances** — `gradle/libs.versions.toml` :

```kotlin
[versions]
...
retrofit = "3.0.0"

[libraries]
...
retrofit = { group = "com.squareup.retrofit2", name = "retrofit", version.ref = "retrofit" }
retrofit-converter-kotlinx-serialization = { group = "com.squareup.retrofit2", name = "converter-kotlinx-serialization", version.ref = "retrofit" }
```
*(source : demo_retrofit.md §1 ; identique diapo 016)*

`app/build.gradle.kts` :

```kotlin
dependencies {
    ...
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.kotlinx.serialization)
}
```
*(source : demo_retrofit.md §1 ; identique diapo 016)*

➡ **Synchroniser Gradle.**
⚠ Il faut aussi le plugin **kotlinx serialization** et la lib JSON (déjà présents dans DemoFilms pour la navigation) :
`alias(libs.plugins.kotlin.serialization)` dans `plugins { }` et `implementation(libs.kotlinx.serialization.json)` ; dans le toml : `kotlin-serialization = { id = "org.jetbrains.kotlin.plugin.serialization", version.ref = "kotlin" }` et `kotlinx-serialization-json = { group = "org.jetbrains.kotlinx", name = "kotlinx-serialization-json", version.ref = "kotlinxSerialization" }` (`kotlinxSerialization = "1.11.0"`). *(source : DemoFilms, libs.versions.toml / app/build.gradle.kts)* — Si le squelette ne les a pas, les ajouter.

**B2. Clé d'API** — `local.properties` :

```kotlin
sdk.dir=C\:\\Users\\sebas\\AppData\\Local\\Android\\Sdk
OMDBAPI_KEY=VotreClé
```
*(source : demo_retrofit.md §2, extrait)*

`app/build.gradle.kts` :

```kotlin
import java.util.Properties

// 1. Charger le fichier local.properties
val localProperties = Properties().apply {
    val localPropertiesFile = rootProject.file("local.properties")
    if (localPropertiesFile.exists()) {
        load(localPropertiesFile.inputStream())
    }
}

android {
    // ...
    
    defaultConfig {
        // ...
        
        // 2. Extraire la clé d'API (avec une valeur de repli si absente)
        val apiKey = localProperties.getProperty("OMDBAPI_KEY") ?: ""
        
        // 3. Injecter la clé dans BuildConfig
        buildConfigField("String", "OMDBAPI_KEY", "\"$apiKey\"")
    }

    // 4. S'assurer que la génération de BuildConfig est activée
    buildFeatures {
        compose = true
        buildConfig = true
    }
}
```
*(source : demo_retrofit.md §2)*

➡ Synchroniser + **compiler** pour générer `BuildConfig`. (Si l'API n'a pas de clé, sauter cette étape.)

**B3. Permission** — `AndroidManifest.xml` :

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <uses-permission android:name="android.permission.INTERNET" />
    ...
</manifest>
```
*(source : demo_retrofit.md §3)* — **avant** la balise `<application>`.

```xml
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <uses-permission android:name="android.permission.INTERNET" />
    <application>
        ...
    </application>
</manifest>
```
*Source : diapo 017* — la permission est un enfant direct de `<manifest>`, **pas** de `<application>`.

**B4. DTO** — `network/OmdbFilmDTO.kt` (classe `OmdbFilmDto`) :

```kotlin
@Serializable
data class OmdbFilmDto(
    @SerialName("Title") val titre: String,
    @SerialName("Year") val annee: String,
    @SerialName("Director") val realisateur: String? = null,
    @SerialName("imdbRating") val noteImdb: String? = null,
    // Pas nécessaire actuellement, mais on pourrait penser utiliser l'info plus tard
    @SerialName("Poster") val afficheUrl: String? = null
)
```
*(source : demo_retrofit.md §4 ; identique diapo 018, sans le commentaire)*

```kotlin
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
// (ajout : liaison selon le style du prof — imports non montrés dans la démo)
```

> Règle : copier les **noms de champs JSON exacts** de la doc de l'API dans `@SerialName`. Champ pas toujours présent ⇒ `Type? = null`. Si l'API renvoie une **liste** d'objets, le service retourne `List<XxxDto>` ; si elle renvoie un objet qui *contient* une liste, créer un DTO englobant (ex. `data class XxxReponseDto(@SerialName("Search") val resultats: List<XxxDto>)`) `// (ajout : liaison selon le style du prof)`.

**B5. Mapper DTO → entité** (dans `FilmMappers`) :

```kotlin
// Mapper : Convertit le DTO réseau vers l'entité Room
fun OmdbFilmDto.toEntity(realisateurId: Long?): FilmEntity {
    return FilmEntity(
        id = 0, // Auto-généré par Room
        titre = this.titre,
        annee = this.annee.take(4).toIntOrNull() ?: 2024,
        note = this.noteImdb?.toDoubleOrNull() ?: 0.0,
        realisateurId = realisateurId // Clé étrangère résolue au préalable
    )
}
```
*(source : demo_retrofit.md §5)* — Remarque : la démo définit ce mapper mais le repository refait la conversion à la main et réutilise `sauvegarderFilmAvecRealisateur`.

Version de la diapo (sans paramètre) :

```kotlin
// Mapper : Convertit le DTO réseau vers l'entité Room
fun OmdbFilmDto.toEntity(): FilmEntity {
    return FilmEntity(
        id = 0, // Auto-généré par Room
        titre = this.titre,
        annee = this.annee.take(4).toIntOrNull() ?: 2024,
        note = this.noteImdb?.toDoubleOrNull()
            ?: 0.0,
        nomRealisateur = this.realisateur
    )
}
```
*Source : diapo 019* — ⚠ incohérent avec la `FilmEntity` de la diapo 005 (qui a `realisateurId: Long?` et pas de `nomRealisateur`) : la diapo correspond à un projet plus simple où le nom du réalisateur est une colonne de `films`. Avec la FK, utiliser la version de la démo (`toEntity(realisateurId: Long?)`).

Si les données de l'API vont **directement à l'écran** (sans Room), mapper vers le **modèle** :

```kotlin
fun OmdbFilmDto.toModel(): Film {
    return Film(
        id = 0,
        titre = this.titre,
        annee = this.annee.take(4).toIntOrNull() ?: 2024,
        note = this.noteImdb?.toDoubleOrNull() ?: 0.0,
        nomRealisateur = this.realisateur
    )
}
// (ajout : liaison selon le style du prof)
```

**B6. Interface de service** — `network/OmdbApiService.kt` :

```kotlin
interface OmdbApiService {

    // Reconstitution d'URL : https://www.omdbapi.com/?apikey=...&t=Inception
    @GET("/")
    suspend fun chercherFilm(
        @Query("t") titre: String,
        @Query("apikey") apiKey: String
    ): OmdbFilmDto
}
```
*(source : demo_retrofit.md §6 ; identique diapo 020)*

```kotlin
import retrofit2.http.GET
import retrofit2.http.Query
// (ajout : liaison selon le style du prof — imports)
```

Autres routes possibles selon l'API de l'examen (annotations Retrofit standard, **non montrées dans la démo**) :

```kotlin
@GET("films/{id}")
suspend fun getFilm(@Path("id") id: Int): FilmDto

@GET("films")
suspend fun getFilms(): List<FilmDto>

@POST("films")
suspend fun ajouterFilm(@Body film: FilmDto): FilmDto
// (ajout : liaison selon le style du prof — noms fictifs à adapter ; imports retrofit2.http.Path / POST / Body)
```

**B7. Instance Retrofit (singleton)** — `network/RetrofitInstance.kt` :

```kotlin
object RetrofitInstance {
    private const val BASE_URL = "https://www.omdbapi.com/"

    private val json = Json {
        ignoreUnknownKeys = true // Ignore les champs JSON non déclarés dans le DTO
    }

    val api: OmdbApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(OmdbApiService::class.java)
    }
}
```
*(source : demo_retrofit.md §7 ; même code diapo 021, où l'appel est découpé : `.addConverterFactory(` / `json.asConverterFactory(` / `"application/json".toMediaType()` / `)` / `)`)*

```kotlin
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
// (ajout : liaison selon le style du prof — imports ; Alt+Entrée dans Android Studio)
```

**B8. Repository** — interface :

```kotlin
interface IFilmRepository {
    // ...

    // Nouvelle méthode
    suspend fun importerFilmDepuisApi(titre: String, apiKey: String): Result<Unit>
}
```
*(source : demo_retrofit.md §8)*

Version de la diapo :

```kotlin
interface IFilmRepository {
    // ...
    suspend fun importerFilmDepuisApi(
        titre: String,
        apiKey: String
    ): Result<Unit>
}
```
*Source : diapo 023*

Constructeur (diapo — projet sans `RealisateurDao`) :

```kotlin
class RoomFilmRepository(
    private val filmDao: FilmDao,
    private val apiService: OmdbApiService
) : IFilmRepository {
    // ...
}
```
*Source : diapo 022*

Implémentation de la diapo (insertion directe avec le mapper de la diapo 019) :

```kotlin
// Importation : Cherche en ligne et enregistre dans la base locale Room
override suspend fun importerFilmDepuisApi(
    titre: String,
    apiKey: String
): Result<Unit> {
    return try {
        val dto = apiService.chercherFilm(titre, apiKey)
        filmDao.insererFilm(dto.toEntity())
        Result.success(Unit)
    } catch (e: IOException) {
        // Pas d'Internet ou problème réseau
        Result.failure(
            Exception("Veuillez vérifier votre connexion Internet.")
        )
    } catch (e: HttpException) {
        // Erreur HTTP (404, 500, etc.)
        Result.failure(
            Exception("Erreur du serveur d'API : ${e.code()}")
        )
    } catch (e: Exception) {
        Result.failure(e)
    }
}
```
*Source : diapo 023* — c'est la forme minimale à retenir : appel → mapper → insertion → `Result.success(Unit)`, et 3 `catch` (du plus spécifique au plus général).

Version de la démo (avec FK réalisateur) — implémentation `RoomFilmRepository` :

```kotlin
class RoomFilmRepository(
    private val filmDao: FilmDao,
    private val realisateurDao: RealisateurDao,
    // Nouveau service ajouté
    private val apiService: OmdbApiService
) : IFilmRepository {
    // ...
    override suspend fun importerFilmDepuisApi(titre: String, apiKey: String): Result<Unit> {
        return try {
            // 1. Appel réseau
            val dto = apiService.chercherFilm(titre, apiKey)
            
            // 2. Extraction et nettoyage des données du DTO
            val titreFilm = dto.titre
            val anneeFilm = dto.annee.take(4).toIntOrNull() ?: 2024
            val noteFilm = dto.noteImdb?.toDoubleOrNull() ?: 0.0
            
            // OMDb sépare parfois les réalisateurs par une virgule, ou renvoie "N/A"
            val realisateur = dto.realisateur?.trim()
            val nomRealisateur = if (!realisateur.isNullOrEmpty() && realisateur != "N/A") {
                realisateur.split(",").first().trim()
            } else {
                ""
            }

            // 3. Réutilisation de la méthode existante !
            sauvegarderFilmAvecRealisateur(
                titre = titreFilm,
                annee = anneeFilm,
                note = noteFilm,
                nomRealisateur = nomRealisateur
            )

            Result.success(Unit)
        } catch (e: IOException) {
            Result.failure(Exception("Veuillez vérifier votre connexion Internet."))
        } catch (e: HttpException) {
            Result.failure(Exception("Erreur du serveur d'API : ${e.code()}"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
```
*(source : demo_retrofit.md §8)*

```kotlin
import java.io.IOException
import retrofit2.HttpException
// (ajout : liaison selon le style du prof — imports)
```

`FakeFilmRepository` :

```kotlin
override suspend fun importerFilmDepuisApi(titre: String, apiKey: String): Result<Unit> {
    TODO("Not yet implemented")
}
// (ajout : liaison selon le style du prof — la démo dit « TODO("Not yet implemented") »)
```

Variante **lecture seule** (l'API alimente directement un écran, sans sauvegarde) :

```kotlin
// IFilmRepository
suspend fun chercherFilmEnLigne(titre: String, apiKey: String): Result<Film>

// RoomFilmRepository
override suspend fun chercherFilmEnLigne(titre: String, apiKey: String): Result<Film> {
    return try {
        val dto = apiService.chercherFilm(titre, apiKey)
        Result.success(dto.toModel())
    } catch (e: IOException) {
        Result.failure(Exception("Veuillez vérifier votre connexion Internet."))
    } catch (e: HttpException) {
        Result.failure(Exception("Erreur du serveur d'API : ${e.code()}"))
    } catch (e: Exception) {
        Result.failure(e)
    }
}
// (ajout : liaison selon le style du prof — même structure try/catch que la démo)
```

**B9. Application** :

```kotlin
class DemoFilmsApplication : Application() {
    val database by lazy { FilmDatabase.getInstance(this) }

    // Récupération de l'API et invocation du constructeur
    val omdbApiService by lazy { RetrofitInstance.api }
    val repository by lazy { RoomFilmRepository(
        database.filmDao(), 
        database.realisateurDao(),
        omdbApiService
    )}
}
```
*(source : demo_retrofit.md §9)* — vérifier `android:name=".DemoFilmsApplication"` dans le manifeste.

Version de la diapo (projet `GestionFilms`, sans `RealisateurDao`) :

```kotlin
class GestionFilmsApplication : Application() {
    val database by lazy { FilmDatabase.getInstance(this) }
    val omdbApiService by lazy { RetrofitInstance.api }
    val repository by lazy {
        RoomFilmRepository(
            database.filmDao(),
            omdbApiService
        )
    }
}
```
*Source : diapo 022*

**B10. UiState** (`MediaUiState`) :

```kotlin
data class MediaUiState(
    // ...

    // Nouveaux attributs pour la recherche
    val rechercheOmdb: String = "",
    val isSearching: Boolean = false
)
```
*(source : demo_retrofit.md §10)* — champs existants : `films`, `filmSelectionne`, `isLoading`, `erreur`.

UiState générique pour un écran alimenté par l'API (style `MediaDetailsUiState`) :

```kotlin
data class RechercheFilmUiState(
    val recherche: String = "",
    val film: Film? = null,
    val isLoading: Boolean = false,
    val erreur: String? = null
)
// (ajout : liaison selon le style du prof)
```

**B11. ViewModel** — version démo (`MediaViewModel`, flux combinés) :

```kotlin
class MediaViewModel(private val repository: IFilmRepository) : ViewModel() {
    // ...
    private val _rechercheOmdb = MutableStateFlow("")
    private val _isSearching = MutableStateFlow(false)
    private val _rechercheState = combine(_rechercheOmdb, _isSearching) { query, isSearching ->
        query to isSearching
    }

    // On combine le Flow de Room avec nos états locaux de tri et de sélection
    val uiState: StateFlow<MediaUiState> = combine(
        repository.observerFilms().catch { e ->
            _errorMessage.value = e.message
            emit(emptyList())
        },
        _triOption,
        _filmSelectionne,
        _errorMessage,
        _rechercheState
    ) { films, tri, selectionne, error, (query, isSearching) ->

        val filmsTries = when (tri) {
            TriOption.TITRE -> films.sortedBy { it.titre }
            TriOption.NOTE -> films.sortedByDescending { it.note }
            TriOption.AUCUN -> films
        }

        MediaUiState(
            films = filmsTries,
            filmSelectionne = selectionne,
            isLoading = false,
            erreur = error,
            rechercheOmdb = query,
            isSearching = isSearching
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MediaUiState(isLoading = true)
    )

    // ...

    fun onRechercheOmdbChange(nouvelleQuery: String) {
        _rechercheOmdb.value = nouvelleQuery
        // Optionnel : Réinitialiser le message d'erreur quand l'utilisateur retape
        _errorMessage.value = null
    }

    fun importerFilm() {
        val query = _rechercheOmdb.value.trim()
        if (query.isEmpty()) return

        viewModelScope.launch {
            _isSearching.value = true
            _errorMessage.value = null

            // Récupération de la clé du fichier local.properties
            val result = repository.importerFilmDepuisApi(query, BuildConfig.OMDBAPI_KEY)

            result.onSuccess {
                // Réinitialiser la barre de recherche en cas de succès
                _rechercheOmdb.value = ""
            }.onFailure { exception ->
                _errorMessage.value = /*exception.message ?:*/ "Erreur lors de l'importation."
            }

            _isSearching.value = false
        }
    }

    fun effacerErreur() {
        _errorMessage.value = null
    }
}
```
*(source : demo_retrofit.md §10 — la démo écrit « Dans `MediaUiState` » mais il s'agit de `MediaViewModel`)*
Import : `cstjean.mobile2.demofilms.BuildConfig` `// (ajout)`.

Version de la diapo (`importerFilm` seulement, clé **en dur**) :

```kotlin
fun importerFilm() {
    val query = _rechercheQuery.value.trim()
    if (query.isEmpty()) return

    viewModelScope.launch {
        _isSearching.value = true
        _errorMessage.value = null

        val result = repository.importerFilmDepuisApi(
            query,
            "LaCléApi"
        )

        result.onSuccess {
            // Réinitialiser la barre de recherche en cas de succès
            _rechercheQuery.value = ""
        }.onFailure { exception ->
            _errorMessage.value = "Erreur lors de l'importation."
        }

        _isSearching.value = false
    }
}
```
*Source : diapo 024* — ⚠ la diapo précise : « La clé api ne devrait jamais être visible directement dans le code comme dans cet exemple » ⇒ dans la démo, `"LaCléApi"` est remplacé par `BuildConfig.OMDBAPI_KEY` et `_rechercheQuery` s'appelle `_rechercheOmdb`.

Version générique (style `MediaDetailsViewModel` : `_uiState` + `update` + `try/catch` / `Result`) :

```kotlin
class RechercheFilmViewModel(
    private val repository: IFilmRepository = FakeFilmRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(RechercheFilmUiState())
    val uiState = _uiState.asStateFlow()

    fun modifierRecherche(recherche: String) {
        _uiState.update { it.copy(recherche = recherche, erreur = null) }
    }

    fun chercherFilm() {
        val recherche = _uiState.value.recherche.trim()
        if (recherche.isEmpty()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, erreur = null) }

            val result = repository.chercherFilmEnLigne(recherche, BuildConfig.OMDBAPI_KEY)

            result.onSuccess { film ->
                _uiState.update { it.copy(film = film, isLoading = false) }
            }.onFailure { exception ->
                _uiState.update { it.copy(isLoading = false, erreur = exception.message) }
            }
        }
    }
}
// (ajout : liaison selon le style du prof)
```
> Si la méthode du repository **lance** des exceptions au lieu de retourner `Result`, utiliser le `try { ... } catch (e: Exception) { _uiState.update { it.copy(isLoading = false, erreur = e.message) } }` du `MediaDetailsViewModel` (cours 06).

**B12. Écran** — composable de la barre :

```kotlin
// Composable dédié à la barre d'importation OMDb
@Composable
private fun BarreImportationApi(
    query: String,
    isSearching: Boolean,
    onQueryChange: (String) -> Unit,
    onImporterClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        label = { Text("Importer un film (ex: Inception)") },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = {
            if (isSearching) {
                CircularProgressIndicator(
                    modifier = Modifier
                        .size(24.dp)
                        .padding(end = 4.dp),
                    strokeWidth = 2.dp
                )
            } else if (query.isNotBlank()) {
                IconButton(onClick = onImporterClick) {
                    Icon(
                        imageVector = Icons.Default.Add, // Ou une icône de téléchargement/import
                        contentDescription = "Importer le film"
                    )
                }
            }
        },
        singleLine = true,
        modifier = modifier.fillMaxWidth()
    )
}
```
*(source : demo_retrofit.md §11)*

`MediaContent` (stateless, `when` isLoading / erreur / else) :

```kotlin
@Composable
private fun MediaContent(
    uiState: MediaUiState,
    modifier: Modifier = Modifier,
    // 2 nouveaux événements ici.
    onQueryChange: (String) -> Unit,
    onImporterClick: () -> Unit,
    onDetailsClick: (Film) -> Unit
) {
    Column(modifier = modifier.fillMaxSize()) {

        // La barre d'importation reste toujours accessible en haut
        BarreImportationApi(
            query = uiState.rechercheOmdb,
            isSearching = uiState.isSearching,
            onQueryChange = onQueryChange,
            onImporterClick = onImporterClick,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        // Gestion explicite des états de contenu / chargement / erreur
        when {
            uiState.isLoading -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator()
                }
            }

            uiState.erreur != null -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Erreur : ${uiState.erreur}",
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            else -> {
                MediaList(uiState.films, Modifier, onDetailsClick)
            }
        }
    }
}
```
*(source : demo_retrofit.md §11)*

`MediaScreen` (stateful) — passage des événements :

```kotlin
    ) { innerPadding ->
        MediaContent(
            uiState = uiState,
            modifier = modifier.padding(innerPadding),
            // Deux nouveaux événements du ViewModel
            onQueryChange = { viewModel.onRechercheOmdbChange(it) },
            onImporterClick = { viewModel.importerFilm() },
            onDetailsClick = { film ->
                viewModel.selectionnerFilm(film)
                onDetailsClick(film)
            }
        )
    }
```
*(source : demo_retrofit.md §11, extrait ; `val uiState by viewModel.uiState.collectAsStateWithLifecycle()` en haut de `MediaScreen`)*

**B13. Branchement ViewModel ↔ repository** (NavHost, `viewModelFactory`) — rien de nouveau si le ViewModel existe déjà ; pour un **nouvel écran** :

```kotlin
val context = LocalContext.current
val app = context.applicationContext as DemoFilmsApplication
val repository = app.repository
...
composable<FilmsRoute> {
    MediaScreen(
        viewModel = viewModel(
            factory = viewModelFactory {
                //Création du ViewModel en passant le repository au constructeur
                initializer { MediaViewModel(repository) }
            }),
        ...
    )
}
```
*(source : DemoFilms, ui/DemoFilmsApp.kt — extrait)* — pour un nouvel écran : `initializer { RechercheFilmViewModel(repository) }` `// (ajout)`.

#### Checklist B
- ☐ toml : version `retrofit = "3.0.0"` + 2 librairies ; `build.gradle.kts` : 2 `implementation` ; **Sync**
- ☐ Plugin `kotlin.serialization` + `kotlinx-serialization-json` présents
- ☐ (si clé) `local.properties` + `Properties()` + `buildConfigField` + `buildConfig = true` ; compiler
- ☐ `<uses-permission android:name="android.permission.INTERNET" />`
- ☐ `network/` : DTO `@Serializable` + `@SerialName` exacts, champs optionnels `? = null`
- ☐ Mapper DTO → entité/modèle
- ☐ Interface `@GET`/`@Query`/`@Path`, fonctions `suspend`
- ☐ `object RetrofitInstance` : `BASE_URL` finissant par `/`, `Json { ignoreUnknownKeys = true }`, `by lazy`
- ☐ `IFilmRepository` + `RoomFilmRepository` (service au constructeur, `try/catch` IOException/HttpException/Exception → `Result`) + `FakeFilmRepository` (TODO)
- ☐ Application : `val omdbApiService by lazy { RetrofitInstance.api }` passé au repository
- ☐ UiState : champs saisie + `isSearching`/`isLoading` + `erreur`
- ☐ ViewModel : `viewModelScope.launch`, `onSuccess`/`onFailure` (ou try/catch), remet le chargement à `false`
- ☐ Écran : `when { isLoading / erreur != null / else }`, événements passés par lambdas
- ☐ Tester avec Internet **et** en mode avion (message d'erreur)

#### Erreurs courantes (symptôme → cause)
| Symptôme | Cause probable |
|---|---|
| `Unresolved reference: asConverterFactory` | Dépendance `converter-kotlinx-serialization` absente / Gradle non synchronisé / import manquant |
| `Serializer for class 'XxxDto' is not found` | `@Serializable` manquant ou plugin `kotlin.serialization` absent |
| `Unresolved reference: BuildConfig` | `buildConfig = true` manquant ou projet pas recompilé |
| `baseUrl must end in /` | `BASE_URL` sans `/` final |
| Exception « Unknown key » / `JsonDecodingException` | `ignoreUnknownKeys = true` absent, ou champ obligatoire absent du JSON (mettre `? = null`) |
| Toujours « Veuillez vérifier votre connexion Internet. » | Permission INTERNET manquante ou émulateur sans réseau |
| « Erreur du serveur d'API : 401 » | Clé d'API invalide / vide (`local.properties`) |
| Ne compile pas : `RoomFilmRepository` | Paramètre ajouté au constructeur mais pas dans l'Application, ou méthode non implémentée dans `FakeFilmRepository` |
| `combine` ne compile pas | Plus de 5 flux → regrouper (Pair) |
| Crash Room au lancement après modif d'entité | `version` non incrémentée / migration manquante |
