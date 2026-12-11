package com.example.task_3.ui.section

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.task_3.R
import com.example.task_3.domain.SportsSection
import com.example.task_3.domain.SportsUser
import com.example.task_3.domain.calculateAttendance
import com.example.task_3.ui.ActionState
import com.example.task_3.ui.components.AppButton
import com.example.task_3.ui.components.AppHeader
import com.example.task_3.ui.components.AttendanceCard
import com.example.task_3.ui.components.DeleteConfirmation
import com.example.task_3.ui.components.MetricTile
import com.example.task_3.ui.components.NameEditor
import com.example.task_3.ui.components.SelectableCard
import com.example.task_3.ui.components.attendanceText
import com.example.task_3.ui.theme.AppDimens
import com.example.task_3.ui.users.CoachSelectionDialog

@Composable
fun SectionScreen(
    section: SportsSection,
    user: SportsUser,
    users: List<SportsUser>,
    action: ActionState,
    onGroupClick: (String) -> Unit,
    onBack: () -> Unit,
    onAddGroup: (String, Long?) -> Unit,
    onDeleteSection: () -> Unit,
    onAssignCoach: (Long) -> Unit,
    onLocation: () -> Unit,
) {
    var adding by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    var assigning by rememberSaveable { mutableStateOf(false) }
    val stats = calculateAttendance(section.groups)
    Scaffold(topBar = { AppHeader(section.name, section.location, onBack = onBack) }) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(AppDimens.screenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimens.spaceNormal),
        ) {
            item {
                OutlinedButton(onClick = onLocation, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.location_button))
                }
            }
            item {
                AttendanceCard(
                    stringResource(R.string.section_attendance),
                    stats,
                    highlighted = true,
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceMedium)) {
                    MetricTile(
                        stats.athleteCount,
                        stringResource(R.string.athletes_label),
                        Modifier.weight(1f),
                    )
                    MetricTile(
                        stats.groupCount,
                        stringResource(R.string.groups_label),
                        Modifier.weight(1f),
                    )
                }
            }
            item {
                Text(
                    stringResource(if (user.isAdmin) R.string.groups_title else R.string.my_groups),
                    style = MaterialTheme.typography.titleLarge,
                )
            }
            if (user.isAdmin) {
                item {
                    Text(
                        stringResource(R.string.section_coaches),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    section.coaches.forEach { Text(it.name) }
                    if (section.coaches.isEmpty()) Text(stringResource(R.string.no_section_coaches))
                    OutlinedButton(onClick = { assigning = true }, enabled = !action.busy) {
                        Text(stringResource(R.string.assign_coach))
                    }
                }
            }
            item { AppButton(stringResource(R.string.add_group), { adding = true }) }
            items(section.groups, key = { it.id }) { group ->
                SelectableCard({ onGroupClick(group.id) }, false) {
                    Column(
                        Modifier.padding(AppDimens.spaceNormal),
                        verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSmall),
                    ) {
                        Text(group.name, style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.coach_format, group.coachName))
                        Text(
                            stringResource(
                                R.string.group_counts,
                                group.athleteCount,
                                group.trainingCount,
                                attendanceText(calculateAttendance(group).percent),
                            )
                        )
                    }
                }
            }
            if (section.groups.isEmpty())
                item {
                    Text(stringResource(R.string.groups_empty_title))
                    if (user.isAdmin) Text(stringResource(R.string.groups_admin_hint))
                }
            if (user.isAdmin)
                item {
                    TextButton(onClick = { deleting = true }, enabled = !action.busy) {
                        Text(stringResource(R.string.delete_section))
                    }
                }
        }
    }
    if (adding && user.isAdmin)
        CoachSelectionDialog(
            stringResource(R.string.add_group),
            section.coaches,
            action,
            { adding = false },
            { name, coachId -> onAddGroup(name, coachId) },
            includeGroupName = true,
        )
    if (assigning)
        CoachSelectionDialog(
            stringResource(R.string.assign_coach),
            users.filter { candidate ->
                !candidate.isAdmin && section.coaches.none { it.id == candidate.id }
            },
            action,
            { assigning = false },
            { _, coachId -> onAssignCoach(coachId) },
        )
    if (adding && !user.isAdmin)
        NameEditor(
            stringResource(R.string.add_group),
            action,
            { adding = false },
            { name, _ -> onAddGroup(name, null) },
        )
    if (deleting)
        DeleteConfirmation(
            stringResource(R.string.delete_section),
            stringResource(R.string.delete_section_warning),
            action,
            { deleting = false },
            onDeleteSection,
        )
}
