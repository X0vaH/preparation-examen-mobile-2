package com.example.advancedmod

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.credentials.CreatePasswordRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetPasswordOption
import androidx.credentials.PasswordCredential
import androidx.fragment.app.FragmentActivity
import coil.compose.AsyncImage
import com.example.advancedmod.security.SecureTokenManager
import kotlinx.coroutines.launch
import java.io.File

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DemoDashboardScreen(
    activity: FragmentActivity,
    incomingDeepLink: Uri?,
    onClearDeepLink: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    // États de démonstration
    var logMessage by remember { mutableStateOf("Prêt pour les démonstrations en classe.") }
    var capturedImageUri by remember { mutableStateOf<Uri?>(null) }
    var tempPhotoUri by remember { mutableStateOf<Uri?>(null) }

    // --- 1. STOCKAGE SÉCURISÉ (DataStore + Tink + Keystore) ---
    val tokenManager = remember { SecureTokenManager(context) }
    val savedToken by tokenManager.tokenFlow.collectAsState(initial = "Chargement...")

    // --- 2. LAUNCHERS POUR INTENTS & SYSTÈME ---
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

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Démo Mobile Avancé") })
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Zone de statut / Console en direct
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Journal de démonstration :", fontWeight = FontWeight.Bold)
                    Text(logMessage)
                }
            }

            // SECTION 1 : DEEP LINKS & APP LINKS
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

            // SECTION 2 : INTENTS IMPLICITES & SYSTÈME
            DemoSectionCard(title = "2. Intents Implicites, Caméra, Fichiers") {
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
            }

            // SECTION 3 : STOCKAGE SÉCURISÉ (DataStore + Tink)
            DemoSectionCard(title = "3. Stockage Sécurisé (DataStore + Tink)") {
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
            }

            // SECTION 4 : BIOMÉTRIE & CREDENTIAL MANAGER
            DemoSectionCard(title = "4. Biométrie & Credential Manager") {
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

                Button(
                    onClick = {
                        scope.launch {
                            try {
                                val credentialManager = CredentialManager.create(context)
                                val request = CreatePasswordRequest("etudiant@cegep.qc.ca", "MotDePasseSuperSecurise123!")
                                credentialManager.createCredential(activity, request)
                                logMessage = "Identifiant enregistré dans Credential Manager !"
                            } catch (e: Exception) {
                                logMessage = "Credential Manager : ${e.localizedMessage}"
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Sauvegarder Mot de Passe (Credential Manager)")
                }
            }
        }
    }
}

@Composable
fun DemoSectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            HorizontalDivider()
            content()
        }
    }
}
