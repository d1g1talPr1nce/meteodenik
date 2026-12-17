package cz.utb.meteodenik.ui

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cz.utb.meteodenik.R
import cz.utb.meteodenik.data.DuvodSelhani
import cz.utb.meteodenik.model.Mesto
import cz.utb.meteodenik.model.MestoSPocasim
import cz.utb.meteodenik.model.MeteoZaznam
import cz.utb.meteodenik.model.StavPocasi
import cz.utb.meteodenik.ui.theme.MetoDenikTheme
import java.time.LocalDateTime


// STAVOVÁ funkce
@Composable
fun MestaObrazovka(
    onMesto: (Int) -> Unit,
    modifier: Modifier = Modifier,
    vm: MestaViewModel = hiltViewModel()          // Hilt vyrobí VM i s Repository
) {
    val stav by vm.stav.collectAsStateWithLifecycle()

    // Rozepsaný text je stav ovládacího prvku, ne data – rememberSaveable (lekce 08).
    var novyNazev by rememberSaveable { mutableStateOf("") }

    MestaObsah(
        stav = stav,
        novyNazev = novyNazev,
        onNovyNazevChange = {
            novyNazev = it
            vm.zrusChybuPridani()
        },
        onPridatMesto = { vm.pridej(novyNazev) { novyNazev = "" } },
        onObnovit = vm::obnov,
        onSmazatMesto = vm::smaz,
        onOtevritDetail = { mesto -> onMesto(mesto.id) },
        modifier = modifier,
        horniObsah = {
            PolohaKarta()
            HistorieSekce()
            ProviderTestSekce()
        }
    )
}


// BEZSTAVOVÉ funkce

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MestaObsah(
    stav: MestaUiState,
    novyNazev: String,
    onNovyNazevChange: (String) -> Unit,
    onPridatMesto: () -> Unit,
    onObnovit: () -> Unit,
    onSmazatMesto: (Int) -> Unit,
    onOtevritDetail: (Mesto) -> Unit,
    modifier: Modifier = Modifier,
    horniObsah: @Composable () -> Unit = {}
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(
                            R.string.seznam_titulek,
                            pluralStringResource(R.plurals.pocet_zaznamu, stav.mesta.size, stav.mesta.size)
                        )
                    )
                },
                actions = {
                    TlacitkoExportCsv(mesta = stav.mesta)
                    TextButton(onClick = onObnovit, enabled = !stav.nacitaSe) {
                        Text(stringResource(R.string.akce_obnovit))
                    }
                }
            )
        }
    ) { odsazeni ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(odsazeni)
        ) {
            if (stav.nacitaSe || stav.pridavaSe) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            } else {
                Spacer(Modifier.height(4.dp))
            }

            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                horniObsah()

                PridatMestoRadek(
                    nazev = novyNazev,
                    chyba = stav.chybaPridani,
                    povoleno = !stav.pridavaSe,
                    onNazevChange = onNovyNazevChange,
                    onPridat = onPridatMesto
                )

                val duvod = stav.chyba
                if (duvod != null) {
                    ChybaKarta(duvod = duvod, onZkusitZnovu = onObnovit)
                }

                Spacer(Modifier.height(8.dp))

                Text(
                    text = pluralStringResource(R.plurals.mesta_pocet, stav.mesta.size, stav.mesta.size),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.height(8.dp))

                MestaSeznam(
                    nacteno = stav.nacteno,
                    mesta = stav.mesta,
                    onSmazatMesto = onSmazatMesto,
                    onOtevritDetail = onOtevritDetail
                )
            }
        }
    }
}

@Composable
fun PridatMestoRadek(
    nazev: String,
    chyba: ChybaPridani?,
    povoleno: Boolean,
    onNazevChange: (String) -> Unit,
    onPridat: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        OutlinedTextField(
            value = nazev,
            onValueChange = onNazevChange,
            label = { Text(stringResource(R.string.mesta_novy_nazev)) },
            singleLine = true,
            isError = chyba != null,
            supportingText = when (chyba) {
                ChybaPridani.UZ_EXISTUJE -> { { Text(stringResource(R.string.mesto_duplikat)) } }
                ChybaPridani.NENALEZENO -> { { Text(stringResource(R.string.mesto_nenalezeno)) } }
                null -> null
            },
            modifier = Modifier.weight(1f)
        )

        Spacer(Modifier.width(8.dp))

        Button(
            onClick = onPridat,
            enabled = povoleno && nazev.isNotBlank(),
            modifier = Modifier.padding(top = 8.dp)
        ) {
            Text(stringResource(R.string.mesta_pridat))
        }
    }
}

