package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.DeterministicCalculator
import com.example.model.ActiveTimerSession
import com.example.model.ActivityCategory
import com.example.model.CategoryStatus
import com.example.model.Goal
import com.example.model.SubActivity
import com.example.model.SyncStatusState
import com.example.model.TimerSessionState
import com.example.ui.theme.DangerRed
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber

@Composable
fun SyncStatusBadge(
    status: SyncStatusState,
    lowDataMode: Boolean,
    modifier: Modifier = Modifier
) {
    val (bg, fg, icon) = when (status) {
        SyncStatusState.SYNCED -> Triple(SuccessGreen.copy(alpha = 0.14f), SuccessGreen, Icons.Filled.CloudDone)
        SyncStatusState.SYNCING -> Triple(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), MaterialTheme.colorScheme.primary, Icons.Filled.CloudSync)
        SyncStatusState.OFFLINE -> Triple(WarningAmber.copy(alpha = 0.16f), WarningAmber, Icons.Filled.CloudOff)
        SyncStatusState.SYNC_FAILED -> Triple(DangerRed.copy(alpha = 0.14f), DangerRed, Icons.Filled.ErrorOutline)
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bg,
        modifier = modifier.testTag("sync_status_badge")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = status.label, tint = fg, modifier = Modifier.size(14.dp))
            Text(
                text = if (lowDataMode && status == SyncStatusState.SYNCED) "Synced • Low Data" else status.label,
                style = MaterialTheme.typography.labelSmall,
                color = fg
            )
        }
    }
}

