# 09 - Services, tâches en arrière-plan et permissions

**Sommaire**

- Partie 1 — Théorie
  1. Pourquoi sortir du cycle de vie Activity / ViewModel
  2. Permissions : types, déclaration, demande à l'exécution, bonnes pratiques
  3. Services Android : définition, trois types, différences, historique des restrictions
  4. Service en avant-plan (foreground) : manifeste, classe `Service`, canal + notification, `onStartCommand` et `START_*`, lancement depuis l'UI
  5. WorkManager : dépendance, `CoroutineWorker`, `Result`, contraintes, tâches différées, tâches périodiques, cycle de vie d'une tâche, suivi dans Compose
  6. Tableau résumé (coroutine vs service vs WorkManager)
  7. Ce qui n'est PAS dans les sources
  8. Questions d'examen possibles
- Partie 2 — Pratique (recettes pour un projet squelette)
  - R1 Dépendances → R2 Manifeste → R3 Repository → R4 Service → R5 Worker → R6 Composable (permission + démarrage) → R7 Intégration à l'écran → R8 Variantes des diapos (vérification préalable, tâche ponctuelle, Worker booléen) → Checklist + erreurs courantes

> Sources : diapos du prof (`_texte_pdf/09-Services, tâches en arrière-plan et permissions.txt`), **code des diapos transcrit depuis les images** (`_images_pdf/09/`, diapos 006 à 033) et démo pas-à-pas (`cours/09 - .../Demo Services.md`). Le code des diapos est parfois une version **simplifiée** de celui de la démo ; les divergences sont signalées par ⚠. Pour un projet complet, **la démo fait foi** ; pour une question de théorie sur « le code de la diapo », se référer aux blocs *Source : diapo NNN*.

---

## Partie 1 — Théorie

### 1. Introduction : pourquoi des services / tâches de fond ?

- Jusqu'ici, toutes nos tâches avaient une portée liée au **cycle de vie de l'Activity ou du ViewModel** (ex. `viewModelScope.launch { }`).
- Il faut parfois **élargir le contexte d'exécution** pour qu'une tâche soit **indépendante** de ces cycles de vie.
- Exemples des diapos :
  - lancer une **synchronisation des données périodiquement** ;
  - effectuer une **tâche plus lourde** comme une **exportation de données**.
- Il faut alors des mécanismes pour exécuter une tâche **en arrière-plan ou en avant-plan**, et **utiliser les permissions adéquatement**.

*Source : diapos, « Introduction ».*

---

### 2. Permissions

#### 2.1 Les deux types de permissions (selon les diapos)

| | Permission **normale** | Permission **dangereuse** |
|---|---|---|
| Risque | Faible | Accès possible à des **données personnelles**, ou peut affecter les données d'autres apps ou le **matériel** de l'appareil |
| Déclaration dans le Manifest | **Oui** | **Oui** |
| Demande à l'utilisateur à l'exécution | **Non** (déclarer suffit) | **Oui** (code supplémentaire) |
| Exemples (diapos) | Accès à Internet, Vibration, Accès à l'état du réseau | Localisation, Caméra, Accès aux contacts, **notifications depuis Android 13** |
| Exemples (démo) | `INTERNET`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC` | `POST_NOTIFICATIONS` (API 33+) |

- Rappel du cours précédent : la permission `INTERNET` (pour l'API) est **normale** → rien à demander.
- **Depuis Android 13**, envoyer une notification exige une permission **dangereuse** (`POST_NOTIFICATIONS`).
- Liste officielle : `https://developer.android.com/reference/android/Manifest.permission`.

> ⚠ Les diapos parlent de **deux** types seulement (normales / dangereuses). La notion de permissions « spéciales » n'est **pas** couverte dans les sources du cours.

*Source : diapos, « Permissions – Types de permission » ; démo, section 2 (commentaires du manifeste).*

#### 2.2 Déclarer une permission

- **Les deux types** doivent être déclarés dans le **Manifest** avec `<uses-permission android:name="..." />`.
- Pour une **dangereuse**, il faut **en plus** du code pour demander la permission à l'utilisateur.

```xml
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <!-- Permission normale : Accès réseau pour Retrofit -->
    <uses-permission android:name="android.permission.INTERNET" />
    <!-- Permission dangereuse : Notifications (Android 13 / API 33+) -->
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
    ...
</manifest>
```
*Source : diapo 006.*

#### 2.3 Demander une permission à l'utilisateur (Compose)

- `rememberLauncherForActivityResult` crée un **« launcher »** ; on lui donne :
  - un **contrat** : `ActivityResultContracts.RequestPermission()` ;
  - un **callback** qui reçoit la réponse de l'utilisateur (un `Boolean` : accordée ou non).
- `launcher.launch(permission)` ouvre la **boîte de dialogue du système**.
- Ce launcher ne sert **pas uniquement** aux permissions : il servira aussi à **prendre une photo, accéder à un fichier**, etc.
- Si la permission est **déjà accordée**, le callback est **appelé immédiatement** sans afficher le dialogue.

Exemple générique de la diapo :
```kotlin
@Composable
fun BoutonActiverNotifications() {
    val lanceur = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { accordee ->
        if (accordee) {
            // Permission accordée : on peut continuer
        } else {
            // Refusée : prévoir une alternative
        }
    }

    Button(onClick = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            lanceur.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }) {
        Text("Activer les notifications")
    }
}
```
*Source : diapo 007.*

Version appliquée à l'export (identique dans la diapo 023 et la démo) :
```kotlin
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
```
*Source : diapo 023 ; démo, section 6 (`ComposablesArrierePlan.kt`).*

#### 2.4 Vérifier si la permission est déjà accordée (meilleure pratique)

Même si le launcher gère le cas « déjà accordée », la **meilleure pratique** est de **vérifier avant** d'appeler le launcher :

- **évite des appels système superflus** ;
- **allège le code** : toujours passer par un callback pour effectuer une action alourdit inutilement le code.

```kotlin
val contexte = LocalContext.current

val dejaAccordee = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    ContextCompat.checkSelfPermission(
        contexte,
        Manifest.permission.POST_NOTIFICATIONS
    ) == PackageManager.PERMISSION_GRANTED
} else {
    true // Permission non requise avant Android 13
}
```
*Source : diapo 008.*

- `ContextCompat.checkSelfPermission(context, permission)` compare à `PackageManager.PERMISSION_GRANTED`.
- **Avant Android 13**, `POST_NOTIFICATIONS` n'existe pas comme permission à demander → considérée comme accordée (`true`).

