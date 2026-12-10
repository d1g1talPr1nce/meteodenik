package cz.utb.meteodenik.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MestoDao {

    /** Živý proud: Room dotaz znovu vyhodnotí po KAŽDÉ změně tabulky mesta. */
    @Query("SELECT * FROM mesta ORDER BY id")
    fun sledujMesta(): Flow<List<MestoEntity>>

    /** Jednorázový snímek – pro obnovu počasí (projdi města, stáhni, zapiš). */
    @Query("SELECT * FROM mesta ORDER BY id")
    suspend fun nactiMesta(): List<MestoEntity>

    /** Vrátí id nového řádku, nebo -1, když název už v tabulce je (unikátní index + IGNORE). */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun vlozMesto(mesto: MestoEntity): Long

    /** Přepíše řádek se stejným id. Vrátí počet změněných řádků (0 = město mezitím smazáno). */
    @Update
    suspend fun aktualizujMesto(mesto: MestoEntity): Int

    @Query("DELETE FROM mesta WHERE id = :id")
    suspend fun smazMesto(id: Int): Int
}