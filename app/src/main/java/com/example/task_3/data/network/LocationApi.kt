package com.example.task_3.data.network

import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Query

object LocationConfig {
    const val BASE_URL = "https://photon.komoot.io/"
    const val RESULT_LIMIT = 1
    const val USER_AGENT =
        "SportsAnalyticsTask5/1.0 (+https://github.com/itmo-kotlin-android-tech-26-27/android_kotlin_task_5-Tsoi)"
    const val TILE_BASE_URL = "https://tile.openstreetmap.org"
    const val OSM_COPYRIGHT_URL = "https://www.openstreetmap.org/copyright"
}

interface LocationApi {
    @GET("api/")
    suspend fun search(
        @Query("q") query: String,
        @Query("limit") limit: Int = LocationConfig.RESULT_LIMIT,
    ): GeocodingResponseDto
}

@Serializable data class GeocodingResponseDto(val features: List<GeocodingFeatureDto> = emptyList())

@Serializable
data class GeocodingFeatureDto(
    val geometry: GeometryDto,
    val properties: LocationPropertiesDto = LocationPropertiesDto(),
)

@Serializable data class GeometryDto(val coordinates: List<Double>)

@Serializable
data class LocationPropertiesDto(
    val name: String? = null,
    val street: String? = null,
    val housenumber: String? = null,
    val city: String? = null,
    val state: String? = null,
    val country: String? = null,
)
