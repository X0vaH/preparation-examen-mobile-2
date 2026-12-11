# 03 - Cycle de vie et programmation asynchrone

**Sommaire**
- Partie 1 — Théorie
  1. Cycle de vie d'une Activity (rappel)
  2. Cycle de vie d'un composable
  3. Pourquoi l'asynchronisme ? (thread principal, ANR)
  4. Historique : Threads et AsyncTask
  5. Coroutines Kotlin
  6. Les fonctions `suspend`
  7. CoroutineScope : `lifecycleScope`, `viewModelScope`, `CoroutineScope`, `LaunchedEffect`
  8. Les Dispatchers (`Main`, `IO`, `Default`) et `withContext()`
  9. Introduction aux Flows (+ `StateFlow`, `collectAsStateWithLifecycle` vus dans la démo)
  10. Tableaux comparatifs et pièges
  11. Questions d'examen possibles
- Partie 2 — Pratique (repository → UiState → ViewModel → écran → checklist)

> **Note sur les sources.** Les exemples de code et les schémas des diapos (images) ont été transcrits ci-dessous avec la mention *Source : diapo NNN* : diagramme du cycle de vie d'une Activity (diapo 3), cycle de vie d'un composable (diapo 5), Thread Java (diapo 10), AsyncTask (diapo 12), fonction `suspend` (diapo 16), `LaunchedEffect` (diapo 17), Flow + `collect` (diapo 20). Le reste du code vient du projet démo du prof **DemoFilms** (`cours/06 - SQLite et Room/...`).

---

## Partie 1 — Théorie

### 1. Cycle de vie d'une Activity (rappel)

*Source : diapos « Cycle de vie d'une Activity — Rappel »*

| État | Quand ? |
|---|---|
| **Created / Started / Resumed** | L'Activity est **visible** à l'écran. |
| **Paused** | L'Activity est **partiellement visible** ou n'est **plus le point central**. |
| **Stopped** | L'Activity **n'est pas visible**. |
| **Destroyed** | L'Activity **n'existe plus**. |

- **Le cycle de vie des Activity demeure le même dans un projet Kotlin / Jetpack.**
- **Événements critiques** (diapo) :
  - **Rotation de l'écran** → provoque la **destruction et la recréation** de l'Activity (changement de configuration).
  - **Mise en arrière-plan** → provoque la **mise en pause / arrêt temporaire** de l'Activity **sans la détruire**.

Dans le code du prof, le seul callback redéfini est `onCreate` :

```kotlin
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DemoFilmsTheme {
                DemoFilmsApp()
            }
        }
    }
}
```
*Source : DemoFilms — `MainActivity.kt`*

**Diagramme du cycle de vie d'une Activity** (diagramme officiel Android, en anglais) — *Source : diapo 003*

Chemin principal : **Activity launched** → `onCreate()` → `onStart()` → `onResume()` → **Activity running** → `onPause()` → `onStop()` → `onDestroy()` → **Activity shut down**.

