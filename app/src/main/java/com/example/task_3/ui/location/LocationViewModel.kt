package com.example.task_3.ui.location

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.task_3.domain.LocationRepository
import com.example.task_3.domain.SectionLocation
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException
import retrofit2.HttpException

sealed interface LocationUiState {
    data object Loading : LocationUiState

    data class Success(val location: SectionLocation) : LocationUiState

    data object Empty : LocationUiState

    data class Error(val reason: LocationError) : LocationUiState
}

enum class LocationError {
    NETWORK,
    SERVER,
    RESPONSE,
    UNKNOWN,
}

@HiltViewModel
class LocationViewModel @Inject constructor(private val repository: LocationRepository) :
    ViewModel() {
    private val mutableUiState = MutableStateFlow<LocationUiState>(LocationUiState.Empty)
    val uiState = mutableUiState.asStateFlow()
    private var request: Job? = null
    private var currentQuery: String? = null

    fun initialize(query: String) {
        if (currentQuery == null) search(query)
    }

    fun search(query: String) {
        val normalized = query.trim()
        if (request?.isActive == true && normalized == currentQuery) return
        request?.cancel()
        currentQuery = normalized
        if (normalized.isEmpty()) {
            mutableUiState.value = LocationUiState.Empty
            return
        }
        request = viewModelScope.launch {
            mutableUiState.value = LocationUiState.Loading
            try {
                val location = repository.findLocation(normalized)
                ensureActive()
                mutableUiState.value =
                    location?.let { LocationUiState.Success(it) } ?: LocationUiState.Empty
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                ensureActive()
                Log.w(LOG_TAG, "Location request failed", failure)
                mutableUiState.value =
                    LocationUiState.Error(
                        when (failure) {
                            is IOException -> LocationError.NETWORK
                            is HttpException -> LocationError.SERVER
                            is SerializationException -> LocationError.RESPONSE
                            else -> LocationError.UNKNOWN
                        }
                    )
            }
        }
    }

    fun refresh() {
        currentQuery?.let(::search)
    }

    private companion object {
        const val LOG_TAG = "LocationViewModel"
    }
}
