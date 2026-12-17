package cz.utb.meteodenik.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cz.utb.meteodenik.R

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProviderTestSekce(
    modifier: Modifier = Modifier,
    viewModel: ProviderTestViewModel = hiltViewModel()
) {
    val vysledek by viewModel.vysledek.collectAsStateWithLifecycle()

    Column(modifier = modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = viewModel::vsechnaMesta) { Text(stringResource(R.string.provider_vsechna)) }
            OutlinedButton(onClick = viewModel::mestoCislo2) { Text(stringResource(R.string.provider_mesto2)) }
            OutlinedButton(onClick = viewModel::neznamaCesta) { Text(stringResource(R.string.provider_neznama)) }
        }
        if (vysledek.isNotEmpty()) {
            Text(text = vysledek, style = MaterialTheme.typography.bodySmall)
        }
    }
}