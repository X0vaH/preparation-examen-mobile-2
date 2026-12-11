package cstjean.mobile2.carnetrando.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

/*
 * API Open-Meteo (gratuite, sans clé). Exemple à ouvrir dans ton navigateur :
 * https://api.open-meteo.com/v1/forecast?latitude=45.5&longitude=-73.6&current=temperature_2m,wind_speed_10m
 *
 * Réponse : { "current": { "temperature_2m": -4.2, "wind_speed_10m": 12.0 } , ... }
 */

// TODO 5.2 (fiche 07) : classes qui représentent la réponse JSON
// Indice : @Serializable, et @SerialName quand le nom JSON diffère du nom Kotlin
@Serializable
data class MeteoReponse(val current: MeteoActuelle)

@Serializable
data class MeteoActuelle(
    @SerialName("temperature_2m") val temperature: Double,
    @SerialName("wind_speed_10m") val vent: Double
)

interface MeteoApi {
    // TODO 5.3 (fiche 07) : déclarer la requête GET "v1/forecast"
    // Indice : @GET(...), puis @Query("latitude"), @Query("longitude"), @Query("current")
    @GET("v1/forecast")
    suspend fun obtenirMeteo(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") champs: String = "temperature_2m,wind_speed_10m"
    ): MeteoReponse
}

interface IMeteoRepository {
    suspend fun obtenirMeteo(latitude: Double, longitude: Double): String
}

class MeteoRepository : IMeteoRepository {

    // TODO 5.4 (fiche 07) : construire Retrofit et appeler l'API
    // Indice : Retrofit.Builder().baseUrl("https://api.open-meteo.com/")
    // Indice : Json { ignoreUnknownKeys = true }.asConverterFactory("application/json".toMediaType())
    private val api: MeteoApi by lazy {
        val json = Json { ignoreUnknownKeys = true }
        Retrofit.Builder()
            .baseUrl("https://api.open-meteo.com/")
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(MeteoApi::class.java)
    }

    override suspend fun obtenirMeteo(latitude: Double, longitude: Double): String {
        val meteo = api.obtenirMeteo(latitude, longitude).current
        return "${meteo.temperature} °C · ${meteo.vent} km/h"
    }
}
