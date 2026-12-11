# 01 - Intro + Kotlin

**Sommaire**

- Partie 1 — Théorie
  1. Pourquoi Kotlin (historique, avantages)
  2. `val` / `var`, inférence de type, typage statique
  3. Null safety : `?`, `?.`, `?:`, `!!`
  4. Exceptions et conditions préalables (`check`, `require`, …)
  5. Fonctions : lambdas, `it`, ordre supérieur, référence `::`, `inline`
  6. Types : String, nombres, collections (List / Map / Set, mutables ou non), boucles
  7. Classes : propriétés, getter/setter, constructeurs, `init`, `lateinit`, `by lazy`, classes imbriquées / `inner`, `this@`, surcharge d'opérateurs
  8. Visibilité (Java vs Kotlin)
  9. Héritage : `Any`, `open`, `override`, `abstract`, `super`, `final`, interfaces
  10. `object` (déclaration, expression, `companion object`)
  11. `data class` (méthodes générées, `copy`, déstructuration)
  12. `enum class`
  13. `when`
  14. Scope functions (`let`, `apply`, + `also` vu dans la démo)
  15. Autres (extension, généricité, délégation, sealed) et KDoc
  16. Questions d'examen possibles
- Partie 2 — Pratique
  - Aide-mémoire de syntaxe Kotlin (avec le code du prof)
  - Où ces syntaxes apparaissent dans le code Android du prof (DemoFilms)
  - Checklist « à ne pas oublier »

> Remarque sur les sources : les exemples de code des diapos (`01-Intro, Kotlin-5C4-A26`) étaient des images ; ils ont été extraits et transcrits ci-dessous (*Source : diapo NNN*). Les images d'abord rendues noires (diapos 009, 011, 012, 013) ont été récupérées et intégrées ; seules les versions **Java** des diapos 009 (`val`/`var`) et 010 (types explicites) restent indisponibles. Les exemples complémentaires viennent des notebooks *DocKotlin* (Gabriel T St-Hilaire, édité par Vincent Beauregard) et du projet démo *DemoFilms*.

---

## Partie 1 — Théorie

### 1. Pourquoi Kotlin ?

*Source : diapos 01 (« Pourquoi Kotlin? », « Concrètement »)*

- Définition (citée de developer.android.com dans la diapo) : Kotlin est un langage **Open Source à typage statique**, compatible avec la **programmation orientée objet** et la **programmation fonctionnelle**.
- Historique :

| Année | Événement |
|---|---|
| 2011 | Créé par **JetBrains** (objectif : compiler plus vite que Scala, plus moderne que Java) |
| 2012 | Devient open source |
| février 2016 | Version 1.0 |
| 2017 | Langage **officiellement supporté** pour Android |
| 2019 | Google déclare Android **« Kotlin-First »** |

