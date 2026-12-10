package cz.utb.meteodenik.ui.detail

import android.content.res.Configuration
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cz.utb.meteodenik.R
import cz.utb.meteodenik.model.Mesto
import cz.utb.meteodenik.model.MeteoZaznam
import cz.utb.meteodenik.model.StavPocasi
import cz.utb.meteodenik.ui.textRes
import cz.utb.meteodenik.ui.theme.MetoDenikTheme
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
@Composable
fun DetailObrazovka(
    onZpet: () -> Unit,
    modifier: Modifier = Modifier,
    vm: DetailViewModel = hiltViewModel()
) {
    val stav by vm.stav.collectAsStateWithLifecycle()
    if (stav.nacteno) {          // dokud Room neodpoví, neukazuj „město neexistuje“
        DetailObsah(mesto = stav.mesto, pocasi = stav.pocasi, onZpet = onZpet, modifier = modifier)
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailObsah(
    mesto: Mesto?,
    pocasi: MeteoZaznam?,
    onZpet: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(title = { Text(mesto?.nazev ?: stringResource(R.string.mesto_nezname)) })
        }
    ) { odsazeni ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(odsazeni)
                .padding(16.dp)
        ) {
            if (mesto == null) {
                Text(
                    text = stringResource(R.string.detail_nenalezeno),
                    style = MaterialTheme.typography.bodyLarge
                )
            } else {
                Text(
                    text = mesto.nazev,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(8.dp))

                if (pocasi != null) {
                    Text(
                        text = stringResource(R.string.teplota_format, pocasi.teplotaC),
                        style = MaterialTheme.typography.displaySmall
                    )
                    Text(
                        text = stringResource(pocasi.stav.textRes()),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.detail_vlhkost, pocasi.vlhkostProcent),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = stringResource(R.string.detail_vitr, pocasi.rychlostVetruKmH),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    // Formát data podle jazyka zařízení (cs: 3. 12. 2026 21:15, en: 12/3/26, 9:15 PM).
                    val casText = remember(pocasi.cas) {
                        pocasi.cas.format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT))
                    }
                    Text(
                        text = stringResource(R.string.detail_cas_mereni, casText),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = stringResource(R.string.mesto_teplota_neznama),
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            Button(onClick = onZpet) {
                Text(stringResource(R.string.detail_zpet))
            }
        }
    }
}

private val NAHLED_MESTO = Mesto(1, "Zlín", 49.2265, 17.6683)
private val NAHLED_POCASI = MeteoZaznam(
    cas = LocalDateTime.of(2026, 12, 3, 21, 15),
    teplotaC = -3.5,
    vlhkostProcent = 89,
    rychlostVetruKmH = 2.3,
    stav = StavPocasi.ZATAZENO
)

@Preview(name = "Detail – světlý", showSystemUi = true)
@Preview(name = "Detail – tmavý", showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun DetailObsahPreview() {
    MetoDenikTheme { DetailObsah(mesto = NAHLED_MESTO, pocasi = NAHLED_POCASI, onZpet = {}) }
}

@Preview(name = "Detail – bez počasí", showSystemUi = true)
@Composable
private fun DetailBezPocasiPreview() {
    MetoDenikTheme { DetailObsah(mesto = NAHLED_MESTO, pocasi = null, onZpet = {}) }
}

@Preview(name = "Detail – neexistuje", showSystemUi = true)
@Composable
private fun DetailObsahNenalezenoPreview() {
    MetoDenikTheme { DetailObsah(mesto = null, pocasi = null, onZpet = {}) }
}