> ⚠ La démo **ne fait pas** cette vérification (elle appelle directement `launch(...)` sur API 33+), mais **les diapos la font** (diapo 008 et bouton de la diapo 022, voir §4.5 et R8.1).

*Source : diapos, « Vérifier si une permission est accordée ».*

#### 2.5 Bonnes pratiques (à connaître par cœur)

1. Demander la permission **au moment où le besoin est clair** pour l'utilisateur — **éviter de tout demander au lancement** de l'app.
2. **Expliquer pourquoi avant de demander** (écran ou message explicatif).
3. Prévoir une **dégradation gracieuse** : l'app reste utilisable **sans** la permission.
4. **Ne pas redemander en boucle** : **après deux refus**, le système **cesse d'afficher** la boîte de dialogue.
5. Si **refus définitif** : **guider vers les paramètres** de l'application.
6. **Ne jamais prendre pour acquis** qu'une permission est accordée : Android **retire** les permissions non utilisées depuis un certain temps → le code doit gérer la **révocation** et **redemander**.

*Source : diapos, « Permissions – Bonnes pratiques ».*

> Exemple de dégradation gracieuse dans la démo : si `POST_NOTIFICATIONS` est refusée, l'export est **quand même lancé**, simplement **sans notification visible** (Toast d'avertissement).

---

### 3. Services Android

#### 3.1 Définition

- Un **service** est un **composant Android sans interface utilisateur**.
- Il est **déclaré dans le Manifest** et **démarré par le système**.
- ⚠ **Piège classique : un service n'est PAS un thread.** Son code s'exécute **sur le thread principal par défaut**. Il faut donc lancer le travail dans des **coroutines / threads du bon contexte** (`Dispatchers.IO` / `Dispatchers.Default`).

*Source : diapos, « Services Android ».*

#### 3.2 Les trois types de services

| Type | Description | Utilisé dans le cours ? |
|---|---|---|
| **Avant-plan** (foreground) | Priorité équivalente à un **écran actif** ; **notification permanente obligatoire** pendant qu'il s'exécute | **Oui** (export) |
| **Arrière-plan** (background) | **Totalement invisible** ; peut être **tué à tout moment** si le système manque de RAM | **Oui**, via **WorkManager** (sync) |
| **Lié** (bound) | Modèle **client-serveur** : d'autres composants (Activity, Fragment, autre service…) s'y **connectent (bind)** pour interagir, envoyer des requêtes, recevoir des résultats, voire faire de l'**IPC** (communication inter-processus) | **Non** — s'applique moins bien à MVVM + Compose |

Pour un service **non lié**, `onBind()` retourne **`null`**.

#### 3.3 Différences avant-plan / arrière-plan

| Critère | Service en **arrière-plan** | Service en **avant-plan** |
|---|---|---|
| Visibilité | Totalement invisible | Notification permanente obligatoire (depuis Android 13) |
| Priorité | Peut être tué à tout moment (manque de RAM) | Même priorité qu'un écran actif |
| Cas d'usage typiques | Synchronisation de données périodique | Lecture de musique (Spotify), GPS (Google Maps), exportation lourde de données |

*Source : diapos, « Types de service – Différences ».*

#### 3.4 Historique des restrictions (Google a resserré les règles)

| Version | Restriction |
|---|---|
| **Android 8 (Oreo)** | Une app en arrière-plan ne peut plus **démarrer librement des services en arrière-plan** |
| **Android 9 (Pie)** | Introduction d'une **permission** pour utiliser un service en avant-plan (`FOREGROUND_SERVICE`) |
| **Android 12 (Snow Cone)** | **Démarrer un service avant-plan depuis l'arrière-plan est interdit** (sauf exceptions) |
| **Android 13 (Tiramisu)** | Une **notification permanente** est nécessaire pour lancer un service en avant-plan (et `POST_NOTIFICATIONS` devient dangereuse) |
| **Android 14 (Upside Down Cake)** | Chaque service avant-plan doit **déclarer son type** (`mediaPlayback`, `location`, `camera`, `dataSync`…) **et la permission correspondante** |
| **Android 15 (Vanilla Ice Cream)** | Les services **`dataSync`** ont un **plafond de 6 h par période de 24 h** |

**Objectif : préserver la batterie et les ressources.**

*Source : diapos, « Services Android – Historique ».*

> Correspondances dans le code de la démo : API 33 = `Build.VERSION_CODES.TIRAMISU` (demande de `POST_NOTIFICATIONS`), API 34 = `Build.VERSION_CODES.UPSIDE_DOWN_CAKE` (passer `ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC` à `startForeground`), API 26 = `Build.VERSION_CODES.O` (canal de notification).

---

### 4. Service en avant-plan (foreground service)

#### 4.1 Manifest

Il faut ajouter :
- les **permissions requises** (`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC`, `POST_NOTIFICATIONS`) ;
- la **déclaration du service** (`<service ... />`) avec son `android:foregroundServiceType`.
- **`android:exported`** : indique si **une autre application peut lancer le service** (`false` dans la démo).

Exemple du cours : un bouton qui **exporte la liste des films**.

```xml
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    ...
    <!-- Permission dangereuse : Notifications (Android 13 / API 33+) -->
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
    <!-- Permissions pour Foreground Service (Android 9+ et Android 14+) -->
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE_DATA_SYNC" />
    ...
    <application>
        ...
        <!-- Déclaration du Foreground Service -->
        <service
            android:name=".service.ExportFilmsService"
            android:enabled="true"
            android:exported="false"
            android:foregroundServiceType="dataSync" />
    </application>
</manifest>
```
*Source : diapo 016.*

- `FOREGROUND_SERVICE` ↔ Android 9+ ; `FOREGROUND_SERVICE_DATA_SYNC` ↔ Android 14+ (commentaire de la diapo).
- ⚠ La diapo n'a **pas** `xmlns:tools` ni `tools:ignore="ForegroundServicePermission"` ; la démo les ajoute (R2).

#### 4.2 Créer le service

- La classe **hérite de `Service`**.
- `onBind` retourne **`null`** (pas un service lié — un « *Started Service* »).
- Une **portée de coroutine** liée à la durée de vie du service : `CoroutineScope(Dispatchers.IO)`.