| Transition (libellé du diagramme) | De → vers |
|---|---|
| *Another activity comes into the foreground* (une autre Activity passe au premier plan) | **Activity running** → `onPause()` |
| *User returns to the activity* (l'usager revient) | `onPause()` → `onResume()` |
| *The activity is no longer visible* (n'est plus visible) | `onPause()` → `onStop()` |
| *User navigates to the activity* (l'usager revient sur l'Activity arrêtée) | `onStop()` → **`onRestart()`** → `onStart()` |
| *The activity is finishing or being destroyed by the system* | `onStop()` → `onDestroy()` |
| *Apps with higher priority need memory* (manque de mémoire) | `onPause()` ou `onStop()` → **App process killed** |
| *User navigates to the activity* (après processus tué) | **App process killed** → `onCreate()` (on repart du début) |

Correspondance avec les états des diapos : `onCreate` → Created, `onStart` → Started, `onResume` → Resumed, `onPause` → Paused, `onStop` → Stopped, `onDestroy` → Destroyed.

- `onRestart()` n'est appelée que lorsqu'on revient à une Activity **arrêtée** (Stopped), jamais depuis Paused (de Paused, on retourne directement à `onResume()`).
- Si le processus a été **tué** par le système (mémoire), le retour de l'usager repasse par **`onCreate()`**.

**Pièges**
- Rotation ≠ arrière-plan : la rotation **détruit** puis recrée ; l'arrière-plan **ne détruit pas** (pause/arrêt).
- Une tâche liée à une Activity détruite par une rotation est perdue/annulée → c'est pourquoi on lance le travail dans `viewModelScope` (le ViewModel survit, voir cours 04 MVVM) plutôt que dans l'Activity.

### 2. Cycle de vie d'un composable

*Source : diapo « Cycle de vie d'un composable »*

Compose introduit son propre cycle de vie pour les composants graphiques :

| Étape | Signification |
|---|---|
| 1. **Composition** | Le composable est affiché pour la première fois. |
| 2. **Recomposition** | Le composable s'exécute à nouveau suite à un **changement d'état**. |
| 3. **Décomposition** | Le composable est **retiré de l'écran**. |

- **À retenir** : il faut toujours faire attention à ce qu'une tâche démarrée par un composant soit **arrêtée proprement lorsqu'on quitte la composition** (→ `LaunchedEffect` le fait automatiquement).

**Schéma** (*Source : diapo 005*) : flèche *Enter the Composition* → boîte **Composition** contenant le **Composable**, avec une boucle *Recompose 0 or more times* → flèche *Leave the Composition*.
- Un composable entre **une fois** dans la composition, peut être recomposé **0 fois ou plus**, puis la quitte **une fois**.

Exemple d'état provoquant une recomposition (démo) :
```kotlin
// Force donc une recomposition si la valeur change.
var menuOuvert by remember { mutableStateOf(false) }
```
*Source : DemoFilms — `ui/screens/MediaScreen.kt` (`MediaTopAppBar`)*

### 3. Pourquoi l'asynchronisme ?

*Source : diapos « Pourquoi l'asynchronisme ? »*

- **Par défaut, tout le code Android s'exécute sur un seul Thread : le Thread principal.**
- Rôles du Thread principal :
  - **Mesurer, disposer et dessiner** les éléments graphiques. À **60 FPS**, l'écran doit se rafraîchir **toutes les 16,6 ms**.
  - **Réagir aux événements utilisateur** (clics, défilements, saisies clavier, etc.).
  - → « Ce Thread est déjà bien occupé ! »
- **Requête réseau de 2 secondes sur le Thread principal** → l'interface **gèle**, l'utilisateur **ne peut plus interagir**.
- **Plus de 5 secondes** → le système affiche un dialogue **ANR (Application Not Responding)** proposant de **forcer la fermeture**.
- **Règle** : éviter les opérations d'**entrée/sortie** ou d'utilisation **intensive du CPU** sur le Thread principal.

| Durée du blocage du thread principal | Conséquence |
|---|---|
| > 16,6 ms | Image ratée (rafraîchissement à 60 FPS non respecté) |
| ~2 s | Interface gelée, aucune interaction |
| > 5 s | Dialogue **ANR** |

### 4. Historique : Threads et AsyncTask

*Source : diapos « Historique : Threads et AsyncTask »*

**a) Threads Java (1re solution)** — non retenue à long terme :
- Syntaxe **verbeuse** et difficile à lire.
- **Coût en mémoire élevé**.
- **Aucun lien automatique avec le cycle de vie** de l'Activity.

```java
new Thread(new Runnable() {
    @Override
    public void run() {
        // Tâche lourde en arrière-plan
        runOnUiThread(new Runnable() { ... }); // Retour sur le Main Thread
    }
}).start();
```
*Source : diapo 010 (code Java)*

- La tâche lourde s'exécute dans `run()` d'un nouveau `Thread` ; pour toucher l'interface, il faut revenir sur le thread principal avec **`runOnUiThread(...)`** → callbacks imbriqués (verbeux).

**b) `AsyncTask<Params, Progress, Result>` (2e solution, Google)**
- Structurée autour de **`doInBackground()`** et **`onPostExecute()`**.

Exemple d'implémentation (*Source : diapo 012*, code Java) :
```java
private class ChargerFilmsTask
        extends AsyncTask<Void, Integer, List<Film>> {

    @Override
    protected void onPreExecute() {
        progressBar.setVisibility(View.VISIBLE);
    }

    @Override
    protected List<Film> doInBackground(Void... voids) {

        for (int i = 0; i <= 100; i++) {
            // Travail quelconque
            publishProgress(i);
        }

        return chargerFilmsDepuisServeur();
    }

    @Override
    protected void onProgressUpdate(Integer... valeurs) {
        progressBar.setProgress(valeurs[0]);
    }

    @Override
    protected void onPostExecute(List<Film> films) {
        progressBar.setVisibility(View.GONE);
        afficherFilms(films);
    }
}
```

| Méthode | Thread | Rôle dans l'exemple |
|---|---|---|
| `onPreExecute()` | Principal (UI) | Affiche la `progressBar` (`View.VISIBLE`) |
| `doInBackground(Void...)` | Arrière-plan | Travail long ; appelle `publishProgress(i)` ; retourne le `Result` (`List<Film>`) |
| `onProgressUpdate(Integer...)` | Principal (UI) | Met à jour la progression (`setProgress(valeurs[0])`) |
| `onPostExecute(List<Film>)` | Principal (UI) | Cache la `progressBar` (`View.GONE`) et affiche le résultat |

