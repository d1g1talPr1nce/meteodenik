package cz.utb.meteodenik.data

import android.content.ContentProvider
import android.content.ContentUris
import android.content.ContentValues
import android.content.UriMatcher
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import cz.utb.meteodenik.data.local.MestoDao
import cz.utb.meteodenik.data.local.MestoEntity
import cz.utb.meteodenik.data.local.MestoProProvider
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

class MestaProvider : ContentProvider() {

    private companion object {
        const val KOD_SEZNAM = 1
        const val KOD_JEDEN = 2
    }

    /** Hilt do ContentProvideru vkládat neumí (není mezi @AndroidEntryPoint třídami) – provider si o DAO řekne sám. */
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface MestaProviderVstup {
        fun mestoDao(): MestoDao
    }

    // Líně, až při prvním dotazu – NE v onCreate(): provider vzniká při startu procesu ještě
    // PŘED Application.onCreate(), tedy dřív, než Hilt sestaví graf. Navíc onCreate() běží na
    // hlavním vlákně a zpomaluje start každého procesu – i toho, který provider nikdy nepoužije.
    private val dao: MestoDao by lazy {
        val aplikace = requireNotNull(context).applicationContext
        EntryPointAccessors.fromApplication(aplikace, MestaProviderVstup::class.java).mestoDao()
    }

    private val matcher = UriMatcher(UriMatcher.NO_MATCH).apply {
        addURI(MestaKontrakt.AUTHORITY, MestaKontrakt.CESTA_MESTA, KOD_SEZNAM)        // …/mesta
        addURI(MestaKontrakt.AUTHORITY, "${MestaKontrakt.CESTA_MESTA}/#", KOD_JEDEN)  // …/mesta/3
    }

    override fun onCreate(): Boolean = true

    override fun getType(uri: Uri): String? = when (matcher.match(uri)) {
        KOD_SEZNAM -> MestaKontrakt.TYP_SEZNAM
        KOD_JEDEN -> MestaKontrakt.TYP_JEDEN
        else -> null
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor {
        // Respektovat projekci: klient dostane přesně ty sloupce, o které požádal.
        val sloupce = projection ?: arrayOf(
            MestaKontrakt.SLOUPEC_ID, MestaKontrakt.SLOUPEC_NAZEV, MestaKontrakt.SLOUPEC_TEPLOTA
        )
        val data: List<MestoProProvider> = when (val kod = matcher.match(uri)) {
            KOD_SEZNAM -> dao.mestaProProvider()
            KOD_JEDEN -> dao.mestoProProvider(ContentUris.parseId(uri).toInt())
            else -> throw IllegalArgumentException("Neznámé URI: $uri (kód $kod)")
        }

        val cursor = MatrixCursor(sloupce, data.size)
        data.forEach { m ->
            val radek = cursor.newRow()
            sloupce.forEach { jmeno ->
                radek.add(
                    when (jmeno) {
                        MestaKontrakt.SLOUPEC_ID -> m.id.toLong()
                        MestaKontrakt.SLOUPEC_NAZEV -> m.nazev
                        MestaKontrakt.SLOUPEC_SIRKA -> m.sirka
                        MestaKontrakt.SLOUPEC_DELKA -> m.delka
                        MestaKontrakt.SLOUPEC_TEPLOTA -> m.teplota        // null = neměřeno
                        else -> throw IllegalArgumentException("Neznámý sloupec: $jmeno")
                    }
                )
            }
        }
        // Kurzor se přihlásí k odběru změn této adresy (druhá polovina je notifyChange níže).
        context?.contentResolver?.let { cursor.setNotificationUri(it, uri) }
        return cursor
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? {
        require(matcher.match(uri) == KOD_SEZNAM) { "Vkládat lze jen do ${MestaKontrakt.URI_MESTA}" }
        val hodnoty = values ?: throw IllegalArgumentException("Chybí hodnoty")
        val nazev = hodnoty.getAsString(MestaKontrakt.SLOUPEC_NAZEV)
            ?: throw IllegalArgumentException("Chybí sloupec ${MestaKontrakt.SLOUPEC_NAZEV}")
        val sirka = hodnoty.getAsDouble(MestaKontrakt.SLOUPEC_SIRKA)
            ?: throw IllegalArgumentException("Chybí sloupec ${MestaKontrakt.SLOUPEC_SIRKA}")
        val delka = hodnoty.getAsDouble(MestaKontrakt.SLOUPEC_DELKA)
            ?: throw IllegalArgumentException("Chybí sloupec ${MestaKontrakt.SLOUPEC_DELKA}")

        val noveId = dao.vlozMestoBlokujici(MestoEntity(nazev = nazev, sirka = sirka, delka = delka))
        if (noveId == -1L) return null                       // město s tímto názvem už existuje
        context?.contentResolver?.notifyChange(MestaKontrakt.URI_MESTA, null)
        return ContentUris.withAppendedId(MestaKontrakt.URI_MESTA, noveId)
    }

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int {
        require(matcher.match(uri) == KOD_JEDEN) { "Mazat lze jen jedno město: mesta/<id>" }
        val smazano = dao.smazMestoBlokujici(ContentUris.parseId(uri).toInt())
        if (smazano > 0) context?.contentResolver?.notifyChange(MestaKontrakt.URI_MESTA, null)
        return smazano
    }

    // Úpravy přes provider záměrně nepodporujeme: počasí v řádku zapisuje jen MeteoRepository
    // (offline-first, lekce 12) a přejmenování by obešlo geokódování, které hlídá kanonický název.
    override fun update(
        uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?
    ): Int = throw UnsupportedOperationException("MestaProvider podporuje jen čtení, vkládání a mazání")
}