package com.example.task_3.ui.group

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.example.task_3.R
import com.example.task_3.domain.ScheduledTraining
import com.example.task_3.ui.ActionState
import com.example.task_3.ui.components.ActionError
import com.example.task_3.ui.theme.AppDimens
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun ScheduleCard(
    schedule: ScheduledTraining,
    canEdit: Boolean,
    action: ActionState,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onJournal: () -> Unit,
) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(AppDimens.spaceNormal),
            verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSmall),
        ) {
            Text(schedule.date.displayDate(), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(
                    R.string.schedule_time_range_format,
                    schedule.startMinutes.displayTime(),
                    schedule.endMinutes.displayTime(),
                )
            )
            if (canEdit) {
                Row(horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceSmall)) {
                    OutlinedButton(onClick = onEdit, enabled = !action.busy) {
                        Text(stringResource(R.string.edit_schedule))
                    }
                    TextButton(onClick = onDelete, enabled = !action.busy) {
                        Text(stringResource(R.string.delete))
                    }
                }
            }
            if (!schedule.date.isAfter(LocalDate.now())) {
                OutlinedButton(
                    onClick = onJournal,
                    enabled = !action.busy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.schedule_open_journal))
                }
            }
        }
    }
}

@Composable
internal fun ScheduleEditor(
    schedule: ScheduledTraining?,
    action: ActionState,
    onDismiss: () -> Unit,
    onSave: (LocalDate, Int, Int) -> Unit,
) {
    val context = LocalContext.current
    var epochDay by rememberSaveable {
        mutableLongStateOf((schedule?.date ?: LocalDate.now()).toEpochDay())
    }
    var startMinutes by rememberSaveable {
        mutableIntStateOf(schedule?.startMinutes ?: DEFAULT_START_MINUTES)
    }
    var endMinutes by rememberSaveable {
        mutableIntStateOf(schedule?.endMinutes ?: DEFAULT_END_MINUTES)
    }
    val date = LocalDate.ofEpochDay(epochDay)
    val openedRevision = remember { action.revision }
    LaunchedEffect(action.revision) { if (action.revision != openedRevision) onDismiss() }
    AlertDialog(
        onDismissRequest = { if (!action.busy) onDismiss() },
        title = {
            Text(
                stringResource(
                    if (schedule == null) R.string.add_schedule else R.string.edit_schedule
                )
            )
        },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSmall),
            ) {
                OutlinedButton(
                    onClick = {
                        DatePickerDialog(
                                context,
                                { _, year, month, day ->
                                    epochDay =
                                        LocalDate.of(year, month + MONTH_INDEX_OFFSET, day)
                                            .toEpochDay()
                                },
                                date.year,
                                date.monthValue - MONTH_INDEX_OFFSET,
                                date.dayOfMonth,
                            )
                            .show()
                    },
                    enabled = !action.busy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.date_format, date.displayDate()))
                }
                ScheduleTimeButton(R.string.schedule_start_format, startMinutes, !action.busy) {
                    startMinutes = it
                }
                ScheduleTimeButton(R.string.schedule_end_format, endMinutes, !action.busy) {
                    endMinutes = it
                }
                if (endMinutes <= startMinutes) {
                    Text(
                        stringResource(R.string.invalid_time),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                ActionError(action)
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(date, startMinutes, endMinutes) },
                enabled = !action.busy && endMinutes > startMinutes,
            ) {
                Text(stringResource(if (action.busy) R.string.saving else R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !action.busy) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

@Composable
private fun ScheduleTimeButton(
    @androidx.annotation.StringRes label: Int,
    minutes: Int,
    enabled: Boolean,
    onChange: (Int) -> Unit,
) {
    val context = LocalContext.current
    OutlinedButton(
        onClick = {
            TimePickerDialog(
                    context,
                    { _, hour, minute -> onChange(hour * MINUTES_PER_HOUR + minute) },
                    minutes / MINUTES_PER_HOUR,
                    minutes % MINUTES_PER_HOUR,
                    DateFormat.is24HourFormat(context),
                )
                .show()
        },
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(stringResource(label, minutes.displayTime()))
    }
}

private fun Int.displayTime(): String =
    LocalTime.of(this / MINUTES_PER_HOUR, this % MINUTES_PER_HOUR)
        .format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))

private const val MONTH_INDEX_OFFSET = 1
private const val MINUTES_PER_HOUR = 60
private const val DEFAULT_START_MINUTES = 18 * MINUTES_PER_HOUR
private const val DEFAULT_END_MINUTES = 19 * MINUTES_PER_HOUR