```kotlin
class ExportFilmsService : Service() {

    // Portée de coroutine liée à la durée de vie du service
    private val serviceScope = CoroutineScope(Dispatchers.IO)

    override fun onBind(intent: Intent?): IBinder? = null // Service non lié (Started Service)

    override fun onCreate() {
        super.onCreate()
        creerCanalNotification()
    }
    ...
}
```
*Source : diapo 017.*

#### 4.3 Canal de notification + notification

- Il faut **créer un canal de notification** (`NotificationChannel`, à partir d'Android O) pour donner du **feedback** à l'utilisateur — **obligatoire** pour un service en avant-plan.
- Des fonctions servent à **construire** et **mettre à jour** la notification (pour la **progression**).
- (Les notifications seront revues plus tard dans la session.)

```kotlin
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
```
```kotlin
companion object {
    const val CHANNEL_ID = "export_films_channel"
    const val NOTIFICATION_ID = 1001
}
```
*Source : diapo 018.*

```kotlin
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
```
```kotlin
private fun mettreAJourNotification(texte: String, progres: Int) {
    val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    manager.notify(NOTIFICATION_ID, construireNotification(texte, progres))
}
```
*Source : diapo 019.* (Identique à la démo.)

#### 4.4 `onStartCommand` : lancer le service

Ordre logique (diapos) :
1. **D'abord lancer une notification** → `startForeground(NOTIFICATION_ID, notification[, type])`.
2. **Lancer ensuite le travail** dans la portée du service (`serviceScope.launch { ... }`).
3. **Arrêter le service une fois terminé** → `stopSelf()` (directement après le travail dans la diapo 021 ; dans un `finally` dans la démo).

Valeur de retour : indique **quoi faire si l'OS manque de mémoire et doit arrêter le service** :

| Constante | Comportement | Cas d'usage (diapos) |
|---|---|---|
| `START_NOT_STICKY` | Le système **ne recrée pas** automatiquement le service | Utilisé dans la démo (export ponctuel) |
| `START_STICKY` | Le système **recrée** le service si la mémoire le permet et **relance `onStartCommand()` avec un `Intent` null** | Lecteur de musique, app qui doit rester en vie et prête |
| `START_REDELIVER_INTENT` | Le système recrée le service et **redélivre exactement le même `Intent`** avec les données d'origine | Téléchargement de fichier critique qui doit reprendre là où il s'est arrêté |

```kotlin
override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    // 1. Démarrer immédiatement au premier plan
    val notificationInitiale = construireNotification("Préparation de l'exportation...", 0)

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        startForeground(NOTIFICATION_ID, notificationInitiale, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
    } else {
        startForeground(NOTIFICATION_ID, notificationInitiale)
    }

    // 2. Lancer le travail en arrière-plan
    serviceScope.launch {
        exporterFilmsVersFichierLocal()
        // 3. OBLIGATOIRE : Arrêter le service une fois terminé !
        stopSelf()
    }

    return START_NOT_STICKY
}
```
*Source : diapo 021.*

> ⚠ Différences diapo / démo : la diapo appelle une seule fonction `exporterFilmsVersFichierLocal()` (non montrée) et `stopSelf()` directement après, **sans** `try/catch/finally`, **sans** lecture de l'extra `EXTRA_FORMAT` et **sans** mise à jour de la progression (omise volontairement « pour simplifier », diapo 021). La démo (R4) ajoute tout cela, avec `stopSelf()` dans le `finally`. La propriété s'appelle bien `serviceScope` dans le code de la diapo comme dans la démo (le texte de la diapo dit « portée ServiceScope »).

#### 4.5 Lancer le service depuis l'interface

- Appliquer les règles de permissions : **vérifier** si l'utilisateur a déjà les droits → lancer le service ; **sinon** utiliser le **launcher** pour demander la permission.
- Si l'utilisateur **refuse**, le service **peut quand même être lancé** : le service **doit obligatoirement appeler `startForeground()` avec une notification**, mais en cas de refus le service **n'est pas bloqué** — **seule la notification est absente**.
- On lance le service avec un **`Intent`** ; on passe des paramètres avec des **extras** (`putExtra("EXTRA_FORMAT", "JSON")`, lu par `intent?.getStringExtra("EXTRA_FORMAT")`).
- Démarrage : `ContextCompat.startForegroundService(context, intent)`.

Bouton avec vérification préalable de la permission :
```kotlin
Button(
    onClick = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // 1. Vérifier si la permission est déjà accordée
            val estAccorde = ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED

            if (estAccorde) {
                demarrerServiceExportation(context)
            } else {
                launcherPermissionNotification.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            // Android 12 et inférieur : pas besoin de permission pour les notifications
            demarrerServiceExportation(context)
        }
    }
) {
    Text("Exporter le catalogue (Foreground Service)")
}
```
*Source : diapo 022.*

Fonction de démarrage (Intent + extra) :
```kotlin
private fun demarrerServiceExportation(context: android.content.Context) {
    val intent = Intent(context, ExportFilmsService::class.java).apply {
        putExtra("EXTRA_FORMAT", "JSON")
    }

    ContextCompat.startForegroundService(context, intent)
}
```
*Source : diapo 023.* Le launcher `launcherPermissionNotification` de la même diapo est celui du §2.3 (refus → Toast puis démarrage quand même).

#### 4.6 Cycle de vie du service (tel qu'utilisé dans le cours)

`startForegroundService(intent)` → **`onCreate()`** (création du canal) → **`onStartCommand(intent, flags, startId)`** (startForeground + travail) → **`stopSelf()`** (fin) ; **`onBind()`** → `null`.

> Les diapos (images comprises) ne présentent pas de schéma complet du cycle de vie (`onDestroy`, etc.). Ce qui précède est uniquement ce que les diapos 017-021 et la démo utilisent.

---

### 5. WorkManager (tâches en arrière-plan)

#### 5.1 Pourquoi WorkManager

- Pour une tâche **différée ou récurrente** en arrière-plan, **même lorsque l'app est fermée**.
- **Solution officielle** d'Android pour ce type de tâche.
- **Garantie d'exécution** : si le téléphone s'éteint, manque de batterie ou redémarre, WorkManager **reprend la tâche dès que les conditions sont réunies**.
- **Respect de la batterie** : il **regroupe les exécutions** pour éviter de réveiller inutilement le processeur.
- Pour des tâches qui **n'ont pas besoin d'une exécution à la seconde près**, mais qui **doivent absolument être faites tôt ou tard**.
- Dépendance : **`work-runtime-ktx`** dans `build.gradle` (app).

`libs.versions.toml` :
```toml
[versions]
...
workManager = "2.9.0"

[libraries]
...
androidx-work-runtime-ktx = { group = "androidx.work", name = "work-runtime-ktx", version.ref = "workManager" }
```
`build.gradle.kts` (app) :
```kotlin
dependencies {
    // ...
    implementation(libs.androidx.work.runtime.ktx)
    // ...
}
```
*Source : diapo 026.*

> ⚠ Version : la diapo indique `workManager = "2.9.0"`, la démo `"2.12.0"` (R1). Le reste est identique.

#### 5.2 Le Worker

```kotlin
class SyncCatalogueWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        // Récupération du Repository via la classe Application
        val app = applicationContext as DemoFilmsApplication
        val repository = app.repository

        try {
            // Re-synchroniser les films
            val reussi = repository.rafraichirTousLesFilmsDepuisOmdb()
            if (reussi) Result.success() else Result.retry()
        } catch (e: IOException) {
            Result.retry() // Problème réseau temporaire
        } catch (e: Exception) {
            Result.failure() // Erreur fatale
        }
    }
}
```
*Source : diapo 027.*

> ⚠ Différences diapo / démo : dans la diapo, le repository expose `rafraichirTousLesFilmsDepuisOmdb()` qui retourne un **booléen** (`true` → `success()`, `false` → `retry()`), une **`IOException`** (réseau) → `retry()` et toute autre `Exception` → `failure()`. La démo (R5) utilise `rafraichirToutLeCatalogue(): Result<Int>` + `fold(...)` + `runAttemptCount < 3`, et des `Log`. Les deux respectent la même logique : erreur temporaire → `retry`, erreur fatale → `failure`.


- Hérite de **`CoroutineWorker`** (constructeur `(appContext: Context, workerParams: WorkerParameters)`).
- Le code de fond va dans **`override suspend fun doWork(): Result`**.
- Attention au contexte d'exécution : **`Dispatchers.IO`** (`withContext(Dispatchers.IO) { ... }`).
- `doWork()` retourne un **`Result`** :

| Retour | Signification |
|---|---|
| `Result.success()` | Opération réussie |
| `Result.failure()` | Opération échouée (définitivement) |
| `Result.retry()` | Problème **temporaire** → relancer la tâche plus tard |

- `runAttemptCount` : nombre de tentatives déjà faites (la démo réessaie tant que `runAttemptCount < 3`).
- Récupérer un paramètre passé au worker : `inputData.getInt("ID_FILM", -1)` (diapos).

> ⚠ Piège : dans un `CoroutineWorker`, `Result` = `androidx.work.ListenableWorker.Result`, **pas** le `kotlin.Result` renvoyé par le repository (`Result<Int>`). La démo les distingue avec `resultat.fold(onSuccess = ..., onFailure = ...)`.

#### 5.3 Contraintes

Avantage de WorkManager : préciser le **moment idéal** pour exécuter la tâche.

| Contrainte | Signification |
|---|---|
| `NetworkType.CONNECTED` | Réseau disponible |
| `NetworkType.UNMETERED` | Réseau non limité (Wi-Fi) |
| `requiresCharging` | L'appareil doit être branché |
| `requiresBatteryNotLow` | Batterie pas trop basse |
| `requiresStorageNotLow` | Stockage pas trop bas |
| `requiresDeviceIdle` | L'appareil doit être inactif |

Autres contraintes : `https://developer.android.com/reference/android/app/job/JobInfo.Builder` (diapo 028).

```kotlin
val contraintes = Constraints.Builder()
    // Wi-Fi uniquement (ne pas consommer le forfait de données)
    .setRequiredNetworkType(NetworkType.UNMETERED)
    // Batterie à un niveau suffisant
    .setRequiresBatteryNotLow(true)
    // Appareil branché sur le secteur (optionnel)
    .setRequiresCharging(true)
    .build()
```
*Source : diapo 028.*

Dans la démo (moins stricte) : `Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).setRequiresBatteryNotLow(true).build()`.

#### 5.4 Tâches différées (ponctuelles)

- Lancée **une seule fois** dans un **délai prédéfini**.
- Le délai est une **fenêtre indicative / délai minimum** — **pas une heure précise**. Pour une heure précise → **`AlarmManager`**.
- Si les contraintes ne sont pas respectées au moment prévu → la tâche est **mise en attente**, puis exécutée **dès qu'elles sont respectées**.
- On peut **passer un paramètre** au worker, récupéré avec `inputData.getInt("ID_FILM", -1)`.

```kotlin
val requetePunctuelle = OneTimeWorkRequestBuilder<SyncCatalogueWorker>()
    .setConstraints(contraintes)
    .setInitialDelay(1, TimeUnit.HOURS) // Exécuter dans 1 heure
    // .setInputData(workDataOf("ID_FILM" to 42)) // Passage de paramètres
    .build()

WorkManager.getInstance(context).enqueue(requetePunctuelle)
```
*Source : diapo 029.* (Le nom de variable est bien `requetePunctuelle` sur la diapo. La démo ne contient pas de tâche ponctuelle.)

- `OneTimeWorkRequestBuilder<W>()` + `setInitialDelay(durée, unité)` + `enqueue(...)` (pas de nom unique ici).
- Le paramètre (en commentaire sur la diapo) se passe avec `setInputData(workDataOf("ID_FILM" to 42))` et se lit dans le worker avec `inputData.getInt("ID_FILM", -1)`.

#### 5.5 Tâches périodiques

- Exécutées **périodiquement** selon un intervalle prédéterminé : `PeriodicWorkRequestBuilder<SyncCatalogueWorker>(15, TimeUnit.MINUTES)`.
- **Tâche unique nommée** : `enqueueUniquePeriodicWork("SyncCatalogueUnique", ExistingPeriodicWorkPolicy.KEEP, requete)`. Si la tâche existe déjà : **la conserver (`KEEP`)** ou **la remplacer (`REPLACE`)**.
- ⚠ **Règle stricte : intervalle minimum = 15 minutes** (batterie). Un intervalle plus petit est **automatiquement réajusté à 15 minutes**.

```kotlin
val requetePeriodique = PeriodicWorkRequestBuilder<SyncCatalogueWorker>(
    24, TimeUnit.HOURS // Intervalle de répétition
)
    .setConstraints(contraintes)
    .build()

WorkManager.getInstance(context).enqueueUniquePeriodicWork(
    "SyncCatalogueUnique", // Nom unique identifiant la tâche
    ExistingPeriodicWorkPolicy.KEEP, // Si la tâche existe déjà, on la conserve
    requetePeriodique
)
```
*Source : diapo 030.* (La démo utilise `15, TimeUnit.MINUTES` et la variable `requeteTravail`.)

**Capture Logcat (diapo 031)** — exécution réelle d'une tâche périodique (app `cstjean.mobile2.gestionfilms`) :

| Heure (2026-10-16) | Tag | Message |
|---|---|---|
| 14:09:26 | `JobInfo` (W) | « Requested important-while-foreground flag… » |
| 14:09:26 → 14:09:28 | `SyncCatalogueWorker` (D) | « Début de la synchronisation en arrière-plan... » puis « Synchronisation terminée avec succès ! » |
| 14:09:28 | `WM-WorkerWrapper` (I) | « Worker result SUCCESS for Work [ id=… » |
| 14:24, 14:39, 14:54, 15:09, 15:24 | mêmes trois lignes | même séquence répétée |

→ On voit que la tâche se **réexécute toutes les ~15 minutes** (intervalle minimum), que chaque exécution dure ~2 s, et que WorkManager journalise le **résultat `SUCCESS`** de chaque exécution.

#### 5.6 Cycle de vie d'une tâche (`WorkInfo.State`)

| État | Signification |
|---|---|
| `ENQUEUED` | En attente que les contraintes soient remplies |
| `RUNNING` | En cours d'exécution dans le Worker |
| `SUCCEEDED` / `FAILED` | États **finaux** |
| `RETRY` | En attente d'une nouvelle tentative après un échec temporaire |
| `CANCELLED` | Annulée manuellement par le code |

- Après `SUCCEEDED` ou `FAILED`, le cycle de vie est **terminé**.
- **Seules les tâches périodiques repassent à `ENQUEUED`** après chaque exécution réussie.

> Note : dans la démo, l'état est affiché par `info.state.name`. La diapo liste `RETRY` comme état ; c'est repris tel quel.

#### 5.7 Suivre l'état dans Compose

- Utile dans un **tableau de bord**, ou pour afficher un **indicateur de chargement** pendant que le Worker travaille.
- WorkManager s'intègre à Compose grâce aux **`Flow`** :

```kotlin
val context = LocalContext.current

// Observation du Flow d'état fourni par WorkManager
val workInfos by WorkManager.getInstance(context)
    .getWorkInfosForUniqueWorkFlow("SyncCatalogueUnique")
    .collectAsState(initial = emptyList())

val travailActuel = workInfos.firstOrNull()

travailActuel?.let { info ->
    Row {
        Text(
            "Statut WorkManager :",
            style = MaterialTheme.typography.bodySmall
        )

        Badge {
            Text(info.state.name)
        }
    }
}
```
*Source : diapo 033.* (La démo nomme la variable `infoTravailActuel` et ajoute `verticalAlignment`/`horizontalArrangement` au `Row`.)

- `getWorkInfosForUniqueWorkFlow(nom)` retourne un `Flow<List<WorkInfo>>` → `collectAsState(initial = emptyList())`.
- `info.state.name` affiche l'état (`ENQUEUED`, `RUNNING`…).

---

### 6. Tableau résumé (diapo « En résumé »)

| Critère | Coroutine (`viewModelScope`) | Service en avant-plan (`Service`) | Service en arrière-plan (`WorkManager`) |
|---|---|---|---|
| Exécution | Immédiate | Immédiate | Différée / Périodique |
| Survit à la fermeture de l'UI ? | Non | **Oui** | **Oui** |
| Survit au redémarrage du téléphone ? | Non | Non | **Oui** |
| Notification visuelle requise ? | Non | **Oui (obligatoire)** | Non (optionnelle) |
| Cas typique dans DemoFilms | Recherche OMDb en direct | Export PDF / CSV / JSON du catalogue | Resynchronisation hebdomadaire |

*Source : diapos, « En résumé ».*

---

### 7. Ce qui n'est PAS dans les sources du cours

Pour ne pas inventer : les éléments suivants **ne sont pas couverts** par les diapos (texte **et** images de code, vérifiées) ni la démo de ce dossier :
- permissions « **spéciales** » ;
- `shouldShowRequestPermissionRationale` (les diapos disent seulement « expliquer pourquoi avant de demander » et « guider vers les paramètres » en cas de refus définitif, sans code) ;
- `Worker` (non-coroutine) : seule la classe **`CoroutineWorker`** est utilisée ;
- implémentation d'un service **lié** (`bindService`, `Binder`…) ;
- schéma complet du cycle de vie d'un service (`onDestroy`…) ;
- `AlarmManager` : seulement mentionné (heure précise).

---

### 8. Questions d'examen possibles

1. **Quelle est la différence entre une permission normale et une permission dangereuse ?**
   Normale : faible risque, il suffit de la déclarer dans le Manifest (ex. `INTERNET`). Dangereuse : accès à des données personnelles / matériel ; déclarée dans le Manifest **et** demandée à l'utilisateur à l'exécution (ex. localisation, caméra, contacts, `POST_NOTIFICATIONS`).
2. **Depuis quelle version faut-il demander la permission pour envoyer des notifications ?** Android 13 (API 33, `TIRAMISU`) : `POST_NOTIFICATIONS` est dangereuse.
3. **À quoi sert `rememberLauncherForActivityResult` ?** Crée un launcher auquel on donne un contrat (`ActivityResultContracts.RequestPermission()`) et un callback recevant la réponse ; `launch(...)` ouvre le dialogue système. Sert aussi pour photos, fichiers, etc.
4. **Que se passe-t-il si on lance le launcher alors que la permission est déjà accordée ?** Le callback est appelé immédiatement sans dialogue. Meilleure pratique : vérifier avant (évite des appels système superflus, allège le code).
5. **Nommez 4 bonnes pratiques de permissions.** Demander au moment où le besoin est clair ; expliquer pourquoi ; dégradation gracieuse ; ne pas redemander en boucle (après 2 refus le dialogue n'apparaît plus) ; guider vers les paramètres si refus définitif ; ne jamais supposer la permission accordée (révocation automatique).
6. **Un service s'exécute-t-il dans un thread séparé ?** Non : sur le thread principal par défaut. Il faut lancer le travail dans une coroutine avec `Dispatchers.IO` / `Default`.
7. **Quels sont les trois types de services ? Lequel n'est pas utilisé et pourquoi ?** Avant-plan, arrière-plan, lié. Le lié (client-serveur, bind, IPC) s'applique moins bien à MVVM + Compose.
8. **Différence avant-plan / arrière-plan ?** Avant-plan : priorité d'écran actif, notification permanente obligatoire (musique, GPS, export lourd). Arrière-plan : invisible, peut être tué si manque de RAM (sync périodique).
9. **Que doit déclarer un service avant-plan depuis Android 14 ?** Son type (`foregroundServiceType`, ex. `dataSync`) et la permission correspondante (`FOREGROUND_SERVICE_DATA_SYNC`).
10. **Quelle limite Android 15 impose-t-il aux services `dataSync` ?** Plafond de 6 h par période de 24 h.
11. **Que se passe-t-il depuis Android 12 si on démarre un service avant-plan depuis l'arrière-plan ?** C'est interdit (sauf exceptions).
12. **Pourquoi `onBind` retourne `null` dans `ExportFilmsService` ?** Parce que ce n'est pas un service lié.
13. **Expliquez `START_NOT_STICKY`, `START_STICKY`, `START_REDELIVER_INTENT`.** Not sticky : pas recréé. Sticky : recréé si mémoire OK, `onStartCommand` rappelé avec Intent null (lecteur de musique). Redeliver : recréé avec le même Intent (téléchargement critique).
14. **Dans quel ordre `onStartCommand` doit-il travailler ?** 1) `startForeground` avec une notification, 2) lancer le travail dans `serviceScope`, 3) `stopSelf()` à la fin.
15. **Si l'utilisateur refuse `POST_NOTIFICATIONS`, le service d'export fonctionne-t-il ?** Oui : il appelle quand même `startForeground()`, seule la notification est absente.
16. **Comment passer un paramètre à un service ? à un worker ?** Service : extras de l'`Intent` (`putExtra` / `getStringExtra`). Worker : `inputData` (`inputData.getInt("ID_FILM", -1)`).
17. **Quels sont les avantages de WorkManager ?** Garantie d'exécution (reprend après extinction/redémarrage dès que les conditions sont réunies), respect de la batterie (regroupe les exécutions), fonctionne même app fermée.
18. **Quelles valeurs peut retourner `doWork()` ?** `Result.success()`, `Result.failure()`, `Result.retry()`.
19. **Quel est l'intervalle minimum d'une tâche périodique ? Que se passe-t-il si on met 5 minutes ?** 15 minutes ; WorkManager réajuste automatiquement à 15 min.
20. **Différence `KEEP` / `REPLACE` ?** Si une tâche unique du même nom existe : `KEEP` la conserve, `REPLACE` la remplace.
21. **Une tâche différée de 10 min s'exécutera-t-elle exactement à 10 min ?** Non : c'est un délai minimum / indicatif, et elle attend que les contraintes soient remplies. Pour une heure précise : `AlarmManager`.
22. **Nommez les états d'une tâche WorkManager. Lesquels sont finaux ?** `ENQUEUED`, `RUNNING`, `SUCCEEDED`, `FAILED`, `RETRY`, `CANCELLED` ; `SUCCEEDED`/`FAILED` sont finaux (sauf périodique qui repasse à `ENQUEUED`).
23. **Quelle technique choisir pour : recherche OMDb en direct / export du catalogue / resync hebdomadaire ?** Coroutine `viewModelScope` / service avant-plan / WorkManager.
24. **Comment vérifier si `POST_NOTIFICATIONS` est déjà accordée ?** `ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED`, seulement si `SDK_INT >= TIRAMISU` ; sinon `true` (« permission non requise avant Android 13 »). *(diapo 008)*
25. **Dans le bouton d'export (diapo 022), quels sont les 3 chemins ?** API ≥ 33 et accordée → `demarrerServiceExportation` ; API ≥ 33 et non accordée → `launcher.launch(POST_NOTIFICATIONS)` ; API ≤ 32 → démarrer directement.
26. **Quelles fonctions de `NotificationCompat.Builder` utilise le service ?** `setContentTitle`, `setContentText`, `setSmallIcon`, `setProgress(100, progres, progres == 0)`, `setOngoing(progres < 100)`, `setPriority(PRIORITY_LOW)`, `build()`. Mise à jour : `manager.notify(NOTIFICATION_ID, ...)` avec le **même** ID. *(diapo 019)*
27. **Quelle importance a le canal du service d'export ?** `NotificationManager.IMPORTANCE_LOW`, créé dans `onCreate()` seulement si `SDK_INT >= O`. *(diapos 017-018)*
28. **Pourquoi deux appels différents à `startForeground` ?** API ≥ 34 (`UPSIDE_DOWN_CAKE`) : il faut passer le type `ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC` ; avant : `startForeground(NOTIFICATION_ID, notification)`. *(diapo 021)*
29. **Dans le Worker de la diapo 027, quel `Result` pour une `IOException` ? pour une autre `Exception` ?** `IOException` (réseau temporaire) → `Result.retry()` ; autre exception (fatale) → `Result.failure()`.
30. **Écrivez des contraintes « Wi-Fi seulement, batterie OK, branché ».** `Constraints.Builder().setRequiredNetworkType(NetworkType.UNMETERED).setRequiresBatteryNotLow(true).setRequiresCharging(true).build()`. *(diapo 028)*
31. **Écrivez une tâche ponctuelle qui s'exécute dans 1 heure avec un paramètre.** `OneTimeWorkRequestBuilder<SyncCatalogueWorker>().setConstraints(contraintes).setInitialDelay(1, TimeUnit.HOURS).setInputData(workDataOf("ID_FILM" to 42)).build()` puis `WorkManager.getInstance(context).enqueue(requete)`. *(diapo 029)*
32. **Quelle classe de requête pour une tâche ponctuelle / périodique ? Quelle méthode d'envoi ?** `OneTimeWorkRequestBuilder` + `enqueue` ; `PeriodicWorkRequestBuilder(24, TimeUnit.HOURS)` + `enqueueUniquePeriodicWork(nom, KEEP, requete)`. *(diapos 029-030)*
33. **Dans le Logcat de la diapo 031, à quel intervalle le Worker s'exécute-t-il et comment voit-on le résultat ?** Toutes les ~15 min (14:09, 14:24, 14:39…) ; tag `WM-WorkerWrapper` : « Worker result SUCCESS ».