- Correspondance des types génériques : `Params` = `Void` (paramètre de `doInBackground`), `Progress` = `Integer` (`publishProgress` / `onProgressUpdate`), `Result` = `List<Film>` (retour de `doInBackground`, paramètre de `onPostExecute`).
- **Dépréciée depuis 2020**, car :
  - **Fuites de mémoire** : gardait une référence vers l'Activity parent.
  - Gérait **mal l'annulation** d'une tâche lors de la **rotation d'écran**.
  - **Risque d'exception** après l'exécution lorsqu'on tentait de modifier une Activity **déjà détruite**.
- Pas recommandée, mais vous pourriez la rencontrer dans un projet existant (voir l'exemple ci-dessus).

| | Threads Java | AsyncTask | Coroutines |
|---|---|---|---|
| Lisibilité | Verbeuse | Méthodes `doInBackground()` / `onPostExecute()` | Se lit comme du code séquentiel, sans callbacks |
| Mémoire | Coût élevé | Fuites (réf. à l'Activity) | Des milliers sur peu de threads |
| Lien au cycle de vie | Aucun | Mauvaise annulation (rotation) | Via la portée (`lifecycleScope`, `viewModelScope`, `LaunchedEffect`) |
| Statut | Non retenue | **Dépréciée (2020)** | Solution actuelle |

### 5. Coroutines Kotlin

*Source : diapo « Coroutines Kotlin »*

- **Définition** : une coroutine est une **tâche qui peut être suspendue, puis reprise, sans bloquer le thread** (principal / qui l'a lancée).
- Le code asynchrone **se lit comme du code séquentiel**, **sans empilement de callbacks**.
- On peut exécuter **des milliers de coroutines simultanément sur un petit nombre de threads système** :
  - quand une coroutine est **suspendue**, le thread peut **passer à une autre coroutine** puis revenir plus tard ;
  - un **dispatcher** lie les threads / groupes de threads aux coroutines.
- Utilité : **libérer le thread principal** de certaines tâches.

### 6. Les fonctions `suspend`

*Source : diapo « Coroutines Kotlin — suspend »*

- En Kotlin, une fonction marquée **`suspend`** représente une coroutine.
- Elle peut être appelée **seulement** dans deux contextes :
  1. **Par une autre fonction `suspend`** ;
  2. **Par l'entremise d'une portée de coroutine (`CoroutineScope`)**.
- Il faut **idéalement lier la coroutine à un thread / groupe de threads à l'aide d'un dispatcher**.

Exemple des diapos :
```kotlin
suspend fun fetchFilms(): List<Film> {
    delay(2000) // Suspend la coroutine pendant 2 sec (non-bloquant!)
    return listOf(...)
}
```
*Source : diapo 016*

- `delay(2000)` **suspend** la coroutine 2 s **sans bloquer** le thread (contrairement à un `Thread.sleep`).

Dans la démo :
```kotlin
interface IFilmRepository {
    suspend fun chargerFilms(): List<Film>
    fun observerFilms(): Flow<List<Film>>

    suspend fun trouverFilm(id: Int): Film?

    suspend fun supprimerFilm(id: Int)

    suspend fun ajouterFilm(film: Film)
}
```
*Source : DemoFilms — `repository/IFilmRepository.kt`*

**Piège** : appeler une fonction `suspend` depuis un `onClick` ou une fonction normale du ViewModel → erreur de compilation. Il faut l'envelopper dans `viewModelScope.launch { ... }`.
**Piège** : `observerFilms()` qui retourne un `Flow` **n'est pas** `suspend` (le Flow ne s'exécute qu'à la collecte).

### 7. CoroutineScope (portée d'une coroutine)

*Source : diapos « Coroutines Kotlin — CoroutineScope »*

- La **portée** (`CoroutineScope`) indique **à quoi la coroutine est attachée** par rapport à son cycle de vie.
- Ex. : lier une coroutine au cycle de vie d'une Activity → la coroutine **prend fin quand l'Activity est détruite**.

| Portée | Liée à | Remarque |
|---|---|---|
| **`lifecycleScope`** | Cycle de vie de l'**Activity** ou du **Fragment** | Annulée à la destruction |
| **`viewModelScope`** | Le **ViewModel** | Utilisée partout dans la démo (cours 04) |
| **`CoroutineScope`** | Associée **manuellement** | **À éviter** : on devient responsable de son annulation |
| **`LaunchedEffect`** | Un **composable** (propre à Jetpack Compose) | Composable spécial ; annulée automatiquement quand le composable quitte la composition |

Exemples des diapos (portée liée à l'Activity/Fragment, puis portée manuelle) :
```kotlin
lifecycleScope.launch(Dispatchers.IO) {
    val films = fetchFilms()
}
```
```kotlin
CoroutineScope(Dispatchers.IO).launch {
    val films = fetchFilms()
}
```
*Source : diapo 016*

**`LaunchedEffect`** (diapo) :
- Lance une coroutine à partir d'un composable **lorsqu'il entre dans la composition**.
- Quand l'élément **quitte la composition**, Compose **annule automatiquement** la coroutine.
- Son paramètre (ex. `Unit`) est une **clé** : si sa valeur change, l'effet est **relancé**. Avec `Unit`, il ne s'exécute qu'une fois.
- Il faut alors **préciser le dispatcher avec `withContext()`**.

Exemples d'utilisation (*Source : diapo 017*) :
```kotlin
LaunchedEffect(Unit) {
    val films = withContext(Dispatchers.IO) {
        fetchFilms()
    }
}
```
```kotlin
LaunchedEffect(idFilm) {
    val film = withContext(Dispatchers.IO) {
        fetchFilm(idFilm)
    }
}
```
- `LaunchedEffect(Unit)` : clé constante → exécuté **une seule fois** à l'entrée dans la composition.
- `LaunchedEffect(idFilm)` : clé = `idFilm` → l'effet est **relancé chaque fois que `idFilm` change** (l'ancienne coroutine est annulée).
- `withContext(Dispatchers.IO) { ... }` bascule l'appel sur le pool E/S ; la dernière expression du bloc (`fetchFilms()`) est la valeur retournée et affectée à `films`.
- `LaunchedEffect` n'est pas utilisé dans DemoFilms (la démo passe par `viewModelScope`).

Exemple `viewModelScope.launch` (démo) :
```kotlin
fun supprimerFilm() {
    viewModelScope.launch {
        repository.supprimerFilm(idFilm)
    }
}
```
*Source : DemoFilms — `viewmodel/MediaDetailsViewModel.kt`*

### 8. Les Dispatchers

*Source : diapo « Coroutines Kotlin — Les Dispatchers »*

Les dispatchers indiquent à la coroutine **sur quel pool de threads s'exécuter**.

| Dispatcher | Pour quoi ? | Exemples |
|---|---|---|
| **`Dispatchers.Main`** | Tâches liées à l'**interface** | Mettre à jour l'UI |
| **`Dispatchers.IO`** | Opérations d'**entrée/sortie** | Réseau, fichiers, base de données |
| **`Dispatchers.Default`** | **Calcul intensif** | Calculs, traitement de données |

Préciser / changer de dispatcher :
- dans une fonction `suspend` ou un `LaunchedEffect` : **`withContext(Dispatchers.IO) { ... }`** (diapo 017, démo) ;
- au lancement de la coroutine : **`lifecycleScope.launch(Dispatchers.IO) { ... }`** (diapo 020) ;
- dans un Flow : **`.flowOn(Dispatchers.IO)`** (démo DemoFilms).

```kotlin
override suspend fun chargerFilms(): List<Film> = withContext(Dispatchers.IO) {
    delay(3000.milliseconds)
    FakeFilmData.fullList
}
```
*Source : DemoFilms — `repository/FakeFilmRepository.kt`*

- `delay(...)` simule une opération longue **sans bloquer le thread** (la coroutine est suspendue).
- La dernière expression du bloc `withContext` est la **valeur retournée**.

**Pièges**
- Accès réseau/BD sur `Dispatchers.Main` → gel / ANR.
- Calcul lourd → `Default`, pas `IO`.
- `viewModelScope.launch` tourne par défaut sur le thread principal : c'est le **repository** qui bascule sur `IO` (`withContext` / `flowOn`) dans la démo.

### 9. Introduction aux Flows

*Source : diapo « Coroutines Kotlin — Introduction aux Flows »*

- Un **Flow** représente un **flux de valeurs qui peuvent arriver au fil du temps**.
- Contrairement à `suspend` (**une** valeur), Flow **émet un flux de valeurs** au fil du temps.
- **Cold Stream** : il **ne commence à émettre que lorsqu'un récepteur écoute**.
- Modèle **émetteur / récepteur** :
  - **Émetteur (`emit`)** : le **repository** produit des états successifs.
  - **Récepteur (`collect`)** : l'**UI** réagit à chaque nouvelle valeur reçue.

**Exemple des diapos — émetteur** (*Source : diapo 020*) :
```kotlin
private fun fetchFilms(): Flow<List<Film>> = flow {

    val tousLesFilms = listOf(
        Film("Inception", 2010, 8.8),
        Film("Interstellar", 2014, 8.7),
        Film("The Dark Knight", 2008, 9.0),
        Film("Dune", 2021, 8.0),
        Film("Oppenheimer", 2023, 8.6)
    )

    // Simulation du temps nécessaire pour récupérer les premiers films
    delay(1000)

    emit(tousLesFilms.take(3))

    // Simulation de l'arrivée de nouveaux films
    delay(2000)

    emit(tousLesFilms)
}
```

**Exemple des diapos — récepteur** (*Source : diapo 020*) :
```kotlin
lifecycleScope.launch(Dispatchers.IO) {

    val films = fetchFilms()

    films.collect { liste ->
        for (film in liste) {
            println(
                "${film.titre} (${film.annee}) - ${film.evaluation}/10"
            )
        }
    }
}
```
- La fonction qui retourne un `Flow` **n'est pas `suspend`** : elle est construite avec le builder **`flow { ... }`** et envoie des valeurs avec **`emit(...)`**.
- Déroulement : après 1 s → émission des **3 premiers** films ; après 2 s de plus → émission de la **liste complète**. Le `collect` est donc appelé **2 fois** (affiche 3 films, puis 5).
- `val films = fetchFilms()` **ne déclenche rien** (cold stream) : l'émission commence seulement au **`collect`**.
- `collect` est une fonction `suspend` → appelée dans une coroutine (`lifecycleScope.launch`).
- Ici, le dispatcher est donné au **lancement** (`launch(Dispatchers.IO)`) ; la démo DemoFilms utilise plutôt `.flowOn(Dispatchers.IO)` dans le repository.
- Dans cet exemple, la propriété de note du `Film` s'appelle `evaluation` (dans DemoFilms : `note`).

**Version de la démo DemoFilms** :
```kotlin
override fun observerFilms(): Flow<List<Film>> = flow {
    emit(FakeFilmData.fullList.take(3))
    delay(2000.milliseconds)
    emit(FakeFilmData.fullList)
}.flowOn(Dispatchers.IO)
```
*Source : DemoFilms — `repository/FakeFilmRepository.kt`*

**Notions complémentaires vues dans la démo** (pas dans le texte des diapos 03, mais utilisées par le prof) :

| Élément | Rôle | Source |
|---|---|---|
| `MutableStateFlow(...)` | État modifiable, **privé** (`_uiState`) | ViewModels |
| `.asStateFlow()` | Expose l'état en **lecture seule** (`uiState`) | ViewModels |
| `_uiState.update { it.copy(...) }` | Modifie l'état (copie de la `data class`) | ViewModels |
| `combine(...)` | Combine plusieurs Flows en un seul état | `MediaViewModel` |
| `.catch { e -> ... }` | Intercepte une erreur dans un Flow | `MediaViewModel` |
| `.stateIn(scope, started, initialValue)` | Transforme un Flow en `StateFlow` | `MediaViewModel` |
| `SharingStarted.WhileSubscribed(5000)` | Garde le flux actif 5 s après le dernier abonné | `MediaViewModel` |
| `collectAsStateWithLifecycle()` | Collecte le `StateFlow` dans Compose **en respectant le cycle de vie** | `MediaScreen` |

| `suspend fun` | `Flow` | `StateFlow` |
|---|---|---|
| Retourne **une** valeur | Émet **plusieurs** valeurs au fil du temps | A **toujours une valeur courante** (état) |
| Appelée dans un scope / autre suspend | **Cold** : rien ne se passe sans `collect` | Exposé par le ViewModel, collecté par l'UI |
| `withContext(Dispatchers.IO)` | `.flowOn(Dispatchers.IO)` | `MutableStateFlow` / `stateIn` |

### 10. Pièges fréquents (récapitulatif)

1. Faire du réseau / BD / fichier sur le thread principal → gel puis **ANR (> 5 s)**.
2. Utiliser `CoroutineScope` manuel → il faut gérer l'annulation soi-même ; préférer `viewModelScope` / `lifecycleScope` / `LaunchedEffect`.
3. Oublier qu'une rotation **détruit** l'Activity.
4. Oublier le `try/catch` autour de l'appel du repository → l'erreur n'atteint pas l'UI (`erreur`).
5. Oublier de remettre `isLoading = false` dans le `catch`.
6. Exposer `MutableStateFlow` publiquement au lieu de `asStateFlow()`.
7. Un Flow est **cold** : sans collecteur, il n'émet rien.
8. `LaunchedEffect(Unit)` ne se relance pas ; changer la clé pour relancer (ex. `LaunchedEffect(idFilm)`).
9. `delay()` suspend sans bloquer ; ne pas confondre avec un blocage du thread.
10. Appeler une fonction qui retourne un `Flow` sans `collect` → aucune valeur n'est produite.

### 11. Questions d'examen possibles

1. **Quels sont les états d'une Activity ?** Created, Started, Resumed (visible) ; Paused (partiellement visible / pas au premier plan) ; Stopped (non visible) ; Destroyed (n'existe plus).
2. **Que se passe-t-il lors d'une rotation d'écran ?** L'Activity est détruite puis recréée.
3. **Et lors de la mise en arrière-plan ?** Pause / arrêt temporaire, sans destruction.
4. **Quelles sont les 3 étapes du cycle de vie d'un composable ?** Composition, Recomposition (changement d'état), Décomposition (retrait de l'écran).
5. **Rôles du thread principal ?** Mesurer/disposer/dessiner l'UI (toutes les 16,6 ms à 60 FPS) et réagir aux événements utilisateur.
6. **Qu'est-ce qu'un ANR ?** « Application Not Responding » : dialogue affiché si le thread principal est bloqué plus de 5 s, propose de forcer la fermeture.
7. **Pourquoi les Threads Java ont-ils été abandonnés ?** Verbeux, coûteux en mémoire, aucun lien avec le cycle de vie.
8. **Pourquoi AsyncTask est-elle dépréciée (2020) ?** Fuites mémoire (réf. à l'Activity), mauvaise annulation à la rotation, exceptions en modifiant une Activity détruite.
9. **Méthodes principales d'AsyncTask ?** `doInBackground()` et `onPostExecute()` ; type générique `AsyncTask<Params, Progress, Result>`.
10. **Qu'est-ce qu'une coroutine ?** Tâche qui peut être suspendue puis reprise sans bloquer le thread ; des milliers peuvent tourner sur peu de threads.
11. **D'où peut-on appeler une fonction `suspend` ?** D'une autre fonction `suspend` ou d'une portée de coroutine (`CoroutineScope`).
12. **Nommez les portées de coroutines Android.** `lifecycleScope` (Activity/Fragment), `viewModelScope` (ViewModel), `CoroutineScope` (manuelle, à éviter) + `LaunchedEffect` (Compose).
13. **Pourquoi éviter `CoroutineScope` manuel ?** On devient responsable de son annulation.
14. **Que fait `LaunchedEffect` ?** Lance une coroutine quand le composable entre dans la composition et l'annule automatiquement quand il en sort ; la clé relance l'effet si elle change.
15. **Quel dispatcher pour une requête réseau ? un calcul ? l'UI ?** `Dispatchers.IO` ; `Dispatchers.Default` ; `Dispatchers.Main`.
16. **Comment changer de dispatcher ?** `withContext(Dispatchers.IO) { ... }` (et `.flowOn(...)` pour un Flow, selon la démo).
17. **Différence entre `suspend` et `Flow` ?** `suspend` → une valeur ; Flow → flux de valeurs au fil du temps.
18. **Que signifie « cold stream » ?** Le Flow ne commence à émettre que lorsqu'un récepteur l'écoute (`collect`).
19. **Rôle de `emit` et `collect` ?** `emit` : le repository produit des valeurs ; `collect` : l'UI réagit à chaque valeur.
20. **Pourquoi `collectAsStateWithLifecycle()` ?** Collecter le `StateFlow` du ViewModel dans un composable en tenant compte du cycle de vie (démo `MediaScreen`).
21. **Donnez l'ordre des méthodes du cycle de vie d'une Activity.** `onCreate()` → `onStart()` → `onResume()` → (running) → `onPause()` → `onStop()` → `onDestroy()` (diapo 3).
22. **Quand `onRestart()` est-elle appelée ?** Quand l'usager revient sur une Activity **arrêtée** (`onStop()`) : `onRestart()` → `onStart()` → `onResume()`.
23. **Que se passe-t-il quand une autre Activity passe au premier plan ? quand l'usager revient ?** `onPause()` ; retour → `onResume()`.
24. **Que se passe-t-il si une application plus prioritaire a besoin de mémoire ?** Le processus de l'app est tué (depuis Paused/Stopped) ; au retour de l'usager, on repasse par `onCreate()`.
25. **Combien de fois un composable peut-il être recomposé ?** 0 fois ou plus, entre son entrée et sa sortie de la composition (diapo 5).
26. **Avec un `Thread` Java, comment revenir sur le thread principal pour modifier l'UI ?** `runOnUiThread(...)` (diapo 10).
27. **Nommez les 4 méthodes de l'exemple AsyncTask et leur rôle.** `onPreExecute()` (affiche la barre), `doInBackground()` (travail + `publishProgress`), `onProgressUpdate()` (met à jour la progression), `onPostExecute()` (cache la barre, affiche le résultat) (diapo 12).
28. **Dans `AsyncTask<Void, Integer, List<Film>>`, que représente chaque type ?** Params = `Void`, Progress = `Integer`, Result = `List<Film>`.
29. **Différence entre `LaunchedEffect(Unit)` et `LaunchedEffect(idFilm)` ?** `Unit` : exécuté une fois ; `idFilm` : relancé à chaque changement de `idFilm` (diapo 17).
30. **Écrire un `LaunchedEffect` qui charge des films sur le pool E/S.** `LaunchedEffect(Unit) { val films = withContext(Dispatchers.IO) { fetchFilms() } }`.
31. **Écrire une fonction qui émet 3 films puis la liste complète.** `fun fetchFilms(): Flow<List<Film>> = flow { delay(1000); emit(tous.take(3)); delay(2000); emit(tous) }` (diapo 20).
32. **Dans l'exemple de la diapo 20, combien de fois le bloc `collect` s'exécute-t-il ?** 2 fois (3 films, puis 5 films).
33. **Quelles sont les façons de préciser le dispatcher ?** `withContext(...)`, `launch(Dispatchers.IO)` (ex. `lifecycleScope.launch(Dispatchers.IO)`), `.flowOn(...)` pour un Flow.

---

## Partie 2 — Pratique

Objectif typique : dans un projet squelette, charger des données « lentes » (API, BD) **sans bloquer le thread principal**, afficher un indicateur de chargement, puis les données ou une erreur.

### Étape 1 — Dépendances Gradle

Dans DemoFilms, les coroutines/ViewModel/lifecycle viennent de ces lignes (catalogue `libs.versions.toml`) :

```kotlin
implementation(libs.androidx.lifecycle.runtime.ktx)
implementation(libs.androidx.lifecycle.viewmodel.compose)
```
*Source : DemoFilms — `app/build.gradle.kts`*

```toml
androidx-lifecycle-runtime-ktx = { group = "androidx.lifecycle", name = "lifecycle-runtime-ktx", version.ref = "lifecycleRuntimeKtx" }
androidx-lifecycle-viewmodel-compose = { group = "androidx.lifecycle", name = "lifecycle-viewmodel-compose", version.ref = "lifecycleViewmodelCompose" }
```
*Source : DemoFilms — `gradle/libs.versions.toml` (versions `2.11.0`)*

> Vérifie d'abord si le squelette les contient déjà (souvent oui). Aucune dépendance « coroutines » explicite n'apparaît dans la démo.

### Étape 2 — Interface du repository (`repository/IXxxRepository.kt`)

```kotlin
interface IFilmRepository {
    suspend fun chargerFilms(): List<Film>
    fun observerFilms(): Flow<List<Film>>

    suspend fun trouverFilm(id: Int): Film?

    suspend fun supprimerFilm(id: Int)

    suspend fun ajouterFilm(film: Film)
}
```
*Source : DemoFilms — `repository/IFilmRepository.kt`*

- Une valeur ponctuelle → `suspend fun`.
- Des valeurs au fil du temps → `fun ...(): Flow<...>` (pas `suspend`).

### Étape 3 — Implémentation : `withContext(Dispatchers.IO)` et `flow { }`

```kotlin
class FakeFilmRepository : IFilmRepository {
    override suspend fun chargerFilms(): List<Film> = withContext(Dispatchers.IO) {
        delay(3000.milliseconds)
        FakeFilmData.fullList
    }

    override fun observerFilms(): Flow<List<Film>> = flow {
        emit(FakeFilmData.fullList.take(3))
        delay(2000.milliseconds)
        emit(FakeFilmData.fullList)
    }.flowOn(Dispatchers.IO)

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

    override suspend fun ajouterFilm(film: Film) {
        TODO("Not yet implemented")
    }

}
```
*Source : DemoFilms — `repository/FakeFilmRepository.kt`*

Imports utilisés :
```kotlin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.milliseconds
```
*Source : DemoFilms — `repository/FakeFilmRepository.kt`*

- Lancer une erreur (`throw Exception("...")`) dans le repository → elle sera attrapée dans le ViewModel (`catch`) et affichée.

### Étape 4 — UiState (`viewmodel/XxxUiState.kt`)

```kotlin
data class MediaUiState(
    val films: List<Film> = emptyList(),
    val filmSelectionne: Film? = null,
    val isLoading: Boolean = false,
    val erreur: String? = null
)
```
*Source : DemoFilms — `viewmodel/MediaUiState.kt`*

```kotlin
data class MediaDetailsUiState(
    val film: Film? = null,
    val isLoading: Boolean = false,
    val erreur: String? = null
)
```
*Source : DemoFilms — `viewmodel/MediaDetailsUiState.kt`*

Toujours une `data class` avec **valeurs par défaut** ; `isLoading` (ou `isSaving` pour un formulaire) et `erreur: String?`.

### Étape 5 — ViewModel

**Variante A — appel `suspend` ponctuel (`viewModelScope.launch` + `try/catch` + `StateFlow`)**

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
*Source : DemoFilms — `viewmodel/MediaDetailsViewModel.kt`*

Imports :
```kotlin
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
```
*Source : DemoFilms — `viewmodel/MediaDetailsViewModel.kt`*

Adaptation pour une **liste** avec `chargerFilms()` (non présente telle quelle dans la démo) :
```kotlin
// (ajout : liaison selon le style du prof)
private fun chargerFilms() {
    viewModelScope.launch {
        _uiState.update { it.copy(isLoading = true) }
        try {
            val films = repository.chargerFilms()
            _uiState.update { it.copy(films = films, isLoading = false) }
        } catch (e: Exception) {
            _uiState.update { it.copy(isLoading = false, erreur = e.message) }
        }
    }
}
```

**Variante B — Flow observé (`combine` + `catch` + `stateIn`)**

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
*Source : DemoFilms — `viewmodel/MediaViewModel.kt`*

- `initialValue = MediaUiState(isLoading = true)` → le spinner s'affiche jusqu'à la première émission.
- Erreur du Flow → `.catch { e -> ... emit(emptyList()) }`.

**Variante C — action déclenchée par l'usager (sauvegarde, `isSaving`)**

```kotlin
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
```
*Source : DemoFilms — `viewmodel/CreateFilmViewModel.kt` (`creerFilm(onSuccess)`)*

### Étape 6 — Interface : `collectAsStateWithLifecycle` + `when`

Écran **stateful** :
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
```
*Source : DemoFilms — `ui/screens/MediaScreen.kt`*

Contenu **stateless** avec gestion des états :
```kotlin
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
```
*Source : DemoFilms — `ui/screens/MediaScreen.kt`*

Imports clés :
```kotlin
import androidx.compose.runtime.getValue
import androidx.compose.material3.CircularProgressIndicator
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
```
*Source : DemoFilms — `ui/screens/MediaScreen.kt`*

> `import androidx.compose.runtime.getValue` est indispensable pour `val uiState by ...`.

### Étape 7 — Activity

Aucune logique asynchrone dans l'Activity : `onCreate` → `enableEdgeToEdge()` → `setContent { Theme { App() } }` (voir Partie 1, §1). Le travail async vit dans le ViewModel (`viewModelScope`), qui survit à la rotation.

### Checklist finale

- [ ] Dépendances `lifecycle-runtime-ktx` et `lifecycle-viewmodel-compose` présentes.
- [ ] Repository : fonctions ponctuelles en `suspend fun` avec `withContext(Dispatchers.IO) { ... }`.
- [ ] Flux : `fun xxx(): Flow<...> = flow { emit(...) }.flowOn(Dispatchers.IO)` (pas `suspend`).
- [ ] Calcul intensif → `Dispatchers.Default` ; jamais d'E/S sur `Main`.
- [ ] UiState : `data class` avec valeurs par défaut, `isLoading`, `erreur: String?`.
- [ ] ViewModel : `private val _uiState = MutableStateFlow(...)` / `val uiState = _uiState.asStateFlow()`.
- [ ] `viewModelScope.launch { isLoading = true → try { repo } catch (e: Exception) { isLoading = false, erreur = e.message } }`.
- [ ] Mises à jour via `_uiState.update { it.copy(...) }`.
- [ ] Chargement initial dans `init { chargerXxx() }`.
- [ ] Variante Flow : `.catch { }` + `.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), XxxUiState(isLoading = true))`.
- [ ] Écran : `val uiState by viewModel.uiState.collectAsStateWithLifecycle()`.
- [ ] `when { uiState.isLoading -> CircularProgressIndicator() ; uiState.erreur != null -> Text("Erreur : ...") ; else -> contenu }`.
- [ ] Pas de `CoroutineScope` manuel ; si lancement depuis un composable → `LaunchedEffect`.
- [ ] Tester une rotation : les données ne doivent pas être rechargées inutilement / l'app ne plante pas.
