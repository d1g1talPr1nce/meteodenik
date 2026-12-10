package cz.utb.meteodenik.data

import android.util.Log
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Named
import kotlin.random.Random

class HistorieZdroj @Inject constructor(
    @Named("io") private val ioDispatcher: CoroutineDispatcher
) {
    /** Main-safe: blokující volání (simulace cizí knihovny) běží na IO vlákně. */
    suspend fun tydenniHistorie(nazevMesta: String): List<Double> = withContext(ioDispatcher) {
        Log.d("Vlakna", "withContext začátek: ${Thread.currentThread().name}")
        Thread.sleep(2000)   // ponecháno záměrně – „knihovna, kterou nemůžeme přepsat“
        if (Random.nextInt(4) == 0) error("Historie není k dispozici")
        val hodnoty = List(7) { Random.nextDouble(-5.0, 28.0) }
        Log.d("Vlakna", "withContext konec: ${Thread.currentThread().name}")
        hodnoty
    }
}