package cz.utb.meteodenik.data.local

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import cz.utb.meteodenik.model.StavPocasi

/**
 * Tabulka "mesta". Jeden řádek = jedno sledované město + jeho poslední počasí.
 * Unikátní index na názvu: duplicitu odmítne sama databáze.
 */
@Entity(
    tableName = "mesta",
    indices = [Index(value = ["nazev"], unique = true)]
)
data class MestoEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "nazev") val nazev: String,
    val sirka: Double,
    val delka: Double,
    @Embedded(prefix = "pocasi_") val pocasi: PocasiEntity? = null   // null = ještě nestaženo
)

/** Není samostatná tabulka – její sloupce se vloží do "mesta" s předponou pocasi_. */
data class PocasiEntity(
    @ColumnInfo(name = "teplota_c") val teplotaC: Double,
    @ColumnInfo(name = "vlhkost_procent") val vlhkostProcent: Int,
    @ColumnInfo(name = "vitr_kmh") val rychlostVetruKmH: Double,
    val stav: StavPocasi,                 // Room uloží výčet jako text ("ZATAZENO")
    val zmereno: String                   // ISO 8601, např. "2026-12-10T19:45"
)