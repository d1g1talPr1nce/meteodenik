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

    // ── Lekce 10: jen pro MestaProvider ────────────────────────────────────────
    // Blokující (ne suspend): rozhraní ContentProvideru je synchronní (z roku 2008) –
    // query() musí vrátit kurzor hned a korutinu v něm není kde spustit. Room jen hlídá,
    // aby se nevolaly z hlavního vlákna. Mimo provider je nepoužívat.

    @Query("SELECT id, nazev, sirka, delka, pocasi_teplota_c AS teplota FROM mesta ORDER BY id")
    fun mestaProProvider(): List<MestoProProvider>

    @Query("SELECT id, nazev, sirka, delka, pocasi_teplota_c AS teplota FROM mesta WHERE id = :id")
    fun mestoProProvider(id: Int): List<MestoProProvider>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun vlozMestoBlokujici(mesto: MestoEntity): Long      // -1 = město s tímto názvem už je

    @Query("DELETE FROM mesta WHERE id = :id")
    fun smazMestoBlokujici(id: Int): Int                  // počet smazaných řádků
}