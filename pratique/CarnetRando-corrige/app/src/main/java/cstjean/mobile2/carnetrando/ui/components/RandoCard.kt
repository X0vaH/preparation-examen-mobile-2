package cstjean.mobile2.carnetrando.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import cstjean.mobile2.carnetrando.R
import cstjean.mobile2.carnetrando.data.Randonnee
import cstjean.mobile2.carnetrando.data.randonneesExemple

@Composable
fun RandoCard(rando: Randonnee, modifier: Modifier = Modifier, onClick: () -> Unit = { }) {
    // TODO 1.1 (fiche 02) : une Card cliquable avec le nom et la distance
    // Indice : Card > Column(padding 16.dp) > deux Text
    // Indice : stringResource(R.string.distance_km, rando.distanceKm.toString())
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(rando.nom, style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.distance_km, rando.distanceKm.toString()))
        }
    }
}

@Preview
@Composable
private fun RandoCardPreview() {
    RandoCard(randonneesExemple.first())
}
