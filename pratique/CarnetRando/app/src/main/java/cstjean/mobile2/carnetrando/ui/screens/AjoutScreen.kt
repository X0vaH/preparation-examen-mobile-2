package cstjean.mobile2.carnetrando.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cstjean.mobile2.carnetrando.R
import cstjean.mobile2.carnetrando.viewmodel.AjoutViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AjoutScreen(viewModel: AjoutViewModel, onTermine: () -> Unit) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // TODO 7.8 (fiche 11) : demander les permissions de localisation, puis viewModel.obtenirPosition()
    // Indice : ActivityResultContracts.RequestMultiplePermissions(), resultats.values.any { it }
    // Écris ton code ici ↓
    val demanderPosition: () -> Unit = { }

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.titre_ajout)) }) }
    ) { innerPadding ->
        Column(
            modifier = Modifier.padding(innerPadding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // TODO 1.4 (fiche 02) : deux OutlinedTextField (nom et distance) avec affichage des erreurs
            // Indice : value, onValueChange = viewModel::modifierNom, isError, supportingText
            // Indice : clavier numérique : KeyboardOptions(keyboardType = KeyboardType.Decimal)
            // Écris ton code ici ↓


            OutlinedButton(onClick = demanderPosition, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.position))
            }
            if (uiState.latitude != null) {
                Text("${uiState.latitude}, ${uiState.longitude}")
            }

            // TODO 1.5 (fiche 02) : bouton Enregistrer, désactivé pendant la sauvegarde
            // Indice : viewModel.creerRando(onSuccess = onTermine), enabled = !uiState.isSaving
            // Écris ton code ici ↓

        }
    }
}
