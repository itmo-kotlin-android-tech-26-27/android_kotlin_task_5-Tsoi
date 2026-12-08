package com.example.task_3.data.network

import com.example.task_3.domain.Forecast
import com.example.task_3.domain.ForecastDay
import com.example.task_3.domain.ForecastRepository
import com.example.task_3.domain.WeatherCondition
import java.time.LocalDate
import java.time.format.DateTimeParseException
import javax.inject.Inject
import kotlinx.serialization.SerializationException

class OpenMeteoForecastRepository @Inject constructor(private val api: ForecastApi) :
    ForecastRepository {
    override suspend fun getForecast(): Forecast {
        val daily =
            api.getForecast(ForecastConfig.LATITUDE, ForecastConfig.LONGITUDE).daily
                ?: return Forecast(emptyList())
        return Forecast(
            daily.time.mapIndexed { index, date ->
                ForecastDay(
                    date = parseDate(date),
                    condition = conditionFor(daily.weatherCodes.getOrNull(index)),
                    maximumTemperature = daily.maximumTemperatures.getOrNull(index),
                    minimumTemperature = daily.minimumTemperatures.getOrNull(index),
                    precipitationProbability = daily.precipitationProbabilities.getOrNull(index),
                )
            }
        )
    }

    private fun parseDate(value: String): LocalDate =
        try {
            LocalDate.parse(value)
        } catch (failure: DateTimeParseException) {
            throw SerializationException("Invalid forecast date", failure)
        }

    private fun conditionFor(code: Int?): WeatherCondition =
        when (code) {
            0 -> WeatherCondition.CLEAR
            1,
            2 -> WeatherCondition.PARTLY_CLOUDY
            3 -> WeatherCondition.CLOUDY
            45,
            48 -> WeatherCondition.FOG
            51,
            53,
            55,
            56,
            57 -> WeatherCondition.DRIZZLE
            61,
            63,
            65,
            66,
            67,
            80,
            81,
            82 -> WeatherCondition.RAIN
            71,
            73,
            75,
            77,
            85,
            86 -> WeatherCondition.SNOW
            95,
            96,
            99 -> WeatherCondition.THUNDERSTORM
            else -> WeatherCondition.UNKNOWN
        }
}
