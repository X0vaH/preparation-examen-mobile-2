# Projet de Démonstration Complet (Jetpack Compose) - Développement Mobile Avancé

Ce projet est conçu pour être exécuté directement en classe sur un émulateur ou un téléphone physique. Il regroupe toutes les démonstrations derrière une interface interactive avec des boutons dédiés.

## Fonctionnalités interactives incluses :
1. **Biométrie (`BiometricPrompt`)** : Bouton déclenchant la boîte de dialogue biométrique avec retour visuel du statut.
2. **Stockage Sécurisé (DataStore + Tink / Keystore)** : Simulation d'authentification `dummyjson`, sauvegarde chiffrée d'un jeton JWT, lecture au démarrage et effacement.
3. **Credential Manager** : Bouton pour enregistrer/récupérer un mot de passe ou Passkey via l'API moderne Android.
4. **Intents Implicites & Systèmes** :
   - Prendre une photo avec la caméra (`TakePicture` + `FileProvider`) et afficher l'aperçu.
   - Sélectionner un contact (`PickContact`) et afficher son nom/numéro.
   - Partager du texte (`ACTION_SEND`).
   - Ouvrir un fichier PDF/Image (`OpenDocument`).
   - Ouvrir une application externe (ex. Google Maps / Navigateur).
5. **Deep Links & Android App Links** :
   - Affichage en direct de l'URL reçue et des paramètres extraits (`id`, `promo`, etc.).
   - Bouton pour simuler un clic sur un lien profond interne (`https://www.example.com/profile?id=42`).
   - Instructions ADB pour tester depuis le terminal en classe :
     `adb shell am start -W -a android.intent.action.VIEW -d "https://www.example.com/profile?id=99" com.example.advancedmod`
