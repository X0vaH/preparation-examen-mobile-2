# 10 - Notifications et authentification

> Sources : diapos du prof (`_texte_pdf/10-Notifications et authentification.txt`), démos `1. Demo notification.md`, `2. Demo authentification.md`, `3. Demo Firebase.md` (cours 10), plus rappels des démos du cours 07 (Retrofit) et du cours 09 (Services / permissions) quand une démo du cours 10 s'appuie dessus.
> Les **captures de code des diapos** (images) ont été transcrites ci-dessous avec *Source : diapo NNN*. Les démos restent la référence pour la pratique ; les divergences diapo/démo sont signalées. Seule la diapo 020 (« Composition d'un jeton ») reste illisible (texte non récupérable dans l'image).

**Sommaire**

- [Partie 1 — Théorie](#partie-1--théorie)
  - 1.1 Notifications locales (rôle, anatomie, canaux, importance, permission, construction, ID, styles, toucher/PendingIntent, actions, Worker)
  - 1.2 FileProvider (démo notification)
  - 1.3 Authentification (authentification vs autorisation, jeton, SessionManager, DTO, repository, exceptions, Interceptor/Bearer, OkHttp, redirection)
  - 1.4 Notifications push / Firebase (FCM, Spark/Blaze, fonctionnement, FirebaseMessagingService, jeton FCM)
  - 1.5 Tableaux comparatifs
  - 1.6 Pièges
  - 1.7 Questions d'examen possibles
- [Partie 2 — Pratique](#partie-2--pratique)
  - Recette 1 — Notification locale (NotificationHelper, canal, succès/erreur, action + PendingIntent + FileProvider)
  - Recette 2 — Authentification (SessionManager → DTO → API → Repository → Interceptor → Retrofit → Application → UiState → ViewModel → écrans → routes → navigation)
  - Recette 3 — Notifications push Firebase (dépendance → helper → service → manifeste → Application → permission dans MainActivity → test)

---

## Partie 1 — Théorie

### 1.1 Notifications locales

#### Contexte (diapos)
- Au cours précédent (09), on a exécuté des tâches en **arrière-plan** (Service, WorkManager). Question : *comment aviser l'utilisateur que la tâche est terminée ?* → une **notification**.
- Contenu du cours : **Notifications locales**, **Authentification**, **Notifications push**.

#### À quoi servent les notifications ?
- **Communiquer en dehors de l'application** ; informer d'un **événement** : fin de tâche, message, rappel, etc.
- *« Une notification, c'est la seule façon pour une application de parler à l'utilisateur quand elle n'est pas à l'écran. »*
- **Ne pas en abuser** : s'il y en a trop, l'utilisateur les désactive ou désinstalle l'application.
- Documentation : `https://developer.android.com/reference/android/app/Notification`

#### Anatomie d'une notification (diapos)
| Élément | Détail |
|---|---|
| Information de base | **Icône**, **nom de l'application**, **titre**, **texte**, **heure** |
| Zone cliquable | Action au toucher (souvent : ouvrir l'app) → `PendingIntent` |
| Boutons d'action | **Jusqu'à 3** |
| Canal | Toute notification **appartient à un canal** |

#### Canaux de notification (`NotificationChannel`)
- **Depuis Android 8** (API 26, `Build.VERSION_CODES.O`) : toute notification **doit** être rattachée à un canal.
- Un canal = un **type** de notification (ex. « Synchronisation », « Nouveaux films », « Exportation de données »).
- **L'utilisateur contrôle chaque canal** : son, vibration, importance, activation.
- **Une fois créé, l'application ne peut plus modifier son importance.**
- Le constructeur `NotificationChannel(...)` reçoit : **un identifiant unique**, **un nom lisible par l'utilisateur**, **un niveau d'importance**. (La démo ajoute aussi une `description`.)
- **Créer un canal qui existe déjà n'a aucune conséquence** → on peut appeler la fonction de création au lancement du service (ou de l'`Application`) sans problème.

```kotlin
fun creerCanal(idCanal : String, nomCanal : String, descriptionCanal : String, importance : Int) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val canal = NotificationChannel(
            idCanal,
            nomCanal,
            importance
        ).apply {
            description = descriptionCanal
        }
        notificationManager.createNotificationChannel(canal)
    }
}
```
*Source : `1. Demo notification.md`, `NotificationHelper`*

Version des diapos (canal « Synchronisation ») :

```kotlin
const val CANAL_SYNC = "canal_synchronisation"

fun creerCanalNotifications(contexte: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val canal = NotificationChannel(
            CANAL_SYNC,
            "Synchronisation",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Fin de la synchronisation des films"
        }

        contexte.getSystemService(NotificationManager::class.java)
            .createNotificationChannel(canal)
    }
}
```
*Source : diapo 007* — ici le `NotificationManager` est obtenu par `contexte.getSystemService(NotificationManager::class.java)` (la démo utilise `getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager` : les deux sont équivalents).

#### Niveaux d'importance (diapos)
Choisir **judicieusement** selon l'attention requise. Ex. : une synchronisation terminée n'est pas urgente → `DEFAULT` ou même `LOW`.

| Importance | Comportement |
|---|---|
| `IMPORTANCE_HIGH` | Son + s'affiche **en haut de l'écran (heads-up)** par-dessus l'écran actif |
| `IMPORTANCE_DEFAULT` | **Son**, apparaît dans la barre d'état en haut à gauche |
| `IMPORTANCE_LOW` | **Silencieux**, apparaît dans la barre d'état en haut à gauche |
| `IMPORTANCE_MIN` | Silencieux, **discret** |

> Préfixe complet dans le code : `NotificationManager.IMPORTANCE_DEFAULT`, etc.
> La démo utilise **aussi** `.setPriority(NotificationCompat.PRIORITY_LOW / PRIORITY_DEFAULT)` sur le builder. *(Hors sources, à titre indicatif : la priorité du builder sert aux appareils antérieurs à Android 8 ; à partir d'Android 8, c'est l'importance du canal qui compte.)*

#### Permission (Android 13+)
- **Depuis Android 13** (API 33, `Build.VERSION_CODES.TIRAMISU`), une permission de type **« dangereuse »** est requise : `android.permission.POST_NOTIFICATIONS`.
- **Si on oublie la permission, le système ne cause pas d'erreur, mais la notification ne s'affiche pas** (échec silencieux).
- Il faut : 1) la **déclarer** dans le manifeste ; 2) la **demander à l'exécution** (launcher `ActivityResultContracts.RequestPermission()`).
- **Vérifier si les notifications sont activées pour l'app** : `NotificationManagerCompat.from(contexte).areNotificationsEnabled()` (voir code de la diapo 011 plus bas).
- **Vérifier un canal spécifique** :

```kotlin
val canal = gestionnaire.getNotificationChannel(canalId)

// On s'assure qu'il existe ET qu'il n'est pas bloqué
if (canal != null && canal.importance != NotificationManager.IMPORTANCE_NONE) {
    // Le canal est valide et actif, on peut envoyer la notification
}
```
*Source : diapo 009* — un canal **désactivé par l'utilisateur** a l'importance `IMPORTANCE_NONE`.

- Vérification de la permission utilisée dans la démo Firebase :

```kotlin
val permissionCheck = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS
    ) == PackageManager.PERMISSION_GRANTED
} else {
    true // Sous Android 12 et inférieur, la permission est accordée par défaut
}
```
*Source : `3. Demo Firebase.md`, `DemoFilmsFireBaseMessagingService`*

#### Construire une notification (`NotificationCompat.Builder`)
- **`NotificationCompat`** : classe de **rétrocompatibilité** (androidx).
- **On précise le canal à la création du builder** : `NotificationCompat.Builder(context, CHANNEL_ID)`.
- **Trois éléments obligatoires** :
  1. **Une icône** (`setSmallIcon`) — **monochrome avec fond transparent**, sinon elle apparaît comme un **carré blanc**.
  2. **Un titre** (`setContentTitle`)
  3. **Un texte** (`setContentText`)
- `setAutoCancel(true)` : la notification **disparaît quand on la touche**.

```kotlin
val notification = NotificationCompat.Builder(contexte, CANAL_SYNC)
    .setSmallIcon(R.drawable.ic_notification)
    .setContentTitle("Synchronisation terminée")
    .setContentText("12 films mis à jour")
    .setPriority(NotificationCompat.PRIORITY_DEFAULT)
    .setAutoCancel(true)
    .build()
```
*Source : diapo 010*

Méthodes du builder vues dans les démos :

| Méthode | Rôle |
|---|---|
| `setContentTitle(...)` | Titre |
| `setContentText(...)` | Texte |
| `setSmallIcon(R.drawable....)` | Icône (obligatoire) |
| `setPriority(NotificationCompat.PRIORITY_...)` | Priorité |
| `setAutoCancel(true)` | Disparaît au toucher |
| `setProgress(100, progres, progres == 0)` | Barre de progression (max, valeur, indéterminée si `progres == 0`) |
| `setOngoing(true)` | Notification persistante (en cours) — utilisée pour la progression du service foreground |
| `addAction(NotificationCompat.Action.Builder(icone, "texte", pendingIntent).build())` | Bouton d'action |
| `build()` | Produit l'objet `Notification` |

#### Afficher, mettre à jour et retirer
- `notificationManager.notify(ID, notification)`. Version des diapos avec **`NotificationManagerCompat`** (afficher **si autorisé**, puis **retirer** avec `cancel`) :

```kotlin
val gestionnaire = NotificationManagerCompat.from(contexte)

if (gestionnaire.areNotificationsEnabled()) {
    gestionnaire.notify(ID_SYNC, notification)
}

gestionnaire.cancel(ID_SYNC)
```
*Source : diapo 011* — `areNotificationsEnabled()` : l'utilisateur a-t-il autorisé les notifications de l'app ? `cancel(ID)` : **retire** la notification portant cet ID.
- **L'ID numérique** (diapos : `ID_SYNC` ; démo : `NOTIFICATION_ID_EXPORT = 1001`, `NOTIFICATION_ID_RESULT = 1002`, `NOTIFICATION_ID_PUSH = 1003`) identifie **une notification spécifique** :
  - **même ID** → la notification existante est **mise à jour** (ex. progression 20 % → 60 %) ;
  - **IDs différents** → **plusieurs notifications distinctes**.
- Dans la démo : la notification de progression du service foreground (ID 1001) est retirée avec `stopForeground(STOP_FOREGROUND_REMOVE)`, puis une **nouvelle** notification de résultat est affichée avec **un autre ID** (1002) sur le même canal.

#### Styles de notification (diapos)
| Style | Usage | Exemple |
|---|---|---|
| `BigTextStyle` | Long texte **déployable** | — |
| `BigPictureStyle` | **Image** | Affiche d'un film |
| `InboxStyle` | **Liste de lignes** | « Trois nouveaux films » |
| Etc. | | |

```kotlin
val notification =
    NotificationCompat.Builder(contexte, CANAL_SYNC)
        .setSmallIcon(R.drawable.ic_notification)
        .setContentTitle("Synchronisation terminée")
        .setContentText("12 films mis à jour")
        .setStyle(
            NotificationCompat.BigTextStyle()
                .bigText(
                    "Les films suivants ont été synchronisés " +
                    "avec succès : Dune: Deuxième Partie, " +
                    "Parasite, Interstellar, et 9 autres titres..."
                )
                .setSummaryText(
                    "Mise à jour de la bibliothèque"
                )
        )
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .setAutoCancel(true)
        .build()
```
*Source : diapo 012* — le style s'applique avec `.setStyle(...)` ; `bigText(...)` = texte déployé, `setSummaryText(...)` = résumé.

#### Comportement au toucher — `PendingIntent`
- Il est fréquent d'**ouvrir une app** (ou un fichier) quand on touche une notification → on utilise un **`PendingIntent`** (un `Intent` « en attente », exécuté plus tard par le système au nom de l'app).
- **Flags de l'`Intent`** : `Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK` (diapo 013) → évitent de créer des **doublons** dans la navigation et permettent de gérer le bouton **retour** en **vidant la pile d'écrans**. (La démo, qui ouvre un **fichier** et non l'app, utilise `FLAG_ACTIVITY_NEW_TASK` et `FLAG_GRANT_READ_URI_PERMISSION`.)
- **Flags du `PendingIntent`** :
  - `PendingIntent.FLAG_IMMUTABLE` → **empêche de modifier l'intent après sa création** (sécurité) ;
  - `PendingIntent.FLAG_UPDATE_CURRENT` → **met à jour les données (extras)** si un PendingIntent existe déjà avec le même identifiant.
  - Combinés avec `or` : `PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE`.
- Le `PendingIntent` est associé au **toucher de la notification** avec **`.setContentIntent(pendingIntent)`**.

```kotlin
val intent = Intent(contexte, MainActivity::class.java).apply {
    flags = Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_CLEAR_TASK
    putExtra("film_id", 42)
}

val pendingIntent = PendingIntent.getActivity(
    contexte,
    0,
    intent,
    PendingIntent.FLAG_IMMUTABLE or
            PendingIntent.FLAG_UPDATE_CURRENT
)

val notification = NotificationCompat.Builder(contexte, CANAL_SYNC)
    // ...
    .setContentIntent(pendingIntent)
    .build()
```
*Source : diapo 013* — `putExtra("film_id", 42)` : on peut transmettre des données à l'activité ouverte (d'où l'utilité de `FLAG_UPDATE_CURRENT`).

Version de la démo (ouvrir le fichier exporté, utilisée comme **action**) :

```kotlin
return PendingIntent.getActivity(
    this@ExportFilmsService,
    0,
    intentOuvrir,
    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
)
```
*Source : `1. Demo notification.md`, `genererIntentTelechargement`*

#### Actions
- Une **action** = l'équivalent d'un **bouton sous la notification** (jusqu'à 3).
- `PendingIntent.getActivity(...)` → ouvre un écran/une activité (cas de la démo : ouvrir le fichier exporté).
- Pour des actions qui **s'exécutent sans écran**, on passe par **`PendingIntent.getBroadcast`** → il faut alors créer un **`BroadcastReceiver`** pour intercepter l'appel et lancer la tâche. **Pas exigé dans ce cours** (exemple en complément dans les diapos). Doc : `https://developer.android.com/reference/android/content/BroadcastReceiver`.

```kotlin
// 1. Créer l'Intent ciblant un BroadcastReceiver
val intentReessayer = Intent(
    contexte,
    SyncActionReceiver::class.java
).apply {
    action = "ACTION_REESSAYER_SYNC"
}

// 2. Encapsuler dans un PendingIntent de type Broadcast
val pendingIntentReessayer = PendingIntent.getBroadcast(
    contexte,
    0,
    intentReessayer,
    PendingIntent.FLAG_IMMUTABLE or
            PendingIntent.FLAG_UPDATE_CURRENT
)
```
```kotlin
class SyncActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == "ACTION_REESSAYER_SYNC") {

            // Relancer le Worker de synchronisation via WorkManager
            val workRequest =
                OneTimeWorkRequestBuilder<SyncFilmsWorker>()
                    .build()

            WorkManager.getInstance(context).enqueue(workRequest)

            // Optionnel : Fermer/effacer la notification d'échec actuelle
            val gestionnaire = NotificationManagerCompat.from(context)
            gestionnaire.cancel(ID_SYNC_ECHEC)
        }
    }
}
```
*Source : diapo 015* — scénario : bouton « Réessayer » sur une notification d'échec → le receiver relance le Worker et retire la notification d'échec. (Le receiver doit aussi être déclaré dans le manifeste — non montré dans la diapo.)

#### Depuis un Worker
- Le **contexte est envoyé au constructeur du Worker** → il est facile d'envoyer une notification à partir d'une tâche en arrière-plan (ex. `NotificationHelper(applicationContext)`).

```kotlin
class SyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            delay(3000) // Simule la synchronisation
            afficherNotificationFin(applicationContext)
            Result.success()
        } catch (e: Exception) {
            afficherNotificationEchec(applicationContext)
            Result.retry()
        }
    }
}
```
*Source : diapo 016* — `afficherNotificationFin` / `afficherNotificationEchec` ne sont pas montrées (fonctions qui construisent + `notify` comme ci-dessus).

#### Centraliser : la classe `NotificationHelper` (démo)
- Pour ne pas répandre le code des notifications partout, la démo crée `util/NotificationHelper(context)` qui contient : le `notificationManager` (`context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager`), les fonctions de création de canaux, de construction et d'affichage des notifications, et un `companion object` avec les **ID de canaux** (`String`) et les **ID de notifications** (`Int`).

### 1.2 FileProvider (démo notification)
- **Depuis Android 7.0 (API 24)**, il est **strictement interdit** de partager des fichiers locaux de l'app avec d'autres apps via un **chemin de fichier direct**.
- **`FileProvider`** = **passerelle sécurisée** : on obtient une `content://` URI avec `FileProvider.getUriForFile(context, "${packageName}.fileprovider", fichier)`, et on donne la permission de lecture temporaire avec `Intent.FLAG_GRANT_READ_URI_PERMISSION`.
- Configuration : balise `<provider>` dans le manifeste (`android:authorities="${applicationId}.fileprovider"`, `exported="false"`, `grantUriPermissions="true"`, `meta-data` vers `@xml/file_paths`) + fichier `res/xml/file_paths.xml`.
- L'ouverture ne fonctionne **que si une app capable de lire le fichier (JSON/CSV) est installée**.

### 1.3 Authentification

#### Pourquoi ?
- Jusqu'ici, pas besoin de s'authentifier. **Dès qu'une donnée appartient à quelqu'un, le serveur doit savoir à qui il parle.**
- Pas de serveur pour le projet de films → on utilise l'API **DummyJson** (`https://dummyjson.com/`) pour tester. Identifiants de test de la démo : `emilys` / `emilyspass`.

#### Authentification vs autorisation
| Concept | Question | Exemple |
|---|---|---|
| **Authentification** | **Qui es-tu ?** | Connexion avec identifiant + mot de passe → on reçoit un jeton |
| **Autorisation** | **Qu'as-tu le droit de faire ?** | Le serveur accepte/refuse `auth/me` selon le jeton (401/403 sinon) |

#### Fonctionnement (diapo 019)
1. L'utilisateur envoie son **courriel / mot de passe** (via un lien **https**).
2. Le serveur **vérifie**, puis **répond avec un jeton**.
3. L'application **garde le jeton**.
4. **Chaque requête suivante** : le jeton **accompagne la requête**.
5. Le serveur **reconnaît le jeton** et du même coup **il sait qui fait la requête**.

*Source : diapo 019*

Correspondance dans la démo : 1) `POST auth/login` avec `{ username, password }` (`LoginRequestDto`) ; 2) réponse `accessToken` (`LoginResponseDto`) ; 3) `SessionManager.ouvrirSession(jeton)` (en mémoire) ; 4) en-tête `Authorization: Bearer <jeton>` ajouté par l'`AuthInterceptor` ; 5) si le jeton est invalide/expiré → **401/403** → session fermée → retour à l'écran de connexion.