---

## Partie 2 — Pratique

> Scénario de la démo : dans *DemoFilms*, un bouton **exporte** le catalogue (CSV/JSON dans *Downloads*) via un **Foreground Service** avec notification de progression, et un autre **programme** une resynchronisation OMDb périodique via **WorkManager**. La permission `POST_NOTIFICATIONS` est demandée à l'exécution.
>
> ⚠ **La démo n'utilise ni UiState ni ViewModel** pour cette partie : le service et le WorkManager sont lancés **directement depuis un Composable** (`LocalContext.current`). Le service et le worker récupèrent le repository via `applicationContext as DemoFilmsApplication` (même mécanisme que l'injection du guide de style).

Arborescence ajoutée :
```
cstjean.mobile2.demofilms/
├── service/ExportFilmsService.kt          // R4
├── worker/SyncCatalogueWorker.kt          // R5
└── ui/components/ComposablesArrierePlan.kt // R6
```

---

### R1. Dépendances (Version Catalog)

`gradle/libs.versions.toml` :
```toml
[versions]
# ... vos autres versions
workManager = "2.12.0"

[libraries]
# ... vos autres librairies
androidx-work-runtime-ktx = { group = "androidx.work", name = "work-runtime-ktx", version.ref = "workManager" }
```

`build.gradle.kts` (Module :app) :
```kotlin
dependencies {
    // ...
    implementation(libs.androidx.work.runtime.ktx)
}
```
*Source : démo, section 1.* → **Synchroniser Gradle.**

