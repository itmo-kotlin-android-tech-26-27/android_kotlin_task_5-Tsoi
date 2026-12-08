package com.example.task_3.data.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Query

/** Fixed organization location; independent of a group's free-form venue address. */
object ForecastConfig {
    const val BASE_URL = "https://api.open-meteo.com/"
    const val LATITUDE = 59.9386
    const val LONGITUDE = 30.3141
    const val TIMEZONE = "Europe/Moscow"
    const val FORECAST_DAYS = 7
    const val DAILY_FIELDS =
        "weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max"
    const val ILLUSTRATION_URL = "https://picsum.photos/id/16/960/480"
}

interface ForecastApi {
    @GET("v1/forecast")
    suspend fun getForecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("daily") dailyFields: String = ForecastConfig.DAILY_FIELDS,
        @Query("timezone") timezone: String = ForecastConfig.TIMEZONE,
        @Query("forecast_days") days: Int = ForecastConfig.FORECAST_DAYS,
    ): ForecastResponseDto
}

@Serializable data class ForecastResponseDto(val daily: DailyForecastDto? = null)

@Serializable
data class DailyForecastDto(
    val time: List<String> = emptyList(),
    @SerialName("weather_code") val weatherCodes: List<Int?> = emptyList(),
    @SerialName("temperature_2m_max") val maximumTemperatures: List<Double?> = emptyList(),
    @SerialName("temperature_2m_min") val minimumTemperatures: List<Double?> = emptyList(),
    @SerialName("precipitation_probability_max")
    val precipitationProbabilities: List<Int?> = emptyList(),
)
