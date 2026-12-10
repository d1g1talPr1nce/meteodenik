package cz.utb.meteodenik.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.work.WorkManager
import cz.utb.meteodenik.R
import cz.utb.meteodenik.prace.Planovac

@Composable
fun HistorieSekce(
    modifier: Modifier = Modifier,
    viewModel: HistorieViewModel = hiltViewModel()
) {
    val stav by viewModel.stav.collectAsStateWithLifecycle()

    // Context jen tady v composable – do ViewModelu nepatří.
    val context = LocalContext.current
    val workManager = remember(context) { WorkManager.getInstance(context) }
    // remember: jinak by každá rekompozice vytvořila nový Flow a sběr by začínal znovu.
    val tokUlohy = remember(workManager) {
        workManager.getWorkInfosForUniqueWorkFlow(Planovac.JMENO_HISTORIE)
    }
    val infoUlohy by tokUlohy.collectAsStateWithLifecycle(initialValue = emptyList())
    val stavUlohy = infoUlohy.firstOrNull()?.state?.name ?: "—"

    Column(modifier = modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = { viewModel.nactiHistorii() }, enabled = !stav.nacitaSe) {
                Text(stringResource(R.string.historie_nacti))
            }
            if (stav.nacitaSe) {
                Spacer(Modifier.width(12.dp))
                CircularProgressIndicator(modifier = Modifier.size(24.dp))
            }
        }

        val chyba = stav.chyba
        when {
            chyba != null -> Text(
                text = stringResource(R.string.historie_chyba, chyba),
                color = MaterialTheme.colorScheme.error
            )
            stav.hodnoty.isNotEmpty() -> Text(
                text = stav.hodnoty.joinToString("  ") { "%.1f".format(it) } + " °C"
            )
        }

        OutlinedButton(onClick = { Planovac.naplanujHistorii(context) }) {
            Text(stringResource(R.string.historie_naplanovat))
        }
        Text(
            text = stringResource(R.string.historie_stav_ulohy, stavUlohy),
            style = MaterialTheme.typography.bodySmall
        )
    }
}