> Le Foreground Service seul n'a besoin d'aucune dépendance supplémentaire (`android.app.Service`, `androidx.core.app.NotificationCompat` sont déjà dans le projet de base). WorkManager, lui, en a besoin.

---

### R2. Manifeste : permissions + `<service>`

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
*Source : démo, section 2.*

Points à retenir :
- `xmlns:tools` doit être déclaré sur `<manifest>` pour pouvoir utiliser `tools:ignore`.
- `android:name=".service.ExportFilmsService"` = chemin relatif au package de l'app (paquet `service`).
- Le `foregroundServiceType="dataSync"` doit correspondre à la permission `FOREGROUND_SERVICE_DATA_SYNC` **et** à `ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC` dans `startForeground` (R4).
- Garder `android:name=".DemoFilmsApplication"` déjà présent sur `<application>` (guide de style §5) : le service et le worker en dépendent.

---

### R3. Préparer le Repository (export + upsert)

Si l'examen demande une méthode du repository utilisée par le service/worker, suivre ce modèle.

`FilmDao.kt` :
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

`IFilmRepository.kt` :
```kotlin
interface IFilmRepository {
    // ...

    suspend fun obtenirTousLesFilmsPourExport(): List<Film>
    suspend fun rafraichirFilmDepuisOmdb(titre: String): Result<Unit>
    suspend fun rafraichirToutLeCatalogue(): Result<Int>
}
```

