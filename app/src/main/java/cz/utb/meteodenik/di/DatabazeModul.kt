package cz.utb.meteodenik.di

import android.content.Context
import android.util.Log
import androidx.room.Room
import cz.utb.meteodenik.data.local.MestoDao
import cz.utb.meteodenik.data.local.MeteoDatabaze
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabazeModul {

    @Provides
    @Singleton
    fun poskytniDatabazi(@ApplicationContext context: Context): MeteoDatabaze {
        Log.d("Databaze", "Vytvářím MeteoDatabaze")      // v Logcatu PRÁVĚ JEDNOU
        return Room.databaseBuilder(context, MeteoDatabaze::class.java, "meteo.db")
            // Migrace kurz neučí: při zvýšení verze se tabulky smažou a vytvoří znovu.
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()
    }

    @Provides
    fun poskytniMestoDao(databaze: MeteoDatabaze): MestoDao = databaze.mestoDao()
}