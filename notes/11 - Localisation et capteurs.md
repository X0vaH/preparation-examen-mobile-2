# 11 - Localisation et capteurs

**Sommaire**

- [Partie 1 — Théorie](#partie-1--théorie)
  - 1.1 Introduction et vie privée
  - 1.2 LocationManager vs Fused Location Provider
  - 1.3 Sources de position (GPS, Wi-Fi/réseau, Fused)
  - 1.4 Librairie Google Play services
  - 1.5 Permissions (COARSE, FINE, BACKGROUND)
  - 1.6 Lecture ponctuelle : `lastLocation` vs `getCurrentLocation`
  - 1.7 Lecture en continu : `LocationRequest.Builder`, `LocationCallback`, `requestLocationUpdates`
  - 1.8 Priorités
  - 1.9 Arrêt des mises à jour
  - 1.10 `callbackFlow` + `awaitClose` + `stateIn(WhileSubscribed(5000))`
  - 1.11 Calcul de distance (`Location.distanceBetween`)
  - 1.12 Tester dans l'émulateur
  - 1.13 Capteurs : catégories, `SensorManager`, `SensorEventListener`, cycle de vie, fréquences
  - 1.14 Accéléromètre, gyroscope, bruit et lissage, tests
  - 1.15 Ce qui n'est PAS dans le cours
  - 1.16 Questions d'examen possibles
- [Partie 2 — Pratique](#partie-2--pratique)
  - Recette 1 — GPS (Fused Location Provider) dans un projet squelette
  - Recette 1bis — Lecture ponctuelle (`getCurrentLocation` + `await()`), `lastLocation`, `maxUpdates`
  - Recette 2 — Capteur (accéléromètre : secousse + inclinaison)

> Sources : diapos `_texte_pdf/11-Localisation et capteurs.txt` + extraits de code/captures des diapos (`_images_pdf/11/`, transcrits ci-dessous avec *Source : diapo NNN*), démos `cours/11 - Localisation et capteurs/1. Demo localisation.md` et `2. Demo capteurs.md` (sources principales du code), guide de style `notes/00 - Guide de style du prof.md`.

---

## Partie 1 — Théorie

### 1.1 Introduction et vie privée

- Jusqu'ici, les applications interagissaient avec des serveurs, des utilisateurs et des BD. Un appareil mobile peut aussi interagir avec son **environnement** grâce à ses capteurs : **GPS, accéléromètre, gyroscope, magnétomètre (boussole)**, etc.
- La localisation sert entre autres à :
  - rechercher des adresses à proximité ;
  - enregistrer un trajet ;
  - offrir de la publicité ciblée.
- C'est **l'une des informations les plus personnelles qui existent**. Chaque décision technique (**précision, fréquence, durée**) est aussi une **décision de respect de la vie privée**.
- Dans la démo, l'écran d'explication dit à l'usager : « Votre position sert seulement à calculer la distance. Elle n'est ni conservée ni transmise. » → bonne pratique : expliquer **avant** de demander la permission.

### 1.2 Deux façons d'obtenir la position

| | `LocationManager` | Fused Location Provider |
|---|---|---|
| Fourni par | Le framework Android | Google Play services |
| Sources / batterie | À choisir soi-même (GPS, réseau) | Combine automatiquement les sources |
| Recommandation | À gérer soi-même | Optimisée — **choix par défaut** |
| Cas d'usage | Appareils **sans** services Google | Tous les autres |

- `LocationManager` vous oblige à **choisir vous-même** entre GPS et réseau.
- **Fused Location Provider** fait ce choix à votre place, avec de meilleurs résultats pour moins de batterie → **solution recommandée par Google**.
- Seule contrainte : dépend des **services Google Play** → absente sur certains appareils.
- Dans le code : client `FusedLocationProviderClient`, obtenu par `LocationServices.getFusedLocationProviderClient(this)` (*démo localisation, étape 6*).

### 1.3 D'où provient la position ?

| Source | Précision | Batterie | Remarques |
|---|---|---|---|
| **GPS** | Quelques mètres | **Coûteux** | Perte de signal fréquente (tunnel, sous-sol, etc.) |
| **Wi-Fi et réseau cellulaire** | Moins précis : quelques dizaines à plusieurs centaines de mètres | Peu coûteux | Fonctionne bien **à l'intérieur** |
| **Fused** | Selon la précision demandée | Optimisé | Choisit et combine ; **c'est à nous d'indiquer le niveau de précision** (priorité) |

### 1.4 Librairie

Fused Location Provider dépend des services Google Play → il faut l'ajouter dans le `build.gradle (App)` : `com.google.android.gms:play-services-location` (version `21.4.0` dans la démo). Code exact en Partie 2, étape 1.

*Source : diapo 007* — `gradle/libs.versions.toml` (identique à la démo) :
```toml
[versions]
playServicesLocation = "21.4.0"

[libraries]
play-services-location = {
    group = "com.google.android.gms",
    name = "play-services-location",
    version.ref = "playServicesLocation"
}
```
(La diapo ne montre que le `toml` ; la ligne `implementation(libs.play.services.location)` vient de la démo.)

### 1.5 Permissions

| Permission | Précision |
|---|---|
| `ACCESS_COARSE_LOCATION` | Approximative (quelques centaines de mètres) |
| `ACCESS_FINE_LOCATION` | Précise (GPS) |
| `ACCESS_BACKGROUND_LOCATION` | Localisation lorsque l'application est **fermée** (arrière-plan) |

Points clés :
- COARSE et FINE sont **de type dangereux** → déclarées dans le manifeste **ET** demandées à l'exécution.
- **Depuis Android 12**, quand on demande la position précise, l'usager voit un choix **précise ou approximative**. Il peut refuser la précision tout en acceptant l'approximation.
- Les applis n'ayant que la position approximative peuvent recevoir des positions **plus lentes et volontairement imprécises** → **votre application doit fonctionner dans les deux cas** (la démo affiche « Position approximative : les distances sont indicatives. »).
- Pour la demande : même mécanisme qu'auparavant (`rememberLauncherForActivityResult`), mais avec le contrat **`ActivityResultContracts.RequestMultiplePermissions()`**, qui reçoit un **tableau** de permissions (`arrayOf(...)`) et renvoie une `Map<String, Boolean>`.
- **On demande les deux (FINE + COARSE) ensemble** : c'est ce qui permet au système d'afficher le choix précis/approximatif.

*Source : diapo 008* — capture de la boîte de dialogue système (Android 12+) : « Allow **GestionFilms** to access this device's location? », avec deux cartes à choisir **Precise** (cochée) / **Approximate**, puis trois boutons : **While using the app**, **Only this time**, **Don't allow**.

*Source : diapo 009* — demande des deux permissions :
```kotlin
val lanceur = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestMultiplePermissions()
) { resultats ->
    val precise = resultats[Manifest.permission.ACCESS_FINE_LOCATION] == true
    val approx = resultats[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    // ...
}

Button(onClick = {
    lanceur.launch(
        arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
    )
}) {
    Text("Activer la localisation")
}
```
→ `resultats` est une `Map<String, Boolean>` : on la lit avec `resultats[permission] == true` (le `== true` gère le `Boolean?`). La démo (Recette 1, étape 8) fait la même chose en convertissant vers l'enum `PermissionLocalisation`.
- Vérifier l'état actuel : `ContextCompat.checkSelfPermission(contexte, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED` (*démo, fonction `etatInitial`*).

**Arrière-plan (`ACCESS_BACKGROUND_LOCATION`)** :
- Google Play examine ces demandes **de près**.
- **Depuis Android 11** : à demander **séparément, après** la permission de premier plan.
- Alternative : un **service foreground de type `location`** avec une **notification visible** (comme Google Maps).
- Suivre l'usager quand l'appli est fermée = **la forme la plus intrusive** de localisation.
- (Pas de code dans la démo pour ceci : théorie seulement.)

### 1.6 Lecture ponctuelle

| | `lastLocation` | `getCurrentLocation` |
|---|---|---|
| Vitesse | **Instantanée** | Interroge pour obtenir la position actuelle (prend du temps) |
| Risque | Peut retourner **`null`** si l'appareil n'a rien en mémoire, ou une position **vieille de plusieurs heures** | Position fraîche |

- Comme en C#, les API de Google retournent des **`Task`**, pas des fonctions `suspend` : l'extension **`await()`** les relie aux coroutines.
*Source : diapo 011* — lecture ponctuelle avec `getCurrentLocation` + `await()` :
```kotlin
@SuppressLint("MissingPermission") // La permission est vérifiée avant l'appel
suspend fun positionActuelle(client: FusedLocationProviderClient): Location? =
    client.getCurrentLocation(
        Priority.PRIORITY_BALANCED_POWER_ACCURACY,
        CancellationTokenSource().token
    ).await()
```
- `getCurrentLocation(priorité, jeton d'annulation)` retourne une `Task<Location>` ; **`.await()`** la transforme en appel `suspend` → la fonction doit être **`suspend`** (appelée depuis une coroutine, ex. `viewModelScope.launch`).
- Le résultat est **`Location?`** (nullable) → gérer le `null`.
- `CancellationTokenSource().token` : 2ᵉ argument obligatoire (jeton permettant d'annuler la requête).
- La diapo utilise `PRIORITY_BALANCED_POWER_ACCURACY` → sur l'**émulateur**, risque de position en Californie (voir 1.8) : passer à `PRIORITY_HIGH_ACCURACY` pour tester.
- **`lastLocation`** : aucune diapo ni démo ne montre son code (seulement le texte de la diapo 11). Recette 1bis en Partie 2.
- La démo n'utilise que la **lecture en continu** ; la lecture ponctuelle n'existe que dans la diapo 11.

### 1.7 Lecture en continu

On décrit une requête avec un **`LocationRequest.Builder`**, on fournit un **callback** (`LocationCallback`, méthode `onLocationResult`) qui reçoit les positions, et on démarre avec `client.requestLocationUpdates(requete, callback, Looper.getMainLooper())`.

| Paramètre | Signification |
|---|---|
| `10_000L` (2ᵉ argument du Builder) | Intervalle **souhaité** de 10 s entre chaque position |
| `setMinUpdateIntervalMillis(5_000L)` | Intervalle **minimal** explicite — barrière de sécurité (pas plus vite que 5 s) |
| `setMinUpdateDistanceMeters(20f)` | Pas de nouvelle mise à jour tant que l'appareil ne s'est pas déplacé d'au moins 20 m |
| `maxUpdates` / `duration` | S'arrête après N positions ou après un temps (mentionné en texte dans la diapo 12 ; **aucun code** ni dans l'image de la diapo ni dans la démo) |

*Source : diapo 012* :
```kotlin
val requete = LocationRequest.Builder(
    Priority.PRIORITY_BALANCED_POWER_ACCURACY,
    10_000L // Intervalle souhaité : 10 s
)
    .setMinUpdateIntervalMillis(5_000L)
    .setMinUpdateDistanceMeters(20f)
    .build()

val rappel = object : LocationCallback() {

    override fun onLocationResult(resultat: LocationResult) {
        val position = resultat.lastLocation
        // Utiliser la position
    }
}

client.requestLocationUpdates(
    requete,
    rappel,
    Looper.getMainLooper()
)
```
- Builder : **1ᵉʳ argument = priorité, 2ᵉ = intervalle souhaité** (ms).
- `requestLocationUpdates(requête, callback, Looper)` : 3 arguments.
- ⚠️ Diapo = `PRIORITY_BALANCED_POWER_ACCURACY` ; démo = `PRIORITY_HIGH_ACCURACY` (pour l'émulateur). Les deux sont « du prof » : HIGH pour tester sur émulateur, BALANCED justifiable en théorie.

Dans le callback : `resultat.lastLocation?.let { trySend(it) }` (`LocationResult.lastLocation` = dernière position du lot reçu — à ne pas confondre avec `client.lastLocation` de la lecture ponctuelle).

### 1.8 Priorités (`Priority.*`)

| Priorité | Comportement |
|---|---|
| `PRIORITY_HIGH_ACCURACY` | Utilise le **GPS**. Très précis mais **gourmand** |
| `PRIORITY_BALANCED_POWER_ACCURACY` | **Compromis** (quelques centaines de mètres) |
| `PRIORITY_LOW_POWER` | Très **économe**, grossier |
| `PRIORITY_PASSIVE` | **Aucune demande** : reçoit les positions demandées par **d'autres** applications |

- Choisir la priorité qui correspond le plus au besoin (une appli **météo** n'a pas besoin de `HIGH_ACCURACY`). Faire des tests pour trouver le meilleur compromis.
- **Émulateur** : éviter `PRIORITY_BALANCED_POWER_ACCURACY` (utilise parfois le Wi-Fi → position = **siège social de Google en Californie**). La démo utilise donc `PRIORITY_HIGH_ACCURACY` (commentaire : « Sinon, PRIORITY_BALANCED_POWER_ACCURACY est plus adéquat »).

### 1.9 Arrêt de la lecture

- Quand la lecture n'est plus utile, **il faut arrêter les mises à jour** : `client.removeLocationUpdates(callback)`.
- Un oubli affecte largement la batterie → l'usager qui s'en rend compte **désinstalle** l'application.

### 1.10 Utiliser un Flow (`callbackFlow`)

- Possible **et même souhaitable** : l'interface se met à jour automatiquement.
- `callbackFlow { ... }` transforme une API à callback en `Flow` : dans le callback on fait `trySend(valeur)`.
- Le bloc **`awaitClose { ... }`** s'exécute quand **plus personne n'écoute** → on y arrête les mises à jour (`removeLocationUpdates` / `unregisterListener`). Il est **obligatoire** dans un `callbackFlow`.
- Combiné avec **`stateIn`** et **`SharingStarted.WhileSubscribed(5000)`** dans le ViewModel, la localisation s'arrête **automatiquement** quand l'écran disparaît (5 s après la fin de la collecte), sans qu'on ait à y penser.
*Source : diapo 015* — version « diapo » (la requête est reçue en paramètre) :
```kotlin
fun positions(
    client: FusedLocationProviderClient,
    requete: LocationRequest
): Flow<Location> = callbackFlow {

    val rappel = object : LocationCallback() {
        override fun onLocationResult(resultat: LocationResult) {
            resultat.lastLocation?.let { trySend(it) }
        }
    }

    client.requestLocationUpdates(
        requete,
        rappel,
        Looper.getMainLooper()
    )

    awaitClose {
        client.removeLocationUpdates(rappel)
    }
}
```
→ Même squelette que `FusedLocationRepository.positions()` de la démo (Recette 1, étape 4), qui elle construit la requête **dans** le `callbackFlow` et ajoute `@SuppressLint` + logs. Structure à retenir : **callback → `trySend` ; `requestLocationUpdates` ; `awaitClose { removeLocationUpdates }`**.

- `@SuppressLint("MissingPermission")` sur la fonction : la vérification des permissions est **déléguée en amont à l'interface** (« la porte des permissions »).
- Dans le ViewModel de la démo :
  - `MutableStateFlow(false)` `_permissionAccordee` ; le flux GPS ne s'active **que** si elle passe à `true`, grâce à **`flatMapLatest`** (nécessite `@OptIn(ExperimentalCoroutinesApi::class)`).
  - `.onStart { emit(null) }` → émet `null` au départ (position inconnue = chargement).
  - `.catch { ... emit(null) }` → erreur « Position indisponible ».
  - `combine(cinemas, positions, _erreur) { ... }` → construit le `UiState`.

### 1.11 Calcul de distance

`Location.distanceBetween(lat1, lon1, lat2, lon2, resultat)` remplit un `FloatArray(1)` avec la distance **en mètres** → diviser par `1000.0` pour des km (*démo, fonction `distanceKm`*). Tri : `.sortedBy { it.distanceKm ?: Double.MAX_VALUE }` (les distances inconnues à la fin).

### 1.12 Tester la localisation dans l'émulateur

- **Contrôles étendus (⋯) → Location** : position unique (Set Location), ou **itinéraire** (fichier GPX/KML) avec vitesse.
- *Source : diapo 016* — capture de la fenêtre « Extended Controls » de l'émulateur (Pixel 10) :

  | Zone | Contenu |
  |---|---|
  | Menu de gauche | Displays, Cellular, Battery, Camera, **Location** (sélectionné), Phone, Directional pad, Microphone, Fingerprint, **Virtual sensors**, Bug report, Record and Playback, Google Play, Settings, Help |
  | Onglets | **Single points** / **Routes** (itinéraire) |
  | Centre | Carte avec barre de recherche (« Cégep de Saint-Jean-sur-Richelieu », 45.297378, -73.268738) ; interrupteur **Enable GPS signal** |
  | Droite | **Saved points** : Cégep (45.2974, -73.2687), Montréal (45.5019, -73.5674), MSH (45.5640, -73.1790) ; boutons **Import GPX/KML** et **SET LOCATION** |

  → Procédure : chercher/cliquer un point sur la carte (ou un point sauvegardé) → **SET LOCATION**. **Virtual sensors** (même fenêtre) sert aux capteurs.
- Éviter `PRIORITY_BALANCED_POWER_ACCURACY` (Californie).
- Les logs de la démo (`Log.d("Localisation", "Démarrage des mises à jour")` / `"Arrêt des mises à jour"`) permettent de vérifier dans Logcat que le GPS s'arrête bien.

### 1.13 Capteurs

**Catégories :**

| Mouvement | Position | Environnement |
|---|---|---|
| Accéléromètre | Magnétomètre | Lumière |
| Gyroscope | Rotation | Pression |
| | GPS | Proximité |
| | | Température |

Le cours se concentre sur deux capteurs de mouvement : **accéléromètre** (détecter un mouvement brusque) et **gyroscope** (effet sur une image). Objectif : le **mécanisme général** ; chaque capteur demande un minimum de recherche.

**`SensorManager`** : point d'entrée. Obtenu par `contexte.getSystemService(SensorManager::class.java)`.
- `getDefaultSensor(Sensor.TYPE_ACCELEROMETER)` retourne le capteur **ou `null` s'il n'existe pas** → **gérer le `null`** (on ne peut pas présumer que tous les appareils ont le capteur). Démo : `?: return@flow`.

*Source : diapo 020* :
```kotlin
val gestionnaire = contexte.getSystemService(SensorManager::class.java)

val accelerometre: Sensor? =
    gestionnaire.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

if (accelerometre == null) {
    // Cet appareil n'a pas d'accéléromètre : désactiver la fonction
}
```

**`SensorEventListener`** : pour recevoir les données.
- Deux méthodes : `onSensorChanged(evenement: SensorEvent)` (appelée à chaque mesure, avec un **tableau de valeurs** `evenement.values`) et `onAccuracyChanged(capteur, precision)` (vide dans la démo).
- On l'**enregistre** auprès du `SensorManager` pour **un capteur et une fréquence** : `registerListener(ecouteur, capteur, delai)` ; on le **désenregistre** : `unregisterListener(ecouteur)`.
- ⚠️ **Le système réutilise le tableau `values`** : si on stocke la référence plutôt qu'une copie, les données changent → démo : `trySend(evenement.values.clone())`.

*Source : diapo 021* — écouteur « classique » (sans Flow) :
```kotlin
val ecouteur = object : SensorEventListener {

    override fun onSensorChanged(evenement: SensorEvent) {
        val (x, y, z) = evenement.values
        // Utiliser x, y, z
    }

    override fun onAccuracyChanged(capteur: Sensor, precision: Int) { }
}

gestionnaire.registerListener(
    ecouteur,
    accelerometre,
    SensorManager.SENSOR_DELAY_NORMAL
)
```
- `val (x, y, z) = evenement.values` : déstructuration du `FloatArray` (index 0, 1, 2).
- `registerListener(écouteur, capteur, fréquence)` : 3 arguments. Dans cette version sans Flow, il faut appeler soi-même `unregisterListener(ecouteur)` (ex. `onPause`).

*Source : diapo 022* — version `callbackFlow` (désinscription automatique) :
```kotlin
fun SensorManager.valeurs(
    capteur: Sensor,
    delai: Int = SensorManager.SENSOR_DELAY_UI
): Flow<FloatArray> = callbackFlow {

    val ecouteur = object : SensorEventListener {

        override fun onSensorChanged(e: SensorEvent) {
            trySend(e.values.clone())
        }

        override fun onAccuracyChanged(s: Sensor, p: Int) { }
    }

    registerListener(ecouteur, capteur, delai)

    awaitClose {
        unregisterListener(ecouteur)
    }
}
```
→ Identique à la démo (Recette 2, étape 1) **sauf la fréquence par défaut** : diapo = `SENSOR_DELAY_UI`, démo = `SENSOR_DELAY_GAME`.

**Cycle de vie :**
- Un capteur oublié continue de consommer de la batterie.
- Classique : s'inscrire dans **`onResume`**, se désinscrire dans **`onPause`**.
- Avec `callbackFlow` : désinscription **automatique** (`awaitClose { unregisterListener(...) }`) quand l'interface cesse de collecter. Dans la démo, côté Compose : `LaunchedEffect(lifecycleOwner) { lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) { ... collect { } } }` → collecte seulement quand l'écran est visible.

**Fréquences d'échantillonnage :**

| Constante | Environ |
|---|---|
| `SENSOR_DELAY_NORMAL` | 5 mesures/s |
| `SENSOR_DELAY_UI` | ~16 mesures/s |
| `SENSOR_DELAY_GAME` | ~50 mesures/s |
| `SENSOR_DELAY_FASTEST` | Aussi vite que possible |

- Plus la fréquence est haute, plus ça consomme → choisir **la plus basse qui répond au besoin** (ex. secousse : `NORMAL` ou `UI` suffit largement).
- `SENSOR_DELAY_FASTEST` : cas spécialisés ; **depuis Android 12, exige une permission déclarée**.
- ⚠️ Divergence : les diapos recommandent NORMAL/UI pour la secousse (et le code de la diapo 022 met `SENSOR_DELAY_UI` par défaut ; la diapo 021 utilise `SENSOR_DELAY_NORMAL`), mais la démo utilise `SENSOR_DELAY_GAME` par défaut partout (« Uniformisé à SENSOR_DELAY_GAME par défaut »). À l'examen, reproduire la démo ; savoir justifier la théorie.

### 1.14 Accéléromètre, gyroscope, bruit

**Accéléromètre**
- Mesure l'accélération selon **x, y, z en m/s²**. Les axes sont **ceux de l'appareil**.
- **Inclut la gravité** : téléphone posé sur la table ≈ **9,8 m/s² vers le haut**.
- Secousse : calculer la **magnitude** et la **diviser par la gravité** → **1 = immobile**. Démo : `sqrt(x² + y² + z²) / SensorManager.GRAVITY_EARTH`, seuil `seuilG = 2.5f`, anti-rebond `delaiMs = 1000L` avec `SystemClock.elapsedRealtime()`.

*Source : diapo 024* :
```kotlin
val force = sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH

if (force > 2.5f) {
    // Secousse détectée
}
```
(La diapo n'a pas d'anti-rebond ; la démo ajoute `delaiMs` pour éviter plusieurs détections pour une même secousse.)

**Gyroscope**
- Mesure la **vitesse de rotation** autour des 3 axes, en **radians par seconde** ; immobile → valeurs proches de 0.
- Répond à : « à quelle vitesse l'appareil tourne-t-il ? »
- Accéléromètre et gyroscope sont **complémentaires** ; les applis sérieuses (réalité augmentée, navigation) les **combinent**. Android offre des **capteurs « virtuels »** qui font cette fusion, ex. **accélération linéaire** (retire la gravité).

| | Accéléromètre | Gyroscope |
|---|---|---|
| Mesure | Accélération (x, y, z) | Vitesse de rotation (x, y, z) |
| Unité | m/s² | rad/s |
| Au repos | ≈ 9,8 (gravité incluse) | ≈ 0 |
| Usage démo | Secousse + inclinaison (parallaxe) | — |

> ⚠️ Divergence : les diapos annoncent le **gyroscope** pour l'effet sur l'image, mais la démo calcule l'**inclinaison** (parallaxe de l'affiche) avec l'**accéléromètre** (`Sensor.TYPE_ACCELEROMETER`, écart par rapport à une valeur de base `baseX`/`baseY`). Suivre la démo.

**Bruit et lissage**
- Chaque mesure contient du **bruit** : la donnée brute saute sans arrêt.
- Lissage simple qui **garde une part de l'ancienne valeur** ; compromis **stabilité / réactivité**. Plus **alpha** est grand, plus c'est lisse, mais plus la réaction est lente.
```kotlin
val alpha = 0.8f

valeurLissee = alpha * valeurLissee + (1 - alpha) * nouvelleValeur
```
*Source : diapo 026*
- Démo : `lisse = lisse * 0.85f + cible * 0.15f` (même formule avec alpha = 0,85).

**Tester les capteurs**
- Émulateur : **Contrôles étendus → Virtual sensors** (incliner, tourner, secouer).
- **Appareil physique indispensable** pour valider le comportement réel (bruit, sensibilité).
- **Toujours tester le cas « capteur absent »**.

### 1.15 Ce qui n'est PAS dans le cours

Le **géocodage** (adresse ↔ coordonnées) et les **cartes** (Google Maps dans Compose) **ne sont ni dans les diapos ni dans les démos**. Le magnétomètre, la lumière, etc. sont seulement nommés. Ne pas inventer de code pour ces sujets.

### 1.16 Questions d'examen possibles

1. **Différence LocationManager / Fused Location Provider ?** — LocationManager (framework) : on choisit soi-même GPS ou réseau. Fused (Google Play services) : combine automatiquement les sources, meilleur résultat pour moins de batterie ; recommandé, mais absent sans services Google.
2. **Avantages/inconvénients GPS vs Wi-Fi/réseau ?** — GPS : quelques mètres, coûteux, perd le signal (tunnel, sous-sol). Wi-Fi/réseau : dizaines à centaines de mètres, peu coûteux, fonctionne à l'intérieur.
3. **Quelles permissions pour la localisation ? Type ?** — `ACCESS_COARSE_LOCATION` (approx.) et `ACCESS_FINE_LOCATION` (précise) ; dangereuses → manifeste + demande à l'exécution.
4. **Pourquoi demander FINE et COARSE ensemble ?** — Pour que le système (Android 12+) affiche le choix précise/approximative.
5. **Quel contrat pour demander plusieurs permissions ?** — `ActivityResultContracts.RequestMultiplePermissions()`, lancé avec `arrayOf(...)` ; le résultat est une Map permission → Boolean.
6. **L'usager n'accorde que COARSE : que faire ?** — L'appli doit fonctionner quand même (positions possiblement plus lentes et imprécises) ; ex. avertir que les distances sont indicatives.
7. **`ACCESS_BACKGROUND_LOCATION` : règles ?** — Pour l'appli fermée ; depuis Android 11 demandée séparément après la permission de premier plan ; examinée de près par Google Play ; alternative : service foreground de type location avec notification visible.
8. **`lastLocation` vs `getCurrentLocation` ?** — lastLocation : instantané mais peut être null ou vieux de plusieurs heures. getCurrentLocation : interroge pour la position actuelle. Les deux retournent une `Task` → `await()` pour les coroutines.
9. **Rôle de `setMinUpdateIntervalMillis` et `setMinUpdateDistanceMeters` ?** — Intervalle minimal (barrière de sécurité) ; distance minimale de déplacement avant une nouvelle mise à jour.
10. **Quelle priorité pour une appli météo ? Pourquoi pas HIGH_ACCURACY ?** — BALANCED ou LOW_POWER : pas besoin de précision au mètre ; HIGH_ACCURACY utilise le GPS, gourmand.
11. **Qu'est-ce que `PRIORITY_PASSIVE` ?** — Aucune demande : reçoit les positions demandées par d'autres applis.
12. **Pourquoi la démo utilise HIGH_ACCURACY ?** — Sur l'émulateur, BALANCED peut utiliser le Wi-Fi et donner la position du siège de Google en Californie.
13. **Rôle de `awaitClose` dans un `callbackFlow` ?** — S'exécute quand plus personne n'écoute ; on y arrête les mises à jour (`removeLocationUpdates` / `unregisterListener`).
14. **Rôle de `WhileSubscribed(5000)` ?** — Le flux amont reste actif tant qu'il y a un collecteur, et s'arrête 5 s après le dernier → GPS coupé automatiquement quand l'écran disparaît.
15. **Pourquoi `@SuppressLint("MissingPermission")` ?** — La vérification de permission est faite en amont par l'interface ; on fait taire l'avertissement de l'IDE.
16. **Que retourne `getDefaultSensor` si le capteur n'existe pas ?** — `null` ; il faut le gérer.
17. **Pourquoi `evenement.values.clone()` ?** — Le système réutilise le tableau ; garder la référence ferait changer les données.
18. **Où s'inscrire/se désinscrire d'un capteur ?** — Classique : onResume / onPause. Avec callbackFlow : automatique via awaitClose quand la collecte s'arrête (`repeatOnLifecycle(STARTED)`).
19. **Les 4 fréquences ? Laquelle pour une secousse ?** — NORMAL (~5/s), UI (~16/s), GAME (~50/s), FASTEST (max, permission déclarée depuis Android 12). Secousse : NORMAL ou UI suffit.
20. **Comment détecter une secousse ?** — Magnitude `sqrt(x²+y²+z²)` / gravité (1 = immobile) ; si > seuil (2,5 g dans la démo) et assez de temps écoulé depuis la dernière (1000 ms) → secousse.
21. **Différence accéléromètre / gyroscope ?** — Accélération en m/s² (gravité incluse, ≈ 9,8 au repos) vs vitesse de rotation en rad/s (≈ 0 au repos). Complémentaires.
22. **Comment réduire le bruit ? Effet d'alpha ?** — Lissage : `lisse = lisse * alpha + cible * (1 - alpha)` ; alpha grand = plus lisse mais plus lent.
23. **Comment tester GPS / capteurs dans l'émulateur ?** — Contrôles étendus → Location (Set Location, GPX/KML) / Virtual sensors ; valider sur appareil réel ; tester le capteur absent.
24. **Écrire une fonction qui obtient la position actuelle une seule fois.** — `suspend fun positionActuelle(client: FusedLocationProviderClient): Location? = client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, CancellationTokenSource().token).await()` avec `@SuppressLint("MissingPermission")` (diapo 011).
25. **Pourquoi la fonction avec `await()` doit-elle être `suspend` ? Pourquoi retourne-t-elle `Location?`** — `await()` suspend la coroutine jusqu'à la fin de la `Task` ; la position peut être `null`.
26. **Quels sont les deux arguments de `getCurrentLocation` ?** — Une priorité (`Priority.*`) et un jeton d'annulation (`CancellationTokenSource().token`).
27. **Ordre des arguments de `LocationRequest.Builder(...)` et de `requestLocationUpdates(...)` ?** — Builder(priorité, intervalle souhaité en ms) ; requestLocationUpdates(requête, callback, `Looper.getMainLooper()`) (diapo 012).
28. **Quelles options voit l'usager dans la boîte de permission (Android 12+) ?** — Precise / Approximate, puis « While using the app », « Only this time », « Don't allow » (diapo 008).
29. **Comment lire le résultat de `RequestMultiplePermissions` ?** — `resultats[Manifest.permission.ACCESS_FINE_LOCATION] == true` (Map nullable → `== true`) (diapo 009).
30. **Comment récupérer x, y, z dans `onSensorChanged` ?** — `val (x, y, z) = evenement.values` (diapo 021) ; pour les envoyer dans un Flow : `trySend(e.values.clone())` (diapo 022).
31. **Compléter un `callbackFlow` de capteur ou de localisation (code à trous).** — Capteur : `registerListener(ecouteur, capteur, delai)` + `awaitClose { unregisterListener(ecouteur) }` ; GPS : `requestLocationUpdates(requete, rappel, Looper.getMainLooper())` + `awaitClose { client.removeLocationUpdates(rappel) }` (diapos 015 et 022).

---

## Partie 2 — Pratique

> Conventions : paquet de la démo = `cstjean.mobile2.demofilms`. Dans un squelette d'examen, **remplacer** par le paquet du projet et `DemoFilmsApplication` par la classe Application du projet.

### Recette 1 — GPS (Fused Location Provider)

Ordre : dépendance → manifeste → repository de localisation (`callbackFlow`) → Application → UiState → ViewModel → écran (permission) → route/NavHost → tester.

#### Étape 1 — Dépendance

*Source : démo localisation, étape 1* — `gradle/libs.versions.toml` :
```toml
[versions]
...
playServicesLocation = "21.4.0"

[libraries]
...
play-services-location = { group = "com.google.android.gms", name = "play-services-location", version.ref = "playServicesLocation" }
```

*Source : démo localisation, étape 1* — `build.gradle.kts (Module :app)` :
```kotlin
dependencies {
    ...
    implementation(libs.play.services.location)
}
```
→ **Sync Now** (synchroniser Gradle).

#### Étape 2 — Manifeste

*Source : démo localisation, étape 2* — `AndroidManifest.xml`, **au-dessus** de `<application>` :
```xml
<!-- Permissions pour la localisation -->
<uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />
<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
```
Si on crée une classe Application (étape 5) et qu'elle n'est pas déjà déclarée : `android:name=".DemoFilmsApplication"` dans `<application>` (*guide de style §5*).

#### Étape 3 — Modèle (si l'exercice compare à des lieux)

*Source : démo localisation, étape 3* — `data/cinema/Cinema.kt` :
```kotlin
data class Cinema(
    val nom: String,
    val ville: String,
    val latitude: Double,
    val longitude: Double
)

data class CinemaProche(
    val cinema: Cinema,
    val distanceKm: Double?   // null tant que la position est inconnue
)
```

*Source : démo localisation, étape 4* — `repository/ICinemaRepository.kt` :
```kotlin
import cstjean.mobile2.demofilms.data.cinema.Cinema
import kotlinx.coroutines.flow.Flow

interface ICinemaRepository {
    fun observerCinemas(): Flow<List<Cinema>>
}
```

*Source : démo localisation, étape 4 (liste raccourcie ici ; la démo contient 50 cinémas)* — `repository/FakeCinemaRepository.kt` :
```kotlin
import cstjean.mobile2.demofilms.data.cinema.Cinema
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

class FakeCinemaRepository : ICinemaRepository {
    // Cinémas fictifs. Coordonnées approximatives du centre de chaque ville.
    private val cinemas = listOf(
        Cinema("Cinéma RGFM Beloeil", "Belœil", 45.5926, -73.2035),
        Cinema("Cineplex Odeon Saint-Bruno", "Saint-Bruno-de-Montarville", 45.5225, -73.3431),
        Cinema("Cinéma RGFM Saint-Hyacinthe", "Saint-Hyacinthe", 45.6231, -72.9482),
        Cinema("Ciné Starz Longueuil", "Longueuil", 45.5310, -73.5180),
        Cinema("Cinéma du Parc", "Montréal", 45.5105, -73.5750),
        Cinema("Cinéma Capitol Saint-Jean", "Saint-Jean-sur-Richelieu", 45.3044, -73.2511),
        Cinema("Cinéma Cartier", "Québec", 46.8045, -71.2341)
        // ... (voir la démo pour la liste complète)
    )

    override fun observerCinemas(): Flow<List<Cinema>> = flowOf(cinemas)
}
```

#### Étape 4 — Repository de localisation (LE cœur de l'exercice)

*Source : démo localisation, étape 5* — `repository/FusedLocationRepository.kt` :
```kotlin
import android.annotation.SuppressLint
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationResult
import android.location.Location
import android.os.Looper
import android.util.Log
import com.google.android.gms.location.Priority
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class FusedLocationRepository(
    private val client: FusedLocationProviderClient
) {
    // Annotation pour ignorer l'avertissement de l'IDE :
    // La vérification des permissions est déléguée en amont à l'interface utilisateur
    // (la porte des permissions).
    @SuppressLint("MissingPermission")
    fun positions(): Flow<Location> = callbackFlow {

        // 1. Configuration de la requête de localisation
        val requete = LocationRequest.Builder(
            // PRIORITY_HIGH_ACCURACY force l'utilisation du GPS simulé.
            // Essentiel sur l'émulateur pour éviter d'utiliser le Wi-Fi/IP qui renvoie
            // la position par défaut (Californie). Sinon, PRIORITY_BALANCED_POWER_ACCURACY
            // est plus adéquat.
            Priority.PRIORITY_HIGH_ACCURACY,
            10_000L // Intervalle cible en millisecondes (10 secondes)
        )
            .setMinUpdateIntervalMillis(5_000L) // Intervalle minimal rapide (5 secondes)
            .setMinUpdateDistanceMeters(20f)    // Distance minimale en mètres avant de déclencher une mise à jour
            .build()

        // 2. Définition du callback pour écouter les mouvements en continu
        val callback = object : LocationCallback() {
            override fun onLocationResult(resultat: LocationResult) {
                // Dès qu'une nouvelle position est reçue, on la pousse (met en cache/émet) dans le Flow
                resultat.lastLocation?.let { trySend(it) }
            }
        }

        // 3. Démarrage effectif de l'écoute auprès du client de services de localisation
        Log.d("Localisation", "Démarrage des mises à jour")
        client.requestLocationUpdates(requete, callback, Looper.getMainLooper())

        // 4. Bloc de nettoyage obligatoire avec callbackFlow :
        // S'exécute automatiquement lorsque le Flow n'a plus d'observateurs actifs (grâce au WhileSubscribed).
        // C'est ce qui garantit l'économie de la batterie en coupant le GPS.
        awaitClose {
            Log.d("Localisation", "Arrêt des mises à jour")
            client.removeLocationUpdates(callback)
        }
    }
}
```

#### Étape 5 — Application (injection sans Hilt)

*Source : démo localisation, étape 6* — `DemoFilmsApplication.kt` :
```kotlin
class DemoFilmsApplication : Application() {
    // ...
    val cinemaRepository: ICinemaRepository by lazy { FakeCinemaRepository() }

    val locationRepository: FusedLocationRepository by lazy {
        FusedLocationRepository(LocationServices.getFusedLocationProviderClient(this))
    }

    override fun onCreate() {
        super.onCreate()

        // Initialisation du canal de notification via le Helper
        NotificationHelper(this).creerCanalPush()
    }
}
```
> Le `onCreate()` / `NotificationHelper` vient du cours sur les notifications : **ne pas l'ajouter** si le squelette n'a pas de `NotificationHelper`. Imports nécessaires : `com.google.android.gms.location.LocationServices` (+ repositories).

#### Étape 6 — UiState

*Source : démo localisation, étape 7* — `viewmodel/CinemasUiState.kt` :
```kotlin
import cstjean.mobile2.demofilms.data.cinema.CinemaProche

data class CinemasUiState(
    val cinemas: List<CinemaProche> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)
```
> Remarque : ici la démo utilise `errorMessage` (et non `erreur` comme dans DemoFilms). Les deux sont du prof ; rester cohérent avec le squelette.

**Variante « afficher ma position » (latitude/longitude)** si l'énoncé demande seulement d'afficher les coordonnées :
```kotlin
// (ajout : liaison selon le style du prof)
// viewmodel/PositionUiState.kt
data class PositionUiState(
    val latitude: Double? = null,
    val longitude: Double? = null,
    val permissionAccordee: Boolean = false,
    val isLoading: Boolean = false,
    val erreur: String? = null
)
```

#### Étape 7 — ViewModel

*Source : démo localisation, étape 7* — `viewmodel/CinemasViewModel.kt` :
```kotlin
import android.location.Location
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cstjean.mobile2.demofilms.data.cinema.CinemaProche
import cstjean.mobile2.demofilms.repository.FusedLocationRepository
import cstjean.mobile2.demofilms.repository.ICinemaRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn

@OptIn(ExperimentalCoroutinesApi::class)
class CinemasViewModel(
    cinemaRepository: ICinemaRepository,
    locationRepository: FusedLocationRepository
) : ViewModel() {

    // Permet de savoir si la permission est accordée pour lancer ou non le GPS
    private val _permissionAccordee = MutableStateFlow(false)

    fun setPermissionAccordee(accordee: Boolean) {
        _permissionAccordee.value = accordee
    }

    private val _erreur = MutableStateFlow<String?>(null)

    // Le flux de positions ne s'active QUE si _permissionAccordee passe à true
    private val positions: Flow<Location?> = _permissionAccordee
        .flatMapLatest { accordee ->
            if (accordee) {
                locationRepository.positions()
                    .map<Location, Location?> { it }
                    .onStart { emit(null) }
                    .catch { e ->
                        _erreur.value = "Position indisponible"
                        emit(null)
                    }
            } else {
                flowOf(null) // Pas de GPS tant que la permission n'est pas là
            }
        }

    val uiState: StateFlow<CinemasUiState> = combine(
        cinemaRepository.observerCinemas(),
        positions,
        _erreur
    ) { cinemas, position, erreur ->
        val liste = cinemas
            .map { c -> CinemaProche(c, position?.let { distanceKm(it, c) }) }
            .sortedBy { it.distanceKm ?: Double.MAX_VALUE }

        CinemasUiState(
            cinemas = liste,
            // Si la permission n'est pas encore accordée, on n'est pas en "chargement GPS"
            isLoading = _permissionAccordee.value && position == null && erreur == null,
            errorMessage = erreur
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CinemasUiState(isLoading = false)
    )
}

private fun distanceKm(position: Location, cinema: cstjean.mobile2.demofilms.data.cinema.Cinema): Double {
    val resultat = FloatArray(1)
    Location.distanceBetween(
        position.latitude, position.longitude,
        cinema.latitude, cinema.longitude,
        resultat
    )
    return resultat[0] / 1000.0
}
```

**Variante « afficher ma position »** — même mécanique que la démo, sans liste :
```kotlin
// (ajout : liaison selon le style du prof — même structure que CinemasViewModel)
// viewmodel/PositionViewModel.kt
@OptIn(ExperimentalCoroutinesApi::class)
class PositionViewModel(
    locationRepository: FusedLocationRepository
) : ViewModel() {

    private val _permissionAccordee = MutableStateFlow(false)

    fun setPermissionAccordee(accordee: Boolean) {
        _permissionAccordee.value = accordee
    }

    private val _erreur = MutableStateFlow<String?>(null)

    private val positions: Flow<Location?> = _permissionAccordee
        .flatMapLatest { accordee ->
            if (accordee) {
                locationRepository.positions()
                    .map<Location, Location?> { it }
                    .onStart { emit(null) }
                    .catch { e ->
                        _erreur.value = "Position indisponible"
                        emit(null)
                    }
            } else {
                flowOf(null)
            }
        }

    val uiState: StateFlow<PositionUiState> = combine(
        _permissionAccordee,
        positions,
        _erreur
    ) { accordee, position, erreur ->
        PositionUiState(
            latitude = position?.latitude,
            longitude = position?.longitude,
            permissionAccordee = accordee,
            isLoading = accordee && position == null && erreur == null,
            erreur = erreur
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PositionUiState()
    )
}
```

#### Étape 8 — Écran + demande de permission

*Source : démo localisation, étape 8* — `ui/screens/CinemasScreen.kt` :
```kotlin
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cstjean.mobile2.demofilms.data.cinema.CinemaProche
import cstjean.mobile2.demofilms.viewmodel.CinemasUiState
import cstjean.mobile2.demofilms.viewmodel.CinemasViewModel

enum class PermissionLocalisation { INCONNUE, PRECISE, APPROXIMATIVE, REFUSEE }

private fun etatInitial(contexte: Context): PermissionLocalisation = when {
    ContextCompat.checkSelfPermission(contexte, Manifest.permission.ACCESS_FINE_LOCATION)
            == PackageManager.PERMISSION_GRANTED -> PermissionLocalisation.PRECISE
    ContextCompat.checkSelfPermission(contexte, Manifest.permission.ACCESS_COARSE_LOCATION)
            == PackageManager.PERMISSION_GRANTED -> PermissionLocalisation.APPROXIMATIVE
    else -> PermissionLocalisation.INCONNUE
}

@Composable
fun CinemasScreen(
    modifier: Modifier = Modifier,
    viewModel: CinemasViewModel = viewModel(),
    onBackClick: () -> Unit = {}
) {
    val contexte = LocalContext.current
    var etatPermission by remember { mutableStateOf(etatInitial(contexte)) }

    // Informer le ViewModel dès le départ si la permission est déjà accordée (ex: au retour sur l'écran)
    val permissionInitiale = etatPermission == PermissionLocalisation.PRECISE ||
            etatPermission == PermissionLocalisation.APPROXIMATIVE
    viewModel.setPermissionAccordee(permissionInitiale)

    val lanceur = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { resultats ->
        etatPermission = when {
            resultats[Manifest.permission.ACCESS_FINE_LOCATION] == true -> PermissionLocalisation.PRECISE
            resultats[Manifest.permission.ACCESS_COARSE_LOCATION] == true -> PermissionLocalisation.APPROXIMATIVE
            else -> PermissionLocalisation.REFUSEE
        }

        // Informer le ViewModel que l'utilisateur vient d'accorder la permission
        val accordee = etatPermission == PermissionLocalisation.PRECISE ||
                etatPermission == PermissionLocalisation.APPROXIMATIVE
        viewModel.setPermissionAccordee(accordee)
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        contentWindowInsets = WindowInsets.statusBars,
        topBar = {
            CinemasTopAppBar(onBackClick = onBackClick)
        }
    ) { innerPadding ->
        CinemasContent(
            etatPermission = etatPermission,
            uiState = uiState,
            modifier = modifier.padding(innerPadding),
            onActiverLocalisation = {
                lanceur.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            },
            onContinuerSansPosition = {
                etatPermission = PermissionLocalisation.REFUSEE
                viewModel.setPermissionAccordee(false)
            }
        )
    }
}

@Composable
private fun CinemasContent(
    etatPermission: PermissionLocalisation,
    uiState: CinemasUiState,
    modifier: Modifier = Modifier,
    onActiverLocalisation: () -> Unit,
    onContinuerSansPosition: () -> Unit
) {
    Column(modifier = modifier.fillMaxSize()) {
        when (etatPermission) {
            PermissionLocalisation.INCONNUE -> {
                ExplicationLocalisation(
                    onActiver = onActiverLocalisation,
                    onContinuerSansPosition = onContinuerSansPosition
                )
            }
            PermissionLocalisation.PRECISE, PermissionLocalisation.APPROXIMATIVE -> {
                if (etatPermission == PermissionLocalisation.APPROXIMATIVE) {
                    Text(
                        text = "Position approximative : les distances sont indicatives.",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                when {
                    uiState.isLoading -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator()
                            Text("Recherche de votre position…", modifier = Modifier.padding(top = 8.dp))
                        }
                    }
                    uiState.errorMessage != null -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = uiState.errorMessage,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                    else -> {
                        CinemasList(cinemas = uiState.cinemas)
                    }
                }
            }
            PermissionLocalisation.REFUSEE -> {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Cinémas", style = MaterialTheme.typography.headlineSmall)
                    Text("Position inconnue : liste alphabétique.")
                    Spacer(modifier = Modifier.padding(top = 8.dp))
                    CinemasList(cinemas = uiState.cinemas.sortedBy { it.cinema.nom })
                }
            }
        }
    }
}

@Composable
private fun ExplicationLocalisation(onActiver: () -> Unit, onContinuerSansPosition: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Trouver les cinémas près de vous", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Votre position sert seulement à calculer la distance. Elle n'est ni conservée ni transmise.",
            modifier = Modifier.padding(vertical = 8.dp)
        )
        Button(onClick = onActiver, modifier = Modifier.fillMaxWidth()) {
            Text("Activer la localisation")
        }
        TextButton(onClick = onContinuerSansPosition, modifier = Modifier.fillMaxWidth()) {
            Text("Continuer sans position")
        }
    }
}

@Composable
private fun CinemasList(
    cinemas: List<CinemaProche>,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            items(cinemas) { item ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(item.cinema.nom, fontWeight = FontWeight.Bold)
                        Text(item.cinema.ville)
                        Text(
                            item.distanceKm
                                ?.let { "À %.1f km".format(it) }
                                ?: "Distance inconnue"
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CinemasTopAppBar(
    onBackClick: () -> Unit
) {
    TopAppBar(
        title = { Text("Cinémas près de moi") },
        navigationIcon = {
            IconButton(onClick = onBackClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Retour"
                )
            }
        },
        windowInsets = WindowInsets(0, 0, 0, 0)
    )
}
```

**Variante « afficher ma position »** — même porte de permission (`PermissionLocalisation`, `etatInitial`, `lanceur` identiques à `CinemasScreen`), seul le contenu change :
```kotlin
// (ajout : liaison selon le style du prof — réutilise PermissionLocalisation et etatInitial ci-dessus)
// ui/screens/PositionScreen.kt
@Composable
fun PositionScreen(
    modifier: Modifier = Modifier,
    viewModel: PositionViewModel = viewModel()
) {
    val contexte = LocalContext.current
    var etatPermission by remember { mutableStateOf(etatInitial(contexte)) }

    val permissionInitiale = etatPermission == PermissionLocalisation.PRECISE ||
            etatPermission == PermissionLocalisation.APPROXIMATIVE
    viewModel.setPermissionAccordee(permissionInitiale)

    val lanceur = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { resultats ->
        etatPermission = when {
            resultats[Manifest.permission.ACCESS_FINE_LOCATION] == true -> PermissionLocalisation.PRECISE
            resultats[Manifest.permission.ACCESS_COARSE_LOCATION] == true -> PermissionLocalisation.APPROXIMATIVE
            else -> PermissionLocalisation.REFUSEE
        }
        val accordee = etatPermission == PermissionLocalisation.PRECISE ||
                etatPermission == PermissionLocalisation.APPROXIMATIVE
        viewModel.setPermissionAccordee(accordee)
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(contentWindowInsets = WindowInsets.statusBars) { innerPadding ->
        PositionContent(
            etatPermission = etatPermission,
            uiState = uiState,
            modifier = modifier.padding(innerPadding),
            onActiverLocalisation = {
                lanceur.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }
        )
    }
}

@Composable
private fun PositionContent(
    etatPermission: PermissionLocalisation,
    uiState: PositionUiState,
    modifier: Modifier = Modifier,
    onActiverLocalisation: () -> Unit
) {
    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when {
            etatPermission == PermissionLocalisation.INCONNUE ||
                    etatPermission == PermissionLocalisation.REFUSEE -> {
                Text("La localisation n'est pas activée.")
                Button(onClick = onActiverLocalisation) {
                    Text("Activer la localisation")
                }
            }
            uiState.isLoading -> {
                CircularProgressIndicator()
                Text("Recherche de votre position…", modifier = Modifier.padding(top = 8.dp))
            }
            uiState.erreur != null -> {
                Text(text = uiState.erreur, color = MaterialTheme.colorScheme.error)
            }
            else -> {
                if (etatPermission == PermissionLocalisation.APPROXIMATIVE) {
                    Text("Position approximative.")
                }
                Text("Latitude : ${uiState.latitude}")
                Text("Longitude : ${uiState.longitude}")
            }
        }
    }
}
```

#### Étape 9 — Branchement : route, bouton, NavHost

*Source : démo localisation, étape 10* — `ui/navigation/Routes.kt` :
```kotlin
@Serializable object CinemasRoute
```

*Source : démo localisation, étape 9* — bouton dans la barre du haut de `MediaScreen` (faire « remonter » l'événement `onCinemasClick` jusqu'au menu) :
```kotlin
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaScreen(
    modifier: Modifier = Modifier,
    viewModel: FilmsViewModel = viewModel(),
    onDetailsClick: (Film) -> Unit = { },
    onCreateClick: () -> Unit = { },
    // Nouvel événement
    onCinemasClick: () -> Unit = { }
) {
    // ...

    Scaffold(
        contentWindowInsets = WindowInsets.statusBars,
        topBar = {
            FilmsTopAppBar(
                onSortByTitle = { viewModel.trierParTitre() },
                onSortByRating = { viewModel.trierParNote() },
                // Nouvel événement
                onCinemasClick = { onCinemasClick() }
            )
        },
        // ...
    ) { innerPadding ->
        // ...
    }
}
```
```kotlin
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MediaTopAppBar(
    onSortByTitle: () -> Unit,
    onSortByRating: () -> Unit,
    // Nouvel événement
    onCinemasClick: () -> Unit
) {
    // ...

    TopAppBar(
        title = { Text(stringResource(R.string.menu_films)) },
        actions = {
            // Nouveau : placé AVANT le menu de tri
            IconButton(onClick = onCinemasClick) {
                Icon(
                    imageVector = Icons.Default.Place,
                    contentDescription = stringResource(R.string.films_cinemas_btn)
                )
            }
            // ...
        },
        windowInsets = WindowInsets(0, 0, 0, 0)
    )
}
```
> ⚠️ Incohérence de la démo : l'appel dit `FilmsTopAppBar(...)` mais la fonction définie s'appelle `MediaTopAppBar` (et `FilmsViewModel` vs `MediaViewModel`). Utiliser **le nom réel** de la fonction/du ViewModel du squelette. La ressource `R.string.films_cinemas_btn` doit exister dans `strings.xml` (sinon utiliser un texte littéral).

*Source : démo localisation, étape 10* — `ui/DemoFilmsApp.kt` (dans le NavHost) :
```kotlin
@Composable
private fun DemoFilmsNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    // ...
    val locationRepository = app.locationRepository
    val cinemaRepository = app.cinemaRepository
    // ...

    NavHost(
        navController = navController,
        startDestination = LoginRoute,
        modifier = modifier
    ) {
        // ...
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
                onCreateClick = { navController.navigate(CreateFilmRoute) },
                // Nouveau lien vers la page permettant de trouver les cinémas à proximité.
                onCinemasClick = { navController.navigate(CinemasRoute) }
            )
        }

        // ...

        composable<CinemasRoute> { backStackEntry ->
            CinemasScreen(viewModel = viewModel(
                factory = viewModelFactory {
                    initializer { CinemasViewModel(cinemaRepository, locationRepository, ) }
                }),
                onBackClick = { navController.popBackStack() })
        }
    }
}
```
(`app` = `LocalContext.current.applicationContext as DemoFilmsApplication`, *guide de style §5*. Dans la démo, le NavHost contient aussi `SessionManager`/`jeton` et `startDestination = LoginRoute` venant d'autres cours : ignorer si absent du squelette.)

Variante position :
```kotlin
// (ajout : liaison selon le style du prof)
@Serializable object PositionRoute

composable<PositionRoute> {
    PositionScreen(viewModel = viewModel(
        factory = viewModelFactory {
            initializer { PositionViewModel(locationRepository) }
        }))
}
```

#### Étape 10 — Tester

*Source : démo localisation, étape 11* — Contrôles étendus (⋯) de l'émulateur → **Location** → choisir un point → **Set Location**. Vérifier dans Logcat (filtre `Localisation`) « Démarrage des mises à jour » puis, en quittant l'écran, « Arrêt des mises à jour » (≈ 5 s après).

#### Checklist GPS

- [ ] `libs.versions.toml` + `implementation(libs.play.services.location)` + **Sync**.
- [ ] 2 `<uses-permission>` (COARSE + FINE) dans le manifeste, hors de `<application>`.
- [ ] `FusedLocationRepository` avec `callbackFlow`, `trySend`, `requestLocationUpdates(..., Looper.getMainLooper())`, **`awaitClose { removeLocationUpdates }`**, `@SuppressLint("MissingPermission")`.
- [ ] `LocationServices.getFusedLocationProviderClient(this)` dans l'Application (`by lazy`) ; Application déclarée dans le manifeste (`android:name`).
- [ ] UiState `data class` avec valeurs par défaut.
- [ ] ViewModel : `_permissionAccordee` + `flatMapLatest` + `onStart { emit(null) }` + `catch` + `combine` + `stateIn(WhileSubscribed(5000))` ; `@OptIn(ExperimentalCoroutinesApi::class)`.
- [ ] Écran : `RequestMultiplePermissions()` avec **FINE + COARSE** ; gérer PRECISE / APPROXIMATIVE / REFUSEE ; prévenir le ViewModel (`setPermissionAccordee`).
- [ ] Route `@Serializable` + `composable<...>` + `viewModelFactory { initializer { ... } }`.
- [ ] Émulateur : Set Location ; ne pas utiliser BALANCED sur l'émulateur.

#### Erreurs courantes GPS

| Symptôme | Cause / correction |
|---|---|
| `Unresolved reference: LocationServices / FusedLocationProviderClient` | Dépendance absente ou Gradle pas synchronisé |
| `SecurityException` / avertissement « Missing permission » | Permission non déclarée ou non accordée ; `@SuppressLint("MissingPermission")` ne fait que cacher l'avertissement |
| Position en Californie | `PRIORITY_BALANCED_POWER_ACCURACY` sur l'émulateur → `PRIORITY_HIGH_ACCURACY` |
| Chargement infini | Aucune position définie dans l'émulateur (Set Location) ; ou ne pas bouger de 20 m |
| Le choix précis/approximatif n'apparaît pas | Ne demander que FINE → demander **FINE et COARSE** dans le même `arrayOf` |
| Le GPS ne s'arrête jamais | `awaitClose` oublié, ou `SharingStarted.Eagerly` au lieu de `WhileSubscribed(5000)` |
| `flatMapLatest` souligné (expérimental) | Ajouter `@OptIn(ExperimentalCoroutinesApi::class)` |
| `ClassCastException` sur `applicationContext as ...Application` | `android:name` manquant dans `<application>` |
| Distance 1000× trop grande | `distanceBetween` donne des **mètres** → `/ 1000.0` |

---

### Recette 1bis — Lecture ponctuelle (une seule position)

Pré-requis identiques à la Recette 1 : dépendance, 2 permissions au manifeste, demande FINE + COARSE à l'exécution, client `LocationServices.getFusedLocationProviderClient(...)`.

**`getCurrentLocation` + `await()`** — *Source : diapo 011* :
```kotlin
@SuppressLint("MissingPermission") // La permission est vérifiée avant l'appel
suspend fun positionActuelle(client: FusedLocationProviderClient): Location? =
    client.getCurrentLocation(
        Priority.PRIORITY_BALANCED_POWER_ACCURACY,
        CancellationTokenSource().token
    ).await()
```
Appel depuis une coroutine (fonction `suspend`), puis gérer le `null` :
```kotlin
// (ajout : liaison selon le style du prof — appel depuis le ViewModel)
viewModelScope.launch {
    val position = positionActuelle(client)
    if (position != null) {
        // utiliser position.latitude / position.longitude
    } else {
        // position indisponible
    }
}
```
```kotlin
// (ajout, non montré dans les diapos — à vérifier avec l'autocomplétion/Alt+Entrée)
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.tasks.await   // extension await() sur Task (librairie kotlinx-coroutines-play-services)
```
- Sur l'émulateur : remplacer `PRIORITY_BALANCED_POWER_ACCURACY` par `PRIORITY_HIGH_ACCURACY` (sinon Californie).

**`lastLocation`** — la diapo 011 n'en donne que la description (instantanée, peut être `null` ou vieille de plusieurs heures) ; **aucun code** dans les diapos ni dans la démo. Si demandé : même forme que ci-dessus (c'est aussi une `Task` → `await()`), en gérant absolument le `null`.

**`maxUpdates` / `duration`** — seulement nommés dans le texte de la diapo 12 (« s'arrête après N positions ou après un temps ») ; **aucun code** dans les diapos ni dans la démo. Ne pas inventer la syntaxe ; ce sont des réglages du `LocationRequest.Builder` (comme `setMinUpdateIntervalMillis`), à trouver par autocomplétion si l'énoncé l'exige.

---

### Recette 2 — Capteur (accéléromètre : secousse + inclinaison)

Ordre : extensions `SensorManager` en `callbackFlow` → fonction de détection (secousse / inclinaison) → collecte dans un `LaunchedEffect` + `repeatOnLifecycle(STARTED)` → affichage.
**Aucune dépendance ni permission** n'est nécessaire pour l'accéléromètre/gyroscope (les `android.hardware.*` font partie du SDK). Seul `SENSOR_DELAY_FASTEST` exige une permission déclarée (Android 12+) — non utilisé ici.

> La démo capteurs ajoute aussi Coil (`io.coil-kt:coil-compose:2.7.0`) et un champ `afficheUrl` (migration Room 2→3) **uniquement** pour afficher l'affiche du film. Ce n'est pas lié aux capteurs ; voir la démo étapes 1 à 5 si l'exercice le demande.

#### Étape 1 — Flow de valeurs brutes (mécanisme général)

*Source : démo capteurs, étape 6* — `sensors/SensorFlows.kt` :
```kotlin
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow
import kotlin.math.sqrt

// 1. Fournisseur de valeurs de base sous forme de Flow
fun SensorManager.valeurs(
    capteur: Sensor,
    delai: Int = SensorManager.SENSOR_DELAY_GAME // Uniformisé à SENSOR_DELAY_GAME par défaut
): Flow<FloatArray> = callbackFlow {
    val ecouteur = object : SensorEventListener {
        override fun onSensorChanged(evenement: SensorEvent) {
            trySend(evenement.values.clone())
        }
        override fun onAccuracyChanged(capteur: Sensor, precision: Int) {}
    }
    registerListener(ecouteur, capteur, delai)
    awaitClose { unregisterListener(ecouteur) }
}
```
> Pour un autre capteur (ex. gyroscope), on réutilise `valeurs(...)` avec `getDefaultSensor(Sensor.TYPE_GYROSCOPE)` — le constant `TYPE_GYROSCOPE` n'apparaît pas dans la démo, seulement `TYPE_ACCELEROMETER` ; à vérifier avec l'autocomplétion.

#### Étape 2a — Détection de secousse

*Source : démo capteurs, étape 10* — `sensors/SensorFlows.kt` (suite) :
```kotlin
// ...
fun SensorManager.secousses(
    delai: Int = SensorManager.SENSOR_DELAY_GAME,
    seuilG: Float = 2.5f,
    delaiMs: Long = 1000L
): Flow<Unit> = flow {
    val accelerometre = getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return@flow
    var derniere = 0L

    valeurs(accelerometre, delai).collect { v ->
        val force = sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]) / SensorManager.GRAVITY_EARTH
        val maintenant = SystemClock.elapsedRealtime()
        if (force > seuilG && maintenant - derniere > delaiMs) {
            derniere = maintenant
            emit(Unit)
        }
    }
}
```

#### Étape 2b — Inclinaison (parallaxe)

*Source : démo capteurs, étape 7* — `sensors/SensorFlows.kt` (suite) :
```kotlin
// ...
fun SensorManager.inclinaison(
    delai: Int = SensorManager.SENSOR_DELAY_GAME
): Flow<Offset> = flow {
    val accelerometre = getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return@flow
    var baseX: Float? = null
    var baseY: Float? = null
    val facteurAmplification = 6f

    valeurs(accelerometre, delai).collect { v ->
        if (baseX == null || baseY == null) {
            baseX = v[0]
            baseY = v[1]
        }
        val deltaX = v[0] - baseX!!
        val deltaY = v[1] - baseY!!

        emit(Offset(-deltaX * facteurAmplification, deltaY * facteurAmplification))
    }
}
```
```kotlin
// (ajout : import manquant dans l'extrait de la démo, nécessaire pour Offset)
import androidx.compose.ui.geometry.Offset
```

#### Étape 3a — Collecte de la secousse dans l'écran (suggestion aléatoire)

*Source : démo capteurs, étape 11* — `ui/screens/MediaScreen.kt` :
```kotlin
@Composable
fun MediaScreen(
    modifier: Modifier = Modifier,
    viewModel: FilmsViewModel = viewModel(),
    onDetailsClick: (Film) -> Unit = { },
    onCreateClick: () -> Unit = { },
    onCinemasClick: () -> Unit = { }
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val contexte = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var suggestion by remember { mutableStateOf<Film?>(null) }

    LaunchedEffect(lifecycleOwner) {
        val gestionnaire = contexte.getSystemService(SensorManager::class.java)
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            gestionnaire.secousses().collect {
                if (uiState.films.isNotEmpty()) suggestion = uiState.films.random()
            }
        }
    }

    suggestion?.let { film ->
        AlertDialog(
            onDismissRequest = { suggestion = null },
            title = { Text("Ce soir, regardez…") },
            text = { Text("${film.titre} (${film.annee})") },
            confirmButton = {
                TextButton(onClick = { suggestion = null; onDetailsClick(film) }) { Text("Voir les détails") }
            },
            dismissButton = {
                TextButton(onClick = { suggestion = null }) { Text("Fermer") }
            }
        )
    }

    // ...
}
```
> ⚠️ `getSystemService(SensorManager::class.java)` peut retourner `null` (type `SensorManager?`). Si le compilateur refuse `gestionnaire.secousses()`, faire comme la démo le fait elle-même dans `rememberInclinaison` :
```kotlin
// (ajout : liaison selon le style du prof — repris de rememberInclinaison)
val gestionnaire = contexte.getSystemService(SensorManager::class.java)
    ?: return@LaunchedEffect
```
Imports utiles (tous présents dans `Inclinaison.kt` de la démo) : `androidx.compose.runtime.LaunchedEffect`, `androidx.lifecycle.Lifecycle`, `androidx.lifecycle.repeatOnLifecycle`, `androidx.lifecycle.compose.LocalLifecycleOwner`, `android.hardware.SensorManager`, `cstjean.mobile2.demofilms.sensors.secousses` ; plus `androidx.compose.material3.AlertDialog`.

#### Étape 3b — Composable réutilisable pour l'inclinaison (avec lissage)

*Source : démo capteurs, étape 8* — `ui/components/Inclinaison.kt` :
```kotlin
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.State
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import android.hardware.SensorManager
import androidx.lifecycle.compose.LocalLifecycleOwner
import cstjean.mobile2.demofilms.sensors.inclinaison

@Composable
fun rememberInclinaison(
    enabled: Boolean = true,
    delai: Int = SensorManager.SENSOR_DELAY_GAME
): State<Offset> {
    val inclinaisonState = remember { mutableStateOf(Offset.Zero) }

    // Si l'effet n'est pas activé, on s'arrête ici : aucun capteur n'est sollicité
    if (!enabled) {
        return inclinaisonState
    }

    val contexte = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(lifecycleOwner, delai) {
        val gestionnaire = contexte.getSystemService(SensorManager::class.java) 
            ?: return@LaunchedEffect

        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var lisse = Offset.Zero

            gestionnaire.inclinaison(delai).collect { cible ->
                lisse = lisse * 0.85f + cible * 0.15f
                inclinaisonState.value = lisse
            }
        }
    }
    
    return inclinaisonState
}
```

#### Étape 4 — Utilisation de l'inclinaison sur une image

*Source : démo capteurs, étape 9* — `ui/components/Affiche.kt` (nécessite Coil) :
```kotlin
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import cstjean.mobile2.demofilms.R
import kotlin.math.roundToInt

@Composable
fun Affiche(
    posterUrl: String?,
    titreFilm: String,
    modifierSelonInclinaison: Boolean = false,
    modifier: Modifier = Modifier
) {
    //Ajout de l'inclinaison
    val inclinaison by rememberInclinaison(enabled = modifierSelonInclinaison)

    AsyncImage(
        model = ImageRequest.Builder(LocalContext.current)
            .data(posterUrl)
            .crossfade(true) // Effet de transition douce lors du chargement
            .build(),
        contentDescription = stringResource(R.string.cd_affiche_film, titreFilm),
        placeholder = painterResource(R.drawable.baseline_local_movies_24), // Image affichée pendant le chargement
        error = painterResource(R.drawable.baseline_local_movies_24), // Image affichée si l'URL est invalide ou sans réseau
        contentScale = ContentScale.Crop, // Ajuste l'image pour remplir l'espace sans déformer
        modifier = modifier
            .fillMaxWidth()
            .height(240.dp)
            .then(
                // Appliquer le offset pour intégrer la parallaxe
                if (modifierSelonInclinaison) {
                    Modifier.offset {
                        IntOffset(
                            (inclinaison.x - 4).roundToInt(),
                            (inclinaison.y - 4).roundToInt()
                        )
                    }
                } else {
                    Modifier // Ne fait rien si c'est false
                }
            )
    )
}
```
Utilisation dans l'écran de détails (*démo capteurs, étape 5*) : `Affiche(posterUrl = afficheUrl, titreFilm = titre, modifierSelonInclinaison = true, modifier = Modifier.fillMaxWidth(0.65f).height(300.dp).clip(MaterialTheme.shapes.medium))`. Dans la liste (`MediaCard`), `modifierSelonInclinaison` reste à `false` → aucun capteur sollicité.

**Variante minimale sans Coil** (si l'énoncé demande juste d'afficher un compteur de secousses) :
```kotlin
// (ajout : liaison selon le style du prof — même mécanique que MediaScreen de la démo)
@Composable
fun SecousseScreen(modifier: Modifier = Modifier) {
    val contexte = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var nbSecousses by remember { mutableStateOf(0) }

    LaunchedEffect(lifecycleOwner) {
        val gestionnaire = contexte.getSystemService(SensorManager::class.java)
            ?: return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            gestionnaire.secousses().collect {
                nbSecousses++
            }
        }
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Secousses : $nbSecousses")
    }
}
```

#### Étape 5 — Tester

Émulateur : **Contrôles étendus → Virtual sensors** (incliner, secouer). Valider sur appareil réel si possible ; tester un appareil **sans** le capteur (`getDefaultSensor` → `null` → le flow se termine sans rien émettre grâce à `?: return@flow`).

#### Checklist capteurs

- [ ] `SensorManager` obtenu par `contexte.getSystemService(SensorManager::class.java)` (gérer `null`).
- [ ] `getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return@flow` (capteur absent).
- [ ] `callbackFlow` : `SensorEventListener` avec `onSensorChanged` **et** `onAccuracyChanged` (les deux à implémenter).
- [ ] `trySend(evenement.values.clone())` — **clone** !
- [ ] `registerListener(ecouteur, capteur, delai)` + **`awaitClose { unregisterListener(ecouteur) }`**.
- [ ] Collecte dans `LaunchedEffect(lifecycleOwner) { lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) { ... } }`.
- [ ] Secousse : magnitude / `SensorManager.GRAVITY_EARTH` > seuil + délai anti-rebond.
- [ ] Lissage : `lisse = lisse * 0.85f + cible * 0.15f`.
- [ ] Délai : la plus basse fréquence suffisante (justifier ; démo = GAME).

#### Erreurs courantes capteurs

| Symptôme | Cause / correction |
|---|---|
| Valeurs qui « changent toutes seules » / toutes identiques | `values` stocké sans `.clone()` |
| Batterie / capteur actif hors de l'écran | Pas d'`awaitClose { unregisterListener }` ou collecte hors `repeatOnLifecycle` |
| Crash `NullPointerException` sur un appareil | `getDefaultSensor` a retourné `null` (capteur absent) |
| Erreur de compilation sur `gestionnaire.secousses()` | `getSystemService` retourne un type nullable → `?: return@LaunchedEffect` |
| `object : SensorEventListener` refusé | `onAccuracyChanged` non implémentée |
| Une secousse déclenche 10 dialogues | Pas d'anti-rebond (`delaiMs` + `SystemClock.elapsedRealtime()`) |
| Secousse détectée au repos | Oubli de diviser par la gravité (au repos magnitude ≈ 9,8, pas 1) |
| Image qui tremble | Pas de lissage (alpha) |
| `Unresolved reference: Offset` | `import androidx.compose.ui.geometry.Offset` |
| `SENSOR_DELAY_FASTEST` refusé (Android 12+) | Exige une permission déclarée → utiliser GAME/UI/NORMAL |