@Composable
fun ChybaKarta(
    duvod: DuvodSelhani,
    onZkusitZnovu: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer
        ),
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(duvod.textProUzivatele()),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Button(onClick = onZkusitZnovu) {
                Text(stringResource(R.string.akce_zkusit_znovu))
            }
        }
    }
}

@Composable
fun MestaSeznam(
    nacteno: Boolean,
    mesta: List<MestoSPocasim>,
    onSmazatMesto: (Int) -> Unit,
    onOtevritDetail: (Mesto) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!nacteno) return                  // databáze ještě neodpověděla – nic neukazovat
    if (mesta.isEmpty()) {
        Text(
            text = stringResource(R.string.mesta_prazdny),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier.padding(vertical = 16.dp)
        )
    } else {
        LazyColumn(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            items(mesta, key = { it.mesto.id }) { radek ->
                MestoKarta(
                    radek = radek,
                    onSmazat = { onSmazatMesto(radek.mesto.id) },
                    onClick = { onOtevritDetail(radek.mesto) }
                )
            }
        }
    }
}

@Composable
fun MestoKarta(
    radek: MestoSPocasim,
    onSmazat: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mesto = radek.mesto
    val pocasi = radek.pocasi
    val smazatPopis = stringResource(R.string.mesto_smazat_popis, mesto.nazev)
    val pocasiText = if (pocasi != null) {
        stringResource(R.string.teplota_format, pocasi.teplotaC) + " · " +
                stringResource(pocasi.stav.textRes())
    } else {
        stringResource(R.string.mesto_teplota_neznama)
    }

    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = mesto.nazev,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = pocasiText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            TextButton(
                onClick = onSmazat,
                modifier = Modifier.semantics { contentDescription = smazatPopis }
            ) {
                Text(stringResource(R.string.mesto_smazat))
            }
        }
    }
}


// NÁHLEDY – data jen tady, v aplikaci jsou z databáze

private val NAHLED_ZAZNAM = MeteoZaznam(
    cas = LocalDateTime.of(2026, 12, 10, 19, 45),
    teplotaC = -3.5,
    vlhkostProcent = 89,
    rychlostVetruKmH = 2.3,
    stav = StavPocasi.ZATAZENO
)

private val NAHLED_MESTA = listOf(
    MestoSPocasim(Mesto(1, "Zlín", 49.2265, 17.6683), NAHLED_ZAZNAM),
    MestoSPocasim(Mesto(2, "Brno", 49.1951, 16.6068), NAHLED_ZAZNAM.copy(teplotaC = -1.2, stav = StavPocasi.SNEZENI)),
    MestoSPocasim(Mesto(3, "Ostrava", 49.8209, 18.2625))
)

@Composable
private fun NahledObsahu(stav: MestaUiState, novyNazev: String = "") {
    MetoDenikTheme {
        MestaObsah(
            stav = stav,
            novyNazev = novyNazev,
            onNovyNazevChange = {},
            onPridatMesto = {},
            onObnovit = {},
            onSmazatMesto = {},
            onOtevritDetail = {}
        )
    }
}

@Preview(name = "Data – světlý", showSystemUi = true)
@Preview(name = "Data – tmavý", showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MestaDataPreview() = NahledObsahu(MestaUiState(nacteno = true, mesta = NAHLED_MESTA))

@Preview(name = "Offline – stará data + chyba", showSystemUi = true)
@Composable
private fun MestaOfflinePreview() =
    NahledObsahu(MestaUiState(nacteno = true, mesta = NAHLED_MESTA, chyba = DuvodSelhani.BEZ_PRIPOJENI))

@Preview(name = "Duplikát", showSystemUi = true)
@Composable
private fun MestaDuplikatPreview() =
    NahledObsahu(
        MestaUiState(nacteno = true, mesta = NAHLED_MESTA, chybaPridani = ChybaPridani.UZ_EXISTUJE),
        novyNazev = "zlín"
    )

@Preview(name = "Prázdná databáze", showSystemUi = true)
@Composable
private fun MestaPrazdnyPreview() = NahledObsahu(MestaUiState(nacteno = true))