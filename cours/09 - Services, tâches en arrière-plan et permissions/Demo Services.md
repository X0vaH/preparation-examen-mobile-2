# Démonstration progressive — Application FilmsPro
## Cours 9 : Services, tâches en arrière-plan et permissions

**Objectif pédagogique :** Faire évoluer l'application *DemoFilms* pour gérer l'exécution hors interface utilisateur, l'exportation de données avec progression visible, ainsi que la synchronisation réseau automatique sous contraintes système, tout en gérant les permissions dynamiques sur Android 13+.

À la fin de cette démonstration, votre application sera en mesure d'exporter sa base de données vers un fichier CSV/JSON au premier plan avec notification et de resynchroniser automatiquement son catalogue avec l'API OMDb via WorkManager.

---

# 1. Ajouter les librairies nécessaires (Version Catalog)

Dans `gradle/libs.versions.toml` :
```toml
[versions]
# ... vos autres versions
workManager = "2.12.0"

[libraries]
# ... vos autres librairies
androidx-work-runtime-ktx = { group = "androidx.work", name = "work-runtime-ktx", version.ref = "workManager" }
```

Dans `build.gradle.kts` (Module :app) :
```kotlin
dependencies {
    // ...
    implementation(libs.androidx.work.runtime.ktx)
}
```
*Synchroniser Gradle.*

---

# 2. Configurer les permissions et déclarer le Service dans le Manifest

Dans `AndroidManifest.xml`, nous devons déclarer la permission d'affichage des notifications (`POST_NOTIFICATIONS` sous Android 13+), les permissions de service de premier plan et déclarer notre service d'exportation avec son type `dataSync`.

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:tools="http://schemas.android.com/tools">

    <!-- Permissions normales -->
    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE_DATA_SYNC" />

    <!-- Permission dangereuse / sensible (Android 13 / API 33+) -->
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />

    <application>

        ...

        <!-- Déclaration du Foreground Service d'exportation -->
        <service
            android:name=".service.ExportFilmsService"
            android:enabled="true"
            android:exported="false"
            android:foregroundServiceType="dataSync"
            tools:ignore="ForegroundServicePermission" />

    </application>
</manifest>
```

---

# 3. Préparer le Repository pour l'exportation et l'upsert

Afin d'éviter la création de doublons lors de la resynchronisation et permettre l'exportation ponctuelle de tous les films, ajustons notre DAO et nos Repositories.

### Dans `FilmDao.kt` :
```kotlin
@Dao
interface FilmDao {
    // ...

    @Transaction
    @Query("SELECT * FROM films")
    fun obtenirTousLesFilmsAvecRealisateurPourExportEtSync(): List<FilmAvecRealisateur>

    @Query("SELECT * FROM films WHERE LOWER(titre) = LOWER(:titre) LIMIT 1")
    suspend fun getFilmParTitre(titre: String): FilmEntity?

    @Update
    suspend fun mettreAJourFilm(film: FilmEntity)
}
```

### Dans `IFilmRepository.kt` :
```kotlin
interface IFilmRepository {
    // ...

