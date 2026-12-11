# Projet de pratique : CarnetRando

Une app pour noter tes randonnées, qui couvre les concepts du cours.

- `CarnetRando/` : **ta version à compléter**. Elle compile dès le départ.
- `CarnetRando-corrige/` : la solution. Ouvre-la seulement après avoir essayé.

## Comment pratiquer

1. Dans Android Studio : **File > Open**, choisis le dossier `CarnetRando`.
2. Ouvre la fenêtre **TODO** (View > Tool Windows > TODO) pour voir tous les trous.
3. Fais-les dans l'ordre des numéros (1.1, 1.2, …), pas fichier par fichier.
4. Sous chaque `TODO`, lis les `Indice`, puis écris ton code à `Écris ton code ici ↓`.
   Quand du code temporaire suit cette ligne, **remplace-le** par le tien.
5. Lance l'app après chaque étape.

Certaines étapes ne se voient qu'une fois les suivantes faites : la liste reste vide
tant que les étapes 1 et 2 ne sont pas terminées, et les clics ne mènent nulle part avant l'étape 3.
À l'étape 4, termine les six TODO avant de relancer.

## Tester sur l'émulateur

- **GPS** : menu `...` de l'émulateur > Location, choisis un point puis « Set location ».
- **Secousse** : menu `...` > Virtual sensors, déplace le téléphone rapidement.
- **Notification** : menu de l'app > « Me le rappeler dans 10 s ».
- **Anglais** : change la langue du téléphone dans les réglages.
- **Deep link** (une fois l'étape 8 faite) :

```
adb shell am start -a android.intent.action.VIEW -d "carnetrando://rando/1"
```

## Pas couvert

Authentification (fiche 10) et débogage / distribution (fiche 14).

## Liste des TODO

| # | À faire | Fichier | Fiche |
|---|---|---|---|
| 1.1 | une Card cliquable avec le nom et la distance | `RandoCard.kt` | 02 |
| 1.2 | bouton flottant "+" qui appelle onAjouterClick | `ListeScreen.kt` | 02 |
| 1.3 | gérer chargement, erreur, liste vide, sinon afficher la liste | `ListeScreen.kt` | 02 |
| 1.4 | deux OutlinedTextField (nom et distance) avec affichage des erreurs | `AjoutScreen.kt` | 02 |
| 1.5 | bouton Enregistrer, désactivé pendant la sauvegarde | `AjoutScreen.kt` | 02 |
| 1.6 | afficher le nom (gros), la distance et la météo si elle existe | `DetailsScreen.kt` | 02 |
| 2.1 | exposer uiState à partir de la liste du repository et du tri | `RandosViewModel.kt` | 04 |
| 2.2 | changer le tri | `RandosViewModel.kt` | 04 |
| 2.3 | mettre à jour le nom et effacer son erreur | `AjoutViewModel.kt` | 04 |
| 2.4 | même chose pour la distance | `AjoutViewModel.kt` | 04 |
| 2.5 | valider le formulaire, enregistrer, puis appeler onSuccess() | `AjoutViewModel.kt` | 04 |
| 2.6 | charger la randonnée avec isLoading et try/catch | `DetailsViewModel.kt` | 03 |
| 2.7 | supprimer la randonnée puis appeler onSuccess() | `DetailsViewModel.kt` | 04 |
| 2.8 | observer l'état du ViewModel | `ListeScreen.kt` | 04 |
| 3.1 | naviguer vers l'ajout et vers les détails | `CarnetRandoApp.kt` | 05 |
| 3.2 | ajouter la destination AjoutRoute | `CarnetRandoApp.kt` | 05 |
| 3.3 | ajouter la destination DetailsRoute et lire son paramètre | `CarnetRandoApp.kt` | 05 |
| 3.4 | un menu déroulant : trier par nom, par distance, rappel | `ListeScreen.kt` | 05 |
| 3.5 | si dialogueOuvert, afficher un AlertDialog de confirmation | `DetailsScreen.kt` | 05 |
| 4.1 | faire de cette classe une entité Room, table "randonnees" | `RandoEntity.kt` | 06 |
| 4.2 | annoter le DAO et chacune de ses méthodes | `RandoDao.kt` | 06 |
| 4.3 | créer la base de données (version 2) avec un singleton getInstance | `RandoDatabase.kt` | 06 |
| 4.4 | implémenter les 4 méthodes avec le DAO | `RoomRandoRepository.kt` | 06 |
| 4.5 | remplacer le faux repository par celui qui utilise Room | `CarnetRandoApplication.kt` | 06 |
| 4.6 | écrire la migration 1 -> 2 qui ajoute latitude et longitude | `RandoDatabase.kt` | 07 |
| 5.1 | permission pour accéder à Internet | `AndroidManifest.xml` | 07 |
| 5.2 | classes qui représentent la réponse JSON | `Meteo.kt` | 07 |
| 5.3 | déclarer la requête GET "v1/forecast" | `Meteo.kt` | 07 |
| 5.4 | construire Retrofit et appeler l'API | `Meteo.kt` | 07 |
| 5.5 | si la rando a une position, charger aussi la météo | `DetailsViewModel.kt` | 07 |
| 6.1 | permission pour afficher des notifications (Android 13+) | `AndroidManifest.xml` | 09 |
| 6.2 | créer le canal de notification | `RappelWorker.kt` | 10 |
| 6.3 | afficher la notification, seulement si la permission est accordée | `RappelWorker.kt` | 10 |
| 6.4 | planifier RappelWorker dans 10 secondes avec WorkManager | `RappelWorker.kt` | 09 |
| 6.5 | lanceur qui demande la permission, puis planifie le rappel | `ListeScreen.kt` | 09 |
| 7.1 | les deux permissions de localisation (approximative et précise) | `AndroidManifest.xml` | 11 |
| 7.2 | obtenir la position actuelle avec le FusedLocationProviderClient | `Localisation.kt` | 11 |
| 7.3 | écouter l'accéléromètre | `DetecteurSecousse.kt` | 11 |
| 7.4 | arrêter d'écouter (sinon la batterie se vide) | `DetecteurSecousse.kt` | 11 |
| 7.5 | détecter une secousse | `DetecteurSecousse.kt` | 11 |
| 7.6 | demander la position et la mettre dans l'état | `AjoutViewModel.kt` | 11 |
| 7.7 | secouer le téléphone ouvre une randonnée au hasard | `ListeScreen.kt` | 11 |
| 7.8 | demander les permissions de localisation, puis viewModel.obtenirPosition() | `AjoutScreen.kt` | 11 |
| 8.1 | intent implicite qui partage le nom, la distance et le deep link | `DetailsScreen.kt` | 12 |
| 8.2 | intent-filter pour le deep link carnetrando://rando/{id} | `AndroidManifest.xml` | 12 |
| 8.3 | y brancher le deep link carnetrando://rando/{id} | `CarnetRandoApp.kt` | 12 |
| 9.1 | traduire en anglais toutes les chaînes de values/strings.xml | `strings.xml` | 13 |
| 9.2 | lui donner un contentDescription (TalkBack) | `ListeScreen.kt` | 13 |
| 9.3 | indiquer à TalkBack que le nom est un titre | `DetailsScreen.kt` | 13 |