`RoomFilmRepository.kt` (upsert dans `sauvegarderFilmAvecRealisateur` + 3 nouvelles méthodes) :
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
*Source : démo, section 3.* Pour `FakeFilmRepository` : implémenter les nouvelles méthodes avec `TODO("Not yet implemented")`.

> Ce repository dépend des cours précédents (`RealisateurDao`, `FilmAvecRealisateur`, `OmdbApiService`, `importerFilmDepuisApi`, `BuildConfig.OMDBAPI_KEY`). Dans un squelette d'examen, adapter aux classes existantes. Le `DemoFilmsApplication` doit alors construire le repository avec ses trois dépendances (la version du cours 06 ne passe que `database.filmDao()`).

---

### R4. Classe `Service` (Foreground Service d'exportation)

`service/ExportFilmsService.kt` :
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
*Source : démo, section 4.*

Squelette minimal à mémoriser (les 6 morceaux) :
1. `class XxxService : Service()` + `private val serviceScope = CoroutineScope(Dispatchers.IO)`
2. `override fun onBind(intent: Intent?): IBinder? = null`
3. `onCreate()` → `creerCanalNotification()` (`NotificationChannel`, si `>= O`)
4. `onStartCommand(...)` → lire les extras → `startForeground(...)` (avec type si `>= UPSIDE_DOWN_CAKE`)
5. `serviceScope.launch { try { ... } catch { ... } finally { stopSelf() } }`
6. `return START_NOT_STICKY` + `companion object { CHANNEL_ID, NOTIFICATION_ID }`