    suspend fun obtenirTousLesFilmsPourExport(): List<Film>
    suspend fun rafraichirFilmDepuisOmdb(titre: String): Result<Unit>
    suspend fun rafraichirToutLeCatalogue(): Result<Int>
}
```

### Dans `RoomFilmRepository.kt` : Il faudra modifier notre sauvegarderFilmAvecRealisateur pour éviter les doublons en plus d'ajouter les trois nouvelles méthodes.
```kotlin
class RoomFilmRepository(
    private val filmDao: FilmDao,
    private val realisateurDao: RealisateurDao,
    private val apiService: OmdbApiService
) : IFilmRepository {

    // ...

    override suspend fun sauvegarderFilmAvecRealisateur(
        titre: String,
        annee: Int,
        note: Double,
        nomRealisateur: String
    ) {
        val nomRealisateur = nomRealisateur.trim()

        // 1. Gestion du réalisateur (existant ou nouveau)
        val realisateurId: Long? = if (nomRealisateur.isNotEmpty()) {
            val existant = realisateurDao.getRealisateurParNom(nomRealisateur)
            existant?.realisateurId ?: realisateurDao.insererRealisateur(RealisateurEntity(nom = nomRealisateur))
        } else {
            null
        }

        // 2. Vérification de l'existence du film
        val filmExistant = filmDao.getFilmParTitre(titre)

        if (filmExistant != null) {
            // LE FILM EXISTE : On met à jour ses propriétés en conservant son id
            val filmMisAJour = filmExistant.copy(
                titre = titre,
                annee = annee,
                note = note,
                realisateurId = realisateurId ?: filmExistant.realisateurId
            )
            filmDao.mettreAJourFilm(filmMisAJour)
        } else {
            // LE FILM N'EXISTE PAS : On fait une nouvelle insertion
            val nouveauFilm = FilmEntity(
                titre = titre,
                annee = annee,
                note = note,
                realisateurId = realisateurId
            )
            filmDao.insererFilm(nouveauFilm)
        }
    }

    // ...

    override suspend fun obtenirTousLesFilmsPourExport(): List<Film> {
        return filmDao.obtenirTousLesFilmsAvecRealisateurPourExportEtSync().map { it.toModel() }
    }

    override suspend fun rafraichirFilmDepuisOmdb(titre: String): Result<Unit> {
        return importerFilmDepuisApi(titre, BuildConfig.OMDBAPI_KEY)
    }

    override suspend fun rafraichirToutLeCatalogue(): Result<Int> {
        return try {
            // 1. Récupérer tous les films actuels
            val filmsLocaux = filmDao.obtenirTousLesFilmsAvecRealisateurPourExportEtSync()
            var compteurSucces = 0

            // 2. Parcourir chaque film et interroger l'API avec son titre
            for (item in filmsLocaux) {
                val titre = item.film.titre
                val resultat = rafraichirFilmDepuisOmdb(titre)

                if (resultat.isSuccess) {
                    compteurSucces++
                }
            }

            Result.success(compteurSucces)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
```

Pour le `FakeFilmRepository`, vous pouvez implémenter les méthodes avec les instructions `TODO("Not yet implemented")`.
---

# 4. Implémenter le `Foreground Service` pour l'exportation

Créer la classe `service/ExportFilmsService.kt`. Le service s'exécutera au premier plan avec une notification contenant une barre de progression, puis générera un fichier CSV/JSON dans le dossier *Downloads* de l'appareil.

```kotlin
package cstjean.mobile2.demofilms.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Environment
import android.os.IBinder
import androidx.core.app.NotificationCompat
import cstjean.mobile2.demofilms.DemoFilmsApplication
import cstjean.mobile2.demofilms.R
import cstjean.mobile2.demofilms.data.Film
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class ExportFilmsService : Service() {
    // Portée de coroutine liée à la durée de vie du service
    private val serviceScope = CoroutineScope(Dispatchers.IO /*+ SupervisorJob()*/)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        creerCanalNotification()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val format = intent?.getStringExtra("EXTRA_FORMAT") ?: "CSV"

        // 1. Démarrer immédiatement au premier plan
        val notificationInitiale = construireNotification("Préparation de l'exportation...", 0)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notificationInitiale, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(NOTIFICATION_ID, notificationInitiale)
        }

        // 2. Traitement d'exportation
        serviceScope.launch {
            try {
                val app = applicationContext as DemoFilmsApplication
                val repository = app.repository

                mettreAJourNotification("Lecture des films dans la base de données...", 20)
                val films = repository.obtenirTousLesFilmsPourExport()

                mettreAJourNotification("Génération du fichier ($format)...", 60)
                val cheminFichier = genererEtSauvegarderFichier(films, format)

                mettreAJourNotification("Exportation terminée : ${cheminFichier.name}", 100)
            } catch (e: Exception) {
                e.printStackTrace()
                mettreAJourNotification("Échec de l'exportation", 0)
            } finally {
                // Arrêt du service une fois le travail terminé
                stopSelf()
            }
        }

        return START_NOT_STICKY
    }

    private suspend fun genererEtSauvegarderFichier(films: List<Film>, format: String): File = withContext(Dispatchers.IO) {
        // Sélection du dossier cible (ex: Dossier Downloads public ou dossier propre à l'application)
        val dossierTelechargements = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        if (!dossierTelechargements.exists()) {
            dossierTelechargements.mkdirs()
        }

        val nomFichier = "export_films_${System.currentTimeMillis()}.${format.lowercase()}"
        val fichierCible = File(dossierTelechargements, nomFichier)

        val contenuTextuel = if (format.equals("JSON", ignoreCase = true)) {
            // Format JSON simple
            StringBuilder().apply {
                append("[\n")
                films.forEachIndexed { index, film ->
                    append("  {\n")
                    append("    \"titre\": \"${film.titre}\",\n")
                    append("    \"annee\": ${film.annee},\n")
                    append("    \"note\": ${film.note},\n")
                    append("    \"realisateur\": \"${film.nomRealisateur ?: "Inconnu"}\"\n")
                    append("  }${if (index < films.size - 1) "," else ""}\n")
                }
                append("]")
            }.toString()
        } else {
            // Format CSV par défaut
            StringBuilder().apply {
                append("Titre;Annee;Note;Realisateur\n")
                films.forEach { film ->
                    append("\"${film.titre}\";${film.annee};${film.note};\"${film.nomRealisateur ?: ""}\"\n")
                }
            }.toString()
        }

        // Écriture réelle sur disque
        FileOutputStream(fichierCible).use { outputStream ->
            outputStream.write(contenuTextuel.toByteArray(Charsets.UTF_8))
        }

        return@withContext fichierCible
    }

    private fun creerCanalNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val canal = NotificationChannel(
                CHANNEL_ID,
                "Exportation de données",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Progression de l'exportation du catalogue de films"
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(canal)
        }
    }

    private fun construireNotification(texte: String, progres: Int): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("FilmsPro — Exportation")
            .setContentText(texte)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setProgress(100, progres, progres == 0)
            .setOngoing(progres < 100)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun mettreAJourNotification(texte: String, progres: Int) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, construireNotification(texte, progres))
    }

    companion object {
        const val CHANNEL_ID = "export_films_channel"
        const val NOTIFICATION_ID = 1001
    }
}
```

---

# 5. Créer le Worker pour la synchronisation automatique (`WorkManager`)

Créer la classe `worker/SyncCatalogueWorker.kt`. Ce Worker s'exécutera sous contraintes (connexion Internet active) pour resynchroniser les titres de la base locale avec OMDb.

```kotlin
package cstjean.mobile2.demofilms.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import cstjean.mobile2.demofilms.DemoFilmsApplication
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class SyncCatalogueWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        Log.d(TAG, "Début de la synchronisation automatique du catalogue OMDb...")

        return@withContext try {
            val app = applicationContext as DemoFilmsApplication
            val repository = app.repository

            // Lancement de la vraie mise à jour à partir des titres de la BD
            val resultat = repository.rafraichirToutLeCatalogue()

            resultat.fold(
                onSuccess = { nbFilms ->
                    Log.d(TAG, "Synchronisation réussie pour $nbFilms film(s).")
                    Result.success()
                },
                onFailure = { exception ->
                    Log.e(TAG, "Erreur lors de la synchronisation", exception)
                    // Si la tentative échoue (ex: perte temporaire de réseau), on retente
                    if (runAttemptCount < 3) {
                        Result.retry()
                    } else {
                        Result.failure()
                    }
                }
            )
        } catch (e: Exception) {
            Log.e(TAG, "Exception inattendue dans le Worker", e)
            Result.failure()
        }
    }

    companion object {
        private const val TAG = "SyncCatalogueWorker"
    }
}
```

---

# 6. Créer le Composable de gestion des tâches et permissions

Créer le fichier `ui/components/ComposablesArrierePlan.kt`. Il fournit l'interface utilisateur pour déclencher le service avec la demande de permission dynamique (`POST_NOTIFICATIONS`) et pour programmer la tâche `WorkManager`.

```kotlin
package cstjean.mobile2.demofilms.ui.components

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.work.*
import cstjean.mobile2.demofilms.service.ExportFilmsService
import cstjean.mobile2.demofilms.worker.SyncCatalogueWorker
import java.util.concurrent.TimeUnit

