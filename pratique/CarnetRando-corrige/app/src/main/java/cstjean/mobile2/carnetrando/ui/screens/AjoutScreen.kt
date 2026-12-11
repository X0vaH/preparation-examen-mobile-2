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
    val demandePosition = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { resultats ->
        if (resultats.values.any { it }) viewModel.obtenirPosition()
    }
    val demanderPosition: () -> Unit = {
        demandePosition.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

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
            OutlinedTextField(
                value = uiState.nom,
                onValueChange = viewModel::modifierNom,
                label = { Text(stringResource(R.string.champ_nom)) },
                isError = uiState.erreurNom != null,
                supportingText = { uiState.erreurNom?.let { Text(it) } },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = uiState.distance,
                onValueChange = viewModel::modifierDistance,
                label = { Text(stringResource(R.string.champ_distance)) },
                isError = uiState.erreurDistance != null,
                supportingText = { uiState.erreurDistance?.let { Text(it) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedButton(onClick = demanderPosition, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.position))
            }
            if (uiState.latitude != null) {
                Text("${uiState.latitude}, ${uiState.longitude}")
            }

            // TODO 1.5 (fiche 02) : bouton Enregistrer, désactivé pendant la sauvegarde
            // Indice : viewModel.creerRando(onSuccess = onTermine), enabled = !uiState.isSaving
            Button(
                onClick = { viewModel.creerRando(onSuccess = onTermine) },
                enabled = !uiState.isSaving,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.enregistrer))
            }
        }
    }
}
