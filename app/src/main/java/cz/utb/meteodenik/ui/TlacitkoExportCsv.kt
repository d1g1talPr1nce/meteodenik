package cz.utb.meteodenik.ui

import android.content.Intent
import android.widget.Toast
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import cz.utb.meteodenik.R
import cz.utb.meteodenik.data.CsvExport
import cz.utb.meteodenik.model.MestoSPocasim
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun TlacitkoExportCsv(mesta: List<MestoSPocasim>) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    IconButton(onClick = {
        scope.launch {
            val uri = withContext(Dispatchers.IO) {                 // zápis souboru mimo hlavní vlákno
                runCatching { CsvExport.vytvorCsv(context, mesta) }
            }.getOrNull()

            if (uri == null) {
                Toast.makeText(context, R.string.export_selhal, Toast.LENGTH_SHORT).show()
            } else {
                // startActivity už zase na hlavním vlákně – scope je Main
                context.startActivity(
                    Intent.createChooser(CsvExport.sdilejIntent(uri), context.getString(R.string.export_chooser))
                )
            }
        }
    }) {
        Icon(
            painter = painterResource(R.drawable.ic_sdilet),
            contentDescription = stringResource(R.string.export_csv_popis)
        )
    }
}