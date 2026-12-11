# 14 - Débogage, performance et distribution

**Sommaire**

- Partie 1 — Théorie
  - 1. Introduction : les trois volets
  - 2. Débogage : documenter une erreur, ADB, Crashlytics
  - 3. Performance : Performance Monitoring, Profiler d'Android Studio, Layout Inspector
  - 4. Distribution : publication, boutiques, compte développeur, fiche, monétisation, AAB signé, validation, tests internes, rapports
  - 5. Lien avec le projet DemoFilms (versionCode, versionName, buildTypes release)
  - 6. Ce qui N'EST PAS dans les diapos (à ne pas sur-étudier)
  - 7. Questions d'examen possibles
- Partie 2 — Pratique
  - Recette 1 : documenter un bogue (+ commandes ADB)
  - Recette 2 : déboguer un projet squelette avec les outils de la démo
  - Recette 3 : vérifier / limiter les recompositions d'un écran Compose
  - Recette 4 : choisir le bon outil du Profiler
  - Recette 5 : ajouter Crashlytics / Performance Monitoring et tester
  - Recette 6 : préparer une version release et l'AAB signé
  - Checklist finale + erreurs courantes

> **Avertissement important.** Les diapos du cours 14 sont un **survol** (le prof dit lui-même : « Sans entrer dans les détails », « L'important pour ce cours est simplement de savoir qu'ils existent »). Le seul code Kotlin des diapos est le **bouton qui lance une exception de test Crashlytics** (diapo 011). Les autres images sont des captures : sortie de `adb version` (diapo 006) et de `adb devices` (diapo 007), console Firebase Crashlytics (012-014), console Performance Monitoring (018-020), Profiler (021) et Layout Inspector (024) — décrites ci-dessous. Les commandes ADB de capture et d'enregistrement d'écran (diapo 008) **ne figurent pas** dans les images extraites. Le reste du code vient de **DemoFilms** ou est marqué comme ajout.

---

## Partie 1 — Théorie

### 1. Introduction : les trois volets

*Source : diapos cours 14, « Introduction »*

Développer une app fonctionnelle sur son poste n'est que **la première étape du cycle de vie logiciel**. Pour une app prête pour le grand public, il faut maîtriser trois volets :

| Volet | Objectif (selon les diapos) |
|---|---|
| **Débogage** | Déboguer efficacement **au-delà des outils de base** (LogCat, débogueur) |
| **Performance** | Surveiller les performances **en production et en développement** |
| **Distribution** | **Publier et maintenir** son application sur les plateformes officielles |

---

### 2. Débogage

#### 2.1 Les outils de base (déjà connus)

*Source : diapos cours 14*

