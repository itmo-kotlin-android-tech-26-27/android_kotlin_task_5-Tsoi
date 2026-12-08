package com.example.task_3.ui.forecast

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.example.task_3.R
import com.example.task_3.data.network.ForecastConfig
import com.example.task_3.domain.Forecast
import com.example.task_3.domain.ForecastDay
import com.example.task_3.domain.WeatherCondition
import com.example.task_3.ui.components.AppButton
import com.example.task_3.ui.components.AppHeader
import com.example.task_3.ui.components.StateMessage
import com.example.task_3.ui.theme.AppDimens
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.math.roundToInt

@Composable
fun ForecastRoute(onBack: () -> Unit, viewModel: ForecastViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ForecastScreen(state, viewModel::refresh, onBack)
}

@Composable
fun ForecastScreen(state: ForecastUiState, onRetry: () -> Unit, onBack: () -> Unit) {
    Scaffold(
        topBar = {
            AppHeader(
                title = stringResource(R.string.forecast_title),
                subtitle = stringResource(R.string.forecast_location),
                onBack = onBack,
            )
        }
    ) { padding ->
        when (state) {
            ForecastUiState.Loading ->
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(AppDimens.spaceNormal),
                    ) {
                        CircularProgressIndicator()
                        Text(stringResource(R.string.forecast_loading))
                    }
                }
            ForecastUiState.Empty ->
                ForecastMessage(
                    title = stringResource(R.string.forecast_empty_title),
                    message = stringResource(R.string.forecast_empty_message),
                    padding = padding,
                    onRetry = onRetry,
                )
            is ForecastUiState.Error ->
                ForecastMessage(
                    title = stringResource(R.string.forecast_error_title),
                    message = stringResource(state.reason.messageResource()),
                    padding = padding,
                    onRetry = onRetry,
                )
            is ForecastUiState.Success ->
                ForecastList(state.forecast, onRetry, Modifier.padding(padding))
        }
    }
}

@Composable
private fun ForecastMessage(
    title: String,
    message: String,
    padding: PaddingValues,
    onRetry: () -> Unit,
) {
    LazyColumn(
        Modifier.fillMaxSize().padding(padding),
        verticalArrangement = Arrangement.Center,
    ) {
        item {
            StateMessage(title, message, stringResource(R.string.retry), onRetry)
        }
    }
}

@Composable
private fun ForecastList(forecast: Forecast, onRefresh: () -> Unit, modifier: Modifier) {
    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(AppDimens.screenPadding),
        verticalArrangement = Arrangement.spacedBy(AppDimens.spaceNormal),
    ) {
        item { Text(stringResource(R.string.forecast_location_hint)) }
        item { ForecastIllustration() }
        items(forecast.days, key = { it.date.toEpochDay() }) { ForecastDayCard(it) }
        item {
            Text(
                stringResource(R.string.forecast_attribution),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item { AppButton(stringResource(R.string.forecast_refresh), onRefresh) }
    }
}

@Composable
private fun ForecastIllustration() {
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    val placeholder = ColorPainter(MaterialTheme.colorScheme.surfaceContainerHigh)
    Column(verticalArrangement = Arrangement.spacedBy(AppDimens.spaceTiny)) {
        Box(
            Modifier.fillMaxWidth().height(ILLUSTRATION_HEIGHT).clip(MaterialTheme.shapes.large),
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = ForecastConfig.ILLUSTRATION_URL,
                contentDescription = stringResource(R.string.forecast_image_description),
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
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
            if (loading) CircularProgressIndicator()
            if (failed)
                Text(
                    stringResource(R.string.forecast_image_error),
                    modifier = Modifier.padding(AppDimens.spaceNormal),
                    textAlign = TextAlign.Center,
                )
        }
        Text(
            stringResource(R.string.forecast_image_attribution),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ForecastDayCard(day: ForecastDay) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            Modifier.fillMaxWidth().padding(AppDimens.spaceNormal),
            verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSmall),
        ) {
            Text(
                day.date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)),
                style = MaterialTheme.typography.titleMedium,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceNormal),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(day.condition.labelResource()))
                    day.precipitationProbability?.let { probability ->
                        Text(
                            stringResource(R.string.forecast_precipitation, probability),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        stringResource(
                            R.string.forecast_temperature_format,
                            temperatureText(day.maximumTemperature),
                            temperatureText(day.minimumTemperature),
                        ),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        stringResource(R.string.forecast_temperature_hint),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }
    }
}

@Composable
private fun temperatureText(value: Double?): String =
    value?.let { stringResource(R.string.forecast_temperature_value, it.roundToInt()) }
        ?: stringResource(R.string.forecast_value_unavailable)

private fun ForecastError.messageResource(): Int =
    when (this) {
        ForecastError.NETWORK -> R.string.forecast_error_network
        ForecastError.SERVER -> R.string.forecast_error_server
        ForecastError.RESPONSE -> R.string.forecast_error_response
        ForecastError.UNKNOWN -> R.string.forecast_error_unknown
    }

private fun WeatherCondition.labelResource(): Int =
    when (this) {
        WeatherCondition.CLEAR -> R.string.forecast_weather_clear
        WeatherCondition.PARTLY_CLOUDY -> R.string.forecast_weather_partly_cloudy
        WeatherCondition.CLOUDY -> R.string.forecast_weather_cloudy
        WeatherCondition.FOG -> R.string.forecast_weather_fog
        WeatherCondition.DRIZZLE -> R.string.forecast_weather_drizzle
        WeatherCondition.RAIN -> R.string.forecast_weather_rain
        WeatherCondition.SNOW -> R.string.forecast_weather_snow
        WeatherCondition.THUNDERSTORM -> R.string.forecast_weather_thunderstorm
        WeatherCondition.UNKNOWN -> R.string.forecast_weather_unknown
    }

private val ILLUSTRATION_HEIGHT = 160.dp
