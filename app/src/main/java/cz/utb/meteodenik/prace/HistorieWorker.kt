package cz.utb.meteodenik.prace

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import cz.utb.meteodenik.data.HistorieZdroj
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CancellationException
import cz.utb.meteodenik.BuildConfig

@HiltWorker
class HistorieWorker @AssistedInject constructor(
    @Assisted appContext: Context,              // dodá WorkManager
    @Assisted parametry: WorkerParameters,      // dodá WorkManager
    private val zdroj: HistorieZdroj            // dodá Hilt (z cvičení 9.1)
) : CoroutineWorker(appContext, parametry) {

    override suspend fun doWork(): Result {
        val mesto = inputData.getString(KLIC_MESTO) ?: return Result.failure()

        return try {
            val hodnoty = zdroj.tydenniHistorie(mesto)
            // Lekce 13, bod 8: název města je osobní údaj – logujeme jen v debug buildu
            if (BuildConfig.DEBUG) {
                Log.i(TAG, "Historie pro $mesto: ${hodnoty.size} dnů (pokus ${runAttemptCount + 1})")
            }
            Result.success(workDataOf(KLIC_POCET_DNU to hodnoty.size))
        } catch (e: CancellationException) {
            throw e                              // WorkManager úlohu zastavil – nespolknout
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) {
                Log.w(TAG, "Selhání pro $mesto (pokus ${runAttemptCount + 1}): ${e.message}")
            }
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }

    companion object {
        const val TAG = "HistorieWorker"
        const val KLIC_MESTO = "mesto"
        const val KLIC_POCET_DNU = "pocetDnu"
    }
}