Notes :
- `setProgress(100, progres, progres == 0)` : 3ᵉ paramètre = barre **indéterminée** quand `progres == 0`.
- `setOngoing(progres < 100)` : notification non balayable tant que l'export n'est pas fini.
- La démo ne surcharge pas `onDestroy()` et ne fait pas `serviceScope.cancel()` ; l'import `SupervisorJob` est présent mais commenté dans la portée.

---

### R5. Worker (WorkManager)

`worker/SyncCatalogueWorker.kt` :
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
*Source : démo, section 5.*

> Un Worker **n'a pas** besoin d'être déclaré dans le Manifest (contrairement au Service) : il est planifié par `WorkManager` (R6).

---

### R6. Composable : permission à l'exécution + démarrage du service + planification WorkManager

`ui/components/ComposablesArrierePlan.kt` :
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
*Source : démo, section 6.*

Logique à retenir pour le bouton :
- **API ≥ 33 (`TIRAMISU`)** → `launcher.launch(Manifest.permission.POST_NOTIFICATIONS)` → callback → démarrer le service (**accordée ou non** : dégradation gracieuse).
- **API < 33** → pas de permission à demander → démarrer le service directement.
- Import : `android.Manifest` (et non `java.util.jar.Manifest`).
- `Divider()` est le nom utilisé par la démo (dans les versions récentes de Material 3, il peut être marqué déprécié au profit de `HorizontalDivider()` — simple avertissement).

---

### R7. Intégrer la section dans l'écran

Dans `MediaScreen.kt`, ajouter `SectionArrierePlanEtPermissions` dans le composable **stateless** `MediaContent` :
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
*Source : démo, section 7.* (Ajouter l'import `cstjean.mobile2.demofilms.ui.components.SectionArrierePlanEtPermissions` si l'IDE ne le fait pas.)

**UiState / ViewModel** : la démo **n'en ajoute pas** pour ce chapitre — le `MediaUiState` / `MediaViewModel` existants ne changent pas. L'état du WorkManager est observé directement dans le Composable via `getWorkInfosForUniqueWorkFlow(...).collectAsState(...)`.

