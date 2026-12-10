package cz.utb.meteodenik.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [MestoEntity::class], version = 1, exportSchema = true)
abstract class MeteoDatabaze : RoomDatabase() {
    abstract fun mestoDao(): MestoDao
}