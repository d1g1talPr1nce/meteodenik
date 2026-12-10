package cz.utb.meteodenik

import android.app.Application
import android.os.StrictMode
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class MeteoAplikace : Application(), Configuration.Provider {

    // Továrna, která umí vyrobit každý @HiltWorker i s jeho závislostmi.
    // Hilt ji sem vloží uvnitř super.onCreate().
    @Inject lateinit var workerFactory: HiltWorkerFactory

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) {
            StrictMode.setThreadPolicy(
                StrictMode.ThreadPolicy.Builder()
                    .detectDiskReads()
                    .detectDiskWrites()
                    .detectNetwork()
                    .penaltyLog()
                    .penaltyDeathOnNetwork()   // síť na hlavním vlákně dál shodí aplikaci
                    .build()
            )
        }
    }

    // WorkManager si konfiguraci přečte při prvním WorkManager.getInstance(context).
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()
}