- Mobile 1 utilisait Java (transition facile depuis C#, facile à comprendre, top 5 des langages). Java reste **valide** pour Android, mais Kotlin est le **choix privilégié pour un nouveau projet**.
- 4 avantages à retenir :
  1. **Moins de code** pour le même résultat ;
  2. **Sécurité contre les `NullPointerException`** ;
  3. **Programmation fonctionnelle** ;
  4. **Intégration facile avec Java** (interopérabilité).
- Exemple « concrètement » : une classe Java `Utilisateur` (champs privés, constructeur, getters/setters, `equals`, `hashCode`, `toString`) ≈ 50 lignes, devient en Kotlin :

```kotlin
data class Utilisateur(var id: String, var nom: String, var courriel: String)
```
*Source : diapo 01 « Kotlin — Concrètement »*

En Kotlin, par défaut : le **constructeur primaire** inclut toutes les propriétés ; si c'est une `data class`, `equals`, `hashCode` et `toString` sont **générées** pour toutes les propriétés du constructeur primaire.

---

### 2. `val` / `var`, inférence de type

*Source : diapos 01 « val vs var », « Inférence de type »*

| Mot-clé | Sens | Équivalent Java |
|---|---|---|
| `val` | **valeur** non réassignable (lecture seule) | variable `final` |
| `var` | **variable** réassignable | variable normale |

- **Inférence de type** : on peut omettre le type, le compilateur le déduit. Kotlin étant **statiquement typé**, le type est fixé **à la compilation**, pas à l'exécution.
- On peut aussi préciser le type explicitement.

```kotlin
val nom = "Jean"
var age = 20

age = 21
```
*Source : diapo 009 (version Kotlin ; `age` est un `var`, donc on peut le réassigner. Réassigner `nom` ne compilerait pas. La version Java de la diapo n'a pas pu être extraite)*

```kotlin
val nom: String = "Sébastien"
val age: Int = 43
val numeroEtudiant: Int = 12345

var compteur: Int = 0
var score: Int = 0
var message: String = "Bonjour"
```
*Source : diapo 010 (version Kotlin avec types explicites ; la version Java de la diapo n'a pas pu être extraite)*

```kotlin
val piecesOr = 100                                   // type inféré : Int
val listeNomJoueurs: MutableList<String> = mutableListOf("Vincent", "Gandalf", "Chapo") // type explicite
```
*Source : notebook 04-types*

**Pièges**
- `val` ≠ objet immuable : une `val` qui pointe sur une `MutableList` empêche de **réassigner** la référence, mais on peut quand même faire `add`/`remove` sur la liste (c'est exactement ce que fait `FakeFilmData.fullList` dans la démo).
- Inférence ≠ typage dynamique : une fois inféré, le type ne change plus.

---

### 3. Null safety

*Source : diapos 01 « Null safety » ; notebook 02-null ; notebook 03-exception*

- En Java, une variable (objet) peut **toujours** valoir `null`. En Kotlin, `null` est **interdit par défaut** ; pour l'autoriser, on ajoute `?` au type à la déclaration (type **nullable**).
- Le compilateur détecte alors les usages à risque.

```kotlin
var nom: String? = null      // null autorisé
var age: Int? = null         // null autorisé

var prenom: String = "Paul"  // null non autorisé
```
*Source : diapo 011 (les annotations « null autorisé / non autorisé » sont celles de la diapo)*

Version **Java** de la même diapo (les trois variables acceptent `null`) :

```java
String nom = null;
Integer age = null;

String prenom = "Paul";
```
*Source : diapo 011*

```kotlin
var nomEleve: String? = "vincent"

// Compile pas puisque nomEleve peut être null
// println(nomEleve.replaceFirstChar { it.uppercase() })
```
*Source : notebook 02-null*

| Opérateur | Nom | Effet | Exemple (notebooks) |
|---|---|---|---|
| `T?` | type nullable | autorise `null` | `var nomEleve: String? = "vincent"` |
| `?.` | *safe call operator* (appel sécurisé) | si la variable est `null`, retourne `null` et **n'appelle pas** la suite | `nomEleve?.replaceFirstChar { it.uppercase() }` |
| `?:` | *opérateur de coalescence des nuls* / **Elvis** | si non nul → la valeur ; sinon → valeur par défaut (ou `throw`) | `val nom: String = nomEleve ?: "???"` |
| `!!` | *non-null assertion operator* | force non-nul ; lance une exception si `null` | `nombreEpees!!.plus(1)` → **à éviter** |

```kotlin
var nomEleve: String? = "vincent"
// ...
nomEleve = null
println(nomEleve?.replaceFirstChar { it.uppercase() })   // affiche null

nomEleve = null
val nom: String = nomEleve ?: "???"
println(nom.replaceFirstChar { it.uppercase() })          // affiche ???
```
*Source : notebook 02-null*

- Diapo : « On peut forcer une valeur nullable à être non-nulle à l'aide du `!!` — pratique **à éviter**. Il sera beaucoup plus prudent d'utiliser le `?` ». En Java, il aurait fallu un `if (x != null)`.

```kotlin
var prenom: String? = "Paul"

println(prenom!!.length)
```

```kotlin
var prenom: String? = "Paul"

println(prenom?.length)
```
*Source : diapo 012 (1er bloc : `!!` force la valeur non nulle, lance une exception si `prenom` vaut `null` ; 2e bloc : `?.` donne `null` au lieu de lancer une exception)*
- Notebook 03 : « ⚠️ **Ne pas utiliser `!!` !** » (utilisé seulement pour forcer une exception dans l'exemple).

**Pièges**
- `?.` retourne un type **nullable** : `nomEleve?.length` est un `Int?`, pas un `Int`.
- `!!` lance une `NullPointerException` (c'est justement ce que Kotlin cherche à éviter).
- Ne pas confondre `?:` (Elvis, valeur par défaut) avec l'opérateur ternaire (qui n'existe pas en Kotlin ; on utilise `if (...) a else b` comme expression, voir `formaterCouleurAura()`).

---

### 4. Exceptions et conditions préalables

*Source : notebook 03-exception*

- Kotlin n'a **que des exceptions *unchecked*** (pas de `throws` obligatoire comme en Java). Raison : avec les *checked*, les développeurs les attrapent juste pour satisfaire le compilateur sans rien en faire.
- Syntaxe `try { } catch (e: Exception) { }` identique dans l'esprit à Java.
- `throw` est une **expression** : on peut l'utiliser à droite d'un Elvis.

```kotlin
fun estCapableDeJonglerCheck(nombreEpees: Int?) {
    nombreEpees ?: throw IllegalStateException("Le joueur ne sait pas jongler !")
}
```

- **Exception maison** : une classe qui hérite d'une exception existante.

```kotlin
class JongleurNonQualifie : IllegalStateException("Le joueur ne sait pas jongler !")
```
*Source : notebook 03-exception*

**Conditions préalables** (fonctions de la bibliothèque standard, code plus concis) :

| Fonction | Exception lancée | Quand |
|---|---|---|
| `check` | `IllegalStateException` | valeur **fausse** |
| `checkNotNull` | `IllegalStateException` | valeur **nulle** (sinon retourne la valeur non nulle) |
| `require` | `IllegalArgumentException` | valeur **fausse** |
| `requireNotNull` | `IllegalArgumentException` | valeur **nulle** (sinon retourne la valeur non nulle) |
| `error` | `IllegalStateException` | toujours, avec le message donné |
| `assert` | `AssertionError` | valeur fausse **et** assertions activées dans le compilateur |

Moyen mnémotechnique : **require = argument** (entrée invalide) / **check = state** (état invalide).

```kotlin
fun estCapableDeJonglerCheck(nombreEpees: Int?) {
    checkNotNull(nombreEpees) { "Le joueur ne sait pas jongler !" }
}
```
*Source : notebook 03-exception*

Dans Android (guide de style) : le travail asynchrone du ViewModel est entouré de `try { ... } catch (e: Exception) { _uiState.update { it.copy(isLoading = false, erreur = e.message) } }`.

---

### 5. Fonctions

*Source : diapos 01 « Fonctions » ; notebook 01-fonctions*

- Les fonctions sont « assez similaires » en Java et Kotlin : mot-clé `fun`, paramètres `nom: Type`, type de retour après `:`.
Java :

```java
public int calculerPrix(double prix, int quantite) {
    return prix * quantite;
}
```

Kotlin :

```kotlin
fun calculerPrix(prix: Double, quantite: Int): Double {
    return prix * quantite
}
```
*Source : diapo 013 (transcrit tel quel ; en Kotlin, le type de retour vient après la parenthèse `): Double`, et chaque paramètre s'écrit `nom: Type`)*

- **Fonction à expression** (corps `=`) : `fun formaterSalutation(nomJoueur: String, annee: Int) = "..."`.
- **Paramètres par défaut** et **arguments nommés** (voir constructeur secondaire, § 7).

#### Fonctions anonymes (lambdas)

- Dans une lambda, **la dernière ligne est implicitement retournée**.
- Type d'une fonction : `(TypesParamètres) -> TypeRetour`, ex. `() -> String`, `(String, Int) -> String`, `() -> Unit`.
- **`it`** : nom implicite quand la lambda n'a **qu'un seul** paramètre.

```kotlin
val formaterSalutation: (String) -> String = {
    val annee = 2025
    "Bienvenue dans le jeu du cours 5C4 $annee, $it!"
}

println(formaterSalutation("Vincent"))
```

```kotlin
val formaterSalutation = { nomJoueur: String, annee: Int ->
    "Bienvenue dans le jeu du cours 5C4 $annee, $nomJoueur!"
}
```
*Source : notebook 01-fonctions (paramètre unique avec `it` ; inférence de type)*

#### Fonctions d'ordre supérieur / de première classe

- **Ordre supérieur** : fonction qui **reçoit** une fonction en paramètre ou en **retourne** une.
- **Première classe** : une fonction peut être stockée dans une variable, passée, retournée.

```kotlin
fun demarrer(nomJoueur: String, fctFormaterSalutation: (String, Int) -> String) {
    val annee = Year.now().value
    println(fctFormaterSalutation(nomJoueur, annee))
}

demarrer("Vincent", formaterSalutation)                 // variable lambda
demarrer("Vincent") { nomJoueur: String, annee: Int ->  // trailing lambda
    "Bienvenue dans le jeu cours 5C4 $annee, $nomJoueur!"
}
demarrer("Vincent", ::formaterSalutation)               // référence de fonction
```
*Source : notebook 01-fonctions*

| Façon de passer la fonction | Syntaxe |
|---|---|
| Variable contenant une lambda | `demarrer("Vincent", formaterSalutation)` |
| Lambda dans les parenthèses | `demarrer("Vincent", { a, b -> ... })` |
| **Trailing lambda** (dernier paramètre = fonction) | `demarrer("Vincent") { a, b -> ... }` |
| **Référence** de fonction | `demarrer("Vincent", ::formaterSalutation)` |
| Fonction qui retourne une fonction | `fun configurerFonctionFormaterSalutation(): (String, Int) -> String { return { ... } }` |

Lien Android : `onTitreChange = viewModel::modifierTitre` (référence), `creerFilm(onSuccess: () -> Unit)` (paramètre fonction), `Button(onClick = ...) { Text("Créer") }` (trailing lambda pour le contenu).

#### Fonctions `inline`

- Une fonction `inline` est **copiée à l'endroit de l'appel** au lieu d'un appel classique.
- Utile pour les **petites fonctions utilitaires** qui reçoivent des lambdas (évite l'allocation d'objets et les appels supplémentaires).
- **Déconseillé** pour les grosses fonctions : augmente la taille du code compilé.

```kotlin
inline fun actionRepeteeV2(repetition: Int, action: () -> Unit) {
    for (i in 1..repetition)
        action()
}
// Le compilateur remplace actionRepeteeV2(3) { println("Pow!") } par :
// for (i in 1..3) println("Pow!")
```
*Source : notebook 01-fonctions*

**Pièges** : `it` n'existe que s'il y a **exactement un** paramètre ; avec deux paramètres, il faut les nommer (`{ nomJoueur, annee -> ... }`). Ne pas mettre `return` dans une lambda pour retourner sa valeur : c'est la dernière expression.

---

### 6. Types, collections, boucles

*Source : diapos 01 « Collections » ; notebooks 04-types et 05-boucles*

#### String et nombres

- **Templates de chaînes** : `"$annee"`, `"${joueur.nom}"`, `"#${index + 1}"`.
- Méthodes utilisées : `replace(Regex(...)) { ... }`, `indexOf(',')`, `substring(0 until indexVirgule)`, `split(',')`, `trim()`, `replaceFirstChar { it.uppercase() }`, `lowercase(...)`, `isBlank()` / `isNotBlank()`.
- Comparaison de chaînes avec `==` (compare le contenu) : `if (nomJoueur.trim() == "Vincent")`.
- Nombres : `"%.2f".format(total)`, `total.toInt()`, `roundToInt()` (`import kotlin.math.roundToInt`).
- Conversions sûres vues dans la démo : `toIntOrNull()`, `toDoubleOrNull()` (retournent `null` si la chaîne n'est pas un nombre).

```kotlin
val (debut, nomJoueur) = salutation.split( ',') // destructuring
```
*Source : notebook 04-types*

#### Collections

| Immuable (lecture seule) | Mutable | Caractéristiques | Création |
|---|---|---|---|
| `List` | `MutableList` | **ordonnée, doublons permis** | `listOf(...)` / `mutableListOf(...)` |
| `Map` | `MutableMap` | ensemble **clé / valeur** | `mapOf(...)` / `mutableMapOf("Vincent" to 100)` |
| `Set` | `MutableSet` | ensemble **sans doublon** | (`setOf` / `mutableSetOf`) |

Existent aussi : `ArrayDeque` et les tableaux (`Array`). *(Source : diapo 021)*

```kotlin
// Liste : elements ordonnes, doublons permis
val noms: List<String> = listOf("Paul", "Julie", "Paul")

// Liste modifiable
val scores: MutableList<Int> = mutableListOf(10, 20, 30)

// Ensemble : pas de doublons
val couleurs: Set<String> = setOf("Rouge", "Vert", "Bleu")

// Ensemble modifiable
val nombres: MutableSet<Int> = mutableSetOf(1, 2, 3)

// Dictionnaire cle -> valeur
val etudiants: Map<Int, String> = mapOf(
    101 to "Paul",
    102 to "Julie"
)

// Dictionnaire modifiable
val notes: MutableMap<String, Int> = mutableMapOf(
    "Paul" to 85,
    "Julie" to 92
)
```
*Source : diapo 021*

À remarquer : `noms` contient deux fois `"Paul"` (permis dans une `List`) ; les paires d'une `Map` se créent avec `cle to valeur`.

```kotlin
// val listeNomJoueurs: List<String> = listOf("Vincent", "Gandalf", "Chapo") // Lecture seule
val listeNomJoueurs: MutableList<String> = mutableListOf("Vincent", "Gandalf", "Chapo")

println(listeNomJoueurs[0])
println(listeNomJoueurs.first())
println(listeNomJoueurs.last())
println(listeNomJoueurs.getOrElse(4) { "Inconnu" })

if (listeNomJoueurs.contains("Vincent")) { /* ... */ }
if (listeNomJoueurs.containsAll(listOf("Chapo", "Gandalf"))) { /* ... */ }

listeNomJoueurs.remove("Gandalf")
listeNomJoueurs.add("Jr.")
listeNomJoueurs.add(0, "Bob")
listeNomJoueurs[0] = "Billy"
```

```kotlin
val pointsDeVie: MutableMap<String, Int> = mutableMapOf("Vincent" to 100, "Gandalf" to 35, "Chapo" to 90)
pointsDeVie += "Bob" to 75
pointsDeVie["Billy"] = 5
println(pointsDeVie["Vincent"])

pointsDeVie.forEach { (nomJoueur, pointsDeVie) ->
    println("$nomJoueur ... $pointsDeVie")
}
```
*Source : notebook 04-types*

Opérations fonctionnelles sur listes vues dans la démo Android : `firstOrNull { it.id == id }`, `take(3)`, `sortedBy { it.titre }`, `sortedByDescending { it.note }`, `map { entity -> entity.toModel() }`, `emptyList()`.

#### Boucles

```kotlin
for (nomJoueur in listeNomJoueurs) {
  println("Bienvenue, $nomJoueur!")
}

listeNomJoueurs.forEach { nomJoueur ->
    println("Bienvenue, $nomJoueur!")
}

listeNomJoueurs.forEachIndexed { index, nomJoueur ->
    println("Bienvenue, $nomJoueur! Vous êtes #${index + 1}.")
}

var i = 0
while (i <= 9) {
    // ...
    i++
}
```
*Source : notebook 05-boucles*

Intervalles : `1..repetition` (inclusif), `0 until indexVirgule` (exclut la borne de fin), `(0..20).random()`.

**Pièges** : `listOf` donne une liste **en lecture seule** (pas de `add`). `getOrElse` évite l'`IndexOutOfBoundsException`. `sortedBy` retourne une **nouvelle** liste (ne modifie pas l'originale). `pointsDeVie["X"]` sur une `Map` retourne un type **nullable**.

---

### 7. Classes et propriétés

*Source : diapos 01 « Classes et propriétés » ; notebook 06-classes*

- Pas d'accès direct aux champs : les **getters/setters sont générés automatiquement**. Dans un accesseur personnalisé, `field` désigne la valeur stockée (*backing field*).
- Si la visibilité en lecture diffère de celle en écriture, il faut le préciser (diapo).
- Organisation en `package` comme en Java : `package cstjean.mobile`.
- Une fonction peut être une **expression `if`** (pas de ternaire).

**Exemple de la diapo — lecture publique, écriture privée.** En Java :

```java
public class Personne {
    private String nom;

    public String getNom() {
        return nom;
    }

    private void setNom(String nom) {
        this.nom = nom;
    }
}
```

En Kotlin (constructeur primaire) :

```kotlin
class Personne(nomInitial: String) {
    var nom: String = nomInitial
        private set
}
```

« Même chose » (avec un constructeur secondaire) :

```kotlin
class Personne {
    var nom: String = ""
        private set

    constructor(nomInitial: String) {
        nom = nomInitial
    }
}
```
*Source : diapo 014*

- `private set` = getter **public** (par défaut) mais setter **privé** : c'est ainsi qu'on précise une visibilité différente en lecture et en écriture.
- `nomInitial` (sans `val`/`var`) est un simple paramètre, pas une propriété.

```kotlin
class Joueur {
    var nom = "Vincent"
        get() = field.replaceFirstChar { it.uppercase() }
        set(value) {
            field = value.trim()
        }

    private var pointsDeVie = 89
    val estBeni = true
    private val estImmortel = false

    fun formaterCouleurAura(): String =
        if (estBeni && pointsDeVie > 50 || estImmortel) "VERTE" else "INVISIBLE"
}
```
*Source : notebook 06-classes*

#### Constructeurs

| Notion | Description |
|---|---|
| **Constructeur primaire** | Dans l'en-tête de la classe ; indique les paramètres nécessaires à **toutes** les instances. On peut y déclarer directement les propriétés (`val`/`var`) quand il n'y a pas de getter/setter explicite. |
| **Constructeur secondaire** | `constructor(...) : this(...) { ... }` — doit déléguer au primaire. |
| **Valeurs par défaut** | `private var pointsDeVie: Int = 100` |
| **Arguments nommés** | `this(nom, pointsDeVie = 100, estBeni = true, estImmortel = false)` |
| **Bloc `init`** | Exécuté à l'instanciation **peu importe le constructeur** appelé (validation, etc.). |

```kotlin
class Joueur(
    _nom: String,
    private var pointsDeVie: Int = 100,
    val estBeni: Boolean,
    private val estImmortel: Boolean
) {
    var nom = _nom
        get() = field.replaceFirstChar { it.uppercase() }
        set(value) {
            field = value.trim()
        }

    init {
        require(pointsDeVie > 0) { "Les points de vie doivent être plus haut que 0." }
        require(nom.isNotBlank()) { "Le joueur doit avoir un nom" }
    }
}
```

```kotlin
    constructor(nom: String) :
            this(
                nom,
                pointsDeVie = 100,
                estBeni = true,
                estImmortel = false
            ) {
        if (nom == "Vincent") {
            pointsDeVie = 200
        }
    }
```
*Source : notebook 06-classes*

Piège : `_nom` (sans `val`/`var`) est un **simple paramètre**, pas une propriété ; il sert à initialiser `nom`.

#### `lateinit` vs `by lazy`

| | `lateinit var` | `val ... by lazy { }` |
|---|---|---|
| Sens | « J'initialiserai plus tard » | Initialisation **paresseuse** : au **premier accès** |
| Type | `var` | `val` |
| Contrôle | Plus vérifié à la compilation : **à nous** de l'initialiser avant usage (sinon exception) | Le bloc s'exécute une seule fois, automatiquement |
| Usage | Variable membre initialisée hors constructeur | Traitement **lourd** à l'initialisation |

```kotlin
lateinit var alignement: String

val villeNatale by lazy {
    // traitement super méga lourd
}
```
*Source : notebook 06-classes*

Dans Android (démo) : `val database by lazy { FilmDatabase.getInstance(this) }` dans `DemoFilmsApplication`.

#### Classes imbriquées, `inner`, `this@`

- Classe **imbriquée** (*nested*) : déclarée dans une autre, **n'a pas accès** aux membres de la classe externe (ex. `private class CommandeJeu` dans `object Jeu`).
- **`inner class`** : nécessaire si la classe imbriquée doit accéder aux éléments de la classe externe.
- `this@A` : accéder au `this` d'une autre portée par son **libellé** (label implicite = nom de la classe).

```kotlin
class A { // label implicite @A
    inner class B { // label implicite @B
        fun superFonction() {
            val a = this@A // pointe sur le this de @A
            val b = this@B // pointe sur le this de @B
            val c = this // pointe sur le this de @B
        }
    }
}
```
*Source : notebook 06-classes*

#### Surcharge d'opérateurs

Chaque opérateur est traduit en fonction (`+` → `plus`, …). On surcharge avec `operator fun`.

```kotlin
data class Coordonnee(val x: Int, val y: Int) {
    operator fun plus(c: Coordonnee) = Coordonnee(x + c.x, y + c.y)
}

val c3 = Coordonnee(-1, 0) + Coordonnee(2, 0)
```
*Source : notebook 06-classes*

---

### 8. Visibilité

*Source : diapo 01 « Visibilité » ; notebook 06-classes*

Modificateurs Kotlin : `public` (**par défaut**), `private`, `protected`, `internal`.

| Point | Java | Kotlin |
|---|---|---|
| Niveau **par défaut** | package-private | **public** |
| Portée de `protected` | sous-classes **ET** toute classe du même package | **sous-classes seulement** |
| package-private | existe | **n'existe pas** ; remplacé en partie par **`internal`** = visible dans le même **module** (Gradle), pas le même package |

Raison donnée (notebook) : les développeurs « trichaient » en ajoutant des classes dans le package dont ils voulaient lire les données.

---

### 9. Héritage et interfaces

*Source : diapo 01 « Héritage / Interface » ; notebook 07-heritage*

- Tout dérive de **`Any`** (Java : `Object`).
- Par défaut, une classe est **fermée** (non héritable) : il faut **`open`** sur la classe **et** sur chaque propriété/méthode redéfinissable.
- Différences avec Java (diapo) :

| Java | Kotlin |
|---|---|
| `class B extends A` | `class B : A(...)` |
| `super(...)` dans le constructeur | appel du constructeur parent **au même endroit** que la classe parent : `: Piece("Taverne")` |
| annotation `@Override` | mot-clé **`override`** dans la déclaration |
| classes héritables par défaut | **`open`** requis |
| méthode `default` d'interface | une fonction d'interface **peut contenir une implémentation** |

```kotlin
abstract class Animal(val nom: String) {
    fun manger() = println("$nom mange")
    abstract fun parler()
}

interface Volant {
    fun voler()
    fun atterrir() = println("Atterrissage")
}

open class Chien(nom: String) : Animal(nom) {
    override fun parler() = println("$nom aboie")
}

class Berger(nom: String) : Chien(nom)

class Oiseau(nom: String) : Animal(nom), Volant {
    override fun parler() = println("$nom chante")
    override fun voler() = println("$nom vole")
}
```
*Source : diapo 016*

À remarquer dans l'exemple de la diapo :
- `Animal` est `abstract` → pas besoin de `open` pour en hériter ; `parler()` est abstraite et **doit** être redéfinie (`override`).
- `Chien` est `open` **parce que** `Berger` en hérite ; `Berger` n'est pas `open` (personne ne peut en hériter).
- `: Animal(nom)` = héritage **et** appel du constructeur parent au même endroit (pas de `super(...)`).
- `Oiseau` hérite d'**une** classe et implémente **une** interface, séparées par une virgule : `: Animal(nom), Volant`.
- `atterrir()` a une implémentation dans l'interface (≈ `default` Java) : `Oiseau` n'a pas à la redéfinir ; `voler()` n'en a pas → `override` obligatoire.

```kotlin
open class Piece(val nom: String) {
    protected open val niveauDanger = 5

    fun formaterDescription() = "Pièce: $nom"

    open fun charger() = println("Pas grand chose à voir ici...")
}

open class Taverne : Piece("Taverne") {
    override val niveauDanger = 10
    override fun charger() = println("Les clients se mobilisent et applaudissent à votre entrée !")
}
```
*Source : notebook 07-heritage*

- **`is`** (test de type + *smart cast* automatique) et **`as`** (cast explicite, dangereux) :

```kotlin
fun testCast(any: Any) {
    if (any is Joueur) {
        println(any.estBeni) // Assez intelligent pour accepter l'accès
    }
    else {
        println((any as Piece).nom) // Dangereux ... c'est juste pour montrer ...
    }
}
```
- **`abstract`** : classe/méthode abstraite ; `open` devient inutile. **`super`** : accès au parent (`override val niveauDanger = super.niveauDanger + 5`). **`final override`** : empêche les sous-classes de redéfinir à nouveau.
- **Interface** : peut contenir méthodes abstraites **et** implémentations (et propriétés avec getter), mais **ne peut pas conserver d'état** (différence avec la classe abstraite).

```kotlin
interface Combattable {
    var pointsDeVie: Int

    val dps: Int
        get() = (0..20).random()

    fun attaque(opposant: Combattable)
}

class Joueur(
    _nom: String,
    override var pointsDeVie: Int,
    val estBeni: Boolean,
    private val estImmortel: Boolean
) : Combattable { /* override fun attaque(...) { ... } */ }
```
*Source : notebook 07-heritage*

| | Classe abstraite | Interface |
|---|---|---|
| Implémentations de méthodes | oui | oui |
| État (valeurs stockées) | **oui** | **non** |
| Constructeur | oui | non |
| Héritage multiple | non (une seule classe parent) | une classe peut implémenter plusieurs interfaces |

Lien Android : `interface IFilmRepository` implémentée par `FakeFilmRepository : IFilmRepository` et `RoomFilmRepository` ; `class MediaViewModel(...) : ViewModel()` (héritage avec appel du constructeur parent).

---

### 10. `object`

*Source : notebook 08-object*

`object` = classe limitée à **une seule instance** (**singleton**), instanciée au **premier accès** et qui persiste tant que le programme roule. Trois usages :

| Forme | À quoi ça sert | Exemple |
|---|---|---|
| **Object declaration** | Singleton nommé | `object Jeu { ... }` puis `Jeu.jouer()` |
| **Object expression** | Instance **unique et ponctuelle**, variation d'une classe existante (équivalent classe anonyme Java) | `val hotelDeVille = object : Piece("Hôtel de ville") { override fun charger() = ... }` |
| **Companion object** | Fonctions/propriétés liées à la **classe** et non aux instances (≈ `static` Java) | `companion object { private const val FICHIER_MAP = "..."; fun chargerMap() { } }` puis `Piece.chargerMap()` |

```kotlin
object Jeu {
    private val joueur = Joueur("Vincent", 89, true, false)

    init {
        println("Bienvenue dans le jeu du cours 5C4, ${joueur.nom}!") // Appelé juste une fois.
    }

    fun jouer() { /* ... */ }
}

Jeu.jouer()
```
*Source : notebook 08-object*

- `const val` : constante de compilation (dans `companion object` ou `object`).
- Lien Android : `object FakeFilmData { val fullList = mutableListOf(...) }` ; `companion object` de `FilmDatabase` (singleton `getInstance`) ; routes `@Serializable object FilmsRoute`.

---

### 11. `data class`

*Source : diapos 01 « Data class », « Copie » ; notebook 09-data*

- Classe conçue pour **transporter/stocker des données**, sans logique métier complexe.
- `Any` fournit `toString`, `equals`, `hashCode` ; la data class **ajuste** leur comportement pour inclure les propriétés du **constructeur primaire**.

| Méthode générée | Rôle |
|---|---|
| `toString()` | contenu **lisible** plutôt qu'une adresse mémoire |
| `equals()` / `hashCode()` | égalité basée sur les **propriétés** plutôt que la référence mémoire |
| `copy()` | copie **en surface** (superficielle) de l'objet, avec possibilité de changer certaines propriétés |
| `componentN()` | permet la **déstructuration** |

```kotlin
data class Coordonnee(val x: Int, val y: Int) {
    val estDansLimite = x >= 0 && y >= 0
}

val coordonnee = Coordonnee(1, 0)
println(coordonnee)                              // Coordonnee(x=1, y=0)
println(Coordonnee(1, 0) == Coordonnee(1, 0))    // true
val (x, y) = Coordonnee(1, 0)                    // déstructuration
```
*Source : notebook 09-data*

- **Copie superficielle vs profonde** (diapo) : `copy()` copie les références ; si une propriété est une collection **mutable**, l'original et la copie **partagent** la même collection. D'où la consigne : utiliser des propriétés **immuables (`val`)** et des **collections immuables** quand nécessaire.

Copie superficielle :

```kotlin
data class Adresse(
    var ville: String
)

data class Personne(
    val nom: String,
    val adresse: Adresse
)

val personne1 = Personne(
    "Paul",
    Adresse("Montreal")
)

val personne2 = personne1.copy()
```

Copie en profondeur :

```kotlin
data class Adresse(
    var ville: String
)

data class Personne(
    val nom: String,
    val adresse: Adresse
)

val personne1 = Personne(
    "Paul",
    Adresse("Montreal")
)

val personne2 = personne1.copy(
    adresse = personne1.adresse.copy()
)
```
*Source : diapo 018*

Explication : avec `personne1.copy()`, `personne2.adresse` est **le même objet** `Adresse` que `personne1.adresse` ; comme `ville` est un `var`, modifier `personne2.adresse.ville` modifierait aussi l'adresse de `personne1`. Pour une copie en profondeur, on copie aussi l'objet imbriqué : `copy(adresse = personne1.adresse.copy())`. *(La diapo ne montre que le code ; l'explication découle de la définition « copie en surface ».)*
- On peut ajouter la déstructuration à **n'importe quelle classe** avec `operator fun component1()`, `component2()`… (l'ordre est défini par ces fonctions, pas par les propriétés).
- Seules les propriétés du **constructeur primaire** participent à `equals`/`toString`/`copy` (ex. `estDansLimite` déclarée dans le corps n'y participe pas).

`==` vs `===` : `==` appelle `equals` (contenu pour une data class). *(Le `===` n'apparaît pas dans les sources.)*

Lien Android : `data class Film(val id: Int, val titre: String, val annee: Int, val note: Double)`, tous les `XxxUiState`, `@Serializable data class DetailsRoute(val idFilm: Int)`, et surtout `_uiState.update { it.copy(isLoading = true) }`.

---

### 12. `enum class`

*Source : notebook 10-enum*

- Ensemble fini de constantes. Peut avoir un **constructeur** (chaque constante passe ses valeurs), des **méthodes**, des **opérateurs**.
- Quand l'enum a des membres après les constantes, la liste se termine par **`;`**.

```kotlin
enum class Direction(private val coordonnee: Coordonnee) {
    NORD(Coordonnee(0, -1)),
    SUD(Coordonnee(0, 1)),
    OUEST(Coordonnee(-1, 0)),
    EST(Coordonnee(1, 0));

    fun deplacer(coordonneeActuelle: Coordonnee) =
        Coordonnee(
            coordonneeActuelle.x + coordonnee.x,
            coordonneeActuelle.y + coordonnee.y
        )
    operator fun plus(coordonneeActuelle: Coordonnee) = Coordonnee(coordonneeActuelle.x + coordonnee.x, coordonneeActuelle.y + coordonnee.y)
}

var c1 = Coordonnee(0, 0)
c1 = Direction.NORD.deplacer(c1)
c1 = Direction.NORD + c1
```
*Source : notebook 10-enum*

Lien Android : `enum class TriOption { AUCUN, TITRE, NOTE }` (MediaViewModel).

| | `enum class` | `data class` | `object` |
|---|---|---|---|
| Nombre d'instances | fixe (les constantes) | illimité | **une** |
| But | choix parmi un ensemble fini | transporter des données | singleton / données statiques |
| Exemple démo | `TriOption` | `Film`, `MediaUiState` | `FakeFilmData`, `FilmsRoute` |

---

### 13. `when`

*Source : diapo 01 « When » ; notebooks 04-types, 06-classes ; démo MediaViewModel*

Équivalent du `switch` Java, mais plus puissant :
- **plusieurs valeurs** sur la même ligne ;
- **intervalles** (dans la diapo 020 : `when` sans argument avec `note >= 90`, etc.) ;
- **retourne une valeur** directement (c'est une expression) ;
- tester **plusieurs types** (`is`) ou valeurs ;
- `else` = cas par défaut (obligatoire quand `when` est utilisé comme expression non exhaustive).

```kotlin
val filmsTries = when (tri) {
    TriOption.TITRE -> films.sortedBy { it.titre }
    TriOption.NOTE -> films.sortedByDescending { it.note }
    TriOption.AUCUN -> films
}
```
*Source : DemoFilms, MediaViewModel.kt (when exhaustif sur une enum → pas de `else`)*

```kotlin
fun executerCommande() = when (commande.lowercase(Locale.getDefault())) {
    "sortir" -> println("À la revoyure!")
    else -> println("Je ne sais pas trop ce que vous essayez de faire!")
}
```
*Source : notebook 06-classes*

**Java `switch` vs Kotlin `when`** (diapo 019) :

```java
int note = 85;

switch (note) {
    case 100:
        System.out.println("Excellent!");
        break;
    case 80:
    case 90:
        System.out.println("Très bien!");
        break;
    default:
        System.out.println("Continue tes efforts!");
}
```

```kotlin
val note: Int = 85

when (note) {
    100 -> println("Excellent!")
    80, 90 -> println("Très bien!")
    else -> println("Continue tes efforts!")
}
```
*Source : diapo 019*

- Pas de `break` en Kotlin (pas de « fall-through ») ; `case 80: case 90:` devient `80, 90 ->` ; `default` devient `else`.

**Intervalle** :

```kotlin
val note: Int = 85

when {
    note >= 90 -> println("Excellent!")
    note >= 80 -> println("Très bien!")
    else -> println("Continue tes efforts!")
}
```

**Retour de valeur** :

```kotlin
val note: Int = 85

val résultat = when {
    note >= 90 -> "Excellent!"
    note >= 80 -> "Très bien!"
    note >= 60 -> "Réussi"
    else -> "Échec"
}
```

**Test plusieurs types** :

```kotlin
val valeur: Any = "Bonjour"

when (valeur) {
    is String -> println("C'est une chaîne de caractères")
    is Int -> println("C'est un entier")
    is Double -> println("C'est un nombre réel")
    else -> println("Type inconnu")
}
```
*Source : diapo 020*

- Attention : l'exemple « Intervalle » de la diapo utilise un `when` **sans argument** avec des comparaisons (`note >= 90`), pas le mot-clé `in`. Les branches sont évaluées **dans l'ordre** : la première vraie gagne (85 → « Très bien! »).
- « Retour de valeur » : le `when` est une **expression** affectée à une `val` ; le `else` y est obligatoire.
- `is` vérifie le type (et fait un *smart cast* dans la branche, voir § 9).

`when` **sans argument** (suite de conditions) : utilisé dans les écrans du prof : `when { uiState.isLoading -> ... ; uiState.erreur != null -> ... ; else -> ... }`.

---

### 14. Scope functions

*Source : notebook 11-scope-functions ; démo DemoFilms*

- Fonctions dont le seul but est d'**exécuter un bloc de code dans le contexte d'un objet** ; elles forment une **portée temporaire** où l'objet est accessible **sans son nom**.
- Elles font toutes la même chose ; la différence : **comment l'objet est accessible** (`it` ou `this`) et **ce qui est retourné**.
- Elles n'ajoutent pas de fonctionnalité, elles rendent le code **plus concis et lisible**.

| Fonction | Objet dans le bloc | Retourne | Source |
|---|---|---|---|
| `let` | `it` | **résultat du bloc** (dernière ligne) | notebook 11 + démo |
| `apply` | `this` (implicite) | **l'objet lui-même** | notebook 11 |
| `also` | `it` | **l'objet lui-même** | démo (`FilmDatabase`) — non expliqué dans les notes |

*(`run` et `with` ne sont pas présentés dans les sources du cours.)*

```kotlin
var resultat = joueur.let {
    it.nom = "Vince"
    it.nom
}                         // resultat = "Vince" (String)

var resultat = joueur.apply {
    nom = "Vince"
    println(estBeni)
    println(nom)
}                         // resultat = joueur (Joueur)
```
*Source : notebook 11-scope-functions*

Usages Android :
```kotlin
uiState.erreurTitre?.let {
    Text(it)
}
```
*Source : DemoFilms, CreateFilmScreen.kt — `?.let` = exécuter seulement si non nul*

```kotlin
Room.databaseBuilder(...).build().also { INSTANCE = it }
```
*Source : DemoFilms, FilmDatabase.kt — effet de bord, puis retourne la base elle-même*

---

### 15. Autres notions et KDoc

*Source : notebooks 12-autres, 13-kdoc*

Le notebook 12 liste seulement des liens (à connaître de nom) :
- **Méthodes d'extension** — ajouter une fonction à un type existant sans en hériter. Utilisées dans la démo : `fun FilmEntity.toModel(): Film` et `fun Film.toEntity(): FilmEntity` (*FilmMappers.kt*).
- **Généricité** (`List<String>`, `MutableStateFlow<Film?>`…).
- **Délégation** (`by`, ex. `by lazy`).
- **Sealed classes**.

**KDoc** = langage de documentation du code Kotlin : syntaxe **JavaDoc pour les balises** + **Markdown** ; références au code entre **crochets** `[Joueur]`, `[Joueur.pointsDeVie]`. Le plan de cours évalue « la qualité de la documentation et des commentaires » à l'épreuve finale.

| Balise | Usage |
|---|---|
| `@param nom description` (ou `@param[nom] description`) | paramètres de fonction |
| `@return description` | valeur de retour |
| `@constructor description` | constructeur primaire |
| `@property nom description` | propriétés d'une classe |
| `@throws classe` / `@exception` | exceptions lancées |
| `@author nom` | auteur |

```kotlin
/**
 * Joueur pour le cours 5C4.
 *
 * @property nom Le nom du joueur.
 * @property pointsDeVie Le nombre de points de vie du joueur.
 * @property estBeni Si le joueur est béni.
 * @property estImmortel Si le joueur est immortel.
 *
 * @author Vincent Beauregard
 */
class Joueur(
    // ...
) {
}

/**
 * On fait référence aux classes [Joueur] et [Piece].
 * On peut aussi pointer sur des propriétés : [Joueur.pointsDeVie]
 */
```
*Source : notebook 13-kdoc*

---

### 16. Questions d'examen possibles

1. **Nommez 3 avantages de Kotlin sur Java pour Android.** — Moins de code, sécurité contre les NullPointerException, programmation fonctionnelle, intégration facile avec Java.
2. **Depuis quand Android est-il « Kotlin-First » ? Qui a créé Kotlin ?** — 2019 (Google) ; JetBrains, 2011 (support officiel Android en 2017).
3. **Différence entre `val` et `var` ?** — `val` = non réassignable ; `var` = réassignable.
4. **Que signifie « Kotlin est statiquement typé » si on n'écrit pas les types ?** — Le type est inféré et fixé à la compilation, pas à l'exécution.
5. **Que fait `nom?.length` si `nom` vaut `null` ?** — Retourne `null` sans appeler `length` (safe call).
6. **Que fait `nom ?: "???"` ?** — Opérateur Elvis : valeur de `nom` si non nulle, sinon `"???"`.
7. **Pourquoi éviter `!!` ?** — Force une valeur nullable à non-nulle et lance une exception si elle est nulle ; on perd la sécurité de Kotlin.
8. **Différence entre `require` et `check` ?** — `require` → `IllegalArgumentException` (argument invalide) ; `check` → `IllegalStateException` (état invalide).
9. **Kotlin a-t-il des exceptions *checked* ? Pourquoi ?** — Non, uniquement *unchecked* : les *checked* menaient à des `catch` vides juste pour compiler.
10. **Quelles méthodes une `data class` génère-t-elle ?** — `toString`, `equals`/`hashCode`, `copy`, `componentN`.
11. **`copy()` fait-elle une copie profonde ?** — Non, superficielle : les objets/collections référencés sont partagés ; d'où l'usage de `val` et de collections immuables.
12. **Différence entre `List` et `MutableList` ? Entre `List`, `Set` et `Map` ?** — Lecture seule vs modifiable ; List ordonnée avec doublons, Set sans doublon, Map clé/valeur.
13. **Visibilité par défaut en Kotlin ? Que remplace `internal` ?** — `public` ; `internal` (même module Gradle) remplace en partie package-private, qui n'existe pas.
14. **Différence de `protected` entre Java et Kotlin ?** — Java : sous-classes + même package ; Kotlin : sous-classes seulement.
15. **Pourquoi `open` ?** — Les classes et membres sont fermés (final) par défaut ; `open` permet l'héritage/la redéfinition.
16. **Différence classe abstraite / interface en Kotlin ?** — Les deux peuvent avoir des implémentations, mais l'interface ne peut pas conserver d'état.
17. **Trois usages du mot-clé `object` ?** — Object declaration (singleton), object expression (instance anonyme ponctuelle), companion object (membres liés à la classe, ≈ static).
18. **`lateinit` vs `by lazy` ?** — `lateinit var` : initialisé plus tard par le développeur, non vérifié à la compilation ; `by lazy` (`val`) : initialisé automatiquement au premier accès.
19. **Différence `let` / `apply` ?** — `let` : objet = `it`, retourne le résultat du bloc ; `apply` : objet = `this`, retourne l'objet.
20. **Que peut faire `when` que `switch` ne fait pas ?** — Plusieurs valeurs par branche, intervalles, test de types, retourne une valeur.
21. **Qu'est-ce qu'une fonction d'ordre supérieur ?** — Fonction qui reçoit une fonction en paramètre ou en retourne une (ex. `demarrer(nomJoueur, fctFormaterSalutation)`).
22. **Quand utiliser `inline` ?** — Pour de petites fonctions utilitaires recevant des lambdas ; éviter sur les grosses (code compilé plus gros).
23. **Que vaut `it` dans une lambda ?** — Le paramètre implicite quand il y en a exactement un.
24. **Balises KDoc pour une fonction ?** — `@param`, `@return`, `@throws` ; pour une classe : `@property`, `@constructor`, `@author`.
25. **Réécrire en Kotlin la classe Java `Personne` (getter public, setter privé).** — `class Personne(nomInitial: String) { var nom: String = nomInitial private set }` (diapo 014).
26. **Après `val personne2 = personne1.copy()`, on modifie `personne2.adresse.ville`. Que vaut `personne1.adresse.ville` ?** — La nouvelle valeur aussi : copie superficielle, l'`Adresse` est partagée. Correctif : `personne1.copy(adresse = personne1.adresse.copy())` (diapo 018).
27. **Convertir un `switch` Java (`case 80: case 90: ... break; default:`) en `when`.** — `80, 90 -> ...`, pas de `break`, `else ->` (diapo 019).
28. **Que vaut `résultat` si `note = 85` dans le `when` de la diapo 020 (`>= 90`, `>= 80`, `>= 60`, `else`) ?** — `"Très bien!"` : première branche vraie.
29. **Dans l'exemple `Animal` / `Chien` / `Berger` / `Oiseau`, pourquoi `Chien` est-il `open` mais pas `Animal` ?** — `Animal` est `abstract` (héritable d'office) ; `Chien` est une classe concrète, fermée par défaut, et `Berger` en hérite (diapo 016).
30. **`Oiseau` doit-il redéfinir `atterrir()` ? Et `voler()` ?** — Non pour `atterrir()` (implémentée dans l'interface `Volant`) ; oui pour `voler()` (abstraite) (diapo 016).
31. **Déclarer une liste lecture seule, un ensemble modifiable et un dictionnaire.** — `listOf(...)`, `mutableSetOf(...)`, `mapOf(101 to "Paul", ...)` (diapo 021).
32. **Avec `var prenom: String? = "Paul"`, comparer `println(prenom!!.length)` et `println(prenom?.length)` si `prenom` devient `null`.** — `!!` lance une exception (`NullPointerException`) ; `?.` affiche `null` (diapo 012).
33. **Réécrire en Kotlin `public int calculerPrix(double prix, int quantite) { return prix * quantite; }`.** — `fun calculerPrix(prix: Double, quantite: Int): Double { return prix * quantite }` (diapo 013).

---

## Partie 2 — Pratique

Ce dossier est du Kotlin pur : pas de Gradle, de manifeste ni d'écran à ajouter. La partie pratique consiste à **écrire correctement le Kotlin** que le prof utilise partout dans les projets Android. Ci-dessous : (A) un aide-mémoire par étapes, dans l'ordre où on écrit les couches d'une app, et (B) la correspondance avec le code de *DemoFilms*.

### Étape 1 — Modèle : `data class` avec `val`

```kotlin
package cstjean.mobile2.demofilms.data

data class Film(
    val id: Int,
    val titre: String,
    val annee: Int,
    val note: Double
)
```
*Source : DemoFilms, data/Film.kt*

- Propriétés en `val` dans le constructeur primaire ; noms français ; paquet `data/`.
- Instanciation positionnelle `Film(1, "The Shawshank Redemption", 1994, 9.3)` ou nommée `Film(id = 0, titre = state.titre, annee = annee, note = note)`.

### Étape 2 — Données de test : `object` singleton + `mutableListOf`

```kotlin
object FakeFilmData {
    val fullList = mutableListOf(
        Film(1, "The Shawshank Redemption", 1994, 9.3),
        Film(2, "The Godfather", 1972, 9.2),
        // ...
        Film(10, "Forrest Gump", 1994, 8.8)
    )
}
```
*Source : DemoFilms, repository/FakeFilmRepository.kt*

Utilisé aussi dans les `@Preview` : `MediaList(FakeFilmData.fullList, ...)`.

### Étape 3 — Interface + implémentation (héritage, `override`, null safety, exceptions)

```kotlin
interface IFilmRepository {
    suspend fun chargerFilms(): List<Film>
    fun observerFilms(): Flow<List<Film>>

    suspend fun trouverFilm(id: Int): Film?

    suspend fun supprimerFilm(id: Int)

    suspend fun ajouterFilm(film: Film)
}
```

```kotlin
class FakeFilmRepository : IFilmRepository {
    // ...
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
    // ...
}
```
*Source : DemoFilms, repository/IFilmRepository.kt et FakeFilmRepository.kt*

Syntaxes Kotlin mobilisées : interface préfixée `I`, `: IFilmRepository` (pas `implements`), `override` (mot-clé), retour nullable `Film?`, `firstOrNull { it.id == id }` (lambda + `it`), fonction à expression `= withContext(...) { ... }` (la dernière ligne du bloc est retournée), `throw` d'exception. (`suspend`, `Flow`, `withContext` : voir les dossiers coroutines/Flow.)

### Étape 4 — Fonctions d'extension (mappers)

```kotlin
fun FilmEntity.toModel(): Film {
    return Film(
        id = this.id,
        titre = this.titre,
        annee = this.annee,
        note = this.note
    )
}
```
*Source : DemoFilms, database/FilmMappers.kt*

Appel : `listeEntities.map { entity -> entity.toModel() }` (*RoomFIlmRepository.kt*).

### Étape 5 — UiState : `data class` avec valeurs par défaut + types nullables

```kotlin
data class MediaUiState(
    val films: List<Film> = emptyList(),
    val filmSelectionne: Film? = null,
    val isLoading: Boolean = false,
    val erreur: String? = null
)
```
*Source : DemoFilms, viewmodel/MediaUiState.kt*

`MediaUiState(isLoading = true)` : argument nommé, les autres prennent leur valeur par défaut.

### Étape 6 — ViewModel : `enum`, `when`, `copy`, lambdas, `try/catch`, conversions sûres

```kotlin
enum class TriOption { AUCUN, TITRE, NOTE }
```

```kotlin
val filmsTries = when (tri) {
    TriOption.TITRE -> films.sortedBy { it.titre }
    TriOption.NOTE -> films.sortedByDescending { it.note }
    TriOption.AUCUN -> films
}
```
*Source : DemoFilms, viewmodel/MediaViewModel.kt*

```kotlin
fun modifierTitre(titre: String) {
    _uiState.update {
        it.copy(
            titre = titre,
            erreurTitre = null
        )
    }
}
```

```kotlin
fun creerFilm(onSuccess: () -> Unit) {
    val state = _uiState.value
    var formulaireValide = true

    if (state.titre.isBlank()) {
        _uiState.update { it.copy(erreurTitre = "Le titre est obligatoire") }
        formulaireValide = false
    }
    // ...
    if (!formulaireValide) return

    val annee = state.annee.toIntOrNull()
    val note = state.note.toDoubleOrNull()

    if (annee == null) {
        _uiState.update {
            it.copy(erreurAnnee = "L'année doit être un nombre")
        }
        return
    }
    // ...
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
```
*Source : DemoFilms, viewmodel/CreateFilmViewModel.kt*

À remarquer : paramètre fonction `onSuccess: () -> Unit` (ordre supérieur) ; *smart cast* après `if (annee == null) return` (`annee` devient `Int`) ; `copy` de data class ; `e.message` est un `String?` → champ `erreur: String?`.

### Étape 7 — Compose : `?.let`, références de fonction, trailing lambdas, `when` sans argument

```kotlin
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
```
*Source : DemoFilms, ui/screens/CreateFilmScreen.kt*

- `onTitreChange = viewModel::modifierTitre` (référence de fonction, guide de style §6).
- `when { uiState.isLoading -> ... ; uiState.erreur != null -> ... ; else -> ... }` (guide de style §6).
- Template : `Text("Erreur : ${uiState.erreur}")`.

### Étape 8 — Branchement : `by lazy`, `companion object`, `?:`, `also`, `object` de navigation

```kotlin
class DemoFilmsApplication : Application() {
    val database by lazy { FilmDatabase.getInstance(this) }
    val repository by lazy { RoomFilmRepository(database.filmDao()) }
}
```
*Source : DemoFilms, DemoFilmsApplication.kt*

```kotlin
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
```
*Source : DemoFilms, database/FilmDatabase.kt — singleton : Elvis + `also`*

```kotlin
@Serializable
object FilmsRoute

@Serializable
data class DetailsRoute(val idFilm: Int)
```
*Source : DemoFilms, ui/navigation/Routes.kt — `object` sans paramètre, `data class` avec paramètre*

Cast Kotlin : `LocalContext.current.applicationContext as DemoFilmsApplication` (guide de style §5).

### Tableau de correspondance « notion Kotlin → où dans DemoFilms »

| Notion (cours 01) | Code du prof |
|---|---|
| `data class` | `Film`, `MediaUiState`, `CreateFilmUiState`, `DetailsRoute`, `FilmEntity` |
| `copy()` | `_uiState.update { it.copy(...) }` |
| `object` (déclaration) | `FakeFilmData`, `FilmsRoute`, `AboutRoute`, `CreateFilmRoute` |
| `companion object` | `FilmDatabase.getInstance(...)` |
| `enum class` + `when` | `TriOption` + tri dans `MediaViewModel` |
| Interface + `override` | `IFilmRepository` / `FakeFilmRepository` / `RoomFilmRepository` |
| Héritage avec constructeur parent | `: ViewModel()`, `: Application()`, `: RoomDatabase()` |
| Type nullable + `?.let` | `erreur: String?`, `uiState.erreurTitre?.let { Text(it) }` |
| Elvis `?:` | `INSTANCE ?: synchronized(this) { ... }` |
| `also` | `.build().also { INSTANCE = it }` |
| `by lazy` | `val database by lazy { ... }` |
| Fonction d'extension | `FilmEntity.toModel()`, `Film.toEntity()` |
| Lambda / `it` | `firstOrNull { it.id == id }`, `sortedBy { it.titre }` |
| Paramètre fonction | `onSuccess: () -> Unit`, `onDetailsClick` |
| Référence de fonction `::` | `viewModel::modifierTitre`, `FilmDatabase::class.java` |
| Valeurs par défaut / arguments nommés | `MediaUiState(isLoading = true)`, `repository: IFilmRepository = FakeFilmRepository()` |
| `try / catch (e: Exception)` | `viewModelScope.launch { try { } catch (e: Exception) { } }` |
| Conversions sûres | `toIntOrNull()`, `toDoubleOrNull()`, `isBlank()` |
| Visibilité `private` | `private val _uiState`, `private fun chargerFilm()` |

### Checklist finale « à ne pas oublier »

- [ ] Modèles et UiState en **`data class`** avec propriétés **`val`** ; UiState avec **valeurs par défaut**.
- [ ] Types **nullables `?`** pour ce qui peut manquer (`Film?`, `erreur: String?`) ; **jamais `!!`**.
- [ ] Gérer le nul avec `?.`, `?.let { }`, `?:`, ou `if (x == null) return` (smart cast).
- [ ] Modifier un état immuable avec **`copy(...)`**, pas en réassignant les champs.
- [ ] `override` sur chaque méthode d'interface implémentée ; `: Interface` / `: Parent()`.
- [ ] Classes à hériter marquées **`open`** (ou `abstract`).
- [ ] `when` exhaustif sur une enum (sinon ajouter `else`).
- [ ] Une seule instance partagée → **`object`** ; membres « statiques » → **`companion object`** ; constantes → `const val`.
- [ ] Initialisation coûteuse → **`by lazy`** ; `lateinit` seulement si on est sûr d'initialiser avant usage.
- [ ] Conversions de saisies : `toIntOrNull()` / `toDoubleOrNull()` + validation `isBlank()`.
- [ ] `try { } catch (e: Exception) { }` autour des appels qui peuvent échouer ; message via `e.message`.
- [ ] Noms **en français** (`chargerFilms`, `trouverFilm`, `erreurTitre`), interfaces préfixées `I`.
- [ ] Documenter avec **KDoc** (`/** ... */`, `@param`, `@return`, `@property`) : la documentation est évaluée à l'épreuve finale.
