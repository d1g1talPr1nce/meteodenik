package cz.utb.meteodenik

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/** Kořen grafu závislostí. Žije stejně dlouho jako proces – @Singleton objekty s ní. */
@HiltAndroidApp
class MeteoAplikace : Application()