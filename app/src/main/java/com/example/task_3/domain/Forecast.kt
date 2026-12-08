package com.example.task_3.domain

import java.time.LocalDate

data class Forecast(val days: List<ForecastDay>)

data class ForecastDay(
    val date: LocalDate,
    val condition: WeatherCondition,
    val maximumTemperature: Double?,
    val minimumTemperature: Double?,
    val precipitationProbability: Int?,
)

enum class WeatherCondition {
    CLEAR,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    DRIZZLE,
    RAIN,
    SNOW,
    THUNDERSTORM,
    UNKNOWN,
}
