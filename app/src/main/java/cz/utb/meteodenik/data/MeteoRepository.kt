package cz.utb.meteodenik.data

import cz.utb.meteodenik.data.local.MestoDao
import cz.utb.meteodenik.data.local.MestoEntity
import cz.utb.meteodenik.data.local.toDomain
import cz.utb.meteodenik.data.local.toEntity
import cz.utb.meteodenik.data.remote.GeoApi
import cz.utb.meteodenik.data.remote.MeteoApi
import cz.utb.meteodenik.data.remote.toDomain
import cz.utb.meteodenik.model.MestoSPocasim
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** Výsledek přidání města – čtyři situace, každá znamená pro uživatele něco jiného. */
sealed interface VysledekPridani {
    data object Pridano : VysledekPridani
    data object UzExistuje : VysledekPridani
    data object Nenalezeno : VysledekPridani
    data class Selhani(val duvod: DuvodSelhani) : VysledekPridani
}

/**
 * Offline-first: ČTENÍ jde jen z databáze, SÍŤ do databáze jen zapisuje.
 * ViewModel zná jen tohle rozhraní – ne Room, ne Retrofit.
 */
interface MeteoRepository {
    /** Živý proud z Roomu. Nikdy nevolá síť. */
    fun sledujMesta(): Flow<List<MestoSPocasim>>

    /** Stáhne počasí a zapíše ho do databáze. Data NEVRACÍ – jen případný důvod selhání. */
    suspend fun obnovPocasi(): DuvodSelhani?

    suspend fun pridejMesto(nazev: String): VysledekPridani

    suspend fun smazMesto(id: Int)
}

class MeteoRepositoryImpl @Inject constructor(
    private val dao: MestoDao,
    private val meteoApi: MeteoApi,
    private val geoApi: GeoApi
) : MeteoRepository {

    override fun sledujMesta(): Flow<List<MestoSPocasim>> =
        dao.sledujMesta().map { radky -> radky.map { it.toDomain() } }

    override suspend fun obnovPocasi(): DuvodSelhani? {
        var prvniChyba: DuvodSelhani? = null
        for (mesto in dao.nactiMesta()) {
            val vysledek = bezpecneVolani {
                meteoApi.aktualniPocasi(sirka = mesto.sirka, delka = mesto.delka).toDomain()
            }
            when (vysledek) {
                // Zapisujeme JEN při úspěchu – chyba sítě nesmí smazat poslední známá data.
                is VysledekSite.Uspech -> dao.aktualizujMesto(mesto.copy(pocasi = vysledek.data.toEntity()))
                is VysledekSite.Selhani -> if (prvniChyba == null) prvniChyba = vysledek.duvod
            }
        }
        return prvniChyba
    }

    override suspend fun pridejMesto(nazev: String): VysledekPridani {
        val hledani = bezpecneVolani { geoApi.najdiMesto(nazev).results.firstOrNull() }
        val misto = when (hledani) {
            is VysledekSite.Selhani -> return VysledekPridani.Selhani(hledani.duvod)
            is VysledekSite.Uspech -> hledani.data ?: return VysledekPridani.Nenalezeno
        }
        val noveId = dao.vlozMesto(
            MestoEntity(nazev = misto.name, sirka = misto.latitude, delka = misto.longitude)
        )
        return if (noveId == -1L) VysledekPridani.UzExistuje else VysledekPridani.Pridano
    }

    override suspend fun smazMesto(id: Int) {
        dao.smazMesto(id)
    }
}