@Composable
fun ActiveFocusTimerBanner(
    activeTimer: ActiveTimerSession?,
    elapsedSeconds: Long,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onFinish: () -> Unit,
    onCancel: () -> Unit,
    onOpenStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (activeTimer == null) return
    val state = activeTimer.resolvedState()
    if (state != TimerSessionState.RUNNING && state != TimerSessionState.PAUSED) return

    val target = activeTimer.targetSeconds.coerceAtLeast(1)
    val frac = (elapsedSeconds.toFloat() / target.toFloat()).coerceIn(0f, 1f)
    val clock = DeterministicCalculator.formatDurationClock(elapsedSeconds)
    val title = listOfNotNull(
        activeTimer.categoryNameSnapshot.takeIf { it.isNotBlank() },
        activeTimer.subActivityNameSnapshot?.takeIf { it.isNotBlank() }
    ).joinToString(" • ")

    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        tonalElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenStudio)
            .testTag("active_timer_banner")
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Filled.Timer,
                    contentDescription = "Active focus timer",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title.ifBlank { "Focus Session" },
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$clock • ${if (state == TimerSessionState.PAUSED) "Paused" else "Running"} (${activeTimer.updatedByDevice})",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = { if (state == TimerSessionState.RUNNING) onPause() else onResume() },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("banner_pause_resume")
                ) {
                    Icon(
                        if (state == TimerSessionState.RUNNING) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (state == TimerSessionState.RUNNING) "Pause timer" else "Resume timer"
                    )
                }
                IconButton(
                    onClick = onFinish,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("banner_finish")
                ) {
                    Icon(Icons.Filled.Stop, contentDescription = "Finish and save session", tint = SuccessGreen)
                }
                IconButton(
                    onClick = onCancel,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("banner_cancel")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Discard timer", tint = DangerRed)
                }
            }
            LinearProgressIndicator(
                progress = { frac },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = if (elapsedSeconds >= target) SuccessGreen else MaterialTheme.colorScheme.primary
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ActivityCategoryEditorDialog(
    initialCategory: ActivityCategory?,
    goals: List<Goal>,
    defaultSortOrder: Int,
    todayDate: String,
    onDismiss: () -> Unit,
    onSave: (ActivityCategory) -> Unit
) {
    var name by remember { mutableStateOf(initialCategory?.name.orEmpty()) }
    var description by remember { mutableStateOf(initialCategory?.description.orEmpty()) }
    var dailyMinText by remember {
        mutableStateOf(((initialCategory?.dailyTargetSeconds ?: 1800) / 60).coerceAtLeast(1).toString())
    }
    var weeklyMinText by remember {
        mutableStateOf(initialCategory?.weeklyTargetSeconds?.let { (it / 60).toString() }.orEmpty())
    }
    var iconName by remember { mutableStateOf(initialCategory?.iconName ?: "timer") }
    var colorHex by remember { mutableStateOf(initialCategory?.colorHex ?: "#2563EB") }
    var linkedGoalId by remember { mutableStateOf(initialCategory?.linkedGoalId) }
    var goalMenuOpen by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialCategory == null) "Create Activity Category" else "Edit Category") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Category Name (e.g., Study, Guitar, Coding)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("category_name_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dailyMinText,
                        onValueChange = { dailyMinText = it },
                        label = { Text("Daily Target (min)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = weeklyMinText,
                        onValueChange = { weeklyMinText = it },
                        label = { Text("Weekly Target (min)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                ExposedDropdownMenuBox(expanded = goalMenuOpen, onExpandedChange = { goalMenuOpen = it }) {
                    val linkedName = goals.firstOrNull { it.id == linkedGoalId }?.title ?: "None (Standalone Activity)"
                    OutlinedTextField(
                        value = linkedName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Sync Sessions to Goal (Optional)") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = goalMenuOpen) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = goalMenuOpen, onDismissRequest = { goalMenuOpen = false }) {
                        DropdownMenuItem(text = { Text("None") }, onClick = { linkedGoalId = null; goalMenuOpen = false })
                        goals.forEach { g ->
                            DropdownMenuItem(
                                text = { Text(g.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                onClick = { linkedGoalId = g.id; goalMenuOpen = false }
                            )
                        }
                    }
                }

                Text("Accent Color", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GOAL_COLOR_SWATCHES.forEach { hex ->
                        val c = parseHexColor(hex)
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(c)
                                .clickable { colorHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (colorHex == hex) {
                                Icon(Icons.Filled.Check, contentDescription = "Selected color", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                Text("Icon", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GOAL_ICON_OPTIONS.forEach { ic ->
                        FilterChip(
                            selected = iconName == ic,
                            onClick = { iconName = ic },
                            label = { Icon(iconForName(ic), contentDescription = ic, modifier = Modifier.size(18.dp)) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val dailySec = ((dailyMinText.toIntOrNull() ?: 30).coerceIn(1, 1440)) * 60
                    val weeklySec = weeklyMinText.toIntOrNull()?.coerceIn(1, 10080)?.times(60)
                    onSave(
                        ActivityCategory(
                            id = initialCategory?.id.orEmpty(),
                            userId = initialCategory?.userId.orEmpty(),
                            name = name.trim().ifBlank { "Custom Activity" },
                            description = description.trim(),
                            iconName = iconName,
                            colorHex = colorHex,
                            dailyTargetSeconds = dailySec,
                            weeklyTargetSeconds = weeklySec,
                            monthlyTargetSeconds = initialCategory?.monthlyTargetSeconds,
                            startDate = initialCategory?.startDate ?: todayDate,
                            endDate = initialCategory?.endDate,
                            sortOrder = initialCategory?.sortOrder ?: defaultSortOrder,
                            status = initialCategory?.status ?: CategoryStatus.ACTIVE.name,
                            linkedGoalId = linkedGoalId,
                            starterKey = initialCategory?.starterKey
                        )
                    )
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("save_category_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun SubActivityEditorDialog(
    categoryId: String,
    defaultColorHex: String,
    defaultIconName: String,
    initialSubActivity: SubActivity?,
    defaultSortOrder: Int,
    onDismiss: () -> Unit,
    onSave: (SubActivity) -> Unit
) {
    var name by remember { mutableStateOf(initialSubActivity?.name.orEmpty()) }
    var description by remember { mutableStateOf(initialSubActivity?.description.orEmpty()) }
    var targetMinText by remember {
        mutableStateOf(((initialSubActivity?.targetSeconds ?: 1800) / 60).coerceAtLeast(1).toString())
    }
    var notes by remember { mutableStateOf(initialSubActivity?.notes.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialSubActivity == null) "Add Sub-Activity" else "Edit Sub-Activity") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name (e.g., Operating Systems, Finger Exercises)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("subactivity_name_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (Optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = targetMinText,
                    onValueChange = { targetMinText = it },
                    label = { Text("Session / Daily Target (minutes)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Default Notes / Checklist") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val targetSec = ((targetMinText.toIntOrNull() ?: 30).coerceIn(1, 1440)) * 60
                    onSave(
                        SubActivity(
                            id = initialSubActivity?.id.orEmpty(),
                            userId = initialSubActivity?.userId.orEmpty(),
                            categoryId = categoryId,
                            name = name.trim().ifBlank { "Sub-Activity" },
                            description = description.trim(),
                            iconName = initialSubActivity?.iconName ?: defaultIconName,
                            colorHex = initialSubActivity?.colorHex ?: defaultColorHex,
                            targetSeconds = targetSec,
                            notes = notes.trim(),
                            sortOrder = initialSubActivity?.sortOrder ?: defaultSortOrder,
                            status = initialSubActivity?.status ?: CategoryStatus.ACTIVE.name
                        )
                    )
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("save_subactivity_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualSessionDialog(
    category: ActivityCategory,
    subActivities: List<SubActivity>,
    todayDate: String,
    initialSubActivity: SubActivity? = null,
    onDismiss: () -> Unit,
    onSubmit: (dateString: String, subActivity: SubActivity?, durationSeconds: Int, notes: String) -> Unit
) {
    var minutesText by remember { mutableStateOf("30") }
    var dateText by remember { mutableStateOf(todayDate) }
    var notes by remember { mutableStateOf("") }
    var selectedSub by remember { mutableStateOf(initialSubActivity) }
    var subMenuOpen by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log ${category.name} Session") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = minutesText,
                    onValueChange = { minutesText = it },
                    label = { Text("Duration (minutes)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(15, 30, 45, 60).forEach { preset ->
                        FilledTonalButton(
                            onClick = { minutesText = preset.toString() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("${preset}m")
                        }
                    }
                }
                if (subActivities.isNotEmpty()) {
                    ExposedDropdownMenuBox(expanded = subMenuOpen, onExpandedChange = { subMenuOpen = it }) {
                        OutlinedTextField(
                            value = selectedSub?.name ?: "General ${category.name}",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Sub-Activity (Optional)") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = subMenuOpen) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = subMenuOpen, onDismissRequest = { subMenuOpen = false }) {
                            DropdownMenuItem(text = { Text("General ${category.name}") }, onClick = { selectedSub = null; subMenuOpen = false })
                            subActivities.forEach { sub ->
                                DropdownMenuItem(text = { Text(sub.name) }, onClick = { selectedSub = sub; subMenuOpen = false })
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = dateText,
                    onValueChange = { dateText = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (Optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val mins = (minutesText.toIntOrNull() ?: 30).coerceIn(1, 1440)
                    val cleanDate = if (Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(dateText.trim())) dateText.trim() else todayDate
                    onSubmit(cleanDate, selectedSub, mins * 60, notes.trim())
                }
            ) { Text("Log Session") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun DeleteCategoryDialog(
    category: ActivityCategory,
    onDismiss: () -> Unit,
    onArchiveInstead: () -> Unit,
    onDeleteConfirm: (retainSessions: Boolean) -> Unit
) {
    var retainSessions by remember { mutableStateOf(true) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete \"${category.name}\"?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Archiving preserves your focus analytics and sub-activities. If you delete permanently, choose whether to keep past session logs:",
                    style = MaterialTheme.typography.bodyMedium
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clickable { retainSessions = !retainSessions }
                ) {
                    Checkbox(checked = retainSessions, onCheckedChange = { retainSessions = it })
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (retainSessions) "Retain historical session logs in analytics"
                        else "Delete category AND all its session logs",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onDeleteConfirm(retainSessions) },
                colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
            ) { Text("Delete") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onArchiveInstead) { Text("Archive") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}