- La diapo 020 « Composition d'un jeton » : le texte de l'image n'est pas récupérable. *(Hors sources, à titre indicatif : un jeton de type JWT est composé de trois parties encodées séparées par des points : en-tête, contenu (payload), signature.)*

#### Session — `SessionManager`
- **Singleton** (`object`) qui garde le jeton dans un `MutableStateFlow<String?>` (null = pas connecté).
- Expose `jeton: StateFlow<String?>` (observé par la navigation), `jetonCourant` (valeur actuelle, lue par l'Interceptor), `ouvrirSession(jeton)`, `fermerSession()`.
- Le jeton est **en mémoire seulement** : il est perdu à la fermeture du processus.
- Le code de la diapo 021 est **identique** à celui de la démo (voir Recette 2, §2.3). *Source : diapo 021*

#### DTO et API (diapo 022)

```kotlin
@Serializable
data class LoginRequestDto(
    val courriel: String,
    val motDePasse: String
)

@Serializable
data class LoginResponseFto(
    val jeton: String
)
```
```kotlin
interface AuthApiService {

    @POST("auth/login")
    suspend fun connexion(@Body requete: LoginRequestDto): LoginResponseDto
}
```
*Source : diapo 022* — **Attention, divergences** : la diapo nomme les champs `courriel`/`motDePasse` et `jeton` (et écrit `LoginResponseFto`, coquille pour `LoginResponseDto`), alors que **DummyJson attend `username`/`password` et renvoie `accessToken`** → la **démo** (et le repository de la diapo 023, qui lit `reponse.accessToken`) utilise ces noms-là. Avec kotlinx.serialization, **le nom de la propriété doit correspondre à la clé JSON** (sinon il faudrait `@SerialName`). *On suit la démo.*

- Démo : `LoginRequestDto(username, password)`, `LoginResponseDto(accessToken)`, `ProfilDto(firstName, lastName, email)` + mapper `ProfilDto.toModel()` → `Profil(prenom, nom, courriel)`. Tous `@Serializable` (kotlinx.serialization). La démo ajoute aussi `@GET("auth/me") profil()`.

#### AuthRepository + exceptions

```kotlin
class ApiAuthRepository(
    private val api: AuthApiService,
    private val session: SessionManager
) : IAuthRepository {

    override suspend fun connexion(identifiant: String, motDePasse: String) {
        try {
            val reponse = api.connexion(LoginRequestDto(identifiant, motDePasse))
            session.ouvrirSession(reponse.accessToken)
        } catch (e: HttpException) {
            throw IdentifiantsInvalidesException()
        } catch (e: IOException) {
            throw ReseauIndisponibleException()
        }
    }

    override fun deconnexion() = session.fermerSession()
}
```
*Source : diapo 023* — **les diapos implémentent une interface `IAuthRepository`** (méthodes `override`) ; le contenu de l'interface n'est pas montré (on en déduit seulement `connexion(...)` et `deconnexion()`). **La démo utilise directement une classe concrète `ApiAuthRepository` sans interface** et ajoute `obtenirProfil()` → *on suit la démo en pratique*, mais savoir que le prof présente le patron interface + implémentation.
- Il **traduit** les erreurs techniques en exceptions métier (`data/AuthModels`) :

| Exception technique | Cas | Exception métier |
|---|---|---|
| `HttpException` sur `connexion` | Mauvais identifiants | `IdentifiantsInvalidesException` |
| `HttpException` 401 / 403 sur `obtenirProfil` | **401 Unauthorized** : utilisateur non identifié ou jeton invalide | `SessionExpireeException` |
| `IOException` | **Réseau non disponible** | `ReseauIndisponibleException` |

#### Fournir le jeton — `Interceptor` et « Bearer »
- Une fois connecté, il faut **envoyer le jeton à chaque requête**. Pour ne pas l'ajouter manuellement dans chaque méthode de l'API, on utilise un **`Interceptor`** (OkHttp) qui **se glisse entre notre code et le réseau** et ajoute l'en-tête à **toutes** les requêtes.
- **« Bearer »** = la convention : *« porteur de ce jeton »* → `Authorization: Bearer <jeton>`.

```kotlin
class AuthInterceptor(
    private val jeton: () -> String?
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val requete = chain.request().newBuilder().apply {
            jeton()?.let { addHeader("Authorization", "Bearer $it") }
        }.build()

        return chain.proceed(requete)
    }
}
```
*Source : diapo 024* — même code que la démo. Le jeton est passé sous forme de **lambda** `() -> String?` pour lire la valeur **courante** à chaque requête ; si `null`, aucun en-tête n'est ajouté.

#### Injection — `OkHttpClient`
- **OkHttpClient** : bibliothèque de client HTTP open-source très populaire, développée par **Square** ; sa fonctionnalité la plus intéressante : la **gestion des intercepteurs**. **Retrofit s'appuie déjà sur ce client.**
- On crée un `OkHttpClient.Builder().addInterceptor(AuthInterceptor { SessionManager.jetonCourant }).build()` et on le passe à Retrofit avec `.client(client)`.

```kotlin
object AuthRetrofitInstance {

    // ...

    val authApi by lazy {
        val client = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor { SessionManager.jetonCourant })
            .build()

        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(
                json.asConverterFactory("application/json".toMediaType())
            )
            .build()
            .create(AuthApiService::class.java)
    }
}
```
*Source : diapo 025* — identique à la démo (le `// ...` cache `BASE_URL` et `json`).

#### Redirection automatique
- On **détecte une déconnexion** (jeton → `null`) dans le module de navigation et on redirige vers le composable de connexion.
- Ce bloc (`LaunchedEffect(jeton)`) est placé **juste avant `NavHost`**.
- Le composable de connexion devient la **route par défaut** (`startDestination = LoginRoute`).

```kotlin
val context = LocalContext.current
val app = context.applicationContext as GestionFilmsApplication
val repository = app.repository
val session = SessionManager
val jeton by session.jeton.collectAsStateWithLifecycle()

LaunchedEffect(jeton) {
    val surLaConnexion =
        navController.currentDestination?.hasRoute<LoginRoute>() == true

    if (jeton == null && !surLaConnexion) {
        navController.navigate(LoginRoute) {
            popUpTo(navController.graph.id) {
                inclusive = true
            }
        }
    }
}
```
*Source : diapo 026* — même logique que la démo (la diapo vient du projet `GestionFilmsApplication`, la démo de `DemoFilmsApplication`). `popUpTo(navController.graph.id) { inclusive = true }` **vide toute la pile** → impossible de revenir à un écran protégé avec « retour ».

### 1.4 Notifications push / Firebase

#### Définition
- Notification **lancée par un serveur distant** plutôt que localement par l'app. **Peut être reçue même quand l'application est fermée.**
- Exemples (diapos) : nouveau contenu (Netflix), notification sociale (« Sophie a commenté votre publication »), rappel contextuel (Amazon : « Un dernier coup d'œil ? »), suivi de statut (« Le livreur est à 5 minutes »), promotion/marketing (« 50 % pendant le vendredi fou »).

#### Firebase
- Pour envoyer une notification push, on passe par un **compte Firebase**.
- **Firebase = plateforme Backend-as-a-Service (BaaS)** : infrastructure complète pour développer des apps mobiles/web **sans gérer de serveurs**. Services :
  - **Authentification** (OAuth, courriel, Google, Apple) ;
  - **Base de données NoSQL** ;
  - **Cloud Messaging (FCM)**.
- Deux forfaits : **Spark** (gratuit avec quotas) et **Blaze** (payant, dès qu'on dépasse les quotas gratuits).
- Note : Firebase Authentication est seulement **mentionnée** dans les diapos ; l'authentification pratique du cours se fait avec **DummyJson + Retrofit**, pas avec Firebase.

#### Fonctionnement de FCM
0. Créer un compte Firebase et **ajouter son application** (console Firebase : « Ajouter une application », suivre les étapes).
1. Le **client (téléphone)** s'enregistre en **demandant la permission** → il reçoit un **jeton FCM unique**.
2. Une notification est envoyée **de votre serveur (ou de la console Firebase)** vers **FCM**, avec le **jeton du destinataire**.
3. **FCM achemine** le message via **APNs (iOS)** ou **Google (Android)** pour l'afficher (même sur l'écran verrouillé).

*Source : diapo 030* — les étapes sont des étiquettes d'un schéma (textes récupérés : mêmes phrases que ci-dessus, avec « Firebase » et « APNs » mis en évidence) ; aucune autre information.

#### Implémentation
- Suivre les étapes du site Firebase, puis créer une classe qui **dérive de `FirebaseMessagingService`**.
- Elle redéfinit **`onMessageReceived(remoteMessage: RemoteMessage)`** : une fois le message reçu, on **crée une notification comme une notification locale** (via `NotificationHelper`).
- **Déclarer le service dans le manifeste** avec l'`intent-filter` `com.google.firebase.MESSAGING_EVENT` :

```xml
<service
    android:name=".service.DemoFilmsFireBaseMessagingService"
    android:exported="false">
    <intent-filter>
        <action android:name="com.google.firebase.MESSAGING_EVENT" />
    </intent-filter>
</service>
```
*Source : diapo 031*

```kotlin
class DemoFilmsFireBaseMessagingService : FirebaseMessagingService() {

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)

        // Si le message contient une charge utile (payload) de notification
        remoteMessage.notification?.let { notification ->
            afficherNotificationPush(
                titre = notification.title ?: "Notification DemoFilms",
                corps = notification.body ?: "Nouveau contenu disponible"
            )
        }
    }

    private fun afficherNotificationPush(titre: String, corps: String) {
        // ...
    }
}
```
*Source : diapo 032* — `remoteMessage.notification` est **nullable** (un message peut n'avoir que des données) → `?.let` ; `title`/`body` aussi → valeurs par défaut avec `?:`. Le corps de `afficherNotificationPush` (vérif. permission + `NotificationHelper`) est dans la démo (Recette 3, §3.4).
- Configuration du projet (fichier de configuration Firebase, plugin Gradle) : **non détaillée dans les sources** — « suivre les étapes indiquées sur le site de Firebase ».

#### Détails importants (diapos)
- **Si la permission de notification n'a jamais été accordée, la notification push n'aura pas lieu** → utile de **demander l'autorisation au démarrage de l'app** (fait dans `MainActivity`).
- **Un jeton FCM identifie un appareil, pas un utilisateur.** Quand on communique avec notre serveur avec le **jeton d'authentification**, il faut aussi envoyer le **jeton FCM** pour **lier les deux** et pouvoir viser des utilisateurs précis.
- C'est quand même une notification typique → **ne pas oublier de créer un canal au préalable** (démo : `creerCanalPush()` dans `DemoFilmsApplication.onCreate()`).

### 1.5 Tableaux comparatifs

**Notification locale vs push**

| | Locale | Push |
|---|---|---|
| Émise par | L'app elle-même (service, worker, ViewModel…) | Un **serveur distant** / console Firebase via FCM |
| App fermée ? | L'app (ou son service/worker) doit s'exécuter | **Peut être reçue même app fermée** |
| Code Android | `NotificationCompat.Builder` + `notify` | `FirebaseMessagingService.onMessageReceived` → puis `NotificationCompat.Builder` + `notify` |
| Canal / permission | Requis (canal ≥ Android 8, permission ≥ Android 13) | **Idem** |
| Identifiant de destinataire | — | **Jeton FCM** (appareil) |

**Jeton d'authentification vs jeton FCM**

| | Jeton d'authentification (`accessToken`) | Jeton FCM |
|---|---|---|
| Identifie | **L'utilisateur** (sa session) | **L'appareil** |
| Fourni par | Le serveur d'API (DummyJson `auth/login`) | Firebase Cloud Messaging |
| Utilisé pour | En-tête `Authorization: Bearer ...` | Adresser une notification push |
| Stockage démo | `SessionManager` (en mémoire) | Affiché dans le Logcat (test) |

**`getActivity` vs `getBroadcast`**

| | `PendingIntent.getActivity` | `PendingIntent.getBroadcast` |
|---|---|---|
| Effet | Ouvre une activité / une app (ex. lecteur de fichier) | Exécute une action **sans écran** |
| Nécessite | Un `Intent` | Un **`BroadcastReceiver`** (hors matière du cours) |

**`FLAG_IMMUTABLE` vs `FLAG_UPDATE_CURRENT`**

| Flag | Rôle |
|---|---|
| `FLAG_IMMUTABLE` | Empêche de modifier l'intent après création (sécurité) |
| `FLAG_UPDATE_CURRENT` | Met à jour les extras si un PendingIntent avec le même identifiant existe |

**Canal vs ID de notification**

| | ID de canal | ID de notification |
|---|---|---|
| Type | `String` (`"export_films_channel"`) | `Int` (`1001`) |
| Rôle | Catégorie contrôlée par l'utilisateur (son, importance…) | Identifier **une** notification (mise à jour/remplacement) |

### 1.6 Pièges
- **Oublier `POST_NOTIFICATIONS`** (manifeste **et** demande à l'exécution) → **aucune erreur, mais rien ne s'affiche**.
- **Oublier de créer le canal** (Android 8+) → la notification ne s'affiche pas.
- **Changer l'importance d'un canal existant** dans le code → **aucun effet** (il faut désinstaller l'app ou changer d'ID de canal).
- **Icône en couleur / non transparente** → **carré blanc**.
- **Même ID** pour deux notifications différentes → la deuxième **remplace** la première.
- **Oublier `setAutoCancel(true)`** → la notification reste après le toucher.
- **PendingIntent sans `FLAG_IMMUTABLE`** (ou `FLAG_MUTABLE`) → refusé sur les versions récentes d'Android.
- **Chemin de fichier direct** partagé à une autre app (`file://`) → interdit depuis Android 7 ; utiliser **FileProvider**. L'`authorities` du manifeste (`${applicationId}.fileprovider`) doit correspondre à celui de `getUriForFile` (`"${applicationContext.packageName}.fileprovider"`).
- **Oublier `INTERNET`** dans le manifeste → `IOException` → « Réseau indisponible ».
- **`ignoreUnknownKeys = true`** absent → la désérialisation échoue (DummyJson renvoie beaucoup plus de champs que le DTO).
- **Oublier `Bearer `** (avec l'espace) dans l'en-tête → 401.
- **`LoginViewModel` n'attrape que les deux exceptions métier** : toute autre exception ferait planter l'app.
- **Ne pas mettre `LoginRoute` comme `startDestination`** → l'utilisateur arrive sur la liste sans être connecté.
- **Redirection sans `popUpTo(...) { inclusive = true }`** → le bouton retour ramène à un écran protégé.
- **DTO de la diapo 022 (`courriel`, `motDePasse`, `jeton`)** ≠ clés JSON de DummyJson (`username`, `password`, `accessToken`) → utiliser les noms de la démo.
- **Intent d'ouverture de l'app sans `FLAG_ACTIVITY_CLEAR_TASK`** → doublons dans la pile / retour incohérent (diapo 013).
- **Push** : nom de classe dans le manifeste ≠ nom réel de la classe (la démo nomme le fichier `DemoFilmsFirebaseMessagingService` mais la classe `DemoFilmsFireBaseMessagingService` — c'est **le nom de la classe** qui compte dans `android:name`).
- **Push** : pas de permission accordée → **pas de notification push**.
- **Le jeton FCM identifie l'appareil**, pas l'utilisateur.

### 1.7 Questions d'examen possibles

1. **Pourquoi utiliser une notification ?** — C'est la seule façon pour une app de parler à l'utilisateur quand elle n'est pas à l'écran (fin de tâche, message, rappel…). Sans en abuser.
2. **Nommez les éléments d'une notification.** — Icône, nom de l'app, titre, texte, heure ; zone cliquable ; jusqu'à 3 boutons d'action ; un canal.
3. **Qu'est-ce qu'un canal et depuis quand est-il obligatoire ?** — Un type/catégorie de notification que l'utilisateur contrôle (son, vibration, importance, activation). Obligatoire depuis Android 8.
4. **Que reçoit le constructeur de `NotificationChannel` ?** — Un identifiant unique, un nom lisible par l'utilisateur, un niveau d'importance.
5. **Que se passe-t-il si on crée un canal qui existe déjà ?** — Rien ; on peut donc appeler la création à chaque lancement.
6. **Peut-on changer l'importance d'un canal après sa création ?** — Non, l'application ne peut plus la modifier.
7. **Différence entre `IMPORTANCE_HIGH`, `DEFAULT`, `LOW`, `MIN` ?** — HIGH : son + heads-up ; DEFAULT : son, barre d'état ; LOW : silencieux, barre d'état ; MIN : silencieux, discret.
8. **Que se passe-t-il si on oublie `POST_NOTIFICATIONS` sur Android 13+ ?** — Aucune erreur, mais la notification ne s'affiche pas.
9. **Trois éléments obligatoires d'une notification ?** — Icône (monochrome, fond transparent), titre, texte.
10. **Pourquoi `NotificationCompat` ?** — Rétrocompatibilité.
11. **À quoi sert l'ID passé à `notify()` ?** — Identifier une notification : même ID = mise à jour ; IDs différents = notifications distinctes.
12. **Nommez trois styles.** — `BigTextStyle` (long texte), `BigPictureStyle` (image, ex. affiche), `InboxStyle` (liste de lignes).
13. **Qu'est-ce qu'un `PendingIntent` et pourquoi ?** — Un intent exécuté plus tard par le système (au toucher d'une notification ou d'une action), p. ex. pour ouvrir l'app ou un fichier.
14. **Rôle de `FLAG_IMMUTABLE` et `FLAG_UPDATE_CURRENT` ?** — Empêcher la modification de l'intent (sécurité) / mettre à jour les extras si un PendingIntent identique existe.
15. **Comment exécuter une action sans ouvrir d'écran ?** — `PendingIntent.getBroadcast` + un `BroadcastReceiver`.
16. **Pourquoi un `FileProvider` ?** — Depuis Android 7, interdit de partager un chemin de fichier direct ; le FileProvider fournit une URI sécurisée (`content://`) avec permission temporaire.
17. **Authentification vs autorisation ?** — Qui es-tu ? vs Qu'as-tu le droit de faire ?
18. **Rôle d'un `Interceptor` OkHttp dans l'authentification ?** — Ajouter automatiquement `Authorization: Bearer <jeton>` à toutes les requêtes sans modifier chaque appel de l'API.
19. **Que signifie « Bearer » ?** — Convention : « porteur de ce jeton ».
20. **Que signifie une erreur 401 ?** — Unauthorized : utilisateur non identifié ou jeton invalide → session expirée → déconnexion.
21. **Comment l'app redirige-t-elle vers la connexion ?** — Un `LaunchedEffect(jeton)` avant le `NavHost` observe `SessionManager.jeton` ; si null et pas déjà sur `LoginRoute` → `navigate(LoginRoute) { popUpTo(graph.id) { inclusive = true } }`.
22. **Qu'est-ce que Firebase ? Nommez trois services et deux forfaits.** — Un BaaS ; authentification, base NoSQL, Cloud Messaging (FCM) ; Spark (gratuit, quotas) et Blaze (payant).
23. **Étapes d'une notification push FCM ?** — L'appareil s'enregistre (permission) et obtient un jeton FCM ; le serveur/console envoie à FCM avec ce jeton ; FCM achemine via APNs (iOS) ou Google (Android).
24. **Quelle classe/méthode reçoit un push ?** — Une classe dérivée de `FirebaseMessagingService`, méthode `onMessageReceived`, déclarée dans le manifeste avec l'action `com.google.firebase.MESSAGING_EVENT`.
25. **Un jeton FCM identifie-t-il un utilisateur ?** — Non, un **appareil** ; il faut l'envoyer à son serveur avec le jeton d'authentification pour les lier.
26. **Comment vérifier que l'utilisateur n'a pas désactivé les notifications de l'app ? et un canal précis ?** — `NotificationManagerCompat.from(contexte).areNotificationsEnabled()` ; pour un canal : `getNotificationChannel(canalId)` non `null` et `importance != NotificationManager.IMPORTANCE_NONE` (diapos 009, 011).
27. **Comment retirer une notification affichée ?** — `gestionnaire.cancel(ID)` avec le même ID que pour `notify` (diapo 011).
28. **Comment appliquer un style `BigTextStyle` ?** — `.setStyle(NotificationCompat.BigTextStyle().bigText("...").setSummaryText("..."))` (diapo 012).
29. **Quels flags pour l'`Intent` qui ouvre l'app au toucher et comment l'associer à la notification ?** — `FLAG_ACTIVITY_NEW_TASK or FLAG_ACTIVITY_CLEAR_TASK` (pas de doublon, pile vidée) ; `PendingIntent.getActivity(...)` passé à `.setContentIntent(pendingIntent)` (diapo 013).
30. **Écrire un `BroadcastReceiver` pour une action « Réessayer ».** — Intent ciblant `SyncActionReceiver::class.java` avec `action = "ACTION_REESSAYER_SYNC"`, `PendingIntent.getBroadcast(...)` ; dans `onReceive`, vérifier `intent.action`, relancer le Worker (`OneTimeWorkRequestBuilder` + `WorkManager.enqueue`), `cancel` la notification d'échec (diapo 015).
31. **Que retourne `doWork()` en cas de succès / d'échec dans l'exemple ?** — `Result.success()` après `afficherNotificationFin(...)` ; `Result.retry()` après `afficherNotificationEchec(...)` (diapo 016).
32. **Les 5 étapes de l'authentification par jeton ?** — Envoi courriel/mot de passe (https) ; le serveur vérifie et renvoie un jeton ; l'app le garde ; il accompagne chaque requête ; le serveur le reconnaît et sait qui fait la requête (diapo 019).
33. **Pourquoi l'`AuthInterceptor` reçoit-il une lambda `() -> String?` plutôt qu'un `String` ?** — Pour lire le jeton **courant** à chaque requête (il change à la connexion/déconnexion) ; si `null`, pas d'en-tête (diapo 024).
34. **Pourquoi `ApiAuthRepository` implémente-t-il `IAuthRepository` dans les diapos ?** — Patron interface + implémentation (méthodes `override`) ; la démo s'en passe (diapo 023).
35. **Que se passe-t-il si le DTO a `jeton` mais que le serveur renvoie `accessToken` ?** — Les noms ne correspondent pas : la désérialisation échoue (champ requis manquant) → utiliser le nom JSON réel (`accessToken`) comme la démo (diapo 022 vs démo).
36. **Pourquoi `remoteMessage.notification?.let` et `?:` dans `onMessageReceived` ?** — `notification`, `title` et `body` sont nullables → valeurs par défaut (diapo 032).

---

## Partie 2 — Pratique

> Conventions (guide de style) : paquet `cstjean.mobile2.<app>`, sous-dossiers `util/`, `service/`, `auth/`, `data/`, `viewmodel/`, `ui/screens/`, `ui/navigation/`. Injection via la classe `Application` (`by lazy`) + `viewModelFactory { initializer { ... } }`.
> Le code ci-dessous est copié des démos. Les lignes absentes des démos mais nécessaires (imports manquants, assemblage) sont marquées `// (ajout : liaison selon le style du prof)`.

---

### Recette 1 — Notification locale (fin d'exportation avec bouton « Ouvrir le fichier »)

#### 1.1 Dépendances
- Aucune nouvelle dépendance : `NotificationCompat` et `FileProvider` sont dans `androidx.core` (présent par défaut dans un projet Compose).

#### 1.2 Manifeste
Permissions (déjà ajoutées au cours 09) :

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
*Source : cours 09, `Demo Services.md` (§2)*

Ajouter le **FileProvider** dans la balise `application` :

```xml
<provider
    android:name="androidx.core.content.FileProvider"
    android:authorities="${applicationId}.fileprovider"
    android:exported="false"
    android:grantUriPermissions="true">
    <meta-data
        android:name="android.support.FILE_PROVIDER_PATHS"
        android:resource="@xml/file_paths" />
</provider>
```
*Source : `1. Demo notification.md` (§3)*

Créer `res/xml/file_paths.xml` :

```xml
<?xml version="1.0" encoding="utf-8"?>
<paths>
    <!-- Permet d'exposer le dossier Téléchargements public -->
    <external-path name="external_download_files" path="Download/" />
</paths>
```
*Source : `1. Demo notification.md` (§3)*

#### 1.3 Classe utilitaire `util/NotificationHelper` (version finale)

```kotlin
package cstjean.mobile2.demofilms.util

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import cstjean.mobile2.demofilms.R

class NotificationHelper(private val context: Context) {

    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    /**
     * Crée le canal de notification pour l'exportation des films.
     */
    fun creerCanalExport() {
        creerCanal(CHANNEL_EXPORT_ID, "Exportation de données",
            "Progression et résultats de l'exportation du catalogue de films",
            NotificationManager.IMPORTANCE_DEFAULT)
    }

    /**
     * Crée le canal de notification à partir des informations fournies.
     */
    fun creerCanal(idCanal : String, nomCanal : String, descriptionCanal : String, importance : Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val canal = NotificationChannel(
                idCanal,
                nomCanal,
                importance
            ).apply {
                description = descriptionCanal
            }
            notificationManager.createNotificationChannel(canal)
        }
    }

    /**
     * Construit la notification de progression pour le service foreground.
     */
    fun construireNotificationProgression(texte: String, progres: Int): Notification {
        return NotificationCompat.Builder(context, CHANNEL_EXPORT_ID)
            .setContentTitle("FilmsPro — Exportation")
            .setContentText(texte)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setProgress(100, progres, progres == 0)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    /**
     * Affiche ou met à jour la notification de progression.
     */
    fun notifierProgression(texte: String, progres: Int) {
        notificationManager.notify(NOTIFICATION_ID_EXPORT, construireNotificationProgression(texte, progres))
    }

    /**
     * Affiche la notification de succès avec l'action pour ouvrir le fichier.
     */
    fun afficherSuccesExport(nomFichier: String, pendingIntent: PendingIntent) {
        val notificationSucces = NotificationCompat.Builder(context, CHANNEL_EXPORT_ID)
            .setContentTitle("FilmsPro — Exportation")
            .setContentText("Exportation terminée : $nomFichier")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            //La notification disparaîtra automatiquement lorsqu'on touchera à celle-ci
            .setAutoCancel(true)
            .addAction(
                NotificationCompat.Action.Builder(
                    android.R.drawable.ic_menu_view,
                    "Ouvrir le fichier",
                    pendingIntent
                ).build()
            )
            .build()

        notificationManager.notify(NOTIFICATION_ID_RESULT, notificationSucces)
    }

    /**
     * Affiche la notification d'échec de l'exportation.
     */
    fun afficherErreurExport() {
        val notificationErreur = NotificationCompat.Builder(context, CHANNEL_EXPORT_ID)
            .setContentTitle("FilmsPro — Exportation")
            .setContentText("Échec de l'exportation")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            //La notification disparaîtra automatiquement lorsqu'on touchera à celle-ci
            .setAutoCancel(true)
            .build()

        notificationManager.notify(NOTIFICATION_ID_RESULT, notificationErreur)
    }

    companion object {
        const val CHANNEL_EXPORT_ID = "export_films_channel"

        const val NOTIFICATION_ID_EXPORT = 1001
        const val NOTIFICATION_ID_RESULT = 1002
    }
}
```
*Source : `1. Demo notification.md` (§1 + §2, fonctions de succès/erreur et `NOTIFICATION_ID_RESULT` insérées dans la classe)*

#### 1.4 Le service qui notifie : `service/ExportFilmsService` (version finale assemblée)
> Le service vient du cours 09 ; `repository.obtenirTousLesFilmsPourExport()` aussi. La démo du cours 10 le modifie en 2 temps : (§1) utiliser `NotificationHelper`, (§4) ajouter `genererIntentTelechargement` + `stopForeground` + succès/erreur. Version assemblée ci-dessous.

```kotlin
package cstjean.mobile2.demofilms.service

import android.app.PendingIntent // (ajout : liaison selon le style du prof)
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Environment
import android.os.IBinder
import androidx.core.content.FileProvider // (ajout : liaison selon le style du prof)
import cstjean.mobile2.demofilms.DemoFilmsApplication
import cstjean.mobile2.demofilms.data.Film
import cstjean.mobile2.demofilms.util.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.time.Duration.Companion.seconds

class ExportFilmsService : Service() {
    // Portée de coroutine liée à la durée de vie du service
    private val serviceScope = CoroutineScope(Dispatchers.IO /*+ SupervisorJob()*/)

    // On déclare le NotificationHelper
    private lateinit var notificationHelper: NotificationHelper

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        // Le service est maintenant attaché au contexte, on peut initialiser le helper en toute sécurité
        notificationHelper = NotificationHelper(this)
        notificationHelper.creerCanalExport()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val format = intent?.getStringExtra("EXTRA_FORMAT") ?: "CSV"

        // 1. Démarrer immédiatement au premier plan
        val notificationInitiale = notificationHelper.construireNotificationProgression("Préparation de l'exportation...", 0)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NotificationHelper.NOTIFICATION_ID_EXPORT, notificationInitiale, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(NotificationHelper.NOTIFICATION_ID_EXPORT, notificationInitiale)
        }

        // 2. Traitement d'exportation
        serviceScope.launch {
            try {
                val app = applicationContext as DemoFilmsApplication
                val repository = app.repository

                notificationHelper.notifierProgression("Lecture des films dans la base de données...", 20)
                val films = repository.obtenirTousLesFilmsPourExport()
                delay(3.seconds)
                notificationHelper.notifierProgression("Génération du fichier ($format)...", 60)
                val cheminFichier = genererEtSauvegarderFichier(films, format)
                delay(3.seconds)
                val pendingIntent = genererIntentTelechargement(cheminFichier, format)
                stopForeground(STOP_FOREGROUND_REMOVE)
                notificationHelper.afficherSuccesExport(cheminFichier.name, pendingIntent)
                //notificationHelper.notifierProgression("Exportation terminée : ${cheminFichier.name}", 100)
            } catch (e: Exception) {
                e.printStackTrace()
                stopForeground(STOP_FOREGROUND_REMOVE)
                notificationHelper.afficherErreurExport()
                //notificationHelper.notifierProgression("Échec de l'exportation", 0)
            } finally {
                // Arrêt du service une fois le travail terminé
                stopSelf()
            }
        }

        return START_NOT_STICKY
    }

    private fun genererIntentTelechargement(cheminFichier : File, format : String) : PendingIntent {
        // Création du PendingIntent pour ouvrir le fichier
        val fileUri = FileProvider.getUriForFile(
            this@ExportFilmsService,
            "${applicationContext.packageName}.fileprovider",
            cheminFichier
        )

        val intentOuvrir = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(
                fileUri,
                if (format.equals("JSON", ignoreCase = true)) "application/json" else "text/csv"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return PendingIntent.getActivity(
            this@ExportFilmsService,
            0,
            intentOuvrir,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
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
}
```
*Source : `1. Demo notification.md` (§1 et §4, assemblés)*

#### 1.5 Repository / UiState / ViewModel
- **La démo n'en ajoute pas** pour les notifications : la notification est émise par le **service** (ou un **Worker** — le contexte est fourni au constructeur, diapos). Le déclenchement depuis l'UI (bouton + demande de permission) est celui du cours 09 :

```kotlin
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

// ...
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
```
*Source : cours 09, `Demo Services.md` (§6, `SectionArrierePlanEtPermissions`)*

**Variante examen : notifier directement depuis un écran ou un Worker** (aucune démo ne le montre tel quel) :

```kotlin
// (ajout : liaison selon le style du prof) — dans un Composable, après permission accordée
val context = LocalContext.current
val helper = NotificationHelper(context)
helper.creerCanalExport()
helper.notifierProgression("Exportation terminée", 100)

// (ajout : liaison selon le style du prof) — dans doWork() d'un CoroutineWorker
NotificationHelper(applicationContext).afficherErreurExport()
```

#### 1.6 Checklist
- [ ] `POST_NOTIFICATIONS` dans le manifeste + demandée à l'exécution (Android 13+).
- [ ] Canal créé **avant** `notify` (`creerCanal...()` dans `onCreate` du service / de l'Application).
- [ ] Builder avec **canal**, **icône**, **titre**, **texte**.
- [ ] ID de notification constant dans le `companion object` ; ID différent pour une notification différente.
- [ ] `setAutoCancel(true)` sur les notifications « résultat ».
- [ ] Action : `NotificationCompat.Action.Builder(icone, texte, pendingIntent).build()`.
- [ ] `PendingIntent` avec `FLAG_UPDATE_CURRENT or FLAG_IMMUTABLE`.
- [ ] Fichier partagé : `<provider>` + `res/xml/file_paths.xml` + `FileProvider.getUriForFile` + `FLAG_GRANT_READ_URI_PERMISSION`.
- [ ] Service foreground : `stopForeground(STOP_FOREGROUND_REMOVE)` avant la notification finale, `stopSelf()` dans `finally`.

#### 1.7 Erreurs courantes
- Notification invisible → permission refusée, canal absent, ou mauvais ID de canal dans le builder.
- `IllegalArgumentException` de `getUriForFile` → `authorities` ≠ `"${packageName}.fileprovider"` ou dossier absent de `file_paths.xml`.
- Le bouton « Ouvrir le fichier » ne fait rien → aucune app installée pour lire JSON/CSV (indiqué dans la démo).
- Import manquant de `FileProvider` (`androidx.core.content.FileProvider`) ou `PendingIntent`.

---

### Recette 2 — Authentification (DummyJson + Retrofit + SessionManager)

#### 2.1 Dépendances / plugins
Retrofit et le convertisseur kotlinx.serialization (cours 07) ; OkHttp est déjà inclus par Retrofit (« Retrofit s'appuie déjà sur ce client »). Plugin `kotlin.serialization` déjà présent (navigation type-safe).

```kotlin
[versions]
...
retrofit = "3.0.0"

[libraries]
...
retrofit = { group = "com.squareup.retrofit2", name = "retrofit", version.ref = "retrofit" }
retrofit-converter-kotlinx-serialization = { group = "com.squareup.retrofit2", name = "converter-kotlinx-serialization", version.ref = "retrofit" }
```
```kotlin
dependencies {
    ...
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.kotlinx.serialization)
}
```
*Source : cours 07, `2. demo_retrofit.md` (§1)*

#### 2.2 Manifeste

```xml
<uses-permission android:name="android.permission.INTERNET" />
```
*Source : cours 07, `2. demo_retrofit.md` (§3)*

#### 2.3 `auth/SessionManager`

```kotlin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object SessionManager {
    private val _jeton = MutableStateFlow<String?>(null)
    val jeton: StateFlow<String?> = _jeton.asStateFlow()

    val jetonCourant: String? get() = _jeton.value

    fun ouvrirSession(jeton: String) {
        _jeton.value = jeton
    }

    fun fermerSession() {
        _jeton.value = null
    }
}
```
*Source : `2. Demo authentification.md` (§1)*

#### 2.4 Modèle + exceptions : `data/AuthModels`

```kotlin
data class Profil(val prenom: String, val nom: String, val courriel: String)

class IdentifiantsInvalidesException : Exception("Identifiants invalides")
class SessionExpireeException : Exception("Session expirée")
class ReseauIndisponibleException : Exception("Réseau indisponible")
```
*Source : `2. Demo authentification.md` (§2)*

#### 2.5 DTO : `auth/dto/`

```kotlin
import kotlinx.serialization.Serializable

@Serializable
data class LoginRequestDto(
    val username: String,
    val password: String
)
```
```kotlin
import kotlinx.serialization.Serializable

@Serializable
data class LoginResponseDto(
    val accessToken: String
)
```
```kotlin
import cstjean.mobile2.demofilms.data.Profil
import kotlinx.serialization.Serializable

@Serializable
data class ProfilDto(
    val firstName: String,
    val lastName: String,
    val email: String
)

fun ProfilDto.toModel() = Profil(prenom = firstName, nom = lastName, courriel = email)
```
*Source : `2. Demo authentification.md` (§3 : `LoginRequestDto`, `LoginResponseDto`, `ProfilDto`)*

#### 2.6 API : `auth/AuthApiService`

```kotlin
import cstjean.mobile2.demofilms.auth.dto.LoginRequestDto
import cstjean.mobile2.demofilms.auth.dto.LoginResponseDto
import cstjean.mobile2.demofilms.auth.dto.ProfilDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface AuthApiService {
    @POST("auth/login")
    suspend fun connexion(@Body requete: LoginRequestDto): LoginResponseDto

    @GET("auth/me")
    suspend fun profil(): ProfilDto
}
```
*Source : `2. Demo authentification.md` (§4)*

#### 2.7 Repository : `auth/repository/ApiAuthRepository`
> Divergence : la diapo 023 montre `ApiAuthRepository(...) : IAuthRepository` avec des méthodes `override` (voir 1.3) ; la démo n'a **pas** d'interface → on suit la démo.

```kotlin
import cstjean.mobile2.demofilms.auth.AuthApiService
import cstjean.mobile2.demofilms.data.IdentifiantsInvalidesException
import cstjean.mobile2.demofilms.data.Profil
import cstjean.mobile2.demofilms.data.ReseauIndisponibleException
import cstjean.mobile2.demofilms.data.SessionExpireeException
import cstjean.mobile2.demofilms.auth.SessionManager
import cstjean.mobile2.demofilms.auth.dto.LoginRequestDto
import cstjean.mobile2.demofilms.auth.dto.toModel
import okio.IOException
import retrofit2.HttpException

class ApiAuthRepository(
    private val api: AuthApiService,
    private val session: SessionManager
) {

    suspend fun connexion(identifiant: String, motDePasse: String) {
        try {
            val reponse = api.connexion(LoginRequestDto(identifiant, motDePasse))
            session.ouvrirSession(reponse.accessToken)
        } catch (e: HttpException) {
            throw IdentifiantsInvalidesException()
        } catch (e: IOException) {
            throw ReseauIndisponibleException()
        }
    }

    suspend fun obtenirProfil(): Profil {
        try {
            return api.profil().toModel()
        } catch (e: HttpException) {
            if (e.code() == 401 || e.code() == 403) throw SessionExpireeException()
            throw e
        } catch (e: IOException) {
            throw ReseauIndisponibleException()
        }
    }

    fun deconnexion() = session.fermerSession()
}
```
*Source : `2. Demo authentification.md` (§5)*

#### 2.8 Interceptor : `auth/AuthInterceptor`

```kotlin
import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor(private val jeton: () -> String?) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val requete = chain.request().newBuilder().apply {
            jeton()?.let {
                addHeader("Authorization", "Bearer $it")
            }
        }.build()

        return chain.proceed(requete)
    }
}
```
*Source : `2. Demo authentification.md` (§6)*

#### 2.9 Instance Retrofit : `auth/AuthRetrofitInstance`

```kotlin
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

object AuthRetrofitInstance {
    private const val BASE_URL = "https://dummyjson.com/"

    private val json = Json {
        ignoreUnknownKeys = true // Ignore les champs JSON non déclarés dans le DTO
    }

    val authApi by lazy {
        val client = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor { SessionManager.jetonCourant })
            .build()

        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(AuthApiService::class.java)
    }
}
```
*Source : `2. Demo authentification.md` (§7)*

#### 2.10 Injection : `DemoFilmsApplication`

```kotlin
class DemoFilmsApplication : Application() {
    // ...

    val sessionManager by lazy { SessionManager }
    val authApi by lazy { AuthRetrofitInstance.authApi }

    val authRepository: ApiAuthRepository by lazy { ApiAuthRepository(authApi, SessionManager) }
}
```
*Source : `2. Demo authentification.md` (§8)* — rappel : `android:name=".DemoFilmsApplication"` dans la balise `application` du manifeste.

#### 2.11 UiState : `viewmodel/LoginUiState`, `viewmodel/ProfilUiState`
> Remarque : la démo utilise `errorMessage` (et non `erreur` comme dans le guide de style) et garde les champs du formulaire dans l'écran (`remember`), pas dans le UiState → on suit la démo.

```kotlin
data class LoginUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val connecte: Boolean = false
)
```
```kotlin
import cstjean.mobile2.demofilms.data.Profil

data class ProfilUiState(
    val profil: Profil? = null,
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)
```
*Source : `2. Demo authentification.md` (§9)*

#### 2.12 ViewModels : `viewmodel/LoginViewModel`, `viewmodel/ProfilViewModel`

```kotlin
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cstjean.mobile2.demofilms.data.IdentifiantsInvalidesException
import cstjean.mobile2.demofilms.data.ReseauIndisponibleException
import cstjean.mobile2.demofilms.auth.repository.ApiAuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LoginViewModel(private val repository: ApiAuthRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun connexion(identifiant: String, motDePasse: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                repository.connexion(identifiant, motDePasse)
                _uiState.update { it.copy(isLoading = false, connecte = true) }
            } catch (e: IdentifiantsInvalidesException) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Identifiant ou mot de passe incorrect"
                    )
                }
            } catch (e: ReseauIndisponibleException) {
                _uiState.update { it.copy(isLoading = false, errorMessage = "Réseau indisponible") }
            }
        }
    }
}
```
```kotlin
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cstjean.mobile2.demofilms.data.ReseauIndisponibleException
import cstjean.mobile2.demofilms.data.SessionExpireeException
import cstjean.mobile2.demofilms.auth.SessionManager
import cstjean.mobile2.demofilms.auth.repository.ApiAuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ProfilViewModel(
    private val repository: ApiAuthRepository,
    private val session: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfilUiState())
    val uiState: StateFlow<ProfilUiState> = _uiState.asStateFlow()

    init {
        charger()
    }

    fun charger() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val profil = repository.obtenirProfil()
                _uiState.update { it.copy(profil = profil, isLoading = false) }
            } catch (e: SessionExpireeException) {
                // On ferme la session : la navigation nous ramène à la connexion
                repository.deconnexion()
            } catch (e: ReseauIndisponibleException) {
                _uiState.update { it.copy(isLoading = false, errorMessage = "Réseau indisponible") }
            }
        }
    }

    fun deconnexion() = repository.deconnexion()
}
```
*Source : `2. Demo authentification.md` (§10)*

#### 2.13 Écrans : `ui/screens/LoginScreen`, `ui/screens/ProfilScreen`
> La démo écrit `ui/screen/` (sans « s ») ; le projet DemoFilms utilise `ui/screens/` → garder le dossier existant du squelette.

```kotlin
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cstjean.mobile2.demofilms.viewmodel.LoginViewModel

@Composable
fun LoginScreen(viewModel: LoginViewModel, onConnecte: () -> Unit) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var identifiant by remember { mutableStateOf("") }
    var motDePasse by remember { mutableStateOf("") }

    LaunchedEffect(uiState.connecte) {
        if (uiState.connecte) onConnecte()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        OutlinedTextField(
            value = identifiant,
            onValueChange = { identifiant = it },
            label = { Text("Identifiant") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = motDePasse,
            onValueChange = { motDePasse = it },
            label = { Text("Mot de passe") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(16.dp))

        uiState.errorMessage?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
            Spacer(Modifier.height(8.dp))
        }

        Button(
            onClick = { viewModel.connexion(identifiant, motDePasse) },
            enabled = !uiState.isLoading,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (uiState.isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
                Text("Se connecter")
            }
        }
    }
}
```
```kotlin
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cstjean.mobile2.demofilms.viewmodel.ProfilViewModel

@Composable
fun ProfilScreen(viewModel: ProfilViewModel, onRetour: () -> Unit) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Column(modifier = Modifier
        .fillMaxSize()
        .padding(24.dp)) {
        when {
            uiState.isLoading -> CircularProgressIndicator()
            uiState.errorMessage != null -> Text(uiState.errorMessage!!)
            uiState.profil != null -> {
                Text(
                    "Bonjour, ${uiState.profil!!.prenom} !",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(uiState.profil!!.courriel)
            }
        }
        Spacer(Modifier.height(24.dp))
        Button(onClick = viewModel::deconnexion) { Text("Se déconnecter") }
        TextButton(onClick = onRetour) { Text("Retour") }
    }
}
```
*Source : `2. Demo authentification.md` (§11)*

#### 2.14 Routes : `ui/navigation/Routes`

```kotlin
// ...
@Serializable
object LoginRoute

@Serializable
object ProfilRoute
// ...
```
*Source : `2. Demo authentification.md` (§12)*

#### 2.15 Branchement : `ui/DemoFilmsApp` (navigation + redirection + barre du bas)

Dans `DemoFilmsNavHost`, **avant** `NavHost` (là où `app` est déjà défini) :

```kotlin
// (ajout : liaison selon le style du prof) — imports nécessaires
import androidx.compose.material.icons.filled.Person
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cstjean.mobile2.demofilms.auth.SessionManager
import cstjean.mobile2.demofilms.ui.navigation.LoginRoute
import cstjean.mobile2.demofilms.ui.navigation.ProfilRoute
import cstjean.mobile2.demofilms.ui.screens.LoginScreen
import cstjean.mobile2.demofilms.ui.screens.ProfilScreen
import cstjean.mobile2.demofilms.viewmodel.LoginViewModel
import cstjean.mobile2.demofilms.viewmodel.ProfilViewModel
```
```kotlin
// ...
val session = SessionManager
val jeton by session.jeton.collectAsStateWithLifecycle()

LaunchedEffect(jeton) {
    val surLaConnexion = navController.currentDestination?.hasRoute<LoginRoute>() == true
    if (jeton == null && !surLaConnexion) {
        navController.navigate(LoginRoute) {
            popUpTo(navController.graph.id) { inclusive = true }
        }
    }
}

NavHost(
    navController = navController,
    startDestination = LoginRoute,
    modifier = modifier
)
{
    composable<LoginRoute> {
        LoginScreen(
            viewModel = viewModel(factory = viewModelFactory {
                initializer { LoginViewModel(app.authRepository) }
            }),
            onConnecte = {
                navController.navigate(FilmsRoute) {
                    popUpTo<LoginRoute> { inclusive = true }
                }
            }
        )
    }

    composable<ProfilRoute> {
        ProfilScreen(
            viewModel = viewModel(factory = viewModelFactory {
                initializer { ProfilViewModel(app.authRepository, app.sessionManager) }
            }),
            onRetour = { navController.popBackStack() }
        )
    }
    
    // ...
}
```
*Source : `2. Demo authentification.md` (§13)*

Menu « Profil » au centre de la barre du bas, dans `DemoFilmsApp()` :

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
                    // LISTE DE FILMS
                )
                // Nouveau Menu : Profil
                NavigationBarItem(
                    selected = currentDestination?.hasRoute<ProfilRoute>() == true,
                    onClick = {
                        navController.navigate(ProfilRoute) {
                            launchSingleTop = true
                        }
                    },
                    icon = { Icon(Icons.Default.Person, contentDescription = "Profil") },
                    label = { Text("Profil") }
                )
                NavigationBarItem(
                    // ABOUT
                )
            }
        }
    ) { 
        // ...
    }
```
*Source : `2. Demo authentification.md` (§14)*

**Flux complet :** démarrage → `LoginRoute` → `connexion()` → `SessionManager.ouvrirSession(jeton)` → `connecte = true` → `LaunchedEffect` → `navigate(FilmsRoute)` (Login retiré de la pile). Profil → `GET auth/me` avec `Bearer` (Interceptor). « Se déconnecter » ou 401/403 → `fermerSession()` → `jeton == null` → redirection automatique vers `LoginRoute`.

Test : identifiant **`emilys`**, mot de passe **`emilyspass`**.

#### 2.16 Checklist
- [ ] Permission `INTERNET`.
- [ ] Dépendances Retrofit + converter kotlinx.serialization.
- [ ] `SessionManager` (object, `StateFlow<String?>`).
- [ ] `Profil` + 3 exceptions dans `data/AuthModels`.
- [ ] 3 DTO `@Serializable` + `ProfilDto.toModel()`.
- [ ] `AuthApiService` : `@POST("auth/login")` avec `@Body`, `@GET("auth/me")`.
- [ ] `ApiAuthRepository` : traduit `HttpException`/`IOException` en exceptions métier ; ouvre/ferme la session.
- [ ] `AuthInterceptor` : `addHeader("Authorization", "Bearer $it")`.
- [ ] `AuthRetrofitInstance` : `OkHttpClient` + `.addInterceptor(...)` + `.client(client)` + `ignoreUnknownKeys = true`.
- [ ] `DemoFilmsApplication` : `sessionManager`, `authApi`, `authRepository` (`by lazy`).
- [ ] UiState + ViewModels (Login, Profil).
- [ ] Écrans (mot de passe avec `PasswordVisualTransformation()`, `LaunchedEffect(uiState.connecte)`).
- [ ] Routes `LoginRoute`, `ProfilRoute` ; `startDestination = LoginRoute` ; `LaunchedEffect(jeton)` avant `NavHost`.
- [ ] Item `Profil` dans la `NavigationBar`.

#### 2.17 Erreurs courantes
- Toujours « Réseau indisponible » → permission `INTERNET` manquante ou émulateur hors ligne.
- Crash de désérialisation → `ignoreUnknownKeys = true` oublié, ou `@Serializable` manquant sur un DTO.
- 401 sur `auth/me` → Interceptor non ajouté au client, ou `.client(client)` oublié dans le `Retrofit.Builder`.
- Boucle/retour vers un écran protégé → `popUpTo(...) { inclusive = true }` oublié.
- `ClassCastException` sur `applicationContext as DemoFilmsApplication` → `android:name` absent du manifeste.
- Mauvais import `IOException` : la démo importe `okio.IOException` (alias de `java.io.IOException`).

---

### Recette 3 — Notifications push avec Firebase Cloud Messaging

#### 3.1 Créer le projet Firebase
- Sur Firebase, créer un projet → **« Ajouter une application »** → **suivre les étapes** de configuration du projet. *(Les sources ne détaillent pas ces étapes — fichier de configuration et plugins Gradle fournis par l'assistant Firebase.)*

#### 3.2 Dépendance

```kotlin
[libraries]
...
firebase-messaging = { module = "com.google.firebase:firebase-messaging" }
```
```kotlin
dependencies {
    ...
    implementation(libs.firebase.messaging)
}
```
*Source : `3. Demo Firebase.md` (§2)* — Synchroniser Gradle. *(Doute : la ligne n'a pas de version ; elle suppose la configuration (BoM Firebase) ajoutée en suivant les étapes de l'assistant Firebase — non montrée dans la démo.)*

#### 3.3 `NotificationHelper` : canal + affichage push

```kotlin
class NotificationHelper(private val context: Context) {
    // ...

    /**
     * Crée le canal de notification pour la synchronisation / push.
     */
    fun creerCanalPush() {
        creerCanal(
            CHANNEL_PUSH_ID, "Notifications push (Test Firebase)",
            "Canal utilisé pour les notifications push",
            NotificationManager.IMPORTANCE_DEFAULT)
    }

    /**
     * Affiche la notification reçue par Firebase.
     */
    fun afficherNotificationPush(titre: String, corps: String) {
        val notification = NotificationCompat.Builder(context, CHANNEL_PUSH_ID)
            .setSmallIcon(R.drawable.baseline_local_movies_24)
            .setContentTitle(titre)
            .setContentText(corps)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(NOTIFICATION_ID_PUSH, notification)
    }

    // ...

    companion object {
        const val CHANNEL_EXPORT_ID = "export_films_channel"

        // Nouveau canal pour les notifications push
        const val CHANNEL_PUSH_ID = "canal_push_notification"

        const val NOTIFICATION_ID_EXPORT = 1001
        const val NOTIFICATION_ID_RESULT = 1002

        // Nouvel id pour une notification push.
        const val NOTIFICATION_ID_PUSH = 1003
    }
}
```
*Source : `3. Demo Firebase.md` (§3)* — `R.drawable.baseline_local_movies_24` doit exister (vector asset) ; sinon utiliser `R.drawable.ic_launcher_foreground` comme dans la recette 1.

#### 3.4 Service : `service/DemoFilmsFireBaseMessagingService`

```kotlin
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import cstjean.mobile2.demofilms.util.NotificationHelper

class DemoFilmsFireBaseMessagingService : FirebaseMessagingService() {
    // Initialisation paresseuse du helper grâce au contexte du Service
    private val notificationHelper by lazy { NotificationHelper(this) }

    // Appelé lorsqu'un message push est reçu alors que l'app est au premier plan
    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)

        // Si le message contient une charge utile (payload) de notification
        remoteMessage.notification?.let { notification ->
            afficherNotificationPush(
                titre = notification.title ?: "Notification DemoFilms",
                corps = notification.body ?: "Nouveau contenu disponible"
            )
        }
    }

    override fun onRegistered(installationId: String) {
        super.onRegistered(installationId)
        Log.d("FCM", installationId)
    }

    private fun afficherNotificationPush(titre: String, corps: String) {
        val context = applicationContext // ou votre contexte

        // Vérification de la permission pour Android 13+
        val permissionCheck = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true // Sous Android 12 et inférieur, la permission est accordée par défaut
        }

        if (permissionCheck) {
            // On réutilise la logique d'affichage locale qu'on a vue précédemment !
            notificationHelper.afficherNotificationPush(titre, corps)
        } else {
            // Optionnel : La permission n'est pas accordée, on ne fait rien ou on log un avertissement
            Log.w("Notification", "Impossible d'afficher la notification : permission refusée.")
        }
    }
}
```
*Source : `3. Demo Firebase.md` (§4)* — Attention : titre de section `DemoFilmsFirebaseMessagingService`, mais classe `DemoFilmsFireBaseMessagingService` (B majuscule) ; le manifeste utilise le nom de la **classe**.
> Doute : `onRegistered(installationId)` est le code de la démo ; si la méthode n'est pas reconnue par la version de la bibliothèque, la démo prévoit le plan B de §3.7 (`FirebaseMessaging.getInstance().token`) pour obtenir le jeton.

#### 3.5 Manifeste (dans la balise `application`)

```xml
<service
    android:name=".service.DemoFilmsFireBaseMessagingService"
    android:exported="false">
    <intent-filter>
        <action android:name="com.google.firebase.MESSAGING_EVENT" />
    </intent-filter>
</service>
```
*Source : `3. Demo Firebase.md` (§5)* — + `POST_NOTIFICATIONS` et `INTERNET` déjà déclarées (recettes 1 et 2).

#### 3.6 `DemoFilmsApplication` : créer le canal au démarrage

```kotlin
class DemoFilmsApplication : Application() {
    // ...

    override fun onCreate() {
        super.onCreate()

        // Initialisation du canal de notification via le Helper
        NotificationHelper(this).creerCanalPush()
    }
}
```
*Source : `3. Demo Firebase.md` (§6)*

#### 3.7 `MainActivity` : demander la permission au lancement

```kotlin
// (ajout : liaison selon le style du prof) — imports nécessaires
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.google.firebase.messaging.FirebaseMessaging
```
```kotlin
class MainActivity : ComponentActivity() {
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        // On ne fait strictement rien si c'est accordé.
        // Optionnel : on peut éventuellement gérer le refus si besoin, ou tout ignorer.
        if (!isGranted) {
            // (Optionnel) Rien ou simple log
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Vérifier et demander la permission au démarrage (uniquement pour Android 13+)
        verifierEtDemanderPermissionNotification()

        // Si le jeton n'apparaît pas dans les logs (démo §8) :
        FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
            Log.d("FCM_TOKEN", "Mon token : $token")
        }

        // ... (reste existant : enableEdgeToEdge() + setContent { DemoFilmsTheme { DemoFilmsApp() } })
    }

    private fun verifierEtDemanderPermissionNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
```
*Source : `3. Demo Firebase.md` (§7 + bloc `FirebaseMessaging` de §8)*

> Différence avec le cours 09 : dans une **Activity**, on utilise `registerForActivityResult(...)` (propriété de la classe) ; dans un **Composable**, `rememberLauncherForActivityResult(...)`.

#### 3.8 Tester l'envoi
1. Lancer l'app, accepter la permission, **copier le jeton** dans le Logcat (`FCM` ou `FCM_TOKEN`).
2. Console Firebase → votre projet → section **« DevOps et engagement »** → **« Messaging »**.
3. **« Créer ma première campagne »** → **« Messages Firebase Notifications »**.
4. Saisir **titre** et **texte** → **« Envoyer un message de test »** → coller le jeton → **« Test »**.
5. La notification apparaît sur l'émulateur.

*Source : `3. Demo Firebase.md` (§8)*

#### 3.9 Checklist
- [ ] App ajoutée dans la console Firebase (étapes de l'assistant suivies).
- [ ] `firebase-messaging` dans `libs.versions.toml` + `implementation(libs.firebase.messaging)`.
- [ ] `creerCanalPush()` + `afficherNotificationPush()` + `CHANNEL_PUSH_ID` + `NOTIFICATION_ID_PUSH` dans `NotificationHelper`.
- [ ] Classe dérivée de `FirebaseMessagingService` avec `onMessageReceived`.
- [ ] `<service>` + `intent-filter` `com.google.firebase.MESSAGING_EVENT` dans le manifeste.
- [ ] Canal créé dans `Application.onCreate()`.
- [ ] Permission `POST_NOTIFICATIONS` demandée au démarrage dans `MainActivity`.
- [ ] Jeton récupéré et message de test envoyé.

#### 3.10 Erreurs courantes
- Aucune notification → permission jamais accordée (le push n'a pas lieu), canal non créé, ou service mal déclaré (nom de classe, `intent-filter`).
- Erreur de build Firebase → configuration de l'assistant Firebase incomplète (fichier de configuration / plugin) ; dépendance sans version sans BoM.
- Icône introuvable → `R.drawable.baseline_local_movies_24` non créée.
- Confondre **jeton FCM** (appareil) et **jeton d'authentification** (utilisateur).
- Pas de jeton dans les logs → ajouter le bloc `FirebaseMessaging.getInstance().token.addOnSuccessListener { ... }`.
