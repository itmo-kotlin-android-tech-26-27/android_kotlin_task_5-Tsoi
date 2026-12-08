package com.example.task_3.ui.forecast

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.task_3.domain.Forecast
import com.example.task_3.domain.ForecastRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException
import retrofit2.HttpException

sealed interface ForecastUiState {
    data object Loading : ForecastUiState

    data class Success(val forecast: Forecast) : ForecastUiState

    data object Empty : ForecastUiState

    data class Error(val reason: ForecastError) : ForecastUiState
}

enum class ForecastError {
    NETWORK,
    SERVER,
    RESPONSE,
    UNKNOWN,
}

@HiltViewModel
class ForecastViewModel @Inject constructor(private val repository: ForecastRepository) :
    ViewModel() {
    private val mutableUiState = MutableStateFlow<ForecastUiState>(ForecastUiState.Loading)
    val uiState = mutableUiState.asStateFlow()
    private var request: Job? = null

    init {
        refresh()
    }

    fun refresh() {
        if (request?.isActive == true) return
        request = viewModelScope.launch {
            mutableUiState.value = ForecastUiState.Loading
            try {
                val forecast = repository.getForecast()
                mutableUiState.value =
                    if (forecast.days.isEmpty()) ForecastUiState.Empty
                    else ForecastUiState.Success(forecast)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                Log.w(LOG_TAG, "Forecast request failed", failure)
                mutableUiState.value =
                    ForecastUiState.Error(
                        when (failure) {
                            is IOException -> ForecastError.NETWORK
                            is HttpException -> ForecastError.SERVER
                            is SerializationException -> ForecastError.RESPONSE
                            else -> ForecastError.UNKNOWN
                        }
                    )
            }
        }
    }

    private companion object {
        const val LOG_TAG = "ForecastViewModel"
    }
}
