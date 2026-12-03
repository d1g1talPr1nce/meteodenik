package cz.utb.meteodenik.data

import cz.utb.meteodenik.data.remote.MeteoApi
import cz.utb.meteodenik.data.remote.Sit
import cz.utb.meteodenik.data.remote.toDomain
import cz.utb.meteodenik.model.Mesto
import cz.utb.meteodenik.model.MeteoZaznam
import java.util.concurrent.ConcurrentHashMap

/** ViewModel zná jen tohle rozhraní. Neví, jestli data jdou ze sítě, z cache, nebo (lekce 12) z databáze. */
interface MeteoRepository {
    suspend fun aktualniPocasi(mesto: Mesto, vynutitObnovu: Boolean = false): VysledekSite<MeteoZaznam>
}

class MeteoRepositoryImpl(
    private val meteoApi: MeteoApi = Sit.meteoApi
) : MeteoRepository {

    private data class ZaznamVCache(val zaznam: MeteoZaznam, val stazenoV: Long)

    private val cache = ConcurrentHashMap<Int, ZaznamVCache>()

    override suspend fun aktualniPocasi(
        mesto: Mesto,
        vynutitObnovu: Boolean
    ): VysledekSite<MeteoZaznam> {
        val ulozene = cache[mesto.id]
        val jeSvezi = ulozene != null &&
                System.currentTimeMillis() - ulozene.stazenoV < PLATNOST_CACHE_MS

        if (!vynutitObnovu && ulozene != null && jeSvezi) {
            return VysledekSite.Uspech(ulozene.zaznam)
        }

        val vysledek = bezpecneVolani {
            meteoApi.aktualniPocasi(sirka = mesto.sirka, delka = mesto.delka).toDomain()
        }
        if (vysledek is VysledekSite.Uspech) {
            cache[mesto.id] = ZaznamVCache(vysledek.data, System.currentTimeMillis())
        }
        return vysledek
    }

    private companion object {
        const val PLATNOST_CACHE_MS = 10 * 60 * 1000L   // 10 minut
    }
}

/** Dočasné místo, odkud si ViewModely berou Repository. V lekci 12 to udělá Hilt. */
object Repozitare {
    val meteo: MeteoRepository by lazy { MeteoRepositoryImpl() }
}