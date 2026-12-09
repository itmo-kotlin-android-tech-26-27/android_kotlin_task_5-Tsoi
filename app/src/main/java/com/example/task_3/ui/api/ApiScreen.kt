package com.example.task_3.ui.api

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.task_3.R
import com.example.task_3.ui.components.AppHeader
import com.example.task_3.ui.theme.AppDimens

@Composable
fun ApiRoute(onBack: () -> Unit, viewModel: ApiViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ApiScreen(state, viewModel::start, viewModel::stop, onBack)
}

@Composable
fun ApiScreen(state: ApiUiState, onStart: () -> Unit, onStop: () -> Unit, onBack: () -> Unit) {
    val running = state.status == ApiStatus.RUNNING
    val busy = state.status == ApiStatus.STARTING || state.status == ApiStatus.STOPPING
    Scaffold(topBar = { AppHeader(stringResource(R.string.api_title), onBack = onBack) }) { padding
        ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(AppDimens.screenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimens.spaceNormal),
        ) {
            item { Text(stringResource(R.string.api_description)) }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(AppDimens.spaceNormal),
                        verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSmall),
                    ) {
                        Text(
                            stringResource(state.status.labelResource()),
                            style = MaterialTheme.typography.titleMedium,
                            color =
                                if (
                                    state.status == ApiStatus.ERROR ||
                                        state.status == ApiStatus.ACCESS_DENIED
                                )
                                    MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.onSurface,
                        )
                        if (busy) CircularProgressIndicator()
                        if (running)
                            Text(
                                stringResource(
                                    R.string.api_snapshot_count,
                                    state.sectionCount,
                                    state.scheduleCount,
                                )
                            )
                        Button(
                            onClick = if (running) onStop else onStart,
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                stringResource(
                                    if (running) R.string.api_stop else R.string.api_start
                                )
                            )
                        }
                    }
                }
            }
            item {
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(AppDimens.spaceNormal),
                        verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSmall),
                    ) {
                        Text(stringResource(R.string.api_forward_hint))
                        SelectableText(stringResource(R.string.api_forward_command))
                        SelectableText(stringResource(R.string.api_base_url))
                        SelectableText(stringResource(R.string.api_endpoints))
                    }
                }
            }
            item {
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(AppDimens.spaceNormal),
                        verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSmall),
                    ) {
                        Text(stringResource(R.string.api_mock_description))
                        SelectableText(stringResource(R.string.api_mock_endpoint))
                    }
                }
            }
            item {
                Text(
                    stringResource(R.string.api_lifetime_hint),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun SelectableText(text: String) {
    SelectionContainer { Text(text, style = MaterialTheme.typography.bodyMedium) }
}

private fun ApiStatus.labelResource(): Int =
    when (this) {
        ApiStatus.STOPPED -> R.string.api_status_stopped
        ApiStatus.STARTING -> R.string.api_status_starting
        ApiStatus.RUNNING -> R.string.api_status_running
        ApiStatus.STOPPING -> R.string.api_status_stopping
        ApiStatus.ERROR -> R.string.api_status_error
        ApiStatus.ACCESS_DENIED -> R.string.api_access_denied
    }
