# 12 - Intents implicites, deep links et sécurité

**Sommaire**
- Partie 1 : théorie
  - 1.1 Intents : explicite ou implicite
  - 1.2 Anatomie d'un intent (action, données, type MIME, extras)
  - 1.3 Lancer un intent implicite, partager, ouvrir les paramètres
  - 1.4 Caméra et FileProvider
  - 1.5 Sélecteurs système : PickVisualMedia, PickContact, CreateDocument et OpenDocument
  - 1.6 Recevoir des intents (`intent-filter`)
  - 1.7 Deep links : les 3 types, le manifeste, la navigation, les notifications, les App Links (`autoVerify`)
  - 1.8 Sécurité : BiometricPrompt, verrouillage automatique, Credential Manager, Android Keystore et stockage chiffré
  - 1.9 Pièges
  - 1.10 Questions d'examen possibles
- Partie 2 : pratique (recettes 1 à 10, checklist, erreurs courantes)

> **Sources** : diapos du prof (`_texte_pdf/12-...txt`), démo pas à pas `1. Demo biométrie et android keystore.md` (appelée ci-dessous **« démo FilmsPro »**), projet `AdvancedMobileDemoProject-v2` (appelé **« projet démo »**), et le guide de style (`DemoFilms`).
>
> **Code des diapos** : dans les diapos, le code est sous forme d'images. Ces images ont été extraites et transcrites (blocs marqués *Source : diapo NNN*). Le reste du code vient des démos. Les blocs encore marqués `// (ajout : …)` ne sont montrés **ni** dans les diapos **ni** dans les démos.

### Les deux versions du projet démo

| Élément | Version racine `…_extrait/` | Version `…_extrait/AdvancedMobileDemoProject-v2/` (**la plus complète, celle utilisée ici**) |
|---|---|---|
| Paquet / namespace | `com.example.advancedmod` | `cstjean.mobile2.exemples` |
| `compileSdk` | 35 | 37 |
| Thème du manifeste | `Theme.Material3.DayNight.NoActionBar` | `Theme.AppCompat.DayNight.NoActionBar` (+ dépendance `com.google.android.material:material:1.14.0`) |
| `PickVisualMedia` (choisir une photo) | absent | **présent** |
| Credential Manager (bouton « Sauvegarder Mot de Passe ») | **présent** | retiré (section 4 = « Biométrie » seulement) |
| Versions des librairies | anciennes (BOM 2024.08.00, credentials 1.3.0, tink 1.14.0…) | récentes (BOM 2026.09.00, credentials 1.6.0, tink 1.24.0, datastore 1.3.0…) |
| `settings.gradle.kts` | — | ajoute le plugin `foojay-resolver-convention` |
| `SecureTokenManager.kt`, `file_paths.xml`, `README.md` | identiques (seul le paquet change) | identiques |

> Le `README.md` (identique dans les deux versions) parle encore de Credential Manager et donne la commande ADB avec `com.example.advancedmod`. Pour la v2, il faut remplacer par `cstjean.mobile2.exemples`.

---

## Partie 1 — Théorie

### 1.1 Intent explicite ou implicite

**Définition (diapo)** : un intent **explicite** précise **la classe** à lancer. Un intent **implicite** précise **l'action** à effectuer et laisse Android se charger de la mécanique, c'est-à-dire trouver l'application qui sait la faire.

