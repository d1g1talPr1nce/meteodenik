package cz.utb.meteodenik.di

import cz.utb.meteodenik.BuildConfig
import cz.utb.meteodenik.data.remote.GeoApi
import cz.utb.meteodenik.data.remote.MeteoApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object SitModul {
    /** Jediný hostitel, kterému smí odejít API klíč (smyšlený – ukázka z lekce 13.2). */
    private const val HOST_S_KLICEM = "api.example-pocasi.cz"
    private const val URL_PREDPOVED = "https://api.open-meteo.com/"
    private const val URL_GEOKODOVANI = "https://geocoding-api.open-meteo.com/"

    @Provides
    @Singleton
    fun poskytniJson(): Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    @Provides
    @Singleton
    fun poskytniKlienta(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .apply {
            // Lekce 13.2: klíč výhradně přes BuildConfig a jen pro hostitele, který ho vydal.
            // Open-Meteo klíč nechce (s cizí hlavičkou vrací 400), proto ho nedostane.
            addInterceptor { chain ->
                val pozadavek = chain.request()
                if (pozadavek.url.host == HOST_S_KLICEM && BuildConfig.METEO_API_KLIC.isNotBlank()) {
                    chain.proceed(
                        pozadavek.newBuilder()
                            .header("X-Api-Key", BuildConfig.METEO_API_KLIC)
                            .build()
                    )
                } else {
                    chain.proceed(pozadavek)
                }
            }
            if (BuildConfig.DEBUG) {
                addInterceptor(
                    HttpLoggingInterceptor().apply {
                        level = HttpLoggingInterceptor.Level.BODY
                        redactHeader("X-Api-Key")   // bod 8: klíč nikdy do Logcatu, ani v debugu
                    }
                )
            }
        }
        .build()

    @Provides
    @Singleton
    fun poskytniMeteoApi(klient: OkHttpClient, json: Json): MeteoApi =
        retrofit(URL_PREDPOVED, klient, json).create(MeteoApi::class.java)

    @Provides
    @Singleton
    fun poskytniGeoApi(klient: OkHttpClient, json: Json): GeoApi =
        retrofit(URL_GEOKODOVANI, klient, json).create(GeoApi::class.java)

    // Dva hostitelé = dvě instance Retrofitu, ale JEDEN sdílený OkHttpClient (pool spojení).
    private fun retrofit(url: String, klient: OkHttpClient, json: Json): Retrofit =
        Retrofit.Builder()
            .baseUrl(url)
            .client(klient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
}