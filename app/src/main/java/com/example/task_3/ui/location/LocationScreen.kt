package com.example.task_3.ui.location

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.ImageLoader
import coil3.compose.AsyncImage
import com.example.task_3.R
import com.example.task_3.data.network.LocationConfig
import com.example.task_3.di.MapImageLoaderEntryPoint
import com.example.task_3.domain.SectionLocation
import com.example.task_3.ui.components.AppButton
import com.example.task_3.ui.components.AppHeader
import com.example.task_3.ui.components.StateMessage
import com.example.task_3.ui.theme.AppDimens
import dagger.hilt.android.EntryPointAccessors

@Composable
fun LocationRoute(
    sectionName: String,
    address: String,
    onBack: () -> Unit,
    viewModel: LocationViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Existing section addresses have an optional display-only area label before this separator.
    var query by rememberSaveable(address) { mutableStateOf(address.substringAfter('·').trim()) }
    LaunchedEffect(address) { viewModel.initialize(query) }
    val context = LocalContext.current.applicationContext
    val imageLoader =
        remember(context) {
            EntryPointAccessors.fromApplication(context, MapImageLoaderEntryPoint::class.java)
                .mapImageLoader()
        }
    LocationScreen(
        sectionName = sectionName,
        query = query,
        state = state,
        imageLoader = imageLoader,
        onQueryChange = { query = it },
        onSearch = { viewModel.search(query) },
        onRetry = viewModel::refresh,
        onBack = onBack,
    )
}

@Composable
fun LocationScreen(
    sectionName: String,
    query: String,
    state: LocationUiState,
    imageLoader: ImageLoader,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onRetry: () -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            AppHeader(stringResource(R.string.location_title), sectionName, onBack = onBack)
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(AppDimens.screenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimens.spaceNormal),
        ) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    label = { Text(stringResource(R.string.location_query_label)) },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3,
                )
            }
            item {
                OutlinedButton(
                    onClick = onSearch,
                    enabled = query.isNotBlank() && state != LocationUiState.Loading,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.location_search))
                }
            }
            when (state) {
                LocationUiState.Loading ->
                    item {
                        Column(
                            Modifier.fillMaxWidth().padding(AppDimens.spaceLarge),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(AppDimens.spaceNormal),
                        ) {
                            CircularProgressIndicator()
                            Text(stringResource(R.string.location_loading))
                        }
                    }
                LocationUiState.Empty ->
                    item {
                        StateMessage(
                            stringResource(R.string.location_empty_title),
                            stringResource(R.string.location_empty_message),
                            stringResource(R.string.retry),
                            onRetry,
                        )
                    }
                is LocationUiState.Error ->
                    item {
                        StateMessage(
                            stringResource(R.string.location_error_title),
                            stringResource(state.reason.messageResource()),
                            stringResource(R.string.retry),
                            onRetry,
                        )
                    }
                is LocationUiState.Success -> {
                    item {
                        Text(
                            stringResource(R.string.location_result_title),
                            style = MaterialTheme.typography.titleLarge,
                        )
                    }
                    item { Text(state.location.displayName) }
                    item {
                        Text(
                            stringResource(
                                R.string.location_coordinates,
                                state.location.latitude,
                                state.location.longitude,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    item {
                        Text(
                            stringResource(R.string.location_map_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    item { LocationMap(state.location, imageLoader) }
                }
            }
            item {
                Text(
                    stringResource(R.string.location_geocoding_attribution),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun LocationMap(location: SectionLocation, imageLoader: ImageLoader) {
    val tile = remember(location) { mapTileFor(location) }
    var revision by remember(location) { mutableIntStateOf(0) }
    var loading by remember(location, revision) { mutableStateOf(true) }
    var failed by remember(location, revision) { mutableStateOf(false) }
    val placeholder = ColorPainter(MaterialTheme.colorScheme.surfaceContainerHigh)
    val markerColor = MaterialTheme.colorScheme.primary
    val markerBorder = MaterialTheme.colorScheme.surface
    val uriHandler = LocalUriHandler.current
    Box(
        Modifier.fillMaxWidth().aspectRatio(1f).clip(MaterialTheme.shapes.large),
        contentAlignment = Alignment.Center,
    ) {
        key(tile.url, revision) {
            AsyncImage(
                model = tile.url,
                imageLoader = imageLoader,
                contentDescription = stringResource(R.string.location_map_description),
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.FillBounds,
                placeholder = placeholder,
                error = placeholder,
                onLoading = {
                    loading = true
                    failed = false
                },
                onSuccess = {
                    loading = false
                    failed = false
                },
                onError = {
                    loading = false
                    failed = true
                },
            )
        }
        if (loading) CircularProgressIndicator()
        if (failed)
            Column(
                Modifier.padding(AppDimens.spaceNormal),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSmall),
            ) {
                Text(stringResource(R.string.location_map_error), textAlign = TextAlign.Center)
                AppButton(stringResource(R.string.location_map_retry), { revision += 1 })
            }
        if (!loading && !failed)
            Canvas(Modifier.fillMaxSize()) {
                val point =
                    Offset(
                        size.width * tile.markerX.toFloat(),
                        size.height * tile.markerY.toFloat(),
                    )
                drawCircle(markerBorder, radius = MARKER_BORDER_RADIUS.toPx(), center = point)
                drawCircle(markerColor, radius = MARKER_RADIUS.toPx(), center = point)
            }
        Text(
            stringResource(R.string.location_map_attribution),
            modifier =
                Modifier.align(Alignment.BottomEnd)
                    .padding(AppDimens.spaceSmall)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = ATTRIBUTION_OPACITY))
                    .clickable { uriHandler.openUri(LocationConfig.OSM_COPYRIGHT_URL) }
                    .padding(AppDimens.spaceTiny),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

private fun LocationError.messageResource(): Int =
    when (this) {
        LocationError.NETWORK -> R.string.location_error_network
        LocationError.SERVER -> R.string.location_error_server
        LocationError.RESPONSE -> R.string.location_error_response
        LocationError.UNKNOWN -> R.string.location_error_unknown
    }

private val MARKER_BORDER_RADIUS = 10.dp
private val MARKER_RADIUS = 7.dp
private const val ATTRIBUTION_OPACITY = 0.95f