| | Intent explicite | Intent implicite |
|---|---|---|
| On précise | La classe à lancer | L'action voulue et les données |
| Qui choisit ? | Nous | Le système (ou l'utilisateur) |
| Usage | Ouvrir un écran de **notre** application | **Déléguer** à une autre application (caméra, fichiers, itinéraire…) |

**Pourquoi ?** Une app délègue souvent une fonctionnalité qu'elle ne veut pas recoder, comme la caméra, la lecture de fichiers ou un itinéraire.

### 1.2 Anatomie d'un intent

> Erreur de frappe dans la diapo : elle écrit « Un intent **explicite** est généralement composé… », alors qu'il s'agit de l'anatomie d'un intent **implicite**.

| Élément | Rôle | Exemples |
|---|---|---|
| **Action** | Ce qu'il faut **faire** | voir tableau ci-dessous |
| **Données** | Sur **quoi** agir : une `Uri` | `https://...`, `tel:...`, `mailto:...`, `geo:...` (projet démo) |
| **Type MIME** | Le **format** des données | `text/plain`, `image/*`, `application/json` |
| **Extras** | Des **détails** sous forme de paires clé-valeur | titre, texte (`Intent.EXTRA_TEXT`), identifiant |

| Action | Effet |
|---|---|
| `ACTION_VIEW` | Ouvrir une page web, une carte, un fichier, etc. |
| `ACTION_SEND` | Partager des données avec une autre app. L'utilisateur choisit l'app. |
| `ACTION_DIAL` | Ouvrir l'application Téléphone avec un numéro déjà rempli. L'appel n'est pas lancé. |
| `ACTION_SENDTO` | Envoyer un message direct à un destinataire précis (courriel, SMS…) |
| `ACTION_PICK` | Choisir un élément précis dans une liste (un contact, une photo de la galerie) |

> À retenir (diapo) : **l'action dit quoi faire, les données disent sur quoi, le type MIME précise le format et les extras ajoutent des détails.**

### 1.3 Lancer un intent implicite

- Depuis Compose : `val context = LocalContext.current`, puis `context.startActivity(intent)` (projet démo).
- **Piège (diapo)** : il faut **toujours prévoir le cas où aucune app ne sait traiter l'intent**. Exemples : un appareil sans navigateur, une tablette sans téléphone. Le projet démo, lui, appelle `startActivity` sans protection.
- **Solution de la diapo 6** : entourer `startActivity` d'un `try/catch (e: ActivityNotFoundException)` (fonction `ouvrirPage`, voir Recette 1).
- *Les sources ne parlent pas de `resolveActivity()` ni de la balise `<queries>` (visibilité des paquets).* Ce n'est donc pas couvert par le cours.

**Partager du contenu** (`ACTION_SEND`) : l'utilisateur partage une information avec l'app de son choix (courriel, Messenger, réseaux sociaux…). On passe par `Intent.createChooser(sendIntent, "Partager via")`, qui affiche le sélecteur d'apps.
- Capture de la diapo 7 : une feuille système « Sharing text » qui affiche le texte partagé (« Message partagé depuis le cours de développement mobile ! »), un bouton copier, puis une rangée d'apps (Quick Share, Gemini, Json Genie, Chrome, Save).

**Ouvrir les paramètres** : dans le cours sur les permissions, on proposait de rediriger l'utilisateur vers les paramètres de l'app quand il refuse une permission.
- Paramètres de **l'app** : action `Settings.ACTION_APPLICATION_DETAILS_SETTINGS`, et le **package** de l'app passé en **`Uri`** : `Uri.fromParts("package", contexte.packageName, null)`.
- Paramètres des **notifications** : action `Settings.ACTION_APP_NOTIFICATION_SETTINGS`, et ce même package passé en **extra** : `putExtra(Settings.EXTRA_APP_PACKAGE, contexte.packageName)`.
- La diapo dit qu'on fait cette redirection « à l'aide d'un intent **explicite** ». Pourtant, son code (diapo 8, Recette 1) construit l'intent avec une **action** (`Settings.ACTION_…`) et ne nomme aucune classe.

### 1.4 Caméra et FileProvider

- La caméra est presque toujours **déléguée** à l'application par défaut, au moyen d'un intent implicite lancé en arrière-plan.
- Il faut déclarer la **permission `CAMERA`** dans le manifeste et la demander à l'exécution.
- Il faut définir un **FileProvider** (`androidx.core.content.FileProvider`).
  - **Pourquoi ?** On ne peut pas donner un chemin de fichier brut à une autre app. Le FileProvider produit une **URI `content://` sécurisée** et donne à l'app Caméra une permission temporaire sur cette URI. Le manifeste du projet démo le résume ainsi : « FileProvider requis pour partager un URI sécurisé avec l'application Caméra ».
- Étapes (diapo) :
  1. On demande la caméra.
  2. On obtient la permission de l'utilisateur. Si elle est accordée, on choisit **l'endroit où l'image sera sauvegardée**.
  3. On lance l'app Caméra (`ActivityResultContracts.TakePicture()`).

**Configuration du FileProvider (projet démo)** :
- `android:authorities="${applicationId}.fileprovider"`. Côté Kotlin, cela doit correspondre à `"${context.packageName}.fileprovider"`.
- `android:exported="false"` : le provider n'est **pas** accessible directement aux autres apps.
- `android:grantUriPermissions="true"` : permet de donner un accès **temporaire** à une URI.
- `<meta-data android:name="android.support.FILE_PROVIDER_PATHS" android:resource="@xml/file_paths" />`.
- `res/xml/file_paths.xml` : `<cache-path name="my_images" path="images/" />` désigne le dossier `cacheDir/images/`.
- Les diapos 9 et 10 montrent **exactement** ce même code (provider, `file_paths.xml`, `takePictureLauncher`, `cameraPermissionLauncher`) : voir Recette 2.

### 1.5 Sélecteurs système : aucun FileProvider ni aucune permission requis

| Contrat (`ActivityResultContracts.…`) | Rôle | FileProvider ? | Permission ? |
|---|---|---|---|
| `TakePicture()` | Prendre une photo vers une URI fournie | **Oui** | **Oui (CAMERA)** |
| `PickVisualMedia()` | L'utilisateur choisit une photo et on reçoit son `Uri` | Non | Non |
| `PickContact()` | L'utilisateur choisit un contact | Non | Non |
| `CreateDocument` | L'utilisateur choisit **où enregistrer** | Non | Non |
| `OpenDocument()` | L'utilisateur choisit **un fichier à lire** | Non | Non |

- **Pourquoi aucune permission ?** C'est **l'utilisateur qui choisit**, et le système ne donne à l'app que l'élément choisi. Le projet démo le dit ainsi : « Le système vous donne une URI sécurisée en lecture seule ».
- La diapo fait le lien avec l'export JSON des films : au lieu d'écrire dans un fichier de l'app, on peut laisser l'utilisateur choisir l'emplacement (`CreateDocument`).
- **Divergence** : le manifeste du projet démo déclare quand même `READ_CONTACTS`, alors que la diapo dit qu'aucune permission n'est requise pour `PickContact`. Le code du projet ne demande jamais cette permission à l'exécution.
- `CreateDocument` n'est pas utilisé dans le projet démo, mais la diapo 12 en montre le code : `CreateDocument("application/json")` reçoit le **type MIME** ; `launch("export.json")` reçoit le **nom de fichier proposé** ; on écrit ensuite avec `contentResolver.openOutputStream(uri)` (voir Recette 3).

### 1.6 Recevoir des intents (`intent-filter`)

Pour que **notre** app reçoive des intents d'autres apps, on déclare des balises `<intent-filter>` dans le manifeste. On y décrit **ce que notre app sait faire**.

Exemple de la diapo 13 (code dans la Recette 5) :
- **Action `SEND`** : une autre app peut partager des données avec la nôtre, via le Chooser vu plus haut.
- **Catégorie `DEFAULT`** : **nécessaire** pour qu'un intent **implicite** puisse ouvrir l'activity.
- **`mimeType`** : le type de données qu'on accepte.

### 1.7 Deep links

**Définition (diapo)** : un deep link est une adresse qui mène **à un écran précis** de l'application, avec ses paramètres, et pas seulement à l'application.

| Type | Exemple | Particularité |
|---|---|---|
| Schéma personnalisé | `demofilms://film/42` | Simple, mais **non unique** : une autre app peut déclarer le même schéma |
| Lien web | `https://exemple.com/film/42` | **Non vérifié** : peut ouvrir le navigateur ou un sélecteur |
| App Link | `https://exemple.com/film/42` | **Vérifié** : ouvre **directement** l'application |

**Déclaration dans le manifeste** :
- **Action `VIEW`** : l'activity peut afficher du contenu.
- **Catégorie `BROWSABLE`** : **obligatoire** pour qu'un lien **externe** (navigateur, courriel…) puisse ouvrir l'app.
- Catégorie `DEFAULT` : présente dans le code de la diapo 16 et dans le projet démo, nécessaire pour les intents implicites (1.6).
- **`<data android:scheme=… android:host=… />`** : le format que l'app sait afficher. Diapo 16 : `android:scheme="demofilms" android:host="film"` pour `demofilms://film/...`. Le projet démo utilise `monapp://produit`.

**Relier le lien à un écran** :
- Le manifeste **fait seulement entrer** le lien dans l'app. Il faut ensuite indiquer à la **navigation** vers quel écran l'envoyer.
- Avec les routes typées, on associe un lien à une destination avec **`navDeepLink`** (diapo 17) : `composable<DetailsRoute>(deepLinks = listOf(navDeepLink<DetailsRoute>(basePath = "demofilms://film")))`. `route.idFilm` vient alors **directement de l'URL** `demofilms://film/42` (`backStackEntry.toRoute()`).
- Pour tester, on peut mettre sur une page web un lien vers `demofilms://film/<idfilm>`, ou utiliser la commande ADB du README.
- **Approche du projet démo**, différente de la diapo : il n'y a pas de NavHost. `MainActivity` lit `intent?.data` dans `onCreate` et dans `onNewIntent` (avec `android:launchMode="singleTop"`), puis analyse l'`Uri` avec `scheme`, `host` et `getQueryParameter("id")`.

**Deep link depuis une notification** (diapo) :
- On peut utiliser un deep link dans un intent **sans extra** : on construit le lien et on l'enveloppe dans un **`PendingIntent`**.
- **`TaskStackBuilder`** reconstruit la **pile de navigation** pour que le bouton Retour se comporte normalement.
- Code de la diapo 18 (Recette 4, étape 2c) : `Intent(Intent.ACTION_VIEW, "demofilms://film/$filmId".toUri())`, puis `TaskStackBuilder.create(contexte).run { addNextIntentWithParentStack(lien); getPendingIntent(filmId, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE) }`. Le `requestCode` est `filmId`, pour **identifier uniquement** cette notification.

**App Links vérifiés** :
- Un App Link relie **un site web et une application**. Un lien `https` ouvre alors l'app directement.
- L'app déclare le lien avec **`android:autoVerify="true"`** sur l'`intent-filter`.
- Diapo 19 : `intent-filter android:autoVerify="true"` avec `VIEW`, `DEFAULT`, `BROWSABLE` et `<data android:scheme="https" android:host="exemple.com" android:pathPattern="/film/.*" />`.
- Le site publie un fichier **`assetlinks.json`**, qui établit une relation de confiance **vérifiée et cryptographique** entre le site et l'app. Son contenu (diapo 19) : `"relation": ["delegate_permission/common.handle_all_urls"]` et une `"target"` avec `"namespace": "android_app"`, le `"package_name"` de l'app et `"sha256_cert_fingerprints"` (**empreinte SHA-256 du certificat de signature**). Code complet dans la Recette 4.
- **Dans ce cours, vous n'avez pas de domaine** : on reste sur le **schéma personnalisé**. Le projet démo déclare quand même un App Link vers `https://www.example.com/profile` à titre d'exemple.

| | Deep link (schéma perso) | App Link |
|---|---|---|
| Schéma | `monapp://`, `demofilms://` | `https://` |
| Vérification | aucune | `autoVerify="true"` et `assetlinks.json` sur le site |
| Unicité | non unique | lié à **un** domaine |
| Domaine requis | non | oui |

### 1.8 Sécurité

Les trois outils du cours :

| Outil | Rôle |
|---|---|
| **BiometricPrompt** | Vérifier que c'est **le propriétaire de l'appareil** (empreinte, visage, code) |
| **Credential Manager** | **Se connecter** : mots de passe, passkeys, Google |
| **Stockage chiffré** | **Conserver un secret** (un jeton) sur l'appareil |

#### BiometricPrompt

- **Le système** affiche l'invite et gère le capteur. **Notre app ne reçoit jamais l'empreinte ni le visage**, seulement « réussi » ou « refusé ».
- Niveaux d'authentification (`BiometricManager.Authenticators.…`) :

| Constante | Signification |
|---|---|
| `BIOMETRIC_STRONG` | Biométrie forte (empreinte, visage sécurisé) |
| `BIOMETRIC_WEAK` | Reconnaissance faciale 2D, capteurs d'empreintes plus faciles à usurper |
| `DEVICE_CREDENTIAL` | Code, schéma ou NIP de l'appareil |

- On peut **combiner** les niveaux avec `or` : la diapo 23 utilise `BIOMETRIC_STRONG or DEVICE_CREDENTIAL` (biométrie forte, **ou** code de l'appareil en secours).
- **Toujours vérifier au préalable** avec `canAuthenticate(autorisations)`. Exemple de la diapo : un appareil sans écran verrouillé ne peut pas offrir cette protection. Valeurs de retour traitées dans le `when` de la diapo 23 :

| Valeur retournée (`BiometricManager.…`) | Signification (commentaire de la diapo) |
|---|---|
| `BIOMETRIC_SUCCESS` | On peut proposer le verrouillage |
| `BIOMETRIC_ERROR_NONE_ENROLLED` | Rien d'enregistré : proposer de configurer |
| `BIOMETRIC_ERROR_NO_HARDWARE` | Aucun capteur |
| `BIOMETRIC_ERROR_HW_UNAVAILABLE` | Temporairement indisponible |
| `else` | Autre cas : désactiver l'option |

- **L'activity doit hériter de `FragmentActivity()`** plutôt que de `ComponentActivity()`. `FragmentActivity` est compatible avec Compose.
- Afficher l'invite (diapo 24) : `BiometricPrompt(activite, ContextCompat.getMainExecutor(activite), object : BiometricPrompt.AuthenticationCallback() { … })`, puis un `BiometricPrompt.PromptInfo.Builder()` avec `setTitle`, `setSubtitle` et **`setAllowedAuthenticators(autorisations)`**, et enfin `invite.authenticate(info)`.
  - **Différence avec les démos** : les démos utilisent `setNegativeButtonText("Annuler")` avec `BIOMETRIC_STRONG` seul. La diapo utilise `setAllowedAuthenticators(autorisations)` sans bouton négatif. *Les sources n'expliquent pas pourquoi.*
- Résultats possibles. Le tableau de la diapo est mal aligné dans le texte extrait ; voici la lecture logique :

| Callback | Signification | Comportement de l'écran |
|---|---|---|
| `onAuthenticationSucceeded` | Identité confirmée | **Déverrouiller** |
| `onAuthenticationFailed` | **Une** tentative ratée | **Rien** : l'invite reste ouverte |
| `onAuthenticationError` | L'invite s'est terminée sans succès (annulation, trop d'essais, aucun capteur) | Rester verrouillé et offrir « Réessayer » |

- **Verrouiller l'app après un délai** : `ProcessLifecycleOwner` donne le cycle de vie **global de l'application**. Au retour à l'avant-plan (`onStart`), on vérifie combien de temps s'est écoulé depuis que l'app a quitté l'avant-plan (`onStop`). La diapo 26 (`VerrouillageManager`) et la démo FilmsPro (`LockManager`) utilisent toutes deux 30 s (`30_000L`) et `SystemClock.elapsedRealtime()`.
  - **Où enregistrer l'observateur ?** La diapo 26 l'écrit « Dans `Application.onCreate()` ». La démo FilmsPro le fait dans `MainActivity.onCreate()`. Les deux fonctionnent avec `ProcessLifecycleOwner.get().lifecycle.addObserver(...)`.
  - Différence : la diapo expose directement `val verrouille = MutableStateFlow(true)` ; la démo cache un `_verrouille` privé et ajoute la condition `nbMillisecondesArrierePlan > 0L` et une fonction `debloquer()`.

#### Credential Manager

- API moderne de Google qui **unifie** la connexion aux apps Android : **clés d'accès (passkeys)**, **Se connecter avec Google** et autres connexions fédérées, **mots de passe**, **identifiants numériques**.
- Capture de la diapo 27 : une feuille système « Choose an account for Shrine » qui propose trois comptes, chacun avec un mécanisme différent : **Passkey** (Google Password Manager), **Sign in with Google**, **Password** (Android Vault), puis un lien « Sign-in options ».
- **Se connecter** (diapo 28) : `gestionnaire.getCredential(contexte, requete)` dans un `try`. On teste ensuite le type de `resultat.credential` avec un `when` :
  - `is PasswordCredential` : on lit `identifiant.id` et `identifiant.password` ;
  - `is PublicKeyCredential` (passkey) : on lit `identifiant.authenticationResponseJson` ;
  - `else` : type de justificatif inconnu.
  - `catch (e: GetCredentialException)` : l'utilisateur a annulé la boîte de dialogue, ou aucun compte n'est disponible.
  - La diapo ne montre pas la création de `gestionnaire` ni de `requete`.
- **Enregistrer un mot de passe** : exemple dans la version racine du projet démo seulement : `CredentialManager.create(context)`, `CreatePasswordRequest(...)`, `credentialManager.createCredential(activity, request)`.

#### Android Keystore et stockage chiffré

- **Problème** (cours sur les API) : comment conserver le **jeton** de connexion pour que l'utilisateur reste connecté après la fermeture de l'app ?
- **Solution** : l'**Android Keystore**. La clé secrète y est générée et ne quitte jamais le Keystore.
  - On **chiffre** le jeton, on l'**encode en Base64** et on le stocke.
  - Au démarrage de l'app, on fait l'opération **inverse** : décoder en Base64, puis déchiffrer.
- **Les deux démos font la même chose de deux façons** :

| | Démo FilmsPro (`SecureStorage`, `.md`) | Projet démo (`SecureTokenManager`) |
|---|---|---|
| Clé | Clé AES-256 générée directement dans `"AndroidKeyStore"` (`KeyGenerator`, `KeyGenParameterSpec`) | Clé maîtresse dans le Keystore (`android-keystore://…`) qui protège un keyset **Tink** (`AndroidKeysetManager`) |
| Algorithme | `"AES/GCM/NoPadding"` avec **IV** stocké à part (`${cle}_iv`) | `KeyTemplates.get("AES256_GCM")` et `Aead` (Tink gère l'IV) |
| Stockage | `SharedPreferences` (`MODE_PRIVATE`) | **DataStore** Preferences |
| Base64 | `Base64.NO_WRAP` | `Base64.DEFAULT` |
| API | synchrone (`enregistrer`, `recuperer`, `supprimer`) | `suspend fun saveToken`, `clearToken` et `tokenFlow: Flow<String?>` |
| Lien avec l'app | `SessionManager` + initialisation dans `Application.onCreate()` + `startDestination` dynamique | utilisé directement dans le composable (`remember { SecureTokenManager(context) }`) |

- **GCM** : mode de chiffrement authentifié. L'IV est aléatoire à chaque chiffrement (`cipher.iv`) et il est **obligatoire** pour déchiffrer (`GCMParameterSpec(128, iv)`).
- La démo FilmsPro ajoute la dépendance `androidx.security:security-crypto`, mais le code de `SecureStorage` ne l'utilise pas : il passe uniquement par `java.security` et `javax.crypto`.

#### Sécurité dans le manifeste (projet démo)

- `android:exported="true"` sur `MainActivity` : **obligatoire** pour une activity qui a un `intent-filter` (LAUNCHER, deep links), puisque d'autres apps doivent pouvoir la lancer.
- `android:exported="false"` sur le `provider` : le FileProvider n'est pas ouvert aux autres apps. L'accès se fait seulement par URI temporaire (`grantUriPermissions`).
- `android:allowBackup="false"` : les données de l'app (dont les préférences chiffrées) ne sont pas incluses dans la sauvegarde automatique.

### 1.9 Pièges

- Oublier le cas « aucune app ne gère l'intent » (diapo).
- `BROWSABLE` absent : le lien externe n'ouvre pas l'app. `DEFAULT` absent : l'intent implicite ne trouve pas l'activity.
- Une `authorities` du FileProvider différente entre le manifeste (`${applicationId}.fileprovider`) et le code (`"${context.packageName}.fileprovider"`).
- Un dossier qui ne correspond pas à `file_paths.xml` : le code doit créer le fichier dans `File(context.cacheDir, "images")` pour correspondre à `<cache-path path="images/">`.
- Utiliser `ComponentActivity` avec BiometricPrompt : il faut `FragmentActivity`.
- Croire que `onAuthenticationFailed` ferme l'invite : c'est faux, elle reste ouverte.
- Oublier de stocker l'**IV** avec AES/GCM : impossible de déchiffrer ensuite.
- Oublier `onNewIntent` avec `singleTop` : si l'app est déjà ouverte, le nouveau lien n'est pas lu.
- Oublier `ProcessLifecycleOwner.get().lifecycle.addObserver(LockManager)` : le verrouillage ne se déclenche jamais.
- Oublier `SessionManager.initialiser(this)` dans `Application.onCreate()` : `preferences` vaut `null` et le jeton n'est jamais récupéré.
- Un schéma personnalisé n'est **pas unique**. Pour un lien vérifié, il faut un App Link avec un domaine.
- Confondre les deux paramètres : app → package en **`Uri`** (`Uri.fromParts("package", …)`) ; notifications → package en **extra** (`Settings.EXTRA_APP_PACKAGE`).
- Réutiliser le même `requestCode` pour tous les `PendingIntent` de notification : la diapo 18 utilise `filmId` pour identifier chaque notification.

### 1.10 Questions d'examen possibles

1. **Quelle est la différence entre un intent explicite et un intent implicite ?** L'explicite nomme la **classe** à lancer : c'est nous qui choisissons, en général un écran de notre app. L'implicite décrit une **action et des données**, et c'est le système ou l'utilisateur qui choisit l'app.
2. **Quels sont les 4 éléments d'un intent implicite ?** L'action (quoi faire), les données en `Uri` (sur quoi), le type MIME (format) et les extras (détails en clé-valeur).
3. **Quelle est la différence entre `ACTION_DIAL` et `ACTION_SENDTO` ?** `DIAL` ouvre l'app Téléphone avec un numéro déjà rempli. `SENDTO` envoie un message direct (courriel, SMS) à un destinataire précis.
4. **Que faut-il toujours prévoir en lançant un intent implicite ?** Le cas où aucune app ne peut le traiter, par exemple une tablette sans téléphone.
5. **Pourquoi utiliser `Intent.createChooser` ?** Pour afficher le sélecteur d'apps et laisser l'utilisateur choisir avec quelle app partager.
6. **Pourquoi un FileProvider pour la caméra ?** Pour donner à l'app Caméra une URI `content://` sécurisée et temporaire (`grantUriPermissions`) vers un fichier de notre app, au lieu d'un chemin brut.
7. **Pourquoi `PickVisualMedia`, `PickContact` et `OpenDocument` ne demandent-ils ni permission ni FileProvider ?** Parce que c'est l'utilisateur qui choisit l'élément, et le système ne donne à l'app que cet élément.
8. **Quel est le rôle de la catégorie `DEFAULT` dans un `intent-filter` ?** Elle est nécessaire pour qu'un intent implicite puisse ouvrir l'activity.
9. **Quel est le rôle de la catégorie `BROWSABLE` ?** Elle est obligatoire pour qu'un lien externe (navigateur) puisse ouvrir l'app.
10. **Quels sont les 3 types de deep links ?** Le schéma personnalisé (simple, non unique), le lien web (non vérifié, peut ouvrir le navigateur) et l'App Link (vérifié, ouvre l'app directement).
11. **Que faut-il pour un App Link ?** `android:autoVerify="true"` sur l'`intent-filter` `https`, et un fichier `assetlinks.json` publié sur le site.
12. **Le manifeste suffit-il pour ouvrir le bon écran avec un deep link ?** Non. Le manifeste fait seulement entrer le lien dans l'app. Il faut le relier à une destination de la navigation (`navDeepLink`) ou lire `intent.data` dans l'activity.
13. **À quoi sert `TaskStackBuilder` avec un deep link de notification ?** À reconstruire la pile de navigation pour que le bouton Retour se comporte normalement.
14. **Quelle classe l'activity doit-elle étendre pour utiliser BiometricPrompt ?** `FragmentActivity` (compatible avec Compose).
15. **Que reçoit l'app d'une authentification biométrique ?** Seulement réussi ou refusé, jamais l'empreinte ni le visage.
16. **Quelle est la différence entre `onAuthenticationFailed` et `onAuthenticationError` ?** `Failed` est une tentative ratée et l'invite reste ouverte. `Error` signifie que l'invite s'est terminée sans succès (annulation, trop d'essais, aucun capteur).
17. **Quelle est la différence entre `BIOMETRIC_STRONG`, `BIOMETRIC_WEAK` et `DEVICE_CREDENTIAL` ?** Biométrie forte ; biométrie plus facile à usurper (visage 2D) ; code, schéma ou NIP de l'appareil.
18. **Comment verrouiller l'app après X secondes en arrière-plan ?** Avec un `DefaultLifecycleObserver` enregistré sur `ProcessLifecycleOwner`. On note l'instant dans `onStop`, on compare dans `onStart`, puis on met `verrouille = true` si le délai est dépassé.
19. **Comment persister un jeton de façon sécuritaire ?** On le chiffre avec une clé de l'Android Keystore (AES/GCM), on l'encode en Base64, puis on le stocke (SharedPreferences ou DataStore). Au démarrage, on décode puis on déchiffre.
20. **Quel est le rôle du Credential Manager ?** C'est une API unifiée pour se connecter avec des passkeys, Google ou d'autres comptes fédérés, des mots de passe ou des identifiants numériques.
21. **Quelle exception capturer quand aucune app ne gère un intent implicite ?** `ActivityNotFoundException`, autour de `startActivity` (diapo 6).
22. **Comment ouvrir les paramètres de l'app ? Et ceux des notifications ?** `Settings.ACTION_APPLICATION_DETAILS_SETTINGS` avec `data = Uri.fromParts("package", packageName, null)` ; `Settings.ACTION_APP_NOTIFICATION_SETTINGS` avec `putExtra(Settings.EXTRA_APP_PACKAGE, packageName)` (diapo 8).
23. **Que reçoivent `CreateDocument` et son `launch` ?** Le type MIME (`CreateDocument("application/json")`) et le nom de fichier proposé (`launch("export.json")`). On écrit avec `contentResolver.openOutputStream(uri)` (diapo 12).
24. **Comment un deep link de notification est-il construit ?** Un `Intent(ACTION_VIEW, "demofilms://film/$filmId".toUri())`, enveloppé par `TaskStackBuilder.create(contexte)` : `addNextIntentWithParentStack(lien)` puis `getPendingIntent(filmId, FLAG_UPDATE_CURRENT or FLAG_IMMUTABLE)` (diapo 18).
25. **Que contient `assetlinks.json` ?** La relation `delegate_permission/common.handle_all_urls`, et une cible avec `namespace "android_app"`, le `package_name` et l'empreinte `sha256_cert_fingerprints` du certificat de signature (diapo 19).
26. **Que signifient `BIOMETRIC_ERROR_NONE_ENROLLED`, `BIOMETRIC_ERROR_NO_HARDWARE` et `BIOMETRIC_ERROR_HW_UNAVAILABLE` ?** Rien d'enregistré (proposer de configurer) ; aucun capteur ; capteur temporairement indisponible (diapo 23).
27. **Comment permettre la biométrie forte OU le code de l'appareil ?** `BIOMETRIC_STRONG or DEVICE_CREDENTIAL`, passé à `canAuthenticate(...)` et à `setAllowedAuthenticators(...)` (diapos 23-24).
28. **Comment distinguer un mot de passe d'une passkey après `getCredential` ?** Avec `when (resultat.credential)` : `is PasswordCredential` (`id`, `password`) ou `is PublicKeyCredential` (`authenticationResponseJson`). Annulation ou aucun compte : `GetCredentialException` (diapo 28).

---

## Partie 2 — Pratique

### Recette 0 — Dépendances

*Source : projet démo v2, `app/build.gradle.kts`*
```kotlin
    implementation("androidx.fragment:fragment-ktx:1.9.1")
    implementation("com.google.android.material:material:1.14.0")

    // Biométrie
    implementation("androidx.biometric:biometric:1.2.0-alpha05")

    // Credential Manager
    implementation("androidx.credentials:credentials:1.6.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.6.0")

    // DataStore + Tink (Chiffrement)
    implementation("androidx.datastore:datastore-preferences:1.3.0")
    implementation("com.google.crypto.tink:tink-android:1.24.0")

    // Coil pour afficher l'image prise par la caméra
    implementation("io.coil-kt:coil-compose:2.7.0")
```

*Source : démo FilmsPro, étape 1 (catalogue de versions, comme dans le style du prof)*
```kotlin
[versions]
...
biometric = "1.2.0-alpha05"
lifecycleProcess = "2.11.0"
securityCrypto = "1.1.0"

[libraries]
...
androidx-biometric = { module = "androidx.biometric:biometric", version.ref = "biometric" }
androidx-lifecycle-process = { group = "androidx.lifecycle", name = "lifecycle-process", version.ref = "lifecycleProcess" }
androidx-security-crypto = { module = "androidx.security:security-crypto", version.ref = "securityCrypto" }
```
```kotlin
dependencies {
    ...
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.biometric)
    implementation(libs.androidx.security.crypto)
}
```
Puis **synchroniser Gradle**.

### Recette 1 — Lancer un intent implicite depuis Compose

On récupère le contexte avec `LocalContext.current`, puis on appelle `context.startActivity(...)`.

*Source : projet démo v2, `MainActivity.kt` (`DemoDashboardScreen`)*
```kotlin
val context = LocalContext.current
```
```kotlin
                Button(
                    onClick = {
                        // Ouverture d'une application externe (ex. Google Maps sur Mont-Saint-Hilaire)
                        val gmmIntentUri = Uri.parse("geo:45.5622,-73.1917?q=Mont-Saint-Hilaire")
                        val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri)
                        context.startActivity(mapIntent)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Ouvrir App Externe (Maps / Geo)")
                }
```

**Protéger le lancement quand aucune app n'existe**

*Source : diapo 006*
```kotlin
fun ouvrirPage(contexte: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))

    try {
        contexte.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        // Aucune application ne peut traiter cette demande
    }
}
```
Import : `android.content.ActivityNotFoundException`. Pour `ACTION_DIAL`, c'est la même structure avec une `Uri` `tel:…` (*aucun code `DIAL` dans les sources*).

**Partager du texte (`ACTION_SEND` et Chooser)**

*Source : diapo 007*
```kotlin
val sendIntent = Intent(Intent.ACTION_SEND).apply {
    type = "text/plain"
    putExtra(
        Intent.EXTRA_TEXT,
        "Message partagé depuis le cours de développement mobile !"
    )
}

context.startActivity(
    Intent.createChooser(sendIntent, "Partager via")
)
```

*Source : projet démo v2 (même code, dans un bouton)*
```kotlin
                Button(
                    onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "Message partagé depuis le cours de développement mobile !")
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Partager via"))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Partager du texte (ACTION_SEND)")
                }
```

**Ouvrir les paramètres de l'app ou des notifications**

*Source : diapo 008*
```kotlin
// 1. Paramètres de l'application (permissions)
val intentPermissions = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
    data = Uri.fromParts("package", contexte.packageName, null)
}
contexte.startActivity(intentPermissions)

// 2. Paramètres de notification de l'application
val intentNotifs = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
    putExtra(Settings.EXTRA_APP_PACKAGE, contexte.packageName)
}
contexte.startActivity(intentNotifs)
```

Imports utiles : `android.content.Intent`, `android.net.Uri`, `android.provider.Settings`, `androidx.compose.ui.platform.LocalContext`.

### Recette 2 — Prendre une photo : permission, FileProvider et `TakePicture`

**1. Manifeste**

*Source : projet démo v2, `AndroidManifest.xml` ; le `<provider>`, `file_paths.xml` et les deux launchers ci-dessous sont identiques au code des diapos 009 et 010*
```xml
    <uses-permission android:name="android.permission.CAMERA" />
    <uses-permission android:name="android.permission.READ_CONTACTS" />
    <uses-feature android:name="android.hardware.camera" android:required="false" />
```
```xml
        <!-- FileProvider requis pour partager un URI sécurisé avec l'application Caméra -->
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
Le `<provider>` va **dans `<application>`**, au même niveau que les `<activity>`.

**2. `res/xml/file_paths.xml`** (créer le dossier `xml` s'il n'existe pas)

*Source : projet démo v2, `res/xml/file_paths.xml`*
```xml
<?xml version="1.0" encoding="utf-8"?>
<paths xmlns:android="http://schemas.android.com/apk/res/android">
    <cache-path name="my_images" path="images/" />
</paths>
```

**3. Composable : états, launchers et bouton**

*Source : projet démo v2, `MainActivity.kt`*
```kotlin
    var logMessage by remember { mutableStateOf("Prêt pour les démonstrations en classe.") }
    var capturedImageUri by remember { mutableStateOf<Uri?>(null) }
    var tempPhotoUri by remember { mutableStateOf<Uri?>(null) }

    // Caméra
    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            capturedImageUri = tempPhotoUri
            logMessage = "Photo capturée avec succès !"
        } else {
            logMessage = "Prise de photo annulée."
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            val imageDir = File(context.cacheDir, "images").apply { mkdirs() }
            val file = File(imageDir, "demo_photo_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            tempPhotoUri = uri
            takePictureLauncher.launch(uri)
        } else {
            logMessage = "Permission Caméra refusée."
        }
    }
```
```kotlin
                Button(
                    onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Prendre une photo (Caméra + FileProvider)")
                }

                capturedImageUri?.let { uri ->
                    AsyncImage(
                        model = uri,
                        contentDescription = "Aperçu photo",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                    )
                }
```
Ordre d'exécution : bouton → demande de permission → création du fichier dans `cacheDir/images/` → `getUriForFile` → `TakePicture` → affichage avec Coil (`AsyncImage`).

**Partager un fichier via FileProvider.** Ce cas n'est **pas présent dans les sources** : le FileProvider n'y sert qu'à la caméra. Si on vous le demande, on combine le `getUriForFile` ci-dessus avec le partage de la Recette 1 :
```kotlin
// (ajout : liaison selon le style du prof — combinaison de getUriForFile (démo caméra) et ACTION_SEND (démo partage) ; non montré dans les sources)
val fichier = File(File(context.cacheDir, "images").apply { mkdirs() }, "export.jpg")
val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", fichier)
val sendIntent = Intent(Intent.ACTION_SEND).apply {
    type = "image/*"
    putExtra(Intent.EXTRA_STREAM, uri)
    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
}
context.startActivity(Intent.createChooser(sendIntent, "Partager via"))
```
Le fichier doit se trouver dans un dossier déclaré dans `file_paths.xml`, sinon `getUriForFile` lance une exception.

### Recette 3 — Sélecteurs système (aucune permission requise)

*Source : projet démo v2*
```kotlin
    var capturedImageFromPhoneUri by remember { mutableStateOf<Uri?>(null) }

    val choisirPhoto = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            // Le système vous donne une URI sécurisée en lecture seule
            capturedImageFromPhoneUri = uri
        } else {
            // L'utilisateur a annulé la sélection
        }
    }

    // Contacts
    val pickContactLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickContact()
    ) { contactUri ->
        if (contactUri != null) {
            val cursor = context.contentResolver.query(contactUri, null, null, null, null)
            cursor?.use {
                if (it.moveToFirst()) {
                    val nameIndex = it.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME)
                    val name = if (nameIndex >= 0) it.getString(nameIndex) else "Inconnu"
                    logMessage = "Contact sélectionné : $name"
                }
            }
        }
    }

    // Ouverture de fichier (SAF)
    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        logMessage = if (uri != null) "Fichier ouvert : $uri" else "Aucun fichier sélectionné."
    }
```
```kotlin
                Button(
                    onClick = { choisirPhoto.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    ) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Choisir une une image")
                }

                Button(
                    onClick = { pickContactLauncher.launch(null) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Choisir un contact (PickContact)")
                }

                Button(
                    onClick = { openDocumentLauncher.launch(arrayOf("application/pdf", "image/*")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Ouvrir un document (SAF OpenDocument)")
                }
```
La diapo 011 montre le même launcher `choisirPhoto`, sans la ligne `capturedImageFromPhoneUri = uri` (le `if` ne contient que le commentaire).

**Enregistrer un fichier à l'endroit choisi par l'utilisateur (`CreateDocument`)**

*Source : diapo 012*
```kotlin
val exporter = rememberLauncherForActivityResult(
    ActivityResultContracts.CreateDocument("application/json")
) { uri ->
    uri?.let {
        contexte.contentResolver.openOutputStream(it)?.use { flux ->
            /* écrire */
        }
    }
}

exporter.launch("export.json")
```
Aucun FileProvider ni aucune permission : c'est l'utilisateur qui choisit l'emplacement.

Imports : `androidx.activity.compose.rememberLauncherForActivityResult`, `androidx.activity.result.contract.ActivityResultContracts`, `androidx.activity.result.PickVisualMediaRequest`, `android.provider.ContactsContract`.

### Recette 4 — Ajouter un deep link (schéma personnalisé)

**1. Manifeste.** On ajoute un `intent-filter` dans l'`<activity>` existante, sans toucher au filtre `MAIN`/`LAUNCHER`.

*Source : diapo 016 (format `demofilms://film/...`)*
```xml
<activity android:name=".MainActivity" android:exported="true">
    <intent-filter>
        <action android:name="android.intent.action.VIEW" />
        <category android:name="android.intent.category.DEFAULT" />
        <category android:name="android.intent.category.BROWSABLE" />
        <data android:scheme="demofilms" android:host="film" />
    </intent-filter>
</activity>
```

*Source : diapo 019 (App Link vérifié)*
```xml
<activity
    android:name=".MainActivity"
    android:exported="true">
    <intent-filter android:autoVerify="true">
        <action android:name="android.intent.action.VIEW" />
        <category android:name="android.intent.category.DEFAULT" />
        <category android:name="android.intent.category.BROWSABLE" />
        <data
            android:scheme="https"
            android:host="exemple.com"
            android:pathPattern="/film/.*" />
    </intent-filter>
</activity>
```
Fichier `assetlinks.json` publié sur le site :

*Source : diapo 019*
```json
[
    {
        "relation": [
            "delegate_permission/common.handle_all_urls"
        ],
        "target": {
            "namespace": "android_app",
            "package_name": "cstjean.mobile2.demofilms",
            "sha256_cert_fingerprints": [
                "FA:C8:1C:..." /* Empreinte SHA-256 de votre certificat de signature */
            ]
        }
    }
]
```

*Source : projet démo v2, `AndroidManifest.xml`*
```xml
        <activity
            android:name=".MainActivity"
            android:exported="true"
            android:launchMode="singleTop">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>

            <!-- Deep Link personnalisé (schéma custom) -->
            <intent-filter>
                <action android:name="android.intent.action.VIEW" />
                <category android:name="android.intent.category.DEFAULT" />
                <category android:name="android.intent.category.BROWSABLE" />
                <data android:scheme="monapp" android:host="produit" />
            </intent-filter>

            <!-- Android App Link (HTTPS avec autoVerify) -->
            <intent-filter android:autoVerify="true">
                <action android:name="android.intent.action.VIEW" />
                <category android:name="android.intent.category.DEFAULT" />
                <category android:name="android.intent.category.BROWSABLE" />
                <data
                    android:scheme="https"
                    android:host="www.example.com"
                    android:pathPrefix="/profile" />
            </intent-filter>
        </activity>
```
Le projet démo utilise `monapp://produit` et un App Link avec `pathPrefix="/profile"` ; la diapo utilise `demofilms://film` et `pathPattern="/film/.*"`.

**2a. Lire le lien dans l'activity (approche du projet démo)**

*Source : projet démo v2, `MainActivity.kt`*
```kotlin
// Note : FragmentActivity est requis pour BiometricPrompt
class MainActivity : FragmentActivity() {

    private var deepLinkUriState = mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        deepLinkUriState.value = intent?.data

        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    DemoDashboardScreen(
                        activity = this,
                        incomingDeepLink = deepLinkUriState.value,
                        onClearDeepLink = { deepLinkUriState.value = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        deepLinkUriState.value = intent.data
    }
}
```
```kotlin
            DemoSectionCard(title = "1. Deep Links & Android App Links") {
                if (incomingDeepLink != null) {
                    Text("URL interceptée : $incomingDeepLink", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    Text("Schéma : ${incomingDeepLink.scheme} | Hôte : ${incomingDeepLink.host}")
                    Text("Paramètre 'id' : ${incomingDeepLink.getQueryParameter("id") ?: "aucun"}")
                    Button(onClick = onClearDeepLink) { Text("Réinitialiser l'URL") }
                } else {
                    Text("Aucun Deep Link actif. Cliquez ci-dessous pour simuler l'ouverture d'un lien interne ou utilisez ADB.")
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        // Simule un appel externe vers notre propre Deep Link
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("monapp://produit?id=42"))
                        context.startActivity(intent)
                    }) {
                        Text("Tester Deep Link (monapp://)")
                    }
                }
            }
```

**2b. Relier le lien à une destination Navigation Compose (approche de la diapo, `navDeepLink`)**

*Source : diapo 017*
```kotlin
composable<DetailsRoute>(
    deepLinks = listOf(
        navDeepLink<DetailsRoute>(basePath = "demofilms://film")
    )
) { backStackEntry ->
    val route: DetailsRoute = backStackEntry.toRoute()

    // route.idFilm vient directement de l'URL : demofilms://film/42
}
```
Avec `basePath`, l'argument `idFilm` est ajouté au chemin (`demofilms://film/42`). Le `<data>` du manifeste doit correspondre (`scheme="demofilms"`, `host="film"`). Dans le corps, on affiche l'écran de détails comme d'habitude avec `route.idFilm`.

**2c. Ouvrir le deep link depuis une notification**

*Source : diapo 018*
```kotlin
val filmId = 42
val titreFilm = "Le Retour du Jedi"

val lien = Intent(
    Intent.ACTION_VIEW,
    "demofilms://film/$filmId".toUri() // Devient "demofilms://film/42"
)

val pendingIntent = TaskStackBuilder.create(contexte).run {
    addNextIntentWithParentStack(lien)

    getPendingIntent(
        filmId, // ID 42 pour identifier uniquement cette notification
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}
```
Ce `pendingIntent` se passe ensuite à la notification (`setContentIntent`, cours sur les notifications). `titreFilm` n'est pas utilisé dans l'extrait de la diapo. Imports : `androidx.core.app.TaskStackBuilder` *(ou `android.app.TaskStackBuilder` ; la diapo ne précise pas)*, `android.app.PendingIntent`, `androidx.core.net.toUri`.

**3. Tester** (*source : README du projet démo* ; remplacer le paquet par celui de votre app, par exemple `cstjean.mobile2.exemples` pour la v2) :
```
adb shell am start -W -a android.intent.action.VIEW -d "https://www.example.com/profile?id=99" com.example.advancedmod
```
On peut aussi utiliser une page web contenant un lien vers `demofilms://film/<idfilm>` (diapo), ou le bouton « Tester Deep Link » ci-dessus.

### Recette 5 — Recevoir des intents d'une autre app (`ACTION_SEND`)

*Source : diapo 013*
```xml
<activity android:name=".MainActivity" android:exported="true">
    <intent-filter>
        <action android:name="android.intent.action.SEND" />
        <category android:name="android.intent.category.DEFAULT" />
        <data android:mimeType="text/plain" />
    </intent-filter>
</activity>
```
L'`<activity>` doit avoir `android:exported="true"`. Le texte reçu se lit dans l'activity avec `intent?.getStringExtra(Intent.EXTRA_TEXT)` *(ajout : symétrique de `putExtra(Intent.EXTRA_TEXT, …)` de la démo)*.

### Recette 6 — Stocker un jeton : variante A, `SecureTokenManager` (Tink, DataStore, Keystore)

*Source : projet démo v2, `security/SecureTokenManager.kt` (fichier complet)*
```kotlin
package cstjean.mobile2.exemples.security

import android.content.Context
import android.util.Base64
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeyTemplates
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.integration.android.AndroidKeysetManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "secure_auth_prefs")

class SecureTokenManager(private val context: Context) {

    private val TOKEN_KEY = stringPreferencesKey("encrypted_jwt_token")
    private val aead: Aead

    init {
        AeadConfig.register()
        // Génère ou récupère une clé maîtresse dans l'Android Keystore
        val keysetHandle = AndroidKeysetManager.Builder()
            .withSharedPref(context, "master_keyset", "master_key_preference")
            .withKeyTemplate(KeyTemplates.get("AES256_GCM"))
            .withMasterKeyUri("android-keystore://_androidx_security_master_key_")
            .build()
            .keysetHandle

        aead = keysetHandle.getPrimitive(Aead::class.java)
    }

    val tokenFlow: Flow<String?> = context.dataStore.data.map { prefs ->
        val encryptedBase64 = prefs[TOKEN_KEY] ?: return@map null
        try {
            val cipherText = Base64.decode(encryptedBase64, Base64.DEFAULT)
            val plainText = aead.decrypt(cipherText, null)
            String(plainText, Charsets.UTF_8)
        } catch (e: Exception) {
            null
        }
    }

    suspend fun saveToken(plainToken: String) {
        val cipherText = aead.encrypt(plainToken.toByteArray(Charsets.UTF_8), null)
        val encryptedBase64 = Base64.encodeToString(cipherText, Base64.DEFAULT)
        context.dataStore.edit { prefs ->
            prefs[TOKEN_KEY] = encryptedBase64
        }
    }

    suspend fun clearToken() {
        context.dataStore.edit { prefs ->
            prefs.remove(TOKEN_KEY)
        }
    }
}
```
Utilisation dans un composable :

*Source : projet démo v2*
```kotlin
    val scope = rememberCoroutineScope()
    val tokenManager = remember { SecureTokenManager(context) }
    val savedToken by tokenManager.tokenFlow.collectAsState(initial = "Chargement...")
```
```kotlin
                Text("Jeton déchiffré actuel : ${savedToken ?: "Aucun jeton enregistré"}")

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        scope.launch {
                            val fakeDummyJsonJwt = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.dummyjson_demo_token"
                            tokenManager.saveToken(fakeDummyJsonJwt)
                            logMessage = "Jeton chiffré via Tink/Keystore et sauvegardé dans DataStore !"
                        }
                    }) {
                        Text("Sauvegarder Token")
                    }

                    OutlinedButton(onClick = {
                        scope.launch {
                            tokenManager.clearToken()
                            logMessage = "Jeton supprimé."
                        }
                    }) {
                        Text("Effacer")
                    }
                }
```
`saveToken` et `clearToken` sont des `suspend fun` : il faut les appeler dans `scope.launch { }` ou `viewModelScope.launch { }`.

### Recette 7 — Stocker un jeton : variante B, `SecureStorage`, `SessionManager` et Keystore (démo FilmsPro)

C'est la variante que **la démo pas à pas** intègre à l'app de films (session et API). Elle correspond au style du prof : un `object` et des noms en français.

**1. `SecureStorage`**

*Source : démo FilmsPro, étape 6*
```kotlin
import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.content.edit
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object SecureStorage {

    private const val PREFS_NAME = "secure_film_prefs"
    private const val KEY_ALIAS = "gestionfilms_aes_key"

    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"

    private var preferences: SharedPreferences? = null

    fun initialiser(context: Context) {
        preferences = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    // Récupère la clé existante ou en génère une nouvelle.
    private fun obtenirCle(): SecretKey {

        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE)
        keyStore.load(null)

        val cleExistante = keyStore.getKey(KEY_ALIAS, null)

        if (cleExistante != null) {
            return cleExistante as SecretKey
        }

        val generateur = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE
        )

        val specification = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or
                    KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(
                KeyProperties.ENCRYPTION_PADDING_NONE
            )
            .setKeySize(256)
            .build()

        generateur.init(specification)

        return generateur.generateKey()
    }

    // Chiffre et sauvegarde une valeur.
    fun enregistrer(cle: String, valeur: String) {

        val cipher = Cipher.getInstance(TRANSFORMATION)

        cipher.init(Cipher.ENCRYPT_MODE, obtenirCle())

        val donnees = cipher.doFinal(
            valeur.toByteArray(Charsets.UTF_8)
        )

        val donneesEncodees = Base64.encodeToString(
            donnees,
            Base64.NO_WRAP
        )

        val ivEncode = Base64.encodeToString(
            cipher.iv,
            Base64.NO_WRAP
        )

        preferences?.edit {
            putString(cle, donneesEncodees)
            putString("${cle}_iv", ivEncode)
        }
    }

    // Récupère et déchiffre une valeur.
    fun recuperer(cle: String): String? {
        return try {
            val prefs = preferences ?: return null

            val donneesEncodees = prefs.getString(cle, null) ?: return null
            val ivEncode = prefs.getString("${cle}_iv", null) ?: return null

            val donnees = Base64.decode(donneesEncodees, Base64.NO_WRAP)
            val iv = Base64.decode(ivEncode, Base64.NO_WRAP)

            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                obtenirCle(),
                GCMParameterSpec(128, iv)
            )

            val resultat = cipher.doFinal(donnees)
            String(resultat, Charsets.UTF_8)
        } catch (e: Exception) {
            // En cas de corruption, de modification du keystore ou d'erreur de clé,
            // on nettoie l'entrée corrompue pour éviter un crash en boucle.
            e.printStackTrace()
            supprimer(cle)
            null
        }
    }

    // Supprime une valeur.
    fun supprimer(cle: String) {
        preferences?.edit {
            remove(cle)
            remove("${cle}_iv")
        }
    }
}
```

**2. `SessionManager`**

*Source : démo FilmsPro, étape 7. Les lignes `// ...` cachent la déclaration de `_jeton` et `jeton`, qui vient du cours sur les API.*
```kotlin
object SessionManager {
    private const val KEY_TOKEN = "jwt_token"

    // ...
    // (ajout : liaison selon le style du prof — déclaration masquée par "// ..." dans la démo,
    //  déduite de "_jeton.value" et de "session.jeton.collectAsStateWithLifecycle()")
    private val _jeton = MutableStateFlow<String?>(null)
    val jeton: StateFlow<String?> = _jeton

    /**
     * Initialise le stockage sécurisé.
     */
    fun initialiser(context: Context) {
        SecureStorage.initialiser(context)

        try {
            _jeton.value = SecureStorage.recuperer(KEY_TOKEN)
        } catch (e: Exception) {
            e.printStackTrace()
            SecureStorage.supprimer(KEY_TOKEN)
            _jeton.value = null
        }
    }

    /**
     * Ouvre une session et sauvegarde le jeton.
     */
    fun ouvrirSession(jeton: String) {
        SecureStorage.enregistrer(KEY_TOKEN, jeton)
        _jeton.value = jeton
    }

    /**
     * Ferme la session.
     */
    fun fermerSession() {
        SecureStorage.supprimer(KEY_TOKEN)
        _jeton.value = null
    }
}
```

**3. Initialiser au démarrage**

*Source : démo FilmsPro, étape 8.* N'oubliez pas `android:name=".DemoFilmsApplication"` dans le manifeste (guide de style).
```kotlin
class DemoFilmsApplication : Application() {
    // ...

    override fun onCreate() {
        super.onCreate()

        // Initialisation de la session pour récupérer le jeton
        SessionManager.initialiser(this)

        NotificationHelper(this).creerCanalPush()
    }
}
```

**4. Choisir l'écran de départ selon le jeton**

*Source : démo FilmsPro, étape 9.* La démo écrit `GestionFilmsApplication` ici mais `DemoFilmsApplication` à l'étape 8 : utilisez **le nom de votre classe Application**.
```kotlin
@Composable
private fun DemoFilmsNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    // Récupération du repository à partir du contexte de l'application
    val context = LocalContext.current
    val app = context.applicationContext as GestionFilmsApplication
    val repository = app.repository
    val locationRepository = app.locationRepository
    val cinemaRepository = app.cinemaRepository
    val session = SessionManager
    val jeton by session.jeton.collectAsStateWithLifecycle()

    // Si un jeton est trouvé, identifier la destination de départ comme étant la liste de films.
    val destinationDeDepart = if (jeton != null) FilmsRoute else LoginRoute

    // ...

    NavHost(
        navController = navController,
        // Modifier la destination de départ
        startDestination = destinationDeDepart,
        modifier = modifier
    ) {
        // ...
    }
}
```

**5. Appel depuis un ViewModel de connexion.** Les démos ne montrent pas cette partie. Voici une liaison dans le style du prof (`viewModelScope.launch`, `try/catch`, `_uiState.update`) :
```kotlin
// (ajout : liaison selon le style du prof — les noms LoginUiState / repository.connecter sont des exemples à adapter au squelette)
fun connecter(onSuccess: () -> Unit) {
    viewModelScope.launch {
        _uiState.update { it.copy(isLoading = true) }
        try {
            val jeton = repository.connecter(_uiState.value.nomUtilisateur, _uiState.value.motDePasse)
            SessionManager.ouvrirSession(jeton)
            _uiState.update { it.copy(isLoading = false) }
            onSuccess()
        } catch (e: Exception) {
            _uiState.update { it.copy(isLoading = false, erreur = e.message) }
        }
    }
}
```
Pour se déconnecter : `SessionManager.fermerSession()`. Comme `jeton` devient `null`, `destinationDeDepart` repasse à `LoginRoute`.

### Recette 8 — Authentification biométrique (version simple, projet démo)

*Source : projet démo v2. `activity` est la `FragmentActivity` passée au composable.*
```kotlin
                Button(
                    onClick = {
                        val biometricManager = BiometricManager.from(activity)
                        if (biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS) {
                            val executor = ContextCompat.getMainExecutor(activity)
                            val prompt = BiometricPrompt(activity, executor, object : BiometricPrompt.AuthenticationCallback() {
                                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                                    logMessage = "Authentification biométrique RÉUSSIE !"
                                }
                                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                                    logMessage = "Erreur biométrique : $errString"
                                }
                            })
                            val info = BiometricPrompt.PromptInfo.Builder()
                                .setTitle("Vérification Biométrique")
                                .setSubtitle("Démo en classe")
                                .setNegativeButtonText("Annuler")
                                .build()
                            prompt.authenticate(info)
                        } else {
                            logMessage = "Biométrie non configurée sur cet appareil/émulateur."
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Lancer BiometricPrompt")
                }
```

**Version des diapos : vérifier, puis afficher l'invite**

*Source : diapo 023*
```kotlin
val autorisations = BiometricManager.Authenticators.BIOMETRIC_STRONG or
BiometricManager.Authenticators.DEVICE_CREDENTIAL

when (BiometricManager.from(contexte).canAuthenticate(autorisations)) {
    BiometricManager.BIOMETRIC_SUCCESS -> { /* on peut proposer le verrouillage */ }
    BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> { /* rien d'enregistré : proposer de configurer */ }
    BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> { /* aucun capteur */ }
    BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> { /* temporairement indisponible */ }
    else -> { /* autre cas : désactiver l'option */ }
}
```

*Source : diapo 024*
```kotlin
val invite = BiometricPrompt(
    activite,
    ContextCompat.getMainExecutor(activite),
    object : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) { deverrouiller()
}
        override fun onAuthenticationFailed() { /* une tentative ratée : l'invite reste affichée */ }
        override fun onAuthenticationError(code: Int, message: CharSequence) { /* reste verrouillé */ }
    }
)

val info = BiometricPrompt.PromptInfo.Builder()
    .setTitle("Déverrouiller Apex")
    .setSubtitle("Confirmez votre identité")
    .setAllowedAuthenticators(autorisations)
    .build()

invite.authenticate(info)
```
`activite` est la `FragmentActivity`, et `autorisations` vient de la diapo 023. `deverrouiller()` n'est pas défini dans la diapo.

### Recette 9 — Biométrie et verrouillage automatique (version complète, démo FilmsPro)

**Version des diapos du verrouillage automatique**

*Source : diapo 026*
```kotlin
object VerrouillageManager : DefaultLifecycleObserver {
    private var instantArrierePlan = 0L
    val verrouille = MutableStateFlow(true)

    override fun onStop(owner: LifecycleOwner) {
        instantArrierePlan = SystemClock.elapsedRealtime()
    }

    override fun onStart(owner: LifecycleOwner) {
        if (SystemClock.elapsedRealtime() - instantArrierePlan > 30_000L) verrouille.value = true
    }
}

// Dans Application.onCreate()
ProcessLifecycleOwner.get().lifecycle.addObserver(VerrouillageManager)
```
La démo FilmsPro ci-dessous fait la même chose de façon plus complète (`LockManager`, `LockScreen`, enregistrement dans `MainActivity`).

**1. `util/BiometricAuthManager`**

*Source : démo FilmsPro, étape 2*
```kotlin
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

class BiometricAuthManager(private val activity: FragmentActivity) {

    private val biometricManager = BiometricManager.from(activity)

    /**
     * Vérifie si l'appareil supporte et a configuré la biométrie forte.
     */
    fun canAuthenticate(): Boolean {
        return biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) ==
                BiometricManager.BIOMETRIC_SUCCESS
    }

    /**
     * Lance l'authentification biométrique avec des callbacks pour chaque cas.
     */
    fun authenticate(
        title: String,
        subtitle: String,
        negativeButtonText: String = "Annuler",
        onSuccess: () -> Unit,
        onFailed: () -> Unit = {},
        onError: (Int, CharSequence) -> Unit = { _, _ -> }
    ) {
        if (!canAuthenticate()) {
            onError(-1, "Biométrie non disponible sur cet appareil.")
            return
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    onFailed()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    onError(errorCode, errString)
                }
            }
        )

        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButtonText(negativeButtonText)
            .build()

        prompt.authenticate(info)
    }
}
```

**2. `util/LockManager`**

*Source : démo FilmsPro, étape 3*
```kotlin
import android.os.SystemClock
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

object LockManager : DefaultLifecycleObserver {
    private var nbMillisecondesArrierePlan = 0L

    // État observable pour l'interface Compose
    private val _verrouille = MutableStateFlow(true)
    val verrouille: StateFlow<Boolean> = _verrouille

    override fun onStop(owner: LifecycleOwner) {
        // Enregistre l'instant précis où l'application quitte l'écran
        nbMillisecondesArrierePlan = SystemClock.elapsedRealtime()
    }

    override fun onStart(owner: LifecycleOwner) {
        // Au retour au premier plan, on vérifie si le délai (ex: 30 secondes) est dépassé
        if (nbMillisecondesArrierePlan > 0L 
            && (SystemClock.elapsedRealtime() - nbMillisecondesArrierePlan > 30_000L)) {
            _verrouille.value = true
        }
    }

    fun debloquer() {
        _verrouille.value = false
    }
}
```

**3. `ui/screens/LockScreen`**

*Source : démo FilmsPro, étape 4*
```kotlin
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun LockScreen(onRetryClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Application Verrouillée",
                style = MaterialTheme.typography.headlineMedium
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Veuillez vous authentifier pour continuer.",
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(onClick = onRetryClick) {
                Text("Déverrouiller avec la biométrie")
            }
        }
    }
}
```

**4. `MainActivity`** : remplacer `ComponentActivity` par `FragmentActivity`.

*Source : démo FilmsPro, étape 5*
```kotlin
class MainActivity : FragmentActivity() {
    // ...

    private val biometricAuthManager by lazy { BiometricAuthManager(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 1. Enregistrement de l'observateur global du cycle de vie du processus
        ProcessLifecycleOwner.get().lifecycle.addObserver(LockManager)

        // ...

        setContent {
            DemoFilmsTheme {
                // 2. On écoute l'état de verrouillage en temps réel
                val estVerrouille by LockManager.verrouille.collectAsState()

                // 3. Dès que l'application se verrouille, on déclenche la biométrie automatiquement
                LaunchedEffect(estVerrouille) {
                    if (estVerrouille) {
                        lancerVerificationBiometrique()
                    }
                }

                // 4. Routage de l'interface selon l'état
                if (estVerrouille) {
                    LockScreen(
                        onRetryClick = { lancerVerificationBiometrique() }
                    )
                } else {
                    DemoFilmsApp()
                }
            }
        }
    }

    // ...

    private fun lancerVerificationBiometrique() {
        if (biometricAuthManager.canAuthenticate()) {
            biometricAuthManager.authenticate(
                title = "Vérification Biométrique",
                subtitle = "Démo en classe",
                onSuccess = {
                    Log.d("BIOMETRIC", "Succès depuis le manager !")
                    LockManager.debloquer()
                },
                onFailed = {
                    Log.d("BIOMETRIC", "Échec ponctuel")
                },
                onError = { code, msg ->
                    Log.e("BIOMETRIC", "Erreur [$code] : $msg")
                }
            )
        } else {
            Log.w("BIOMETRIC", "Biométrie non configurée.")
        }
    }

    // ...
}
```
Imports à ajouter : `androidx.fragment.app.FragmentActivity`, `androidx.lifecycle.ProcessLifecycleOwner` (dépendance `lifecycle-process`), `androidx.compose.runtime.collectAsState`, `androidx.compose.runtime.LaunchedEffect`, `androidx.compose.runtime.getValue`, `android.util.Log`.

**Thème (projet démo v2)** : avec `FragmentActivity`, le manifeste v2 utilise `@style/Theme.AppCompat.DayNight.NoActionBar` et ajoute la dépendance `com.google.android.material:material`. Si l'app plante au démarrage à cause du thème, vérifiez ces deux éléments.

**Émulateur** : la biométrie doit d'abord être **configurée** (verrou d'écran et empreinte dans les paramètres de l'émulateur). Sinon, `canAuthenticate()` retourne `false` et on voit « Biométrie non configurée ».

### Recette 9b — Se connecter avec Credential Manager

*Source : diapo 028*
```kotlin
try {
    val resultat = gestionnaire.getCredential(contexte, requete)

    when (val identifiant = resultat.credential) {
        is PasswordCredential -> {
            val nomUtilisateur = identifiant.id
            val motDePasse = identifiant.password
            connexionParMotDePasse(nomUtilisateur, motDePasse)
        }
        is PublicKeyCredential -> {
            val reponseAuth = identifiant.authenticationResponseJson
            connexionParPasskey(reponseAuth)
        }
        else -> {
            Log.w("AUTH", "Type de justificatif inconnu")
        }
    }
} catch (e: GetCredentialException) {
    // L'utilisateur a annulé la boîte de dialogue ou aucun compte n'est disponible
    Log.e("AUTH", "Erreur ou annulation : ${e.message}")
}
```
La diapo ne montre pas la création de `gestionnaire` et de `requete`, ni les fonctions `connexionParMotDePasse` et `connexionParPasskey`. La boîte de dialogue affichée est celle de la capture de la diapo 27 (voir 1.8).

### Recette 10 — UiState et ViewModel

- Les démos du cours 12 **n'utilisent pas** de ViewModel ni de UiState pour ces fonctionnalités.
  - Le projet démo garde tout dans des `remember { mutableStateOf(...) }` du composable.
  - La démo FilmsPro utilise des `object` singletons qui exposent un `StateFlow` : `LockManager.verrouille` et `SessionManager.jeton`. On les observe avec `collectAsState()` ou `collectAsStateWithLifecycle()`.
- Les **launchers** (`rememberLauncherForActivityResult`), `LocalContext` et `startActivity` doivent rester **dans le composable**, car ils ont besoin du contexte ou de l'activity. Le ViewModel reçoit seulement le résultat, par exemple une `Uri`.
- Si le squelette a un ViewModel, on peut conserver une `Uri` choisie dans le UiState :
```kotlin
// (ajout : liaison selon le style du prof)
data class ProfilUiState(
    val photoUri: Uri? = null,
    val isLoading: Boolean = false,
    val erreur: String? = null
)

fun modifierPhoto(uri: Uri?) {
    _uiState.update { it.copy(photoUri = uri) }
}
```
Dans le composable, le launcher appelle cette fonction : `rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> viewModel.modifierPhoto(uri) }`.

### Checklist (examen pratique)

**Intents implicites**
- [ ] `val context = LocalContext.current` dans le composable
- [ ] `Intent(Intent.ACTION_…, Uri.parse("…"))` ou `.apply { type = …; putExtra(…) }`
- [ ] Un partage passe par `Intent.createChooser(...)`
- [ ] Le cas « aucune app disponible » est géré (`try/catch (e: ActivityNotFoundException)`, diapo 6)

**FileProvider**
- [ ] `<uses-permission CAMERA>` dans le manifeste, et `RequestPermission` à l'exécution
- [ ] `<provider>` dans `<application>` avec `authorities="${applicationId}.fileprovider"`, `exported="false"` et `grantUriPermissions="true"`
- [ ] `res/xml/file_paths.xml` dont le chemin correspond au code (`cacheDir/images`)
- [ ] `FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)`

**Deep link**
- [ ] `intent-filter` avec `VIEW`, `DEFAULT`, `BROWSABLE` et `<data scheme host>`
- [ ] Activity avec `exported="true"` (et `launchMode="singleTop"` + `onNewIntent` si l'URI est lue dans l'activity)
- [ ] Lien vers l'écran : `intent.data` ou `navDeepLink`
- [ ] Test avec `adb shell am start -W -a android.intent.action.VIEW -d "…" <package>`

**Jeton**
- [ ] Dépendances (Tink et DataStore, **ou** rien de plus que le JDK pour `SecureStorage`)
- [ ] `SessionManager.initialiser(this)` dans `Application.onCreate()`, et `android:name` dans le manifeste
- [ ] `ouvrirSession(jeton)` après la connexion, `fermerSession()` à la déconnexion
- [ ] `startDestination` dynamique (`if (jeton != null) FilmsRoute else LoginRoute`)

**Biométrie**
- [ ] Dépendances `biometric` (et `lifecycle-process` pour le verrouillage)
- [ ] `MainActivity : FragmentActivity()`
- [ ] `canAuthenticate()` est vérifié avant `authenticate`
- [ ] `ProcessLifecycleOwner.get().lifecycle.addObserver(LockManager)`
- [ ] `LockScreen` ou `App` selon `estVerrouille`

### Erreurs courantes

| Symptôme | Cause probable |
|---|---|
| `ActivityNotFoundException` | Aucune app ne gère l'intent (émulateur sans app Téléphone ou Cartes) |
| `IllegalArgumentException: Failed to find configured root…` | Le fichier n'est pas dans un dossier déclaré dans `file_paths.xml`, ou l'authority ne correspond pas |
| La caméra s'ouvre mais aucune image n'apparaît | `capturedImageUri = tempPhotoUri` manque dans le callback `success` |
| Le lien `monapp://…` ouvre le navigateur ou rien du tout | `BROWSABLE` ou `DEFAULT` manque, ou le `scheme`/`host` ne correspond pas |
| Le 2e deep link est ignoré quand l'app est ouverte | `onNewIntent` est absent (avec `singleTop`) |
| Plantage : « FragmentActivity requise » pour `BiometricPrompt` | L'activity hérite encore de `ComponentActivity` |
| Plantage au démarrage après le passage à `FragmentActivity` | Thème du manifeste ou dépendance `material` (voir le thème AppCompat de la v2) |
| « Biométrie non configurée » | Pas de verrou d'écran ni d'empreinte enregistrés sur l'appareil ou l'émulateur |
| L'app ne se reverrouille jamais | L'observateur n'est pas ajouté à `ProcessLifecycleOwner`, ou le délai de 30 s n'est pas écoulé |
| Le jeton est toujours `null` au redémarrage | `SessionManager.initialiser` n'est pas appelé, ou `android:name` manque pour l'Application |
| Le déchiffrement échoue (`AEADBadTagException`…) | IV manquant ou différent ; `recuperer` supprime alors l'entrée et retourne `null` |
| `saveToken` ne compile pas dans un `onClick` | C'est une `suspend fun` : il faut l'appeler dans `scope.launch { }` |
