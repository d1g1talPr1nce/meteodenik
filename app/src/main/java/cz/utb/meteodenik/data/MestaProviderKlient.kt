package cz.utb.meteodenik.data

import android.content.Context
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

data class MestoZProvideru(val id: Long, val nazev: String, val teplota: Double?)

/** Klientská strana: čte MestaProvider přes ContentResolver, jako by byl cizí aplikací. */
@Singleton
class MestaProviderKlient @Inject constructor(
    @ApplicationContext private val context: Context,
    @Named("io") private val ioDispatcher: CoroutineDispatcher      // z lekce 09
) {
    /** Blokující dotaz přes ContentResolver → na IO vlákně. */
    suspend fun precti(uri: Uri): List<MestoZProvideru> = withContext(ioDispatcher) {
        val vysledek = mutableListOf<MestoZProvideru>()
        context.contentResolver.query(
            uri,
            arrayOf(MestaKontrakt.SLOUPEC_ID, MestaKontrakt.SLOUPEC_NAZEV, MestaKontrakt.SLOUPEC_TEPLOTA),
            null, null, null
        )?.use { c ->                                           // kurzor drží systémové zdroje → zavřít
            val iId = c.getColumnIndexOrThrow(MestaKontrakt.SLOUPEC_ID)
            val iNazev = c.getColumnIndexOrThrow(MestaKontrakt.SLOUPEC_NAZEV)
            val iTeplota = c.getColumnIndexOrThrow(MestaKontrakt.SLOUPEC_TEPLOTA)
            while (c.moveToNext()) {                            // kurzor začíná PŘED prvním řádkem
                vysledek += MestoZProvideru(
                    id = c.getLong(iId),
                    nazev = c.getString(iNazev),
                    teplota = if (c.isNull(iTeplota)) null else c.getDouble(iTeplota)
                )
            }
        }
        vysledek
    }

    /** MIME typ adresy – getType() nesahá na databázi, je rychlá. */
    fun typ(uri: Uri): String? = context.contentResolver.getType(uri)
}