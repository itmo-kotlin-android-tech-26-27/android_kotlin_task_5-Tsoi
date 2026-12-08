package com.example.task_3

import androidx.lifecycle.ViewModelStore
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.task_3.data.network.DailyForecastDto
import com.example.task_3.data.network.ForecastApi
import com.example.task_3.data.network.ForecastConfig
import com.example.task_3.data.network.ForecastResponseDto
import com.example.task_3.data.network.OpenMeteoForecastRepository
import com.example.task_3.domain.Forecast
import com.example.task_3.domain.ForecastDay
import com.example.task_3.domain.ForecastRepository
import com.example.task_3.domain.WeatherCondition
import com.example.task_3.ui.forecast.ForecastError
import com.example.task_3.ui.forecast.ForecastUiState
import com.example.task_3.ui.forecast.ForecastViewModel
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import retrofit2.HttpException
import retrofit2.Response

@RunWith(AndroidJUnit4::class)
class ForecastTest {
    private val models = ViewModelStore()

    @After
    fun tearDown() {
        onMain { models.clear() }
    }

    @Test
    fun publicResponseMapsToDomainAndUsesOrganizationCoordinates() = runBlocking {
        val response = Json {
            ignoreUnknownKeys = true
        }
            .decodeFromString<ForecastResponseDto>(
                """
                {
                  "latitude":59.94,"longitude":30.32,
                  "daily":{
                    "time":["2026-12-09","2026-12-10"],
                    "weather_code":[71,0],
                    "temperature_2m_max":[-1.4,-3.0],
                    "temperature_2m_min":[-5.0,-6.2],
                    "precipitation_probability_max":[80,5]
                  }
                }
                """
                    .trimIndent()
            )
        val api = FakeForecastApi(response)
        val forecast = OpenMeteoForecastRepository(api).getForecast()

        assertEquals(ForecastConfig.LATITUDE, api.latitude!!, 0.00001)
        assertEquals(ForecastConfig.LONGITUDE, api.longitude!!, 0.00001)
        assertEquals(ForecastConfig.FORECAST_DAYS, api.days)
        assertEquals(ForecastConfig.TIMEZONE, api.timezone)
        assertEquals(2, forecast.days.size)
        assertEquals(LocalDate.of(2026, 12, 9), forecast.days.first().date)
        assertEquals(WeatherCondition.SNOW, forecast.days.first().condition)
        assertEquals(-1.4, forecast.days.first().maximumTemperature!!, 0.001)
        assertEquals(-5.0, forecast.days.first().minimumTemperature!!, 0.001)
        assertEquals(80, forecast.days.first().precipitationProbability)
        assertEquals(WeatherCondition.CLEAR, forecast.days.last().condition)
    }

    @Test
    fun emptyApiResponseShowsEmptyInsteadOfSuccess() = runBlocking {
        val repository =
            OpenMeteoForecastRepository(FakeForecastApi(ForecastResponseDto(DailyForecastDto())))
        val viewModel = createViewModel(repository)

        assertEquals(ForecastUiState.Empty, viewModel.awaitResult())
    }

    @Test
    fun networkErrorCanBeRetriedToSuccess() = runBlocking {
        var calls = 0
        val repository =
            object : ForecastRepository {
                override suspend fun getForecast(): Forecast {
                    calls += 1
                    if (calls == 1) throw IOException("Offline")
                    return SAMPLE_FORECAST
                }
            }
        val viewModel = createViewModel(repository)
        assertEquals(ForecastUiState.Error(ForecastError.NETWORK), viewModel.awaitResult())

        onMain { viewModel.refresh() }

        assertEquals(ForecastUiState.Success(SAMPLE_FORECAST), viewModel.awaitResult())
        assertEquals(2, calls)
    }

    @Test
    fun serverFailureShowsErrorWithoutCrashing() = runBlocking {
        val repository =
            object : ForecastRepository {
                override suspend fun getForecast(): Forecast =
                    throw HttpException(
                        Response.error<ForecastResponseDto>(
                            503,
                            "Service unavailable".toResponseBody("text/plain".toMediaType()),
                        )
                    )
            }
        val viewModel = createViewModel(repository)

        assertEquals(ForecastUiState.Error(ForecastError.SERVER), viewModel.awaitResult())
    }

    @Test
    fun malformedDateShowsResponseError() = runBlocking {
        val repository =
            OpenMeteoForecastRepository(
                FakeForecastApi(ForecastResponseDto(DailyForecastDto(time = listOf("not-a-date"))))
            )
        val viewModel = createViewModel(repository)

        assertEquals(ForecastUiState.Error(ForecastError.RESPONSE), viewModel.awaitResult())
    }

    @Test
    fun leavingScreenCancelsPendingRequestAndDoesNotShowError() = runBlocking {
        val started = CompletableDeferred<Unit>()
        val cancelled = CompletableDeferred<Unit>()
        val repository =
            object : ForecastRepository {
                override suspend fun getForecast(): Forecast {
                    started.complete(Unit)
                    try {
                        awaitCancellation()
                    } finally {
                        cancelled.complete(Unit)
                    }
                }
            }
        val viewModel = createViewModel(repository)
        withTimeout(TIMEOUT_MILLIS) { started.await() }
        assertEquals(ForecastUiState.Loading, viewModel.uiState.value)

        onMain { models.clear() }
        withTimeout(TIMEOUT_MILLIS) { cancelled.await() }

        assertTrue(cancelled.isCompleted)
        assertEquals(ForecastUiState.Loading, viewModel.uiState.value)
    }

    private fun createViewModel(repository: ForecastRepository): ForecastViewModel {
        lateinit var viewModel: ForecastViewModel
        onMain {
            viewModel = ForecastViewModel(repository)
            models.put("forecast", viewModel)
        }
        return viewModel
    }

    private fun onMain(block: () -> Unit) {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(block)
    }

    private suspend fun ForecastViewModel.awaitResult(): ForecastUiState =
        withTimeout(TIMEOUT_MILLIS) { uiState.first { it != ForecastUiState.Loading } }

    private class FakeForecastApi(private val response: ForecastResponseDto) : ForecastApi {
        var latitude: Double? = null
        var longitude: Double? = null
        var days: Int? = null
        var timezone: String? = null

        override suspend fun getForecast(
            latitude: Double,
            longitude: Double,
            dailyFields: String,
            timezone: String,
            days: Int,
        ): ForecastResponseDto {
            this.latitude = latitude
            this.longitude = longitude
            this.days = days
            this.timezone = timezone
            return response
        }
    }

    private companion object {
        const val TIMEOUT_MILLIS = 3_000L
        val SAMPLE_FORECAST =
            Forecast(
                listOf(
                    ForecastDay(
                        LocalDate.of(2026, 12, 9),
                        WeatherCondition.CLOUDY,
                        2.0,
                        -1.0,
                        20,
                    )
                )
            )
    }
}
