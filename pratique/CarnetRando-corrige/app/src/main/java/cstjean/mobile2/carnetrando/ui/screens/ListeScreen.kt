package cstjean.mobile2.carnetrando.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cstjean.mobile2.carnetrando.R
import cstjean.mobile2.carnetrando.sensors.DetecteurSecousse
import cstjean.mobile2.carnetrando.ui.components.RandoCard
import cstjean.mobile2.carnetrando.viewmodel.RandosUiState
import cstjean.mobile2.carnetrando.viewmodel.RandosViewModel
import cstjean.mobile2.carnetrando.viewmodel.Tri
import cstjean.mobile2.carnetrando.workers.planifierRappel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListeScreen(
    viewModel: RandosViewModel,
    onAjouterClick: () -> Unit,
    onRandoClick: (Int) -> Unit
) {
    // TODO 2.8 (fiche 04) : observer l'état du ViewModel
    // Indice : val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var menuOuvert by remember { mutableStateOf(false) }

    // TODO 6.5 (fiche 09) : lanceur qui demande la permission, puis planifie le rappel
    // Indice : rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { accordee -> ... }
    val demandePermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { accordee ->
        if (accordee) planifierRappel(context)
    }
    val demanderRappel = {
        if (Build.VERSION.SDK_INT >= 33) {
            demandePermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            planifierRappel(context)
        }
    }

    // TODO 7.7 (fiche 11) : secouer le téléphone ouvre une randonnée au hasard
    // Indice : DisposableEffect : créer DetecteurSecousse, demarrer(), puis onDispose { arreter() }
    // Indice : uiState.randos.randomOrNull()
    val randos by rememberUpdatedState(uiState.randos)
    DisposableEffect(Unit) {
        val detecteur = DetecteurSecousse(context) {
            randos.randomOrNull()?.let { onRandoClick(it.id) }
        }
        detecteur.demarrer()
        onDispose { detecteur.arreter() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.titre_liste)) },
                actions = {
                    // TODO 3.4 (fiche 05) : un menu déroulant : trier par nom, par distance, rappel
                    // Indice : IconButton(Icons.Default.MoreVert) + DropdownMenu + DropdownMenuItem
                    // Indice : viewModel.trierPar(Tri.NOM), demanderRappel()
                    IconButton(onClick = { menuOuvert = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.menu))
                    }
                    DropdownMenu(expanded = menuOuvert, onDismissRequest = { menuOuvert = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.trier_nom)) },
                            onClick = { viewModel.trierPar(Tri.NOM); menuOuvert = false }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.trier_distance)) },
                            onClick = { viewModel.trierPar(Tri.DISTANCE); menuOuvert = false }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.rappel)) },
                            onClick = { demanderRappel(); menuOuvert = false }
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            // TODO 1.2 (fiche 02) : bouton flottant "+" qui appelle onAjouterClick
            // TODO 9.2 (fiche 13) : lui donner un contentDescription (TalkBack)
            FloatingActionButton(onClick = onAjouterClick) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.ajouter))
            }
        }
    ) { innerPadding ->
        ListeContent(uiState, Modifier.padding(innerPadding), onRandoClick)
    }
}

@Composable
private fun ListeContent(
    uiState: RandosUiState,
    modifier: Modifier = Modifier,
    onRandoClick: (Int) -> Unit
) {
    // TODO 1.3 (fiche 02) : gérer chargement, erreur, liste vide, sinon afficher la liste
    // Indice : when { ... } ; LazyColumn { items(uiState.randos, key = { it.id }) { RandoCard(...) } }
    when {
        uiState.isLoading -> Box(modifier.fillMaxSize(), Alignment.Center) {
            CircularProgressIndicator()
        }

        uiState.erreur != null -> Box(modifier.fillMaxSize(), Alignment.Center) {
            Text(stringResource(R.string.erreur, uiState.erreur))
        }

        uiState.randos.isEmpty() -> Box(modifier.fillMaxSize(), Alignment.Center) {
            Text(stringResource(R.string.liste_vide))
        }

        else -> LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(uiState.randos, key = { it.id }) { rando ->
                RandoCard(rando, onClick = { onRandoClick(rando.id) })
            }
        }
    }
}
