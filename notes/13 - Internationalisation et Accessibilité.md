# 13 - Internationalisation et Accessibilité

> Sources : diapos du cours 13 (`_texte_pdf/13-Internationalisation et Accessibilité.txt` + les images de code du PDF `cours/13 - .../13-Internationalisation et Accessibilité.pdf`, lues page par page), projet de référence `DemoFilms` (cours 06), `notes/00 - Guide de style du prof.md`.
> Pas de démo dans ce dossier : la partie pratique applique le code des diapos aux fichiers de `DemoFilms`.
> Plan de cours : semaine 13 = « Traiter l'information — Internationalisation et qualité ».

**Sommaire**

- [Partie 1 — Théorie](#partie-1--théorie)
  - [1.1 Pourquoi ?](#11-pourquoi-)
  - [1.2 i18n vs l10n, locale](#12-i18n-vs-l10n-locale)
  - [1.3 Le dossier de ressources (values, values-en, values-fr-rCA)](#13-le-dossier-de-ressources)
  - [1.4 Créer une traduction (éditeur de traductions, IA)](#14-créer-une-traduction)
  - [1.5 Aucun texte « hard codé » — Composable vs ViewModel](#15-aucun-texte--hard-codé---composable-vs-viewmodel)
  - [1.6 Paramètres de format dans strings.xml](#16-paramètres-de-format-dans-stringsxml)
  - [1.7 Les pluriels](#17-les-pluriels)
  - [1.8 Dates et heures](#18-dates-et-heures)
  - [1.9 Nombres, pourcentages, devises](#19-nombres-pourcentages-devises)
  - [1.10 Unités : distance et durée](#110-unités--distance-et-durée)
  - [1.11 Langue de l'application (Android 13+, AppCompatDelegate)](#111-langue-de-lapplication)
  - [1.12 Autres situations (BD, API, notifications)](#112-autres-situations)
  - [1.13 Langues complexes (RTL, pseudo-locales)](#113-langues-complexes-rtl)
  - [1.14 Accessibilité — pourquoi ?](#114-accessibilité--pourquoi-)
  - [1.15 TalkBack et la sémantique](#115-talkback-et-la-sémantique)
  - [1.16 Cibles tactiles, contraste, couleur](#116-cibles-tactiles-contraste-couleur)
  - [1.17 Taille de la police (sp vs dp)](#117-taille-de-la-police-sp-vs-dp)
  - [1.18 Tester l'accessibilité](#118-tester-laccessibilité)
  - [Tableaux récapitulatifs](#tableaux-récapitulatifs)
  - [Questions d'examen possibles](#questions-dexamen-possibles)
- [Partie 2 — Pratique](#partie-2--pratique)
  - [Recette A — Internationaliser un écran de DemoFilms](#recette-a--internationaliser-un-écran-de-demofilms)
  - [Recette B — Rendre l'écran accessible](#recette-b--rendre-lécran-accessible)
  - [Checklist](#checklist-finale)
  - [Erreurs courantes](#erreurs-courantes)

---

## Partie 1 — Théorie

### 1.1 Pourquoi ?

- En Amérique, il est fréquent de devoir supporter **au moins deux langues** → l'**internationalisation** est requise.
- L'internationalisation peut aussi impliquer d'autres changements : **unités de mesure, devises monétaires**, etc.
- On veut aussi que l'app fonctionne pour le plus grand nombre de personnes, **peu importe la façon d'interagir** avec l'appareil → **accessibilité**.

*Source : diapos 13, « Introduction ».*

### 1.2 i18n vs l10n, locale

| | **i18n** (internationalisation) | **l10n** (localisation) |
|---|---|---|
| Pourquoi ce nom | « Numéronyme » : **18 lettres** entre le premier `i` et le dernier `n` de *internationalisation* | (même principe : 10 lettres entre `l` et `n` de *localisation*) |
| Définition | **Concevoir** l'app pour qu'elle puisse être adaptée **sans changer le code** | **Adapter** l'app à une langue / région |
| En pratique | La **préparation** : aucun texte, aucune date, aucun nombre n'est **figé dans le code** | Fournir les traductions, formats de la région |
| Piège | — | « Localisation » ici **≠ géolocalisation** (GPS) ! |

- **Locale** = **langue + région** (ex. : `fr-CA`, `fr-FR`, `en-CA`, `en-US`).
- L'appareil a une **liste ordonnée de locales préférées**.
- La **région** change : le **format des dates**, des **nombres**, la **devise**, le **système de mesure**.
- Ces notations (i18n, l10n) sont souvent utilisées dans la documentation : il faut savoir de quoi il s'agit.

*Source : diapos 13, « Internationalisation – i18n / l10n ».* (La phrase sur les 10 lettres de l10n est une déduction du même principe, pas écrite telle quelle dans la diapo.)

### 1.3 Le dossier de ressources

- Pour une nouvelle langue : on ajoute un **nouveau dossier `values` avec un suffixe de langue**.
- Au besoin, on ajoute ensuite la **région précédée de la lettre « r »**.
- Android **choisit le bon dossier selon la configuration de l'appareil**. Le dossier **sans suffixe** est la **langue par défaut (repli)** s'il n'y a pas de correspondance.

```
res/
├── values/              ← langue par défaut (repli)
│   └── strings.xml
├── values-en/           ← anglais
│   └── strings.xml
└── values-fr-rCA/       ← français canadien (facultatif)
    └── strings.xml
```
*Source : diapos 13, « Le dossier de ressources » (image).*

**Pièges**
- `values-fr-rCA` et **pas** `values-fr-CA` (le `r` devant la région est obligatoire).
- Le dossier `values/` (sans suffixe) doit contenir **toutes** les clés : c'est le repli. Si une clé manque dans `values/` et que la langue de l'appareil n'a pas de dossier correspondant → plantage / texte manquant.

### 1.4 Créer une traduction

Étapes (Android Studio) :
1. Ouvrir **strings.xml** → **Open editor** (éditeur de traductions d'Android Studio).
2. Bouton (globe) **Add Locale**, puis saisir les traductions **colonne par colonne**.
3. Les chaînes **sans traduction apparaissent en rouge**.
4. On **conserve les mêmes clés** dans chaque fichier.

Avec l'IA : générer le fichier de traduction est rapide, **mais il faut l'ajuster au contexte de l'app**. Exemple du prof : une app anglaise avec « *Free trial!* » traduite littéralement « *Procès gratuit!* » → incohérent pour l'usager (il faudrait « Essai gratuit! »).

*Source : diapos 13, « Créer une traduction » (1/2).*

### 1.5 Aucun texte « hard codé » — Composable vs ViewModel

- **Aucun texte « hard codé »** ne doit être présent dans le code pour que la traduction fonctionne.
- Il est **possible** d'utiliser les ressources dans le **ViewModel** en **injectant la classe `Application`** que nous avons définie (ex. `DemoFilmsApplication`).
  - Pratique **acceptée**, mais **la façon la plus propre** est de **gérer l'ensemble des textes affichés directement dans les Composables**.

```kotlin
applicationContext.getString(R.string.notif_rappel_titre)
```
*Source : diapos 13, « Créer une traduction » (2/2), image.*

- En **Compose**, la langue fait partie de la **configuration** : un changement entraîne une **recomposition qui relit toutes les ressources**.
  - Quand la langue change, l'**activity est recréée** et Compose **recompose** : les `stringResource` sont **relus**.

| Où | Comment lire un texte | Statut selon le prof |
|---|---|---|
| Composable | `stringResource(R.string.cle)` | **Recommandé** (le plus propre) |
| ViewModel / hors Compose | `applicationContext.getString(R.string.cle)` via la classe `Application` injectée | Accepté, non recommandé |
| Worker (notification) | `applicationContext.getString(...)` au moment de l'affichage | Voir 1.12 |

Exemple déjà présent dans DemoFilms :
```kotlin
Text(stringResource(R.string.app_name))
Text(stringResource(R.string.scr_apropos_application_de_demonstration))
```
*Source : DemoFilms, `ui/screens/AboutScreen.kt`.*

### 1.6 Paramètres de format dans strings.xml

Une chaîne peut contenir des **paramètres positionnels** remplis à l'affichage : `%1$d` (entier), `%1$s` (chaîne), `%d`.

```xml
<string name="txt_annee">Année : %1$d</string>
<string name="txt_note">Note : %1$s</string>
<string name="media_dtls_txt_note">Note : %1$s/10</string>
```
```kotlin
Text(stringResource(R.string.txt_annee, annee))
Text(stringResource(R.string.txt_note, note))
```
*Source : DemoFilms, `res/values/strings.xml` et `ui/components/MediaCard.kt`.*

```xml
<string name="distance_km">%1$s km</string>
```
```kotlin
stringResource(R.string.distance_km, km)   // « 3,5 km » (fr) · « 3.5 km » (en)
```
*Source : diapos 13, « Unités : distance et durée » (image).*

**Pourquoi ?** On ne concatène pas `"Année : " + annee` dans le code : l'ordre des mots et la ponctuation changent selon la langue (ex. espace avant « : » en français, pas en anglais). La phrase entière doit être dans la ressource.

### 1.7 Les pluriels

- Android gère les pluriels **par les ressources plutôt que par le code**.
- Valeurs possibles pour **`quantity`** : `zero`, `one`, `two`, `few`, `many`, `other`.

```xml
<!-- values/strings.xml -->
<plurals name="txtNbFilmAffiche">
    <item quantity="one">%d film affiché</item>
    <item quantity="other">%d films affichés</item>
</plurals>
```
```xml
<!-- values-en/strings.xml -->
<plurals name="txtNbFilmAffiche">
    <item quantity="one">%d movie listed</item>
    <item quantity="other">%d movies listed</item>
</plurals>
```
*Source : diapos 13, « Les pluriels » (images).*

Dans un Composable : **`pluralStringResource`**.
```kotlin
pluralStringResource(R.plurals.txtNbFilmAffiche, films.count(), films.count())
```
*Source : diapos 13, « Les pluriels » (image).*

- **1er décompte** : Android en a besoin pour déterminer **quelle forme de pluriel** (zero, one, other) choisir dans le XML.
- **2e décompte** : sert à **remplir le texte** (`%d`) pour l'affichage.

Hors Compose : la classe `Application` → **`getQuantityString()`** (accepté, **non recommandé**).
```kotlin
applicationContext.resources.getQuantityString(
    R.plurals.txtNbAffiche,
    nombre,
    nombre
)
```
*Source : diapos 13, « Les pluriels » (2/2, image).*

- Avantage : **en français, zéro prend le singulier** (« 0 film affiché ») alors qu'**en anglais c'est le pluriel** (« 0 movies listed »). **Géré automatiquement** par les règles de la langue.

**Pièges**
- Oublier le 2e argument → le `%d` n'est pas rempli.
- Accès via `R.plurals.xxx` (et non `R.string.xxx`).

### 1.8 Dates et heures

- Une **erreur de conception** sur les dates peut devenir **très coûteuse** (ex. : dates sauvegardées dans un fuseau local, alors qu'on veut ensuite les afficher dans le fuseau de l'usager).
- Prévoir le coup **avant la première mise en production** :
  - Une date devrait **toujours** être sauvegardée dans un **fuseau horaire universel (UTC)**.
  - L'ajustement se fait **à l'affichage** selon le fuseau de l'usager.
- Avec **Room**, une date est sauvegardée (via un **convertisseur**) en **`Long`** = **nombre de millisecondes depuis le 1er janvier 1970**.

| Appel | Rôle |
|---|---|
| `Instant.ofEpochMilli(datePrevue)` | Crée un `Instant` à partir du `Long` (ms). Un `Instant` = point précis sur la ligne du temps, **indépendant des fuseaux (UTC)** |
| `.atZone(ZoneId.systemDefault())` | Associe l'instant universel au **fuseau horaire actuel de l'appareil** |
| `.format(formateur)` | Formate visuellement la date locale selon les styles choisis |
| `FormatStyle` (×2) | Le **1er** = style de la **date**, le **2e** = style de l'**heure** |

```kotlin
val formateur = DateTimeFormatter
    .ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
    .withLocale(locale)

val texte = Instant.ofEpochMilli(datePrevue)
    .atZone(ZoneId.systemDefault())
    .format(formateur)
```
*Source : diapos 13, « Dates et heures » (image).*

Format 12 h ou 24 h de l'appareil :
```kotlin
val est24h = DateFormat.is24HourFormat(contexte)
```
*Source : diapos 13, « Dates et heures » (image).*

Obtenir la **locale** de l'appareil :
```kotlin
// Dans un Composable
val configuration = LocalConfiguration.current
val locale = ConfigurationCompat.getLocales(configuration)[0] ?: java.util.Locale.getDefault()
```
```kotlin
// Dans un ViewModel
val locale = java.util.Locale.getDefault()
```
*Source : diapos 13, « Dates et heures » (images).*

**Pièges**
- Sauvegarder une heure locale au lieu d'UTC.
- `DateFormat` ici est celui d'Android (`android.text.format.DateFormat`), pas `java.text.DateFormat`. *(ajout : précision d'import, non écrite dans la diapo)*
- Dans un Composable, préférer `LocalConfiguration.current` : la locale suit la recomposition.

### 1.9 Nombres, pourcentages, devises

- **`NumberFormat`** simplifie l'affichage des nombres, pourcentages et montants : on lui **transmet la locale**.
- **Attention** : une **devise** spécifiée ne s'applique **qu'au formatage**. **Aucune conversion** n'est effectuée (1234.5 CAD reste 1234.5).

```kotlin
val nombre = NumberFormat.getNumberInstance(locale)
nombre.format(3.5)          // « 3,5 » (fr) · « 3.5 » (en)

val pourcent = NumberFormat.getPercentInstance(locale)
pourcent.format(0.75)       // « 75 % » (fr) · « 75% » (en)

val prix = NumberFormat.getCurrencyInstance(locale).apply {
    currency = Currency.getInstance("CAD")
}
prix.format(1234.5)         // ex. : « 1 234,50 $ » (fr) · « $1,234.50 » ou « CA$1,234.50 » (en)
```
*Source : diapos 13, « Nombre et pourcentages » (image).*

Piège : `getPercentInstance` attend une **fraction** (0.75 → 75 %), pas 75.

### 1.10 Unités : distance et durée

- **Distance** : `NumberFormat` encore, pour afficher correctement la **décimale**. La **conversion en miles** (États-Unis) doit se faire **par le code**.
- **Durée** : affichage `MM:SS` ou `H:MM:SS`. **Diviser par 1000** si la donnée est en millisecondes.

```xml
<string name="distance_km">%1$s km</string>
```
```kotlin
val km = NumberFormat.getNumberInstance(locale)
    .apply { maximumFractionDigits = 1 }
    .format(distanceKm)

stringResource(R.string.distance_km, km)        // « 3,5 km » (fr) · « 3.5 km » (en)

DateUtils.formatElapsedTime(dureeSecondes)      // « 42:07 » ou « 1:05:30 »
```
*Source : diapos 13, « Unités : distance et durée » (images).*

Remarque : le nombre est **formaté avant** (donc `%1$s`, une chaîne), puis injecté dans la ressource.

### 1.11 Langue de l'application

- **Depuis Android 13**, l'usager peut régler la langue d'**une seule application**, sans toucher à celle du téléphone.
- Pour que l'app apparaisse dans cette liste : **une ligne de configuration** + un fichier **`res/resources.properties`** qui indique la langue par défaut (ex. : `unqualifiedResLocale=fr-CA`).

```kotlin
// build.gradle.kts (module app)
android {
    androidResources {
        generateLocaleConfig = true
    }
}
```
*Source : diapos 13, « Langue de l'application » (image).*

```properties
# res/resources.properties
unqualifiedResLocale=fr-CA
```
*Source : diapos 13, texte (« ex : unqualifiedResLocale=fr-CA »).*

- Pour un **sélecteur de langue dans l'app même** : **`AppCompatDelegate`**, qui fonctionne aussi sur les **versions plus anciennes** → méthode **`AppCompatDelegate.setApplicationLocales`**. (La diapo ne donne que le nom de la méthode, pas d'exemple d'appel.)

*Source : diapos 13, « Langue de l'application ».*

### 1.12 Autres situations

| Situation | Stratégie (diapo) |
|---|---|
| Données en **BD**, app **bilingue** | Ajouter des **colonnes** pour la 2e langue peut suffire |
| Données en BD, **plus de deux langues** | Ajouter des **tables supplémentaires** pour les traductions |
| Taille des champs texte | Prévoir une **marge de manœuvre** (un texte français est généralement **plus long** qu'en anglais) |
| Données d'une **API** | Ne pas oublier de **changer le paramètre de langue** s'il en existe un |
| **Notifications** déclenchées par un **worker** | Construire le texte **au moment de l'affichage** avec `applicationContext.getString(...)` |

*Source : diapos 13, « Autres situations ».*

### 1.13 Langues complexes (RTL)

- Certaines langues se lisent **de droite à gauche** (arabe, hébreu, etc.).
  - Manifeste : **`android:supportsRtl="true"`** (déjà présent dans DemoFilms, balise `<application>`).
  - En Compose : on **laisse les composants s'adapter**, on **évite les largeurs fixes**, et on emploie **`start` et `end`** plutôt que gauche et droite.
  - Pour tester **sans connaître l'arabe** : les **pseudo-locales** simulent ces cas.

```kotlin
// build.gradle.kts (module app)
buildTypes {
    debug {
        isPseudoLocalesEnabled = true
    }
}
```
*Source : diapos 13, « Langues complexes » (image).*

Exemple déjà conforme dans DemoFilms : `Modifier.padding(start = 4.dp)` (et non `left`).
*Source : DemoFilms, `ui/components/MediaCard.kt`.*

---

### 1.14 Accessibilité — pourquoi ?

- On croit souvent que l'accessibilité concerne **peu de gens**.
- En réalité, **chacun** se retrouve un jour **en situation de handicap** : reflet sur l'écran, bébé dans un bras, environnement bruyant.
  - Vision, ouïe, motricité, cognition : situations **permanentes**.
  - Mais aussi **temporaires** ou **situationnelles** : soleil, une seule main, bruit, bras dans le plâtre.
- **Une application accessible est meilleure pour tous.**

*Source : diapos 13, « Accessibilité – Pourquoi ? ».*

| Type | Exemples (diapo) |
|---|---|
| Permanent | Vision, ouïe, motricité, cognition |
| Temporaire | Bras dans le plâtre |
| Situationnel | Soleil / reflet, une seule main (bébé), bruit |

### 1.15 TalkBack et la sémantique

- **TalkBack** : le **lecteur d'écran d'Android**, qui **lit l'interface à voix haute**.
- Compose construit un **arbre de sémantique** **parallèle à l'arbre d'affichage**.
- Une **icône sans description** sera lue « **bouton** », sans plus : impossible de savoir à quoi elle sert.

```kotlin
// Une icône qui agit : on décrit l'ACTION
Icon(
    imageVector = Icons.Default.Delete,
    contentDescription = stringResource(R.string.cd_supprimer_seance)
)

// Une image purement décorative : on ne la décrit pas
Image(painter = painterResource(R.drawable.fond), contentDescription = null)
```
*Source : diapos 13, « TalkBack et la sémantique » (image).*

| Élément | `contentDescription` |
|---|---|
| Icône **qui agit** (bouton) | Décrire **l'action** (« Supprimer le film »), via `stringResource` → traduit aussi ! |
| Image **purement décorative** | `null` |
| Élément déjà regroupé et décrit par le parent | `null` (voir ci-dessous) |

**Regrouper avec `semantics`** : pour éviter que TalkBack lise **chaque élément séparément**, on utilise **`semantics`** combiné à un **`stateDescription`** pour indiquer un **état global**. À partir de ce moment, le contenu du `Row` est reconnu comme **une seule unité**.

```kotlin
val etatLisible = stringResource(if (estVu) R.string.film_etat_vu else R.string.film_etat_a_voir)

Row(
    modifier = modifier
        .fillMaxWidth()
        .clickable(onClick = onToggleVu)
        .semantics(mergeDescendants = true) {
            stateDescription = etatLisible
        }
        .padding(16.dp),
    verticalAlignment = Alignment.CenterVertically
) {
    Icon(
        imageVector = if (estVu) Icons.Default.CheckCircle else Icons.Default.Schedule,
        contentDescription = null // Déjà regroupé et décrit via stateDescription sur le parent
    )
    // ...
}
```
*Source : diapos 13, « TalkBack et la sémantique » (2/2, image).*

Points clés :
- `mergeDescendants = true` → les enfants sont fusionnés en un seul nœud lu d'un coup.
- `stateDescription` → l'**état** lu par TalkBack (« Vu » / « À voir »).
- Le texte de `stateDescription` vient lui aussi de `stringResource` (i18n + accessibilité ensemble).
- Piège : `stringResource` est un appel **@Composable** → on le calcule **avant** (`val etatLisible = ...`), pas à l'intérieur du bloc `semantics { }` (qui n'est pas composable). C'est exactement pourquoi la diapo crée `etatLisible` en premier.

### 1.16 Cibles tactiles, contraste, couleur

- **Cible tactile : au moins 48 dp × 48 dp.**
  - Les composants **Material** respectent déjà la règle ; si vous créez **votre propre composant cliquable**, vous devez en tenir compte.

```kotlin
Modifier.minimumInteractiveComponentSize()
```
*Source : diapos 13, « Cibles tactiles, contraste, couleur » (image).*

- **Contraste** : gris pâle sur fond blanc = classique ; correct sur votre écran mais **illisible** pour beaucoup, surtout **en plein soleil**.
- **Couleur seule** : un élément « en retard » dans un tableau de bord signalé **uniquement par du rouge** → une personne **daltonienne ne verra rien**. (Donc : ajouter un texte ou une icône en plus de la couleur.)

### 1.17 Taille de la police (sp vs dp)

| Unité | Suit la taille de police choisie par l'usager ? | Usage |
|---|---|---|
| **sp** | **Oui** | Taille du **texte** |
| **dp** | **Non** | Dimensions (padding, tailles d'icônes, cibles tactiles) |

- L'usager peut agrandir la police **jusqu'à 200 %**.
  - Texte en **sp** → il suit.
  - Conteneurs à **hauteur fixe** → le texte sera **coupé**.

*Source : diapos 13, « Taille de la police ».*

### 1.18 Tester l'accessibilité

- **Le meilleur test est de l'essayer** : activez **TalkBack**, fermez les yeux, et essayez d'accomplir une tâche (ex. du prof : « créer une séance dans votre app »).
- L'application **Accessibility Scanner** de Google inspecte l'écran affiché et signale les **problèmes évidents**.

*Source : diapos 13, « Tester l'accessibilité ».*

---

### Tableaux récapitulatifs

**API vues dans les diapos**

| Besoin | API | Contexte |
|---|---|---|
| Texte traduit | `stringResource(R.string.x, args...)` | Composable |
| Texte traduit hors Compose | `applicationContext.getString(R.string.x)` | ViewModel (Application injectée), Worker |
| Pluriel | `pluralStringResource(R.plurals.x, n, n)` | Composable |
| Pluriel hors Compose | `applicationContext.resources.getQuantityString(R.plurals.x, n, n)` | Hors Compose |
| Date/heure | `Instant.ofEpochMilli(...).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(locale))` | Partout |
| 12 h / 24 h | `DateFormat.is24HourFormat(contexte)` | Avec un contexte |
| Locale | `ConfigurationCompat.getLocales(LocalConfiguration.current)[0] ?: Locale.getDefault()` / `Locale.getDefault()` | Composable / ViewModel |
| Nombre, %, devise | `NumberFormat.getNumberInstance / getPercentInstance / getCurrencyInstance(locale)` | Partout |
| Durée | `DateUtils.formatElapsedTime(secondes)` | Partout |
| Langue par app | `generateLocaleConfig = true` + `res/resources.properties` ; `AppCompatDelegate.setApplicationLocales` | Gradle / code |
| RTL | `android:supportsRtl="true"`, `start`/`end`, `isPseudoLocalesEnabled = true` | Manifeste / Compose / Gradle |
| Description | `contentDescription = stringResource(...)` ou `null` | Icon / Image |
| Regroupement | `Modifier.semantics(mergeDescendants = true) { stateDescription = ... }` | Composable |
| Cible tactile | `Modifier.minimumInteractiveComponentSize()` | Composable |

---

### Questions d'examen possibles

1. **Que signifie i18n ? Pourquoi « 18 » ?**
   Internationalisation ; 18 lettres entre le premier `i` et le dernier `n`. C'est concevoir l'app pour qu'elle puisse être adaptée sans changer le code (aucun texte, date, nombre figé).
2. **Différence i18n / l10n ?**
   i18n = la préparation (rendre adaptable) ; l10n = l'adaptation à une langue/région donnée (traductions, formats). l10n n'a rien à voir avec la géolocalisation.
3. **Qu'est-ce qu'une locale ? Donnez deux exemples.**
   Langue + région : `fr-CA`, `en-US`. L'appareil a une liste ordonnée de locales préférées.
4. **Quel dossier créer pour le français canadien ? pour l'anglais ?**
   `res/values-fr-rCA/strings.xml` ; `res/values-en/strings.xml`. Le `r` précède la région.
5. **Que se passe-t-il si la langue de l'appareil n'a aucun dossier correspondant ?**
   Android utilise `values/` (sans suffixe), la langue par défaut (repli).
6. **Comment repérer les chaînes non traduites dans Android Studio ?**
   strings.xml → Open editor (éditeur de traductions) ; Add Locale ; les chaînes sans traduction apparaissent en rouge. On garde les mêmes clés partout.
7. **Peut-on traduire des textes dans un ViewModel ? Est-ce recommandé ?**
   Oui, en injectant la classe Application (`applicationContext.getString(...)`). Accepté, mais le plus propre est de gérer les textes affichés dans les Composables.
8. **Que se passe-t-il en Compose quand l'usager change la langue ?**
   La langue fait partie de la configuration : l'activity est recréée, Compose recompose et les `stringResource` sont relus.
9. **Quelles sont les valeurs possibles de `quantity` ?**
   zero, one, two, few, many, other.
10. **Pourquoi `pluralStringResource` reçoit-il deux fois le nombre ?**
    1er : choisir la forme de pluriel ; 2e : remplir le `%d` du texte.
11. **Comment le zéro est-il traité en français vs en anglais ?**
    Français : singulier (« 0 film ») ; anglais : pluriel (« 0 movies »). Géré automatiquement par les ressources `plurals`.
12. **Dans quel fuseau sauvegarder une date ? Sous quelle forme avec Room ?**
    UTC ; un `Long` (ms depuis le 1er janvier 1970) via un convertisseur. On ajuste au fuseau de l'usager à l'affichage.
13. **Expliquez `Instant.ofEpochMilli(x).atZone(ZoneId.systemDefault()).format(f)`.**
    Crée un instant UTC depuis le Long → l'associe au fuseau de l'appareil → le formate selon les `FormatStyle` (1er = date, 2e = heure) et la locale.
14. **Comment savoir si l'appareil est en format 24 h ?**
    `DateFormat.is24HourFormat(contexte)`.
15. **`NumberFormat.getCurrencyInstance(locale)` avec `Currency.getInstance("CAD")` convertit-il le montant ?**
    Non : la devise ne s'applique qu'au formatage, aucune conversion.
16. **Comment afficher 3.5 km correctement en fr et en en ?**
    `NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = 1 }.format(distanceKm)` puis `stringResource(R.string.distance_km, km)` avec `%1$s km`. Les miles (É.-U.) se convertissent par le code.
17. **Comment permettre à l'usager de choisir la langue de l'app seulement (Android 13+) ?**
    `androidResources { generateLocaleConfig = true }` + `res/resources.properties` (`unqualifiedResLocale=fr-CA`). Sélecteur interne : `AppCompatDelegate.setApplicationLocales` (fonctionne aussi sur versions anciennes).
18. **Données en BD dans plusieurs langues : stratégies ?**
    Bilingue : colonnes pour la 2e langue ; plus de deux langues : tables de traductions ; prévoir des champs texte plus longs (le français est plus long).
19. **Comment supporter l'arabe/l'hébreu ? Comment tester ?**
    `android:supportsRtl="true"`, composants qui s'adaptent, pas de largeurs fixes, `start`/`end` au lieu de gauche/droite ; pseudo-locales (`isPseudoLocalesEnabled = true` en debug).
20. **Qu'est-ce que TalkBack ? Que lit-il pour une icône sans description ?**
    Le lecteur d'écran d'Android ; il lit « bouton », sans plus.
21. **Quand mettre `contentDescription = null` ?**
    Image purement décorative, ou élément déjà décrit par un parent regroupé (`mergeDescendants` + `stateDescription`).
22. **À quoi servent `semantics(mergeDescendants = true)` et `stateDescription` ?**
    Fusionner les enfants en une seule unité lue par TalkBack et annoncer un état global (ex. « Vu » / « À voir »).
23. **Taille minimale d'une cible tactile ? Comment la garantir sur un composant maison ?**
    48 dp × 48 dp ; `Modifier.minimumInteractiveComponentSize()` (Material la respecte déjà).
24. **Deux erreurs classiques de couleur ?**
    Gris pâle sur blanc (contraste insuffisant, surtout au soleil) ; information signalée uniquement par du rouge (invisible pour un daltonien).
25. **sp ou dp pour le texte ? Pourquoi ?**
    sp : suit la taille choisie par l'usager (jusqu'à 200 %). Éviter les conteneurs à hauteur fixe (texte coupé).
26. **Deux façons de tester l'accessibilité ?**
    Activer TalkBack et utiliser l'app les yeux fermés ; Accessibility Scanner de Google.

---

## Partie 2 — Pratique

Contexte d'examen : on vous donne un squelette (style DemoFilms) et on vous demande de le **traduire** (ex. : ajouter l'anglais) et/ou de le **rendre accessible**. Exemples ci-dessous appliqués aux fichiers de DemoFilms.

### État de départ (ce qui est « hard codé » dans DemoFilms)

| Fichier | Textes codés en dur |
|---|---|
| `ui/screens/MediaScreen.kt` | `"Ajouter un film"` (cd), `"Films"`, `"Menu"` (cd), `"Trier par titre"`, `"Trier par note"`, `"Erreur : ${uiState.erreur}"` |
| `ui/screens/MediaDetailsScreen.kt` | `"Supprimer le film?"`, `"Voulez-vous vraiment supprimer ce film?"`, `"Supprimer"`, `"Annuler"`, `"Détails"`, `"Retour"` (cd), `"Supprimer"` (cd), `"Film introuvable!"` |
| `ui/screens/CreateFilmScreen.kt` | `"Nouveau film"`, `"Retour"` (cd), `"Titre"`, `"Année"`, `"Note"`, `"Créer"`, `"Erreur : $it"` |
| `ui/DemoFilmsApp.kt` | `"Films"` (cd + label), `"À propos"` (cd + label) |
| `viewmodel/CreateFilmViewModel.kt` | `"Le titre est obligatoire"`, `"L'année est obligatoire"`, `"La note est obligatoire"`, `"L'année doit être un nombre"`, `"La note doit être un nombre"` |

Déjà bien fait : `AboutScreen.kt`, `BtnDetails.kt`, `MediaCard.kt` et `MediaDetails(...)` utilisent `stringResource`.
*Source : DemoFilms (lecture des fichiers).*

---

### Recette A — Internationaliser un écran de DemoFilms

#### A1. Repérer tous les textes codés en dur

Chercher dans `ui/` et `viewmodel/` : `Text("`, `contentDescription = "`, `label = { Text("`, `title = { Text("`, et les `String` affectés à `erreur...` dans les ViewModels. (Astuce Android Studio : *Alt+Entrée* sur une chaîne → *Extract string resource*.) *(ajout : astuce d'outil, non montrée dans les diapos)*

#### A2. Compléter `res/values/strings.xml` (langue par défaut = français)

Conserver la convention de nommage du prof (préfixes `txt_`, `cd_` pour content description, `scr_` pour écran) :

```xml
<resources>
    <!-- Déjà présentes dans DemoFilms -->
    <string name="app_name">DemoFilms</string>
    <string name="txt_btndetails">Détails</string>
    <string name="txt_annee">Année : %1$d</string>
    <string name="txt_note">Note : %1$s</string>
    <string name="cd_evaluation_etoile">Évaluation (étoile)</string>
    <string name="cd_affiche_du_film">Affiche du film</string>
    <string name="title_activity_main">MainActivity</string>
    <string name="scr_apropos_application_de_demonstration">Application de démonstration</string>
    <string name="mediadtls_txt_annee">Année : %1$d</string>
    <string name="media_dtls_txt_note">Note : %1$s/10</string>

    <!-- (ajout : liaison selon le style du prof) — textes extraits -->
    <string name="txt_films">Films</string>
    <string name="txt_a_propos">À propos</string>
    <string name="txt_trier_par_titre">Trier par titre</string>
    <string name="txt_trier_par_note">Trier par note</string>
    <string name="txt_erreur">Erreur : %1$s</string>
    <string name="cd_ajouter_film">Ajouter un film</string>
    <string name="cd_menu">Menu</string>
    <string name="cd_retour">Retour</string>
    <string name="cd_supprimer_film">Supprimer le film</string>
    <string name="txt_details">Détails</string>
    <string name="txt_film_introuvable">Film introuvable!</string>
    <string name="txt_dialog_supprimer_titre">Supprimer le film?</string>
    <string name="txt_dialog_supprimer_message">Voulez-vous vraiment supprimer ce film?</string>
    <string name="txt_supprimer">Supprimer</string>
    <string name="txt_annuler">Annuler</string>
    <string name="txt_nouveau_film">Nouveau film</string>
    <string name="txt_titre">Titre</string>
    <string name="txt_annee_label">Année</string>
    <string name="txt_note_label">Note</string>
    <string name="txt_creer">Créer</string>
    <string name="err_titre_obligatoire">Le titre est obligatoire</string>
    <string name="err_annee_obligatoire">L\'année est obligatoire</string>
    <string name="err_note_obligatoire">La note est obligatoire</string>
    <string name="err_annee_nombre">L\'année doit être un nombre</string>
    <string name="err_note_nombre">La note doit être un nombre</string>

    <!-- Pluriel (diapo « Les pluriels ») -->
    <plurals name="txtNbFilmAffiche">
        <item quantity="one">%d film affiché</item>
        <item quantity="other">%d films affichés</item>
    </plurals>
</resources>
```
*Source : 10 premières lignes = DemoFilms `res/values/strings.xml` ; `plurals` = diapos 13 ; autres clés = (ajout : liaison selon le style du prof).*

> Piège XML : l'apostrophe doit être échappée `\'` (`L\'année`), sinon erreur de compilation des ressources. *(ajout : règle de syntaxe XML Android, non montrée dans les diapos)*

#### A3. Créer `res/values-en/strings.xml` (mêmes clés !)

Clic droit `res` → *New → Android Resource File* avec qualificatif *Locale = en*, **ou** strings.xml → *Open editor* → bouton globe **Add Locale** → English, puis remplir colonne par colonne (les manquantes sont en rouge).

```xml
<resources>
    <string name="app_name">DemoFilms</string>
    <string name="txt_btndetails">Details</string>
    <string name="txt_annee">Year: %1$d</string>
    <string name="txt_note">Rating: %1$s</string>
    <string name="cd_evaluation_etoile">Rating (star)</string>
    <string name="cd_affiche_du_film">Movie poster</string>
    <string name="scr_apropos_application_de_demonstration">Demo application</string>
    <string name="mediadtls_txt_annee">Year: %1$d</string>
    <string name="media_dtls_txt_note">Rating: %1$s/10</string>

    <string name="txt_films">Movies</string>
    <string name="txt_a_propos">About</string>
    <string name="txt_trier_par_titre">Sort by title</string>
    <string name="txt_trier_par_note">Sort by rating</string>
    <string name="txt_erreur">Error: %1$s</string>
    <string name="cd_ajouter_film">Add a movie</string>
    <string name="cd_menu">Menu</string>
    <string name="cd_retour">Back</string>
    <string name="cd_supprimer_film">Delete the movie</string>
    <string name="txt_details">Details</string>
    <string name="txt_film_introuvable">Movie not found!</string>
    <string name="txt_dialog_supprimer_titre">Delete the movie?</string>
    <string name="txt_dialog_supprimer_message">Do you really want to delete this movie?</string>
    <string name="txt_supprimer">Delete</string>
    <string name="txt_annuler">Cancel</string>
    <string name="txt_nouveau_film">New movie</string>
    <string name="txt_titre">Title</string>
    <string name="txt_annee_label">Year</string>
    <string name="txt_note_label">Rating</string>
    <string name="txt_creer">Create</string>
    <string name="err_titre_obligatoire">Title is required</string>
    <string name="err_annee_obligatoire">Year is required</string>
    <string name="err_note_obligatoire">Rating is required</string>
    <string name="err_annee_nombre">Year must be a number</string>
    <string name="err_note_nombre">Rating must be a number</string>

    <plurals name="txtNbFilmAffiche">
        <item quantity="one">%d movie listed</item>
        <item quantity="other">%d movies listed</item>
    </plurals>
</resources>
```
*Source : `plurals` = diapos 13 ; le reste = (ajout : liaison selon le style du prof).*

Rappels de la diapo : **mêmes clés** dans chaque fichier ; traduction **adaptée au contexte** (« Rating » et non une traduction littérale de « Note » comme « Note/Grade »). `title_activity_main` peut rester seulement dans `values/` (repli).

#### A4. Remplacer les textes dans les Composables par `stringResource`

Ajouter les imports `androidx.compose.ui.res.stringResource` et `cstjean.mobile2.demofilms.R` (comme dans `AboutScreen.kt`).

**`MediaScreen.kt`** (extraits modifiés) :
```kotlin
floatingActionButton = {
    FloatingActionButton(
        onClick = onCreateClick
    ) {
        Icon(
            imageVector = Icons.Default.Add,
            contentDescription = stringResource(R.string.cd_ajouter_film)
        )
    }
}
```
```kotlin
TopAppBar(
    title = { Text(stringResource(R.string.txt_films)) },
    actions = {
        IconButton(onClick = { menuOuvert = true }) {
            Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.cd_menu))
        }
        DropdownMenu(
            expanded = menuOuvert,
            onDismissRequest = { menuOuvert = false }
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.txt_trier_par_titre)) },
                onClick = {
                    menuOuvert = false
                    onSortByTitle()
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.txt_trier_par_note)) },
                onClick = {
                    menuOuvert = false
                    onSortByRating()
                }
            )
        }
    }
)
```
```kotlin
uiState.erreur != null -> {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(stringResource(R.string.txt_erreur, uiState.erreur))
    }
}
```
*Source : structure = DemoFilms `MediaScreen.kt` ; remplacement par `stringResource` = diapos 13 ; clés = (ajout : liaison selon le style du prof).*

> Note : `uiState.erreur` vient de `e.message` (message de l'exception, produit par le système/la librairie) → on ne peut pas le traduire ; on traduit seulement l'enrobage « Erreur : %1$s ».

**Pluriel dans `MediaList`** (application directe de la diapo — elle utilise justement `films`) :
```kotlin
LazyColumn(
    verticalArrangement = Arrangement.spacedBy(8.dp),
    modifier = Modifier.padding(16.dp)
) {
    item {
        Text(pluralStringResource(R.plurals.txtNbFilmAffiche, films.count(), films.count()))
    } // (ajout : liaison selon le style du prof)
    items(films) { film ->
        MediaCard(
            film.titre,
            film.annee,
            film.note,
            onDetailsClick = { onDetailsClick(film) })
    }
}
```
*Source : `pluralStringResource(...)` = diapos 13 ; `item { }` dans la LazyColumn = (ajout : liaison selon le style du prof). Import : `androidx.compose.ui.res.pluralStringResource`.*

**`MediaDetailsScreen.kt`** :
```kotlin
AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.txt_dialog_supprimer_titre)) },
    text = { Text(stringResource(R.string.txt_dialog_supprimer_message)) },
    confirmButton = {
        TextButton(onClick = onConfirm) {
            Text(stringResource(R.string.txt_supprimer))
        }
    },
    dismissButton = {
        TextButton(onClick = onDismiss) {
            Text(stringResource(R.string.txt_annuler))
        }
    }
)
```
```kotlin
TopAppBar(
    title = { Text(stringResource(R.string.txt_details)) },
    navigationIcon = {
        IconButton(onClick = onBackClick) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.cd_retour)
            )
        }
    },
    actions = {
        IconButton(onClick = onDeleteClick) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = stringResource(R.string.cd_supprimer_film)
            )
        }
    }
)
```
```kotlin
if (uiState.film == null) {
    Text(
        text = stringResource(R.string.txt_film_introuvable),
        color = MaterialTheme.colorScheme.error
    )
}
```
*Source : structure = DemoFilms `MediaDetailsScreen.kt` ; l'icône Delete avec `contentDescription = stringResource(...)` = diapos 13 (« une icône qui agit : on décrit l'ACTION ») ; clés = (ajout : liaison selon le style du prof).*

> Remarque RTL : `Icons.AutoMirrored.Filled.ArrowBack` (déjà dans DemoFilms) est une icône « auto-miroir » qui s'inverse en RTL — cohérent avec la diapo « laisser les composants s'adapter ». *(ajout : explication du nom AutoMirrored, non détaillée dans la diapo)*

**`CreateFilmScreen.kt`** :
```kotlin
TopAppBar(
    title = { Text(stringResource(R.string.txt_nouveau_film)) },
    navigationIcon = {
        IconButton(onClick = onBackClick) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.cd_retour)
            )
        }
    }
)
```
```kotlin
OutlinedTextField(
    value = uiState.titre,
    onValueChange = onTitreChange,
    label = { Text(stringResource(R.string.txt_titre)) },
    isError = uiState.erreurTitre != null,
    supportingText = {
        uiState.erreurTitre?.let {
            Text(it)
        }
    },
    modifier = Modifier.fillMaxWidth()
)
// idem : label = { Text(stringResource(R.string.txt_annee_label)) }
// idem : label = { Text(stringResource(R.string.txt_note_label)) }

Button(
    onClick = onSaveClick,
    enabled = !uiState.isSaving,
    modifier = Modifier.align(Alignment.End)
) {
    Text(stringResource(R.string.txt_creer))
}

uiState.erreur?.let {
    Text(
        text = stringResource(R.string.txt_erreur, it),
        color = MaterialTheme.colorScheme.error
    )
}
```
*Source : structure = DemoFilms `CreateFilmScreen.kt` ; `stringResource` = diapos 13 ; clés = (ajout : liaison selon le style du prof).*

**`DemoFilmsApp.kt`** (barre du bas) :
```kotlin
icon = { Icon(Icons.Default.Movie, contentDescription = stringResource(R.string.txt_films)) },
label = { Text(stringResource(R.string.txt_films)) }
// ...
icon = { Icon(Icons.Default.Info, contentDescription = stringResource(R.string.txt_a_propos)) },
label = { Text(stringResource(R.string.txt_a_propos)) }
```
*Source : structure = DemoFilms `DemoFilmsApp.kt` ; `stringResource` = diapos 13.*

#### A5. Messages d'erreur du ViewModel (`CreateFilmViewModel`)

Les diapos donnent **deux positions** : (1) **accepté** : injecter la classe `Application` et utiliser `applicationContext.getString(...)` ; (2) **le plus propre** : gérer les textes affichés **dans les Composables**. La diapo ne montre pas le code complet de l'une ou l'autre dans un ViewModel ; voici les deux variantes reliées au style du prof.

**Variante 1 — acceptée (diapo) : injecter l'Application**

```kotlin
class CreateFilmViewModel(
    private val repository: IFilmRepository = FakeFilmRepository(),
    private val app: DemoFilmsApplication // (ajout : liaison selon le style du prof)
) : ViewModel() {
    // ...
    fun creerFilm(onSuccess: () -> Unit) {
        val state = _uiState.value
        var formulaireValide = true

        if (state.titre.isBlank()) {
            _uiState.update {
                it.copy(erreurTitre = app.applicationContext.getString(R.string.err_titre_obligatoire))
            }
            formulaireValide = false
        }
        // idem pour err_annee_obligatoire, err_note_obligatoire,
        // err_annee_nombre, err_note_nombre
        // ...
    }
}
```
```kotlin
// DemoFilmsApp.kt — DemoFilmsNavHost : `app` existe déjà (val app = context.applicationContext as DemoFilmsApplication)
composable<CreateFilmRoute> {
    CreateFilmScreen(
        viewModel = viewModel(
            factory = viewModelFactory {
                initializer { CreateFilmViewModel(repository, app) } // (ajout : liaison selon le style du prof)
            }),
        onBackClick = { navController.popBackStack() },
        onFilmCreated = {
            navController.popBackStack()
        }
    )
}
```
*Source : `applicationContext.getString(R.string...)` = diapos 13 ; passage de `app` au constructeur via `viewModelFactory`/`initializer` = guide de style §5 + (ajout : liaison selon le style du prof).*

Rien à changer dans `CreateFilmScreen` : `erreurTitre` reste un `String?` déjà traduit.
Limite : le texte est figé dans l'état au moment de la validation ; si la langue change ensuite, le message reste dans l'ancienne langue jusqu'à la prochaine validation. C'est pourquoi la diapo dit que ce n'est **pas** la façon la plus propre.

**Variante 2 — la plus propre (principe de la diapo : textes gérés dans les Composables)**

Le ViewModel ne stocke plus de texte, seulement **l'identifiant de la ressource** ; le Composable fait le `stringResource`.

```kotlin
// CreateFilmUiState.kt
data class CreateFilmUiState(
    val titre: String = "",
    val annee: String = "",
    val note: String = "",
    val erreurTitre: Int? = null,   // (ajout : liaison selon le style du prof) id de ressource R.string.xxx
    val erreurAnnee: Int? = null,
    val erreurNote: Int? = null,
    val isSaving: Boolean = false,
    val erreur: String? = null      // e.message : non traduisible, reste un String
)
```
```kotlin
// CreateFilmViewModel.kt
if (state.titre.isBlank()) {
    _uiState.update { it.copy(erreurTitre = R.string.err_titre_obligatoire) } // (ajout : liaison selon le style du prof)
    formulaireValide = false
}
```
```kotlin
// CreateFilmScreen.kt
supportingText = {
    uiState.erreurTitre?.let {
        Text(stringResource(it)) // (ajout : liaison selon le style du prof)
    }
},
```
*Source : principe = diapos 13 (« la façon la plus propre est de gérer l'ensemble des textes affichés à l'écran directement dans les Composables ») ; code = (ajout : liaison selon le style du prof) — la diapo ne montre pas cette implémentation.*

Avantage : le texte est relu à chaque recomposition → suit un changement de langue ; le ViewModel n'a pas besoin de l'`Application`.

#### A6. (Si demandé) Nombres et dates selon la locale

Dans DemoFilms, la note (`Double`) est passée à `%1$s` → affichée « 8.8 » même en français. Application de la diapo `NumberFormat` :

```kotlin
// MediaCard.kt
val configuration = LocalConfiguration.current
val locale = ConfigurationCompat.getLocales(configuration)[0] ?: java.util.Locale.getDefault()
val noteFormatee = NumberFormat.getNumberInstance(locale).format(note)

Text(
    stringResource(R.string.txt_note, noteFormatee),   // « Note : 8,8 » (fr) · « Rating: 8.8 » (en)
    modifier = Modifier.padding(start = 4.dp)
)
```
*Source : `LocalConfiguration` / `ConfigurationCompat` / `NumberFormat.getNumberInstance(locale)` = diapos 13 ; insertion dans `MediaCard` = (ajout : liaison selon le style du prof).*

Pour une date stockée en `Long` (ex. champ ajouté à `Film`) : reprendre tel quel le bloc `DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(locale)` + `Instant.ofEpochMilli(...).atZone(ZoneId.systemDefault()).format(formateur)` de la section 1.8.

#### A7. (Si demandé) Langue par application / RTL / pseudo-locales

```kotlin
// app/build.gradle.kts
android {
    androidResources {
        generateLocaleConfig = true
    }
    buildTypes {
        debug {
            isPseudoLocalesEnabled = true
        }
    }
}
```
```properties
# app/src/main/res/resources.properties
unqualifiedResLocale=fr-CA
```
*Source : diapos 13 (« Langue de l'application », « Langues complexes »). Fusion des deux blocs dans le même `android { }` = (ajout : liaison selon le style du prof).*

> `unqualifiedResLocale` indique la langue de `values/` (sans suffixe). DemoFilms a son `values/` en français → `fr-CA` (exemple exact de la diapo).

`android:supportsRtl="true"` : déjà dans `AndroidManifest.xml` de DemoFilms.

#### A8. Tester

- Changer la langue de l'émulateur (Paramètres → Système → Langues) en English → tous les textes doivent changer ; aucun texte français ne doit rester.
- Android 13+ : Paramètres → Applications → DemoFilms → Langue (apparaît grâce à `generateLocaleConfig`).
- Pseudo-locales (en debug) pour simuler textes longs / RTL.
*(ajout : chemin de menus de l'émulateur, non détaillé dans les diapos)*

---

### Recette B — Rendre l'écran accessible

#### B1. Toute icône qui agit a une `contentDescription` traduite (décrire l'ACTION)

Fait à l'étape A4 : `cd_ajouter_film`, `cd_menu`, `cd_retour`, `cd_supprimer_film`, items de la barre du bas. Vérifier qu'**aucune** `Icon` dans un `IconButton` / `FloatingActionButton` n'a `contentDescription = null` (sinon TalkBack dit seulement « bouton »).

#### B2. Images décoratives → `contentDescription = null`

Dans `MediaCard`, l'affiche est une icône générique identique pour tous les films (`img_baseline_local_movies_100`) : elle n'apporte aucune information → décorative.

```kotlin
Image(
    painter = painterResource(id = R.drawable.img_baseline_local_movies_100),
    contentDescription = null // image purement décorative : on ne la décrit pas
)
```
*Source : règle et forme = diapos 13 (`Image(painter = painterResource(R.drawable.fond), contentDescription = null)`) ; application à MediaCard = (ajout : liaison selon le style du prof). Si l'énoncé considère l'affiche comme informative, garder `stringResource(R.string.cd_affiche_du_film)`.*

#### B3. Regrouper les éléments liés avec `semantics(mergeDescendants = true)`

Dans `MediaCard`, l'étoile + le texte de la note sont lus séparément (« Évaluation (étoile) » puis « Note : 8.8 »). On regroupe le `Row` en une seule unité et on retire la description de l'étoile (déjà portée par le texte) :

```kotlin
Row(
    modifier = Modifier.semantics(mergeDescendants = true) { } // (ajout : liaison selon le style du prof)
) {
    Icon(
        imageVector = Icons.Filled.Star,
        contentDescription = null, // Déjà regroupé et décrit par le parent
        tint = Color(0xFFBD8328),
        modifier = Modifier
            .size(15.dp)
            .align(Alignment.CenterVertically)
    )
    Text(
        stringResource(R.string.txt_note, note),
        modifier = Modifier.padding(start = 4.dp)
    )
}
```
*Source : `semantics(mergeDescendants = true)` + `contentDescription = null` pour un enfant regroupé = diapos 13 ; structure du `Row` = DemoFilms `MediaCard.kt`. Imports : `androidx.compose.ui.semantics.semantics` (et `stateDescription` si utilisé). (ajout : liaison selon le style du prof)*

Avec un **état** (modèle exact de la diapo, ex. si l'examen ajoute un booléen `estVu` à `Film`) :

```kotlin
val etatLisible = stringResource(if (estVu) R.string.film_etat_vu else R.string.film_etat_a_voir)

Row(
    modifier = modifier
        .fillMaxWidth()
        .clickable(onClick = onToggleVu)
        .semantics(mergeDescendants = true) {
            stateDescription = etatLisible
        }
        .padding(16.dp),
    verticalAlignment = Alignment.CenterVertically
) {
    Icon(
        imageVector = if (estVu) Icons.Default.CheckCircle else Icons.Default.Schedule,
        contentDescription = null // Déjà regroupé et décrit via stateDescription sur le parent
    )
    // ...
}
```
```xml
<!-- values/strings.xml --> <!-- (ajout : liaison selon le style du prof) -->
<string name="film_etat_vu">Vu</string>
<string name="film_etat_a_voir">À voir</string>
<!-- values-en/strings.xml -->
<string name="film_etat_vu">Watched</string>
<string name="film_etat_a_voir">To watch</string>
```
*Source : code Kotlin = diapos 13 (« TalkBack et la sémantique », 2/2) ; textes des clés = (ajout : liaison selon le style du prof).*

#### B4. Cibles tactiles ≥ 48 dp

- `Button`, `IconButton`, `FloatingActionButton`, `TextButton`, `NavigationBarItem` (Material) : déjà conformes.
- Composant **maison cliquable** (ex. un `Row` / `Icon` avec `.clickable`) : ajouter

```kotlin
Modifier
    .minimumInteractiveComponentSize()
    .clickable(onClick = onToggleVu) // (ajout : liaison selon le style du prof)
```
*Source : `Modifier.minimumInteractiveComponentSize()` = diapos 13 ; chaînage = (ajout : liaison selon le style du prof).*

Dans DemoFilms, l'étoile de 15 dp n'est **pas** cliquable → pas de problème.

#### B5. Contraste et couleur

- Pas de gris pâle sur blanc ; utiliser les couleurs du thème (`MaterialTheme.colorScheme...`) comme DemoFilms.
- Ne jamais transmettre une information **uniquement** par la couleur : DemoFilms affiche les erreurs en rouge (`MaterialTheme.colorScheme.error`) **avec** un texte (« Erreur : … », `supportingText`) → conforme. `OutlinedTextField(isError = ...)` + `supportingText` = couleur **et** texte.

#### B6. Taille de police

- Texte en **sp** (DemoFilms utilise `MaterialTheme.typography...` → sp).
- Pas de `height(...)` fixe sur un conteneur de texte (sinon coupé à 200 %). Les `Card` / `Column` de DemoFilms n'ont pas de hauteur fixe → conforme.
- RTL : `padding(start = ...)`/`end`, jamais de largeur fixe.

#### B7. Tester

- Activer **TalkBack**, fermer les yeux, essayer d'ajouter un film (FAB → formulaire → Créer) puis de supprimer un film.
- Lancer **Accessibility Scanner** sur chaque écran.

---

### Checklist finale

**Internationalisation**
- [ ] Aucun `Text("...")`, `contentDescription = "..."`, `label`/`title` codé en dur dans `ui/`.
- [ ] Toutes les clés présentes dans `values/strings.xml` (repli) **et** traduites dans `values-en/strings.xml` (aucune en rouge dans l'éditeur de traductions).
- [ ] Mêmes clés dans chaque fichier ; apostrophes échappées (`\'`).
- [ ] Phrases avec valeurs → paramètres `%1$d` / `%1$s` + `stringResource(R.string.x, valeur)` (pas de concaténation).
- [ ] Quantités → `<plurals>` + `pluralStringResource(R.plurals.x, n, n)`.
- [ ] Messages d'erreur du ViewModel : soit `app.applicationContext.getString(...)` (accepté), soit id de ressource + `stringResource` dans le Composable (plus propre).
- [ ] Nombres / % / devises via `NumberFormat...(locale)` ; dates via `Instant`/`ZoneId`/`DateTimeFormatter` ; dates stockées en UTC (`Long`).
- [ ] (Si demandé) `generateLocaleConfig = true` + `res/resources.properties` ; `android:supportsRtl="true"` ; `start`/`end`.

**Accessibilité**
- [ ] Chaque icône qui agit : `contentDescription = stringResource(...)` décrivant l'action.
- [ ] Images décoratives : `contentDescription = null`.
- [ ] Groupes logiques : `Modifier.semantics(mergeDescendants = true) { stateDescription = ... }` et enfants à `null`.
- [ ] Composants cliquables maison : `Modifier.minimumInteractiveComponentSize()` (≥ 48 dp).
- [ ] Contraste suffisant ; information jamais portée par la couleur seule.
- [ ] Texte en sp ; pas de hauteur fixe sur les conteneurs de texte.
- [ ] Test TalkBack + Accessibility Scanner.

---

### Erreurs courantes

| Erreur | Conséquence | Correction |
|---|---|---|
| Dossier `values-fr-CA` | Qualificatif invalide (non reconnu) | `values-fr-rCA` |
| Clé présente dans `values-en` mais absente de `values/` | Plantage si la langue n'a pas de dossier | Toujours remplir `values/` (repli) |
| Clés différentes entre langues | Traduction non utilisée / erreur `R.string` | Mêmes clés partout |
| `"Année : " + annee` dans le code | Ordre/ponctuation figés | `<string ...>Année : %1$d</string>` + `stringResource(..., annee)` |
| `%d` dans une chaîne alors qu'on passe un `String` (ou l'inverse) | Exception de format à l'exécution | `%1$d` pour Int, `%1$s` pour String (ex. nombre déjà formaté) |
| `pluralStringResource(R.plurals.x, n)` sans 2e `n` | `%d` non rempli | `pluralStringResource(R.plurals.x, n, n)` |
| `stringResource` appelé dans `semantics { }` ou dans le ViewModel | Erreur de compilation (pas un contexte @Composable) | Calculer `val etat = stringResource(...)` avant ; dans le VM : `applicationContext.getString` |
| Traduction IA non relue (« Procès gratuit! ») | Texte absurde pour l'usager | Relire et adapter au contexte |
| Date stockée en heure locale | Mauvaises heures pour d'autres fuseaux, correction coûteuse | Stocker en UTC (`Long`), convertir à l'affichage |
| Croire que `Currency.getInstance("CAD")` convertit | Montant faux | Formatage seulement ; conversion par le code |
| `getPercentInstance().format(75)` | « 7 500 % » | Passer 0.75 |
| Durée en ms passée à `DateUtils.formatElapsedTime` | Durée ×1000 | Diviser par 1000 |
| Oublier le paramètre langue d'une API | Données toujours dans une seule langue | Passer la langue courante à l'API |
| Icône d'action sans `contentDescription` | TalkBack lit « bouton » | `contentDescription = stringResource(R.string.cd_...)` |
| `contentDescription = "Supprimer"` codé en dur | Pas traduit pour TalkBack anglais | `stringResource` aussi pour les descriptions |
| Description sur une image décorative | Bruit inutile pour TalkBack | `null` |
| Information seulement en rouge | Invisible pour un daltonien | Ajouter texte/icône |
| Texte en dp ou conteneur à hauteur fixe | Ne suit pas la police / texte coupé à 200 % | sp + hauteurs adaptatives |
| Penser « gauche/droite » + largeurs fixes | Mise en page cassée en RTL | `start`/`end`, laisser s'adapter |