---

### R8. Variantes des diapos (absentes de la démo — à utiliser si l'énoncé le demande)

#### R8.1 Vérifier la permission avant d'appeler le launcher (bonne pratique des diapos)

Remplace le bouton 1 de R6 (même `launcherPermissionNotification` et même `demarrerServiceExportation`) :

```kotlin
Button(
    onClick = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // 1. Vérifier si la permission est déjà accordée
            val estAccorde = ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED

            if (estAccorde) {
                demarrerServiceExportation(context)
            } else {
                launcherPermissionNotification.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            // Android 12 et inférieur : pas besoin de permission pour les notifications
            demarrerServiceExportation(context)
        }
    }
) {
    Text("Exporter le catalogue (Foreground Service)")
}
```
*Source : diapo 022.* (`PackageManager` est écrit en nom complet → aucun import supplémentaire. Dans R6, on peut garder `modifier = Modifier.fillMaxWidth()`.)

#### R8.2 Tâche différée ponctuelle avec paramètre

```kotlin
val requetePunctuelle = OneTimeWorkRequestBuilder<SyncCatalogueWorker>()
    .setConstraints(contraintes)
    .setInitialDelay(1, TimeUnit.HOURS) // Exécuter dans 1 heure
    // .setInputData(workDataOf("ID_FILM" to 42)) // Passage de paramètres
    .build()

WorkManager.getInstance(context).enqueue(requetePunctuelle)
```
*Source : diapo 029.* Pour passer réellement le paramètre, décommenter la ligne `setInputData(...)` ; dans `doWork()` du Worker : `inputData.getInt("ID_FILM", -1)` (*diapo 029, texte*).

#### R8.3 Worker version diapo (booléen + `IOException`)

Si le repository du squelette retourne un `Boolean` plutôt qu'un `Result<Int>`, utiliser la structure de la diapo 027 (§5.2) : `if (reussi) Result.success() else Result.retry()`, `catch (e: IOException) { Result.retry() }`, `catch (e: Exception) { Result.failure() }` (import `java.io.IOException`).

---

### Checklist pratique (dans l'ordre)

- [ ] **Gradle** : `workManager` + `androidx-work-runtime-ktx` dans `libs.versions.toml`, `implementation(libs.androidx.work.runtime.ktx)`, **Sync**.
- [ ] **Manifest** : `xmlns:tools` ; `INTERNET`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC`, `POST_NOTIFICATIONS` ; `<service android:name=".service.XxxService" android:enabled="true" android:exported="false" android:foregroundServiceType="dataSync" tools:ignore="ForegroundServicePermission" />` **dans** `<application>`.
- [ ] **Repository** : méthode(s) `suspend` nécessaires (interface `IXxxRepository` + `RoomXxxRepository` + `TODO` dans le Fake).
- [ ] **Service** : hérite de `Service`, `onBind = null`, canal dans `onCreate`, `startForeground` **en premier** dans `onStartCommand`, travail dans `serviceScope.launch` (IO), `stopSelf()` dans `finally`, `return START_NOT_STICKY`.
- [ ] **Worker** : hérite de `CoroutineWorker`, `doWork()` avec `withContext(Dispatchers.IO)`, retourne `Result.success()/retry()/failure()`.
- [ ] **UI** : launcher `RequestPermission()` ; test `SDK_INT >= TIRAMISU` ; `Intent` + `putExtra` + `ContextCompat.startForegroundService` ; `Constraints` + `PeriodicWorkRequestBuilder(15, MINUTES)` + `enqueueUniquePeriodicWork(nom, KEEP, requete)`.
- [ ] **Écran** : appeler le composable dans le `XxxContent`.
- [ ] Tester : accepter **et** refuser la permission ; vérifier la notification et le fichier dans *Downloads* ; vérifier le statut `ENQUEUED`/`RUNNING` du Worker.

### Erreurs courantes

| Symptôme / erreur | Cause probable | Correction |
|---|---|---|
| Plantage au démarrage du service (Android 14+) | Type de service non déclaré ou permission `FOREGROUND_SERVICE_DATA_SYNC` manquante | `android:foregroundServiceType="dataSync"` + permission + `ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC` dans `startForeground` |
| Plantage : service lancé avec `startForegroundService` mais jamais mis au premier plan | `startForeground(...)` non appelé (ou appelé trop tard) dans `onStartCommand` | Appeler `startForeground` **immédiatement**, avant le travail |
| Le service ne démarre pas du tout | `<service>` absent du Manifest, mauvais `android:name` (paquet) | Déclarer le service dans `<application>` avec le bon chemin `.service.Xxx` |
| UI gelée / ANR pendant l'export | Travail exécuté sur le thread principal (un service n'est pas un thread) | `CoroutineScope(Dispatchers.IO)` + `launch` / `withContext(Dispatchers.IO)` |
| Le service reste actif / notification bloquée | Oubli de `stopSelf()` | `stopSelf()` dans le `finally` |
| Aucune notification sur Android 13+ | `POST_NOTIFICATIONS` refusée ou non déclarée / non demandée | Déclarer + demander avec le launcher (l'export fonctionne quand même) |
| `tools:ignore` en rouge | `xmlns:tools` manquant sur `<manifest>` | Ajouter `xmlns:tools="http://schemas.android.com/tools"` |
| `ClassCastException` sur `applicationContext as DemoFilmsApplication` | `android:name=".DemoFilmsApplication"` absent de `<application>` | L'ajouter au Manifest |
| Worker qui ne s'exécute « jamais » | Contraintes non remplies (pas de réseau, batterie basse) ou intervalle < 15 min attendu | Vérifier les contraintes ; l'intervalle minimum est 15 min |
| Conflit de type `Result` dans le Worker | Confusion `kotlin.Result` (repository) / `Result` du Worker | Utiliser `fold(onSuccess, onFailure)` et retourner `Result.success()` etc. |
| Tâche périodique dupliquée à chaque clic | `enqueue` au lieu d'un travail unique | `enqueueUniquePeriodicWork(nom, ExistingPeriodicWorkPolicy.KEEP, ...)` |
| `Manifest.permission` introuvable | Mauvais import | `import android.Manifest` |
| Paramètre non reçu par le service | Clé d'extra différente entre `putExtra` et `getStringExtra` | Même clé (`"EXTRA_FORMAT"`) des deux côtés |
