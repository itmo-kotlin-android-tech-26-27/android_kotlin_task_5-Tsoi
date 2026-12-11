package com.example.task_3

import androidx.lifecycle.ViewModelStore
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.task_3.data.network.GeocodingResponseDto
import com.example.task_3.data.network.LocationApi
import com.example.task_3.data.network.PhotonLocationRepository
import com.example.task_3.domain.LocationRepository
import com.example.task_3.domain.SectionLocation
import com.example.task_3.ui.location.LocationError
import com.example.task_3.ui.location.LocationUiState
import com.example.task_3.ui.location.LocationViewModel
import com.example.task_3.ui.location.mapTileFor
import java.io.IOException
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
class LocationTest {
    private val models = ViewModelStore()

    @After
    fun tearDown() {
        onMain { models.clear() }
    }

    @Test
    fun publicGeoJsonMapsLongitudeAndLatitudeWithoutSwappingThem() = runBlocking {
        val response =
            RESPONSE_JSON.decodeFromString<GeocodingResponseDto>(
                """
                {
                  "type":"FeatureCollection",
                  "features":[{
                    "type":"Feature",
                    "geometry":{"type":"Point","coordinates":[30.3622257,59.9233814]},
                    "properties":{"street":"Лиговский проспект","housenumber":"50","city":"Санкт-Петербург","country":"Россия","osm_id":123}
                  }]
                }
                """
                    .trimIndent()
            )
        val api = FakeLocationApi(response)

        val location = PhotonLocationRepository(api).findLocation(QUERY)!!

        assertEquals(QUERY, api.query)
        assertEquals(1, api.limit)
        assertEquals(30.3622257, location.longitude, 0.0000001)
        assertEquals(59.9233814, location.latitude, 0.0000001)
        assertTrue(location.displayName.contains("Лиговский проспект"))
        assertTrue(location.displayName.contains("50"))
    }

    @Test
    fun emptySearchResponseShowsEmptyInsteadOfSuccess() = runBlocking {
        val api = FakeLocationApi(GeocodingResponseDto())
        val repository = PhotonLocationRepository(api)
        val model = createViewModel(repository)

        onMain { model.search(QUERY) }

        assertEquals(LocationUiState.Empty, model.awaitResult())
        assertEquals(QUERY, api.query)
    }

    @Test
    fun networkErrorCanBeRetriedToSuccess() = runBlocking {
        var calls = 0
        val repository =
            object : LocationRepository {
                override suspend fun findLocation(query: String): SectionLocation? {
                    assertEquals(QUERY, query)
                    calls += 1
                    if (calls == 1) throw IOException("Offline")
                    return SAMPLE_LOCATION
                }
            }
        val model = createViewModel(repository)
        onMain { model.search(QUERY) }
        assertEquals(LocationUiState.Error(LocationError.NETWORK), model.awaitResult())

        onMain { model.refresh() }

        assertEquals(LocationUiState.Success(SAMPLE_LOCATION), model.awaitResult())
        assertEquals(2, calls)
    }

    @Test
    fun serverFailureShowsErrorWithoutCrashing() = runBlocking {
        val repository =
            object : LocationRepository {
                override suspend fun findLocation(query: String): SectionLocation? =
                    throw HttpException(
                        Response.error<GeocodingResponseDto>(
                            503,
                            "Service unavailable".toResponseBody("text/plain".toMediaType()),
                        )
                    )
            }
        val model = createViewModel(repository)

        onMain { model.search(QUERY) }

        assertEquals(LocationUiState.Error(LocationError.SERVER), model.awaitResult())
    }

    @Test
    fun invalidCoordinatesShowResponseError() = runBlocking {
        val response =
            RESPONSE_JSON.decodeFromString<GeocodingResponseDto>(
                """{"features":[{"geometry":{"coordinates":[200.0,95.0]},"properties":{"name":"Invalid"}}]}"""
            )
        val model = createViewModel(PhotonLocationRepository(FakeLocationApi(response)))

        onMain { model.search(QUERY) }

        assertEquals(LocationUiState.Error(LocationError.RESPONSE), model.awaitResult())
    }

    @Test
    fun leavingScreenCancelsPendingSearchWithoutShowingError() = runBlocking {
        val started = CompletableDeferred<Unit>()
        val cancelled = CompletableDeferred<Unit>()
        val repository =
            object : LocationRepository {
                override suspend fun findLocation(query: String): SectionLocation? {
                    started.complete(Unit)
                    try {
                        awaitCancellation()
                    } finally {
                        cancelled.complete(Unit)
                    }
                }
            }
        val model = createViewModel(repository)
        onMain { model.search(QUERY) }
        withTimeout(TIMEOUT_MILLIS) { started.await() }
        assertEquals(LocationUiState.Loading, model.uiState.value)

        onMain { models.clear() }
        withTimeout(TIMEOUT_MILLIS) { cancelled.await() }

        assertTrue(cancelled.isCompleted)
        assertEquals(LocationUiState.Loading, model.uiState.value)
    }

    @Test
    fun mapProjectionPlacesEquatorAtWorldCenterAndKeepsPolarTilesInBounds() {
        val center = mapTileFor(SectionLocation("Center", 0.0, 0.0), zoom = 0)
        assertEquals("https://tile.openstreetmap.org/0/0/0.png", center.url)
        assertEquals(0.5, center.markerX, 0.0000001)
        assertEquals(0.5, center.markerY, 0.0000001)
        listOf(-90.0, 90.0).forEach { latitude ->
            listOf(-180.0, 180.0).forEach { longitude ->
                val edge = mapTileFor(SectionLocation("Edge", latitude, longitude), zoom = 2)
                assertTrue(
                    edge.url.matches(
                        Regex("https://tile\\.openstreetmap\\.org/2/[0-3]/[0-3]\\.png")
                    )
                )
                assertTrue(edge.markerX.isFinite() && edge.markerX in 0.0..1.0)
                assertTrue(edge.markerY.isFinite() && edge.markerY in 0.0..1.0)
            }
        }
    }

    private fun createViewModel(repository: LocationRepository): LocationViewModel {
        lateinit var model: LocationViewModel
        onMain {
            model = LocationViewModel(repository)
            models.put("location", model)
        }
        return model
    }

    private fun onMain(block: () -> Unit) {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(block)
    }

    private suspend fun LocationViewModel.awaitResult(): LocationUiState =
        withTimeout(TIMEOUT_MILLIS) { uiState.first { it != LocationUiState.Loading } }

    private class FakeLocationApi(private val response: GeocodingResponseDto) : LocationApi {
        var query: String? = null
        var limit: Int? = null

        override suspend fun search(query: String, limit: Int): GeocodingResponseDto {
            this.query = query
            this.limit = limit
            return response
        }
    }

    private companion object {
        const val QUERY = "Лиговский проспект, 50"
        const val TIMEOUT_MILLIS = 3_000L
        val RESPONSE_JSON = Json { ignoreUnknownKeys = true }
        val SAMPLE_LOCATION = SectionLocation("Лиговский проспект, 50", 59.9233814, 30.3622257)
    }
}
