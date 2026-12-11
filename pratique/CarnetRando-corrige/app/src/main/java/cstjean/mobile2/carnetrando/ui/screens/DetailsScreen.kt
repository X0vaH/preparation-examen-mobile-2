package cstjean.mobile2.carnetrando.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cstjean.mobile2.carnetrando.R
import cstjean.mobile2.carnetrando.data.Randonnee
import cstjean.mobile2.carnetrando.viewmodel.DetailsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailsScreen(viewModel: DetailsViewModel, onRetour: () -> Unit) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var dialogueOuvert by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.titre_details)) },
                navigationIcon = {
                    IconButton(onClick = onRetour) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.retour)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier.padding(innerPadding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (uiState.isLoading) CircularProgressIndicator()
            uiState.erreur?.let { Text(stringResource(R.string.erreur, it)) }

            uiState.rando?.let { rando ->
                // TODO 1.6 (fiche 02) : afficher le nom (gros), la distance et la météo si elle existe
                // TODO 9.3 (fiche 13) : indiquer à TalkBack que le nom est un titre
                // Indice : Modifier.semantics { heading() }
                Text(
                    rando.nom,
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.semantics { heading() }
                )
                Text(stringResource(R.string.distance_km, rando.distanceKm.toString()))
                uiState.meteo?.let { Text(it) }

                Button(onClick = { partager(context, rando) }) {
                    Text(stringResource(R.string.partager))
                }
                OutlinedButton(onClick = { dialogueOuvert = true }) {
                    Text(stringResource(R.string.supprimer))
                }
            }
        }
    }

    // TODO 3.5 (fiche 05) : si dialogueOuvert, afficher un AlertDialog de confirmation
    // Indice : onDismissRequest, confirmButton, dismissButton
    // Indice : viewModel.supprimerRando(onSuccess = onRetour)
    if (dialogueOuvert) {
        AlertDialog(
            onDismissRequest = { dialogueOuvert = false },
            title = { Text(stringResource(R.string.confirmer_suppression)) },
            confirmButton = {
                TextButton(onClick = {
                    dialogueOuvert = false
                    viewModel.supprimerRando(onSuccess = onRetour)
                }) { Text(stringResource(R.string.supprimer)) }
            },
            dismissButton = {
                TextButton(onClick = { dialogueOuvert = false }) {
                    Text(stringResource(R.string.annuler))
                }
            }
        )
    }
}

private fun partager(context: Context, rando: Randonnee) {
    // TODO 8.1 (fiche 12) : intent implicite qui partage le nom, la distance et le deep link
    // Indice : Intent(Intent.ACTION_SEND), type "text/plain", Intent.EXTRA_TEXT, Intent.createChooser
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(
            Intent.EXTRA_TEXT,
            "${rando.nom} (${rando.distanceKm} km) carnetrando://rando/${rando.id}"
        )
    }
    context.startActivity(Intent.createChooser(intent, null))
}
