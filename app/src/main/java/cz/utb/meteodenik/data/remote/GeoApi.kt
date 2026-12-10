package cz.utb.meteodenik.data.remote

import cz.utb.meteodenik.data.remote.dto.GeoOdpovedDto
import retrofit2.http.GET
import retrofit2.http.Query

/** Geokódování běží na JINÉM hostiteli než předpověď – proto samostatné rozhraní. */
interface GeoApi {
    @GET("v1/search")
    suspend fun najdiMesto(
        @Query("name") nazev: String,
        @Query("count") pocet: Int = 1,
        @Query("language") jazyk: String = "cs",
        @Query("format") format: String = "json"
    ): GeoOdpovedDto
}