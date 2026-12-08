package com.example.task_3.domain

interface ForecastRepository {
    suspend fun getForecast(): Forecast
}
