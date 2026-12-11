package com.example.task_3.ui.api

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.task_3.data.UserPreferences
import com.example.task_3.data.api.LocalApiServerFactory
import com.example.task_3.data.api.LocalSportsApiServer
import com.example.task_3.domain.SportsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import fi.iki.elonen.NanoHTTPD
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ApiStatus {
    STOPPED,
    STARTING,
    RUNNING,
    STOPPING,
    ERROR,
    ACCESS_DENIED,
}

data class ApiUiState(
    val status: ApiStatus = ApiStatus.STOPPED,
    val sectionCount: Int = 0,
    val scheduleCount: Int = 0,
)

@HiltViewModel
class ApiViewModel
@Inject
constructor(
    private val repository: SportsRepository,
    private val preferences: UserPreferences,
    private val serverFactory: LocalApiServerFactory,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(ApiUiState())
    val uiState = mutableUiState.asStateFlow()
    private var runningJob: Job? = null

    private val selectedAdmin =
        combine(preferences.selectedUserId, repository.observeUsers()) { id, users ->
                users.firstOrNull { it.id == id && it.isAdmin }
            }
            .distinctUntilChanged()

    fun start() {
        if (runningJob != null) return
        mutableUiState.value = ApiUiState(ApiStatus.STARTING)
        runningJob = viewModelScope.launch {
            var server: LocalSportsApiServer? = null
            try {
                val administrator = selectedAdmin.first()
                if (administrator == null) {
                    mutableUiState.value = ApiUiState(ApiStatus.ACCESS_DENIED)
                    return@launch
                }
                val runningServer = serverFactory.create()
                server = runningServer
                withContext(Dispatchers.IO) {
                    runningServer.start(NanoHTTPD.SOCKET_READ_TIMEOUT, false)
                }
                coroutineScope {
                    val sessionScope = this
                    launch {
                        selectedAdmin.first { it?.id != administrator.id }
                        sessionScope.cancel(SessionEnded())
                    }
                    repository.observeSections(administrator.id).collect { sections ->
                        val summary =
                            withContext(Dispatchers.Default) {
                                runningServer.updateSnapshot(sections)
                            }
                        mutableUiState.value =
                            ApiUiState(
                                ApiStatus.RUNNING,
                                summary.sectionCount,
                                summary.scheduleCount,
                            )
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                Log.w(LOG_TAG, "Local API stopped after an error", failure)
                mutableUiState.value = ApiUiState(ApiStatus.ERROR)
            } finally {
                withContext(NonCancellable) {
                    withContext(Dispatchers.IO) { server?.stop() }
                    if (mutableUiState.value.status in ACTIVE_STATUSES)
                        mutableUiState.value = ApiUiState()
                    runningJob = null
                }
            }
        }
    }

    fun stop() {
        if (runningJob == null) {
            mutableUiState.value = ApiUiState()
        } else {
            mutableUiState.value = mutableUiState.value.copy(status = ApiStatus.STOPPING)
            runningJob?.cancel()
        }
    }

    override fun onCleared() {
        runningJob?.cancel()
        super.onCleared()
    }

    private class SessionEnded : CancellationException("Administrator session ended")

    private companion object {
        const val LOG_TAG = "LocalSportsApi"
        val ACTIVE_STATUSES = setOf(ApiStatus.STARTING, ApiStatus.RUNNING, ApiStatus.STOPPING)
    }
}
