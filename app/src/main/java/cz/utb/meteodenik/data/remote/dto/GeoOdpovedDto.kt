package cz.utb.meteodenik.data.remote.dto

import kotlinx.serialization.Serializable

/** Odpověď geocoding-api.open-meteo.com/v1/search. Klíč "results" CHYBÍ, když se nic nenajde. */
@Serializable
data class GeoOdpovedDto(
    val results: List<GeoMistoDto> = emptyList()
)

@Serializable
data class GeoMistoDto(
    val name: String,
    val latitude: Double,
    val longitude: Double
)