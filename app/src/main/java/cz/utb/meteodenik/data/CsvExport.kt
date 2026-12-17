package cz.utb.meteodenik.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import cz.utb.meteodenik.model.MestoSPocasim
import java.io.File

object CsvExport {
    private const val JMENO_SOUBORU = "meteodenik.csv"
    private const val PODSLOZKA = "export"
    private const val ODDELOVAC = ';'

    /** Zapíše CSV do files/export/ a vrátí content:// adresu. Blokující – volat z Dispatchers.IO. */
    fun vytvorCsv(context: Context, mesta: List<MestoSPocasim>): Uri {
        val slozka = File(context.filesDir, PODSLOZKA).apply { mkdirs() }   // bez složky getUriForFile selže
        val soubor = File(slozka, JMENO_SOUBORU)

        soubor.bufferedWriter(Charsets.UTF_8).use { out ->          // use { } = flush + close i při výjimce
            out.write("\uFEFF")                                       // BOM: Excel pak pozná UTF-8
            out.write("id${ODDELOVAC}mesto${ODDELOVAC}teplota\n")
            mesta.forEach { (mesto, pocasi) ->
                // neměřené město = prázdná buňka; desetinná čárka pro český Excel
                val teplota = pocasi?.teplotaC?.toString()?.replace('.', ',') ?: ""
                out.write("${mesto.id}$ODDELOVAC${csv(mesto.nazev)}$ODDELOVAC$teplota\n")
            }
        }

        // Authority se skládá z packageName, nikdy se nepíše natvrdo.
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", soubor)
    }

    /** CSV escapování: hodnota do uvozovek, uvozovka uvnitř se zdvojí. */
    private fun csv(hodnota: String): String = "\"" + hodnota.replace("\"", "\"\"") + "\""

    /** Příznak pište vždy: u ACTION_SEND ho systém doplní i sám, u ACTION_VIEW už ne. */
    fun sdilejIntent(uri: Uri): Intent =
        Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Export MeteoDeníku")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
}