@Composable
fun SectionArrierePlanEtPermissions(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    // Observation de l'état du Worker dans l'UI
    val workInfos by WorkManager.getInstance(context)
        .getWorkInfosForUniqueWorkFlow("SyncCatalogueUnique")
        .collectAsState(initial = emptyList())

    val infoTravailActuel = workInfos.firstOrNull()

    // Configuration du Launcher pour la permission dangereuse POST_NOTIFICATIONS (Android 13+)
    val launcherPermissionNotification = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { estAccorde ->
        if (estAccorde) {
            demarrerServiceExportation(context)
        } else {
            Toast.makeText(
                context,
                "Permission refusée : L'exportation s'exécutera sans notification visuelle.",
                Toast.LENGTH_LONG
            ).show()
            demarrerServiceExportation(context)
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Tâches d'arrière-plan & Services",
                style = MaterialTheme.typography.titleMedium
            )

            // Button 1 : Lancement du Foreground Service
            Button(
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        launcherPermissionNotification.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        demarrerServiceExportation(context)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Exporter le catalogue (Foreground Service)")
            }

            Divider()

            // Button 2 : Planification du WorkManager sous contraintes
            OutlinedButton(
                onClick = {
                    val contraintes = Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .setRequiresBatteryNotLow(true)
                        .build()

                    val requeteTravail = PeriodicWorkRequestBuilder<SyncCatalogueWorker>(
                        15, TimeUnit.MINUTES
                    )
                        .setConstraints(contraintes)
                        .build()

                    WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                        "SyncCatalogueUnique",
                        ExistingPeriodicWorkPolicy.KEEP,
                        requeteTravail
                    )

                    Toast.makeText(context, "Tâche WorkManager programmée !", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Programmer Sync Auto (WorkManager)")
            }

            // Indication visuelle du statut du Worker
            infoTravailActuel?.let { info ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Statut WorkManager :", style = MaterialTheme.typography.bodySmall)
                    Badge {
                        Text(info.state.name)
                    }
                }
            }
        }
    }
}

private fun demarrerServiceExportation(context: Context) {
    val intent = Intent(context, ExportFilmsService::class.java).apply {
        putExtra("EXTRA_FORMAT", "JSON")
    }
    ContextCompat.startForegroundService(context, intent)
}
```

---

# 7. Intégration de la section d'arrière-plan dans `MediaScreen`

Intégrons la `SectionArrierePlanEtPermissions` directement dans `MediaContent` pour la rendre accessible aux étudiants lors des tests de démonstration.

```kotlin
@Composable
private fun MediaContent(
    uiState: MediaUiState,
    modifier: Modifier = Modifier,
    onQueryChange: (String) -> Unit,
    onImporterClick: () -> Unit,
    onDetailsClick: (Film) -> Unit
) {
    Column(modifier = modifier.fillMaxSize()) {

        // Barre d'importation OMDb
        BarreImportationApi(
            query = uiState.rechercheOmdb,
            isSearching = uiState.isSearching,
            onQueryChange = onQueryChange,
            onImporterClick = onImporterClick,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        // Nouvelle section d'arrière-plan (Services, WorkManager et Permissions)
        SectionArrierePlanEtPermissions(
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        // Contenu principal / Liste des films
        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            uiState.erreur != null -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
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