Les diapos rappellent que vous êtes déjà familiers avec **LogCat** et le **débogueur**. Elles ne les détaillent pas davantage (pas de niveaux de log, pas de points d'arrêt expliqués dans ce cours). Il arrive cependant qu'on ait besoin de **plus d'outils** → ADB et Crashlytics.

#### 2.2 Documenter une erreur

*Source : diapos cours 14*

Pour documenter une erreur rencontrée, préciser **le plus d'informations possible** :

1. **Modèle d'appareil**
2. **Version d'Android**
3. **Version de l'app**
4. **La liste des étapes précises pour reproduire le problème**
5. **La fréquence**

> Truc mnémo : *Appareil – Android – App – Étapes – Fréquence*.

#### 2.3 ADB — Android Debug Bridge

*Source : diapos cours 14*

- **Définition** : ADB permet de **faire le pont entre l'ordinateur et l'appareil / émulateur**.
- Il est **intégré aux Android SDK Platform-Tools** ; il est donc **déjà inclus avec le SDK d'Android**.
- **Installation** : repérer le dossier `platform-tools` (souvent `Android/Sdk/platform-tools`) et l'**ajouter aux variables d'environnement (PATH)**.
- **Tester la configuration** : `adb version`

```text
PS C:\Users\sebas> adb version
Android Debug Bridge version 1.0.41
Version 37.0.1-15733141
Installed as C:\Users\sebas\Downloads\platform-tools-latest-windows\platform-tools\adb.exe
Running on Windows 10.0.26300
```
*Source : diapo 006 (capture de la sortie attendue dans PowerShell)* → si la commande répond avec la version et le chemin `...\platform-tools\adb.exe`, le PATH est bien configuré.

- **Téléphone physique** : il faut **activer les options pour les développeurs** (déjà fait si vous lancez vos apps sur le téléphone).
- **Lister les appareils** : `adb devices`
- **Plusieurs appareils** (ex. émulateur + appareil physique) : il faut **préciser l'appareil** avec `-s`.

```bash
adb version
adb devices
adb -s emulator-5554 install app/build/outputs/apk/debug/app-debug.apk
```
*Source : diapos cours 14 (commandes citées telles quelles)*

Sortie de `adb devices` montrée dans la diapo :
```
PS C:\Users\sebas> adb devices
List of devices attached
emulator-5554   device
```
*Source : diapo 007 (capture PowerShell)* → l'émulateur `emulator-5554` est l'identifiant à passer à `-s`.

- Une multitude de **commandes shell** peuvent être exécutées sur l'appareil (doc : developer.android.com/tools/adb#shellcommands).
- Exemples donnés : faire une **capture d'écran** et faire un **enregistrement de ce qui se produit à l'écran**. *(Les commandes exactes ne sont pas dans le texte ni dans les images extraites de la diapo 008 ; voir le lien de la doc ADB ci-dessus.)*
- **Utilité** : ces commandes permettent de **bien documenter les problèmes rencontrés**.

#### 2.4 Crashlytics (Firebase)

*Source : diapos cours 14 (d'après le matériel de G. Trudeau Saint-Hilaire)*

- **Problème** : comme l'app est déployée sur les divers appareils des usagers, il devient difficile d'**identifier les erreurs rencontrées par les utilisateurs**.
- **Définition** : **Crashlytics est un outil de Firebase** qui permet d'accéder aux problèmes (plantages) de notre application.
- **Utilité** : la plateforme aide à **suivre, hiérarchiser et résoudre les problèmes en temps réel**.
- **Installation** : dans Android Studio, utiliser l'**assistant Firebase** pour ajouter les dépendances.
  - La **dépendance** va dans le `build.gradle` **(App)**.
  - Le **plugin** va dans le `build.gradle` **(Project)**.
- **Tester** : **générer une exception** (volontairement) puis consulter la **console Firebase**.

```kotlin
Button(
    onClick = {
        throw RuntimeException("Test Crash")
    }
) {
    Text("Test crash")
}
```
*Source : diapo 011*

**Ce que montre la console Firebase (diapos 012 à 014, projet « 5C4-DemoGr2 », app `cstjean.mobile2.demofilms`)**

| Diapo | Écran | Contenu visible |
|---|---|---|
| 012 | Tableau de bord **Crashlytics** | Filtre « Type d'événement = Plantages », période « 7 derniers jours » ; indicateurs **Utilisateurs n'ayant pas subi de plantage** (0 %) et **Sessions sans plantage** (0 %) ; graphique **Tendances** (plantages / utilisateurs) ; liste **Problèmes** (filtre « État du problème = Ouverts ») avec colonnes Problèmes, Versions, Tendances, Événements, Utilisateurs. Problème listé : `AboutScreenKt.AboutScreen$lambda$0$0$0` — `java.lang.RuntimeException - Test Crash`, versions 1.0 – 1.0, 1 événement, 1 utilisateur, étiquette « Nouveau problème ». |
| 013 | Détail du problème | Titre `AboutScreenKt.AboutScreen$lambda$0$0$0`, `java.lang.RuntimeException - Test Crash`, paquet `cstjean.mobile2.demofilms.ui.screens`, fichier **`AboutScreen.kt:26`** ; « Cette version présente 1 événement de plantage affectant 1 utilisateur » ; onglets **Insights IA** / Insights sur les données (Issue Summary : Exception Type `java.lang.RuntimeException`) ; graphique **Nombre total d'événements par version** (1.0) ; répartition **Appareils** (100 % Google), **Systèmes d'exploitation** (100 % Android 17), **États des appareils** ; bouton **Fermer** (le problème). |
| 014 | Section **Événements** | Récapitulatif : version 1.0 (1), Android 17, appareil `Sdk_gphone64_x86_64` (émulateur), date/heure ; onglets **Trace de la pile**, Clés, Journaux et fils d'Ariane, Données, Déploiements ; « Fatal Exception: java.lang.RuntimeException — Test Crash » ; première ligne de la pile : `cstjean.mobile2.demofilms.ui.screens.AboutScreenKt.AboutScreen$lambda$0$0$0 (AboutScreen.kt:26)`, suivie des appels Compose (`androidx.compose.foundation.ClickableNode...`, `androidx.compose.ui.input.pointer...`). |

→ Crashlytics fournit donc les informations utiles pour documenter un bogue (**version de l'app, version d'Android, modèle d'appareil**, trace de la pile pointant le **fichier et la ligne**).

| Outil | Où ? | Sert à |
|---|---|---|
| LogCat / débogueur | Poste de dev (Android Studio) | Investiguer pendant le développement |
| ADB | Ligne de commande ↔ appareil/émulateur | Commandes sur l'appareil, installer un APK, capture/enregistrement d'écran pour documenter |
| Crashlytics | Console Firebase | Voir les plantages **des vrais utilisateurs**, en temps réel |

---

### 3. Performance

#### 3.1 Performance Monitoring (Firebase)

*Source : diapos cours 14*

- **Définition** : le **SDK de Performance Monitoring** récolte **automatiquement** des données sur :
  - le **temps de démarrage**,
  - le **temps d'affichage**,
  - les **requêtes réseau**.
- **Utilité** : améliorer l'application **selon les données réelles** (production).
- **Piège** : certaines données peuvent prendre **jusqu'à 24 h** avant d'être disponibles.
- **Installation** : comme Crashlytics → **assistant Firebase** ; dépendance dans `build.gradle` (App), plugin dans `build.gradle` (Project).

**Ce que montre la console Firebase « Performances » (diapos 018 à 020, app DemoFilms)**

| Diapo | Écran | Contenu visible |
|---|---|---|
| 018 | Tableau de bord **Performances** | Sélecteur **Centile 90 %**, Filtre, « 7 derniers jours » ; carte **Délai de démarrage de l'application** : « La métrique Délai de démarrage de l'application (4,23 s) est 0 % plus lente par rapport aux 0 jour avant » ; graphique en secondes ; comparaison **Toutes les versions** (4,23 s) / version **1.0 (1)** (4,23 s) ; bouton « Voir les détails de la métrique » ; tuiles « Sélectionnez une métrique » pour en ajouter d'autres. |
| 019 | Onglets **Requêtes de réseau** / **Traces personnalisées** / **Rendu de l'écran** | Tableau des traces réseau (colonnes Réponse, Modification de « 7 j », Réussite) : `dummyjson.com/**` 1,23 s, 75 % de réussite (4 échantillons) ; `m.media-amazon.com/**` 884 ms, 100 % ; `www.omdbapi.com/**` 683 ms, 100 %. Bouton « Créer un format d'URL personnalisé ». |
| 020 | Détail d'une requête (`www.omdbapi.com/**`) | Onglets **Temps de réponse** (683 ms), **Taux de réussite** (100 %), Taille des données utiles de réponse / de requête ; distribution (90 % = 683 ms) ; **Tendance dans le temps** filtrable par **Version de l'application** ; « Voir toutes les sessions ». |

→ On retrouve les trois catégories récoltées automatiquement : **démarrage** (018), **requêtes réseau** (019-020) et **rendu de l'écran** (onglet de la diapo 019).

#### 3.2 Profiler d'Android Studio

*Source : diapos cours 14*

- Outils fournis par Android Studio pour investiguer les **problèmes de performance**.
- Chacun a une **courbe d'apprentissage importante** ; **l'important pour le cours est de savoir qu'ils existent**.

| Tâche du Profiler | Ce qu'elle fait | Pour repérer… |
|---|---|---|
| **Capture System Activities (System Trace)** | Enregistre et analyse les interactions détaillées entre l'app et les ressources système (cœurs CPU, threads, affichage des images) | Ralentissements, problèmes de **fluidité** |
| **View Live Telemetry** | Affiche **en temps réel** l'évolution globale des ressources (CPU, mémoire, réseau) | Comportement général **en direct** |
| **Find CPU Hotspots (Java/Kotlin Method Recording)** | Enregistre l'exécution **exacte de toutes les méthodes** Java/Kotlin et leur durée | Fonctions qui consomment **le plus de CPU** |
| **Find CPU Hotspots (Callstack Sample)** | Capture **périodiquement** la pile d'appels (Java, Kotlin **et natif C/C++**) | Goulots d'étranglement CPU, **impact minimal** sur les performances |
| **Analyze Memory Usage (Heap Dump)** | **Instantané** de la mémoire à un moment précis | Objets alloués, leur taille, **fuites de mémoire** |
| **Find Memory Leaks with LeakCanary** | Intègre **LeakCanary** au profiler | Détection **automatique** des fuites (objets non libérés par le **Garbage Collector**) |
| **Track Memory Consumption (Java/Kotlin Allocations)** | Suit **en continu** l'allocation/libération des objets Java/Kotlin | Comment et où la mémoire est utilisée **au fil du temps** |
| **Track Memory Consumption (Native Allocations)** | Surveille les allocations du code **natif (C/C++)** | Optimiser l'empreinte mémoire **de bas niveau** |

**Capture de l'écran d'accueil du Profiler (diapo 021)**

- Fenêtre **Profiler**, onglets **Home** / **Past Recordings**.
- À gauche : l'appareil (« Pixel 10, Android 17, API 37 ») et la liste des processus (colonnes **Process name**, **PID**, **Manifest Configuration**). L'app `cstjean.mobile2.demof...` est **Debuggable** ; les apps système (`com.android.systemui`, `com.google.android...`) sont **Profileable**.
- À droite : **Tasks** = les 8 tuiles du tableau ci-dessous (Capture System Activities, View Live Telemetry, Find CPU Hotspots ×2, Analyze Memory Usage, Find Memory Leaks with LeakCanary, Track Memory Consumption ×2).
- En bas : **Start profiler task from** « Now (attaches to selected process) », un avertissement « This task recommends the proce... » et le bouton **Start anyway**.

**Différences à retenir (pièges d'examen) :**

| Comparaison | A | B |
|---|---|---|
| Method Recording vs Callstack Sample | **Toutes** les méthodes, durée exacte, Java/Kotlin seulement | **Échantillonnage périodique**, inclut le natif, **impact minimal** |
| Heap Dump vs Allocations | **Instantané** à un moment précis | Suivi **continu** dans le temps |
| Java/Kotlin Allocations vs Native Allocations | Objets Java/Kotlin | Code natif C/C++ |
| Live Telemetry vs System Trace | Vue **globale** en temps réel (CPU, mémoire, réseau) | Analyse **détaillée** CPU/threads/images (fluidité) |
| Heap Dump vs LeakCanary | Inspection manuelle d'un instantané | Détection **automatique** des fuites |

**Fuite de mémoire** (définition des diapos) : objets **qui ne sont pas libérés par le Garbage Collector**.

#### 3.3 Layout Inspector

*Source : diapos cours 14*

- Outil qui permet de **valider le nombre de recompositions** de notre interface.
- Il devient alors possible de **valider les interactions entre les Composable, les ViewModels et les données**.

**Captures du Layout Inspector sur DemoFilms (diapo 024)**

- Panneau **Component Tree** avec la section **Recomposition counts** (bouton **Reset** pour remettre les compteurs à zéro) et trois colonnes à icônes. D'après le panneau Attributes du composable sélectionné, la 2e colonne = **nombre de recompositions (count)** et la 3e = **recompositions sautées (skips)** ; la 1re colonne n'est pas nommée dans la capture.

| Composable | Col. 1 | Count | Skips |
|---|---|---|---|
| DemoFilmsTheme | — | 2 | — |
| MaterialTheme | — | — | — |
| DemoFilmsApp | 1 | — | — |
| Scaffold | — | 2 | 1 |
| DemoFilmsNavHost (sélectionné) | — | — | 1 |
| NavHost | — | — | — |
| MediaScreen | — | — | — |
| Scaffold (imbriqué) | — | 1 | — |
| NavigationBar | — | 2 | 1 |

- Panneau **Attributes** du composable sélectionné (`DemoFilmsNavHost`) : x = 0dp, y = 54dp, width = 411dp, height = 765dp ; **Parameters** (`modifier`, `navController` = NavHostController) ; section **Recomposition** : **count = 0**, **skips = 1**.
- Seconde capture : l'aperçu de l'écran de l'app (liste « Films » avec Dumbo, F1: The Movie, barre de navigation Films / Profil / À propos) où chaque composable est **encadré** ; `DemoFilmsNavHost` est surligné.
- *(Les chiffres « — » = case vide dans la capture.)*

**Rappel (cours précédents) — pourquoi compter les recompositions ?**

*Source : diapos cours 03 et 04*

- Cycle de vie d'un composable : **Composition** (affiché la 1re fois) → **Recomposition** (s'exécute à nouveau suite à un changement d'état) → **Décomposition** (retiré de l'écran).
- Lorsque l'**état observé est modifié**, la **recomposition** est appelée.
- `remember` : conserve les valeurs pendant les recompositions ; `mutableStateOf` : rend la valeur observable par Compose.
- Mettre à jour le `StateFlow` de l'écran **force une recomposition** ; on l'observe avec `collectAsStateWithLifecycle()`.

> Donc : si le Layout Inspector montre qu'un composable se recompose **beaucoup plus souvent que prévu**, c'est que l'état qu'il observe change trop souvent (ou qu'il observe trop d'état).

---

### 4. Distribution

*Source : diapos cours 14 (d'après le matériel de G. Trudeau Saint-Hilaire)*

#### 4.1 Publication : site web vs boutique

- On **peut** publier via un **site web que vous gérez vous-même** (les usagers téléchargent et installent l'app — « sources inconnues »).
- Le prof **recommande fortement** d'utiliser les **plateformes de distribution officielles**.

#### 4.2 Boutiques

- Avantages : **vitrine importante**, **sceau de confiance**, **fonctionnalités de monétisation simples**.
- **Google Play** = la plus utilisée pour Android.
- Autres exemples : **Samsung Galaxy Store**, **Amazon Appstore**, **F-Droid**.

#### 4.3 Compte développeur

- **Première étape** : ouvrir un compte développeur.
- **Coût** : Google Play **25 USD une seule fois** vs Apple **99 USD annuellement**.
- Compte associé à votre **nom ou entreprise** → **délai** possible et **documents officiels** à envoyer pour prouver l'identité.
- C'est aussi l'étape où vous **signez le contrat d'entente** avec la boutique.
- Pour **faire payer** : créer un **profil supplémentaire** (taxes, impôts, etc.). Vous devez **déclarer vos revenus** ; les plateformes fournissent des **rapports de ventes** et s'occupent habituellement de **remettre les taxes perçues**.

#### 4.4 Fiche de l'application

- Une fois le compte ouvert : créer la **fiche** d'une application.
- La majorité des informations est **modifiable jusqu'à la publication** ; la fiche **n'est pas encore publique**.
- Informations **obligatoires**, **dans toutes les langues ciblées** : catégorie, public cible, information de contact, images, description, etc.
- La boutique utilise ces données pour **personnaliser les résultats** dans son app de téléchargement.
- **Attention** à bien respecter les exigences pour que l'app soit acceptée.

#### 4.5 Monétisation

| Type | Définition | Exemple |
|---|---|---|
| **Produit consommable** | Acheté **plusieurs fois** ; une fois utilisé/épuisé, doit être **racheté** | Monnaie de jeu |
| **Produit non consommable** | Acheté **une seule fois**, associé **de façon permanente** au compte, **se restaure** sur les autres appareils | Version premium |
| **Abonnement** | Accès à du contenu/fonctionnalités sur une **base récurrente** (mensuelle, annuelle…) **jusqu'à l'annulation** | — |

- Frais de service : les plateformes gardent généralement **30 %** des revenus.
- Ces frais ne plaisent pas à tout le monde (ex. **Epic Games v. Apple**).
- **Depuis 2021**, possible de baisser à **15 %** sous conditions. Google : tout développeur inscrit au programme via **Google Play Console** obtient **15 % sur son premier million USD** de revenus annuels, chaque année civile.
- **Prix** : Google Play permet un **prix de base** converti **automatiquement en monnaie locale** (arrondi + taxes selon les pays) ; on peut aussi **ajuster manuellement** le prix pour certains pays/régions.

#### 4.6 Publication : release et AAB signé

- Compte ouvert + app créée → créer un **« release »** dans la fiche et y **envoyer l'application compilée**.
- On peut alors **gérer les versions** et la **description de chaque mise à jour**.
- L'app compilée à envoyer doit être une **Android App Bundle (AAB) signée**.
- Les **APK** (l'ancien format de distribution) **ne sont plus acceptés depuis mi-2021** (sur Google Play).
- Références citées : `studio/publish/preparing`, `studio/publish/versioning`, `studio/publish/app-signing`, `guide/app-bundle`.

| | **APK** | **AAB (Android App Bundle)** |
|---|---|---|
| Statut sur Google Play | **Plus accepté depuis mi-2021** | **Format exigé**, doit être **signé** |
| Usage vu en cours | Installer en dev, ex. `adb ... install app/build/outputs/apk/debug/app-debug.apk` | Envoi dans un « release » de la fiche |
| Qualificatif des diapos | « l'ancien format de distribution » | — |

#### 4.7 Validation

- Le contrat accepté à la création du compte impose des **conditions** à respecter.
- Certaines plateformes font une **validation complète** avant publication : Google Play soumet les apps à une **revue automatisée et parfois humaine** (avant la mise en ligne **ou lors de mises à jour**) et peut **bloquer ou rejeter** une version non conforme.
- **Prévoir du temps** : parfois **plusieurs jours** (surtout nouveau compte) → ne pas envoyer en révision **la veille** de la publication annoncée.
- Google Play : un **compte personnel récent** doit faire une **période de test fermé de 14 jours avec au moins 12 testeurs actifs** avant de demander l'accès à la **production**.
- Si refus : vous recevez **la raison** et devez corriger.
- **Raisons de refus les plus communes** : l'app **plante**, **droit d'auteur**, **confidentialité**, **données manquantes**, **contenu inapproprié**.
- **Apple** est encore plus sévère.
- Une fois acceptée, la **version est figée** et peut être publiée. Les **mises à jour** et la modification de certaines **métadonnées** (titre, description, captures d'écran…) doivent repasser des **vérifications**.

#### 4.8 Plateformes de tests ou internes

- Publier à un **nombre restreint d'usagers** → faire **tester** et **récolter des commentaires** avant le grand public.
- Aussi pour un contexte **contrôlé** (ex. app pour les **employés d'une entreprise**).
- Exemples cités : **Firebase App Distribution**, **TestFlight** (Apple), **publication privée Google Play (Managed Google Play / work)**.

#### 4.9 Rapports et suivi

- Rapports pour mesurer **ventes** et **téléchargements**.
- **Gérer les commentaires** des usagers : notes et commentaires **influencent grandement les téléchargements futurs**.

---

### 5. Lien avec le projet DemoFilms

*Source : `DemoFilms/app/build.gradle.kts`*

```kotlin
defaultConfig {
    applicationId = "cstjean.mobile2.demofilms"
    minSdk = 24
    targetSdk = 37
    versionCode = 1
    versionName = "1.0"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
}

buildTypes {
    release {
        optimization {
            enable = false
        }
    }
}
```

- `versionCode` / `versionName` : la **« version de l'app »** à indiquer quand on documente un bogue et ce que l'on gère dans les « releases » (les diapos renvoient à la doc *versioning* sans détailler). Ce qu'on peut dire à partir du projet : `versionCode` est un **entier** (`1`), `versionName` une **chaîne** affichable (`"1.0"`).
- `buildTypes { release { ... } }` : configuration propre à la version **release**. Dans DemoFilms, le bloc `optimization` est **désactivé** (`enable = false`).
- Le fichier `app/src/main/keepRules/rules.keep` contient le commentaire du gabarit : *« AGP will combine all keep rule files in src/main/keepRules to pass to R8 »* → c'est là qu'on mettrait des **règles R8** (seule mention de R8 dans les sources ; **non expliqué dans les diapos**).
- Dépendances `debugImplementation(...)` (ex. `libs.androidx.compose.ui.tooling`) : incluses **seulement en debug**.
- Tests présents dans le gabarit : `ExampleUnitTest` (`src/test`, JUnit, `testImplementation(libs.junit)`) et `ExampleInstrumentedTest` (`src/androidTest`).

---

### 6. Ce qui N'EST PAS dans les diapos du cours 14

Pour ne pas perdre de temps : les diapos de ce cours **ne traitent pas** de : niveaux de log de Logcat, `Log.d`/TAG, points d'arrêt détaillés, `derivedStateOf`, clés de `LazyColumn`, stabilité Compose, explication de R8/minification/obfuscation, build variants/flavors, keystore et procédure de signature détaillée, tests unitaires. Si une question d'examen y touche, répondre avec prudence à partir des notes des autres cours.

---

### 7. Questions d'examen possibles

1. **Quels sont les trois volets pour passer d'une app fonctionnelle à une app grand public ?**
   → Déboguer efficacement (au-delà des outils de base), surveiller les performances (production et dev), publier et maintenir sur les plateformes officielles.
2. **Quelles informations fournir pour documenter un bogue ?**
   → Modèle d'appareil, version d'Android, version de l'app, étapes précises pour reproduire, fréquence.
3. **Qu'est-ce qu'ADB et où le trouve-t-on ?**
   → Android Debug Bridge : pont entre l'ordinateur et l'appareil/émulateur ; inclus dans les SDK Platform-Tools (dossier `platform-tools`, à ajouter au PATH).
4. **Comment vérifier qu'ADB est bien configuré ? Lister les appareils ?**
   → `adb version` ; `adb devices`.
5. **Un émulateur et un téléphone sont branchés. Comment installer l'APK debug sur l'émulateur ?**
   → `adb -s emulator-5554 install app/build/outputs/apk/debug/app-debug.apk`.
6. **Prérequis pour utiliser ADB sur un téléphone physique ?**
   → Activer les options pour les développeurs.
7. **À quoi sert Crashlytics ?**
   → Outil Firebase pour suivre, hiérarchiser et résoudre en temps réel les plantages vécus par les utilisateurs.
8. **Où vont la dépendance et le plugin Firebase ?**
   → Dépendance dans `build.gradle` (App), plugin dans `build.gradle` (Project) ; ajoutés via l'assistant Firebase.
9. **Que récolte automatiquement Performance Monitoring ? Quel piège ?**
   → Temps de démarrage, temps d'affichage, requêtes réseau ; certaines données prennent jusqu'à 24 h.
10. **Quel outil du Profiler pour détecter automatiquement les fuites de mémoire ?**
    → Find Memory Leaks with LeakCanary. (Heap Dump permet aussi de les repérer manuellement via un instantané.)
11. **Différence Method Recording vs Callstack Sample ?**
    → Method Recording : toutes les méthodes Java/Kotlin, durée exacte. Callstack Sample : capture périodique de la pile (y compris natif), impact minimal.
12. **Différence Heap Dump vs Allocations ?**
    → Heap Dump = instantané à un moment ; Allocations = suivi continu dans le temps.
13. **Qu'est-ce qu'une fuite de mémoire ?**
    → Des objets qui ne sont pas libérés par le Garbage Collector.
14. **À quoi sert le Layout Inspector dans ce cours ?**
    → Valider le nombre de recompositions et les interactions entre Composables, ViewModels et données.
15. **Quel format envoyer sur Google Play ?**
    → Une Android App Bundle (AAB) signée ; les APK ne sont plus acceptés depuis mi-2021.
16. **Coût d'un compte développeur Google Play vs Apple ?**
    → 25 USD une fois vs 99 USD par année.
17. **Trois types de produits de monétisation ?**
    → Consommable (ex. monnaie de jeu), non consommable (ex. version premium), abonnement.
18. **Frais des plateformes ?**
    → Généralement 30 % ; depuis 2021, 15 % sur le premier million USD annuel (programme Google Play Console).
19. **Condition pour un nouveau compte personnel Google Play avant la production ?**
    → Test fermé de 14 jours avec au moins 12 testeurs actifs.
20. **Raisons courantes de refus ?**
    → App qui plante, droit d'auteur, confidentialité, données manquantes, contenu inapproprié.
21. **Pourquoi utiliser une plateforme de test/interne ?** (ex. Firebase App Distribution, TestFlight)
    → Faire tester par un nombre restreint d'usagers et récolter des commentaires avant le grand public, ou distribuer dans un contexte contrôlé (employés).
22. **Écrire un bouton Compose qui provoque un plantage pour tester Crashlytics.** *(diapo 011)*
    → `Button(onClick = { throw RuntimeException("Test Crash") }) { Text("Test crash") }`.
23. **Dans la console Crashlytics, comment retrouver la ligne fautive ?** *(diapos 013-014)*
    → Onglet **Trace de la pile** : la première ligne dans notre paquet indique le fichier et la ligne (ex. `AboutScreen.kt:26`). La console indique aussi la version de l'app, la version d'Android et l'appareil.
24. **Que doit afficher `adb version` si ADB est bien configuré ?** *(diapo 006)*
    → La version d'Android Debug Bridge, la version des platform-tools et le chemin d'installation (`...\platform-tools\adb.exe`).
25. **Quelles métriques voit-on dans la console Performance Monitoring ?** *(diapos 018-020)*
    → Délai de démarrage de l'application, requêtes réseau (temps de réponse, taux de réussite, par domaine) et rendu de l'écran ; filtrables par centile (90 %) et par version de l'app.
26. **Dans le Layout Inspector, que signifient « count » et « skips » ?** *(diapo 024)*
    → Nombre de fois où le composable a été **recomposé** et nombre de fois où la recomposition a été **sautée** ; le bouton **Reset** remet les compteurs à zéro.
27. **Dans le Profiler, comment est identifiée notre app dans la liste des processus ?** *(diapo 021)*
    → Par son nom de paquet (`cstjean.mobile2.demofilms`) avec la configuration **Debuggable** (les apps système sont **Profileable**) ; on choisit une tâche puis on démarre (« Start profiler task from Now »).

---

## Partie 2 — Pratique

> Le cours 14 n'a **pas de démo**. Les recettes utilisent les commandes des diapos et le code de **DemoFilms**. Tout ajout est marqué.

### Recette 1 — Documenter un bogue (et utiliser ADB)

*Source : diapos cours 14*

1. Noter : **modèle d'appareil**, **version d'Android**, **version de l'app** (`versionName` / `versionCode` dans `app/build.gradle.kts`), **étapes pour reproduire**, **fréquence**.
2. Vérifier ADB et l'appareil ciblé :

```bash
adb version
adb devices
```
3. Si plusieurs appareils, cibler avec `-s` :

```bash
adb -s emulator-5554 install app/build/outputs/apk/debug/app-debug.apk
```
4. Faire une capture d'écran / un enregistrement d'écran avec les commandes shell d'ADB (commandes exactes non disponibles dans les diapos extraites ; voir developer.android.com/tools/adb#shellcommands) pour joindre au rapport.

### Recette 2 — Déboguer un projet squelette avec les outils de la démo

Les diapos se limitent à rappeler **LogCat** et le **débogueur**. Voici les mécanismes de diagnostic réellement présents dans DemoFilms.

**a) Afficher une trace dans la console (println)**

```kotlin
fun selectionnerFilm(film: Film) {
    _filmSelectionne.value = film
    println("Film sélectionné: ${film.titre}")
}
```
*Source : DemoFilms — `viewmodel/MediaViewModel.kt`*

```kotlin
MediaList(FakeFilmData.fullList, onDetailsClick = { film ->
    System.out.println("Titre du film : ${film.titre}")
})
```
*Source : DemoFilms — `ui/screens/MediaScreen.kt` (Preview)*

→ La sortie de `println` apparaît dans **LogCat** quand l'app tourne sur l'appareil/émulateur.

**b) Lever une exception explicite (message clair)**

```kotlin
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
*Source : DemoFilms — `repository/FakeFilmRepository.kt`*

**c) Attraper l'erreur dans le ViewModel et l'afficher (au lieu de planter)**

```kotlin
try {
    val film = repository.trouverFilm(idFilm)
    _uiState.update { it.copy(film = film, isLoading = false) }
} catch (e: Exception) {
    _uiState.update { it.copy(isLoading = false, erreur = e.message) }
}
```
*Source : DemoFilms — `viewmodel/MediaDetailsViewModel.kt` (reformaté)*

```kotlin
uiState.erreur != null -> {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Erreur : ${uiState.erreur}")
    }
}
```
*Source : DemoFilms — `ui/screens/MediaScreen.kt`*

Pour un `Flow` (Room) : `.catch { e -> _errorMessage.value = e.message; emit(emptyList()) }` *(Source : DemoFilms — `MediaViewModel.kt`)*.

**d) Démarche dans le projet squelette**

1. Lancer l'app, reproduire le plantage, lire dans **LogCat** l'exception et la **première ligne qui pointe dans votre paquet** (`cstjean.mobile2...`).
2. Ouvrir ce fichier/ligne ; poser un point d'arrêt et lancer avec le **débogueur** pour inspecter les variables.
3. Ajouter au besoin un `println(...)` comme dans la démo.
4. Pour une erreur « prévisible » (API, BD), l'attraper dans le ViewModel et la mettre dans `erreur` du UiState.

*(Étapes 1–2 : démarche générale ; les diapos ne détaillent pas LogCat ni les points d'arrêt.)*

### Recette 3 — Vérifier / limiter les recompositions d'un écran Compose

*Source : diapos cours 14 (Layout Inspector) + cours 04 + DemoFilms*

1. Lancer l'app, ouvrir le **Layout Inspector**, cliquer **Reset** dans « Recomposition counts », puis interagir et observer les colonnes **count** (recompositions) et **skips** (recompositions sautées) de chaque composable (diapo 024).
2. Si un composable se recompose trop : vérifier **quel état il observe**.
3. Bonnes pratiques présentes dans le cours/la démo :

```kotlin
// État local conservé entre recompositions et observable par Compose
var menuOuvert by remember { mutableStateOf(false) }
```
*Source : DemoFilms — `ui/screens/MediaScreen.kt` (commentaire du prof : « Force donc une recomposition si la valeur change. »)*

```kotlin
val uiState by viewModel.uiState.collectAsStateWithLifecycle()
```
*Source : DemoFilms — `MediaScreen.kt` (observation sûre vis-à-vis du cycle de vie, cours 04)*

```kotlin
}.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = MediaUiState(isLoading = true)
)
```
*Source : DemoFilms — `MediaViewModel.kt`*

- Garder les écrans **stateful** (`XxxScreen`) / **stateless** (`XxxContent`) séparés : seul l'état passé en paramètre fait recomposer le contenu.
- Modifier l'état avec `_uiState.update { it.copy(...) }` : seul ce qui change déclenche la recomposition.

> `derivedStateOf`, clés de `LazyColumn` (`items(films, key = ...)`), stabilité : **absents** des diapos et de DemoFilms (la démo utilise `items(films) { film -> ... }` sans clé). Ne pas les inventer à l'examen si non demandé.

### Recette 4 — Choisir le bon outil du Profiler

*Source : diapos cours 14*

| Symptôme | Outil |
|---|---|
| L'interface saccade / manque de fluidité | Capture System Activities (System Trace) |
| Je veux voir CPU/mémoire/réseau en direct | View Live Telemetry |
| Quelle fonction Kotlin prend le plus de CPU ? (précis) | Find CPU Hotspots (Java/Kotlin Method Recording) |
| Goulot CPU, impact minimal, code natif inclus | Find CPU Hotspots (Callstack Sample) |
| Quels objets sont en mémoire maintenant ? | Analyze Memory Usage (Heap Dump) |
| Détecter automatiquement une fuite | Find Memory Leaks with LeakCanary |
| Évolution des allocations Kotlin dans le temps | Track Memory Consumption (Java/Kotlin Allocations) |
| Mémoire du code C/C++ | Track Memory Consumption (Native Allocations) |
| Temps de démarrage / affichage / réseau **chez les vrais usagers** | Firebase Performance Monitoring |

### Recette 5 — Ajouter Crashlytics / Performance Monitoring et tester

*Source : diapos cours 14*

1. Android Studio → **assistant Firebase** → Crashlytics (ou Performance Monitoring).
2. Vérifier : **dépendance** dans `build.gradle` (App), **plugin** dans `build.gradle` (Project). Dans DemoFilms, les plugins du projet se déclarent ainsi :

```kotlin
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
}
```
*Source : DemoFilms — `build.gradle.kts` (Project)*

3. Pour tester Crashlytics, **générer une exception** (ex. un bouton de test) :

```kotlin
Button(
    onClick = {
        throw RuntimeException("Test Crash")
    }
) {
    Text("Test crash")
}
```
*Source : diapo 011*

4. Lancer l'app, cliquer sur le bouton (l'app plante), puis consulter la **console Firebase** → Crashlytics : le problème apparaît (« Nouveau problème », `java.lang.RuntimeException - Test Crash`) ; ouvrir **Trace de la pile** pour voir le fichier et la ligne (diapos 012-014). Pour Performance Monitoring, consulter **Performances** (démarrage, requêtes réseau, rendu de l'écran) en attendant jusqu'à **24 h** (diapos 016, 018-020).

### Recette 6 — Préparer une version release et l'AAB signé

*Source : diapos cours 14 + DemoFilms `app/build.gradle.kts`*

1. Mettre à jour la version dans `defaultConfig` :

```kotlin
versionCode = 1
versionName = "1.0"
```
*Source : DemoFilms — `app/build.gradle.kts` (incrémenter pour chaque nouvelle version envoyée)*

2. Vérifier le bloc release :

```kotlin
buildTypes {
    release {
        optimization {
            enable = false
        }
    }
}
```
*Source : DemoFilms — `app/build.gradle.kts`.* Règles R8 éventuelles : `app/src/main/keepRules/rules.keep`.

3. Générer une **Android App Bundle signée** (pas un APK pour Google Play). *(Les diapos (035) disent seulement qu'il faut générer une AAB signée et renvoient à la doc `app-signing` ; aucune capture du menu. Ajout hors diapos : dans Android Studio, menu Build → « Generate Signed App Bundle or APK… ».)*
4. Dans la console de la boutique : **fiche** complète (catégorie, public cible, contact, images, description, dans toutes les langues ciblées) → créer un **release** → envoyer l'AAB → décrire la mise à jour.
5. Passer par un **test fermé/interne** (Google Play : 14 jours, 12 testeurs actifs pour un compte personnel récent).
6. Soumettre à la **validation** en prévoyant plusieurs jours.

---

### Checklist finale

- [ ] Bogue documenté : appareil, version Android, version app, étapes, fréquence
- [ ] `adb version` / `adb devices` fonctionnent ; `-s` si plusieurs appareils
- [ ] Erreurs prévisibles attrapées dans le ViewModel (`try/catch` → `erreur`) et affichées (`Text("Erreur : ...")`)
- [ ] Recompositions vérifiées au Layout Inspector ; `remember { mutableStateOf(...) }` et `collectAsStateWithLifecycle()` utilisés
- [ ] Bon outil du Profiler choisi selon le symptôme
- [ ] Firebase : dépendance (App) + plugin (Project) ; test avec `throw RuntimeException("Test Crash")` puis console Crashlytics
- [ ] `versionCode` / `versionName` mis à jour
- [ ] **AAB signé** (pas APK) pour Google Play
- [ ] Fiche complète, test fermé, délai de validation prévu

### Erreurs courantes

| Erreur | Correction |
|---|---|
| `adb` introuvable | Ajouter `platform-tools` au PATH |
| Commande ADB ambiguë (plusieurs appareils) | Ajouter `-s emulator-5554` (ou l'identifiant donné par `adb devices`) |
| Téléphone non listé par `adb devices` | Activer les options pour les développeurs |
| Envoyer un APK sur Google Play | Envoyer une **AAB signée** (APK refusés depuis mi-2021) |
| Plugin Firebase mis dans le `build.gradle` (App) | Plugin → Project ; dépendance → App |
| Pas de données Performance Monitoring | Attendre jusqu'à 24 h |
| Soumettre la veille du lancement | La validation peut prendre plusieurs jours |
| Rapport de bogue « ça plante » sans détails | Les 5 informations obligatoires |
| Exception non attrapée qui fait planter l'écran | `try { } catch (e: Exception) { _uiState.update { it.copy(erreur = e.message) } }` |
| Oublier `remember` → l'état local est perdu à chaque recomposition | `var x by remember { mutableStateOf(...) }` |
