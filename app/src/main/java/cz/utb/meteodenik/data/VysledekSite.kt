package cz.utb.meteodenik.data

import android.util.Log
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.time.format.DateTimeParseException
import kotlin.coroutines.cancellation.CancellationException
import cz.utb.meteodenik.BuildConfig

/** Volání sítě buď uspěje s daty, nebo selže s důvodem. Nic třetího. */
sealed interface VysledekSite<out T> {
    data class Uspech<out T>(val data: T) : VysledekSite<T>
    data class Selhani(val duvod: DuvodSelhani) : VysledekSite<Nothing>
}

/** Důvody pojmenované z pohledu aplikace, ne knihovny. Texty jsou v strings.xml. */
enum class DuvodSelhani {
    BEZ_PRIPOJENI,        // telefon není na síti nebo neprošlo DNS
    SERVER_NEODPOVIDA,    // odpověď nepřišla v limitu
    PRILIS_MNOHO_DOTAZU,  // 429 – překročený limit API
    CHYBA_POZADAVKU,      // 4xx – chyba na naší straně
    CHYBA_SERVERU,        // 5xx – chyba na jejich straně
    NEPLATNA_ODPOVED,     // přišlo něco jiného než očekávaný JSON
    JINA_CHYBA_SITE       // ostatní IOException
}

private const val TAG = "Sit"

/** Zaloguje technickou příčinu (pro vývojáře) a vrátí důvod (pro uživatele). */
private fun selhani(duvod: DuvodSelhani, e: Throwable): VysledekSite.Selhani {
    // Lekce 13, bod 8: e.message může nést URL se souřadnicemi – v release se nic nevypisuje
    if (BuildConfig.DEBUG) {
        Log.w(TAG, "Selhání $duvod: ${e::class.simpleName}: ${e.message}")
    }
    return VysledekSite.Selhani(duvod)
}

/** Jediné místo v aplikaci, kde se chytají síťové výjimky. POŘADÍ catch JE PODSTATNÉ. */
internal suspend fun <T> bezpecneVolani(blok: suspend () -> T): VysledekSite<T> =
    try {
        VysledekSite.Uspech(blok())
    } catch (e: CancellationException) {
        throw e                                              // NIKDY nespolknout
    } catch (e: UnknownHostException) {
        selhani(DuvodSelhani.BEZ_PRIPOJENI, e)
    } catch (e: SocketTimeoutException) {
        selhani(DuvodSelhani.SERVER_NEODPOVIDA, e)
    } catch (e: HttpException) {
        selhani(
            when {
                e.code() == 429 -> DuvodSelhani.PRILIS_MNOHO_DOTAZU
                e.code() in 400..499 -> DuvodSelhani.CHYBA_POZADAVKU
                else -> DuvodSelhani.CHYBA_SERVERU
            },
            e
        )
    } catch (e: SerializationException) {
        selhani(DuvodSelhani.NEPLATNA_ODPOVED, e)
    } catch (e: DateTimeParseException) {
        selhani(DuvodSelhani.NEPLATNA_ODPOVED, e)
    } catch (e: IOException) {
        selhani(DuvodSelhani.JINA_CHYBA_SITE, e)              // záchranná síť – VŽDY poslední
    }