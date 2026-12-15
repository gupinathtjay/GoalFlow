package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.CalendarMath
import com.example.domain.DeterministicCalculator
import com.example.model.ActivityCategory
import com.example.model.ActivitySession
import com.example.model.CategoryStatus
import com.example.model.SubActivity
import com.example.model.TimerSessionState
import com.example.ui.components.CircularCompletionRing
import com.example.ui.components.GoalFlowCard
import com.example.ui.components.ManualSessionDialog
import com.example.ui.components.StatMetricTile
import com.example.ui.components.SubActivityEditorDialog
import com.example.ui.components.iconForName
import com.example.ui.components.parseHexColor
import com.example.ui.theme.DangerRed
import com.example.ui.theme.SuccessGreen
import com.example.viewmodel.GoalFlowUiState
import java.util.Locale

@Composable
fun CategoryDetailScreen(
    state: GoalFlowUiState.Ready,
    categoryId: String,
    subActivities: List<SubActivity>,
    onObserveCategory: (String) -> Unit,
    onStartTimer: (ActivityCategory, SubActivity?) -> Unit,
    onLogManualSession: (ActivityCategory, SubActivity?, String, Int, String) -> Unit,
    onUpdateDailyTargetSeconds: (ActivityCategory, Int) -> Unit,
    onSaveSubActivity: (SubActivity) -> Unit,
    onReorderSubActivities: (String, List<SubActivity>, Int, Int) -> Unit,
    onArchiveOrRestoreSubActivity: (SubActivity) -> Unit,
    onDeleteSubActivity: (String, String) -> Unit,
    onOpenFilteredHistory: (String) -> Unit
) {
    LaunchedEffect(categoryId) {
        onObserveCategory(categoryId)
    }

    val category = state.activityCategories.firstOrNull { it.id == categoryId }
    if (category == null) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text("Category not found or deleted.", style = MaterialTheme.typography.titleMedium)
        }
        return
    }

    val accent = parseHexColor(category.colorHex)
    val effectiveTargetSec = DeterministicCalculator.resolveEffectiveDailyTargetSeconds(category, state.activityTargets, state.todayDate)
    val catSessions = remember(state.recentSessions, categoryId) {
        state.recentSessions.filter { it.categoryId == categoryId && it.status != TimerSessionState.CANCELLED.name }
    }
    val todaySec = remember(catSessions, state.todayDate) {
        catSessions.filter { it.date == state.todayDate }.sumOf { it.actualSeconds }
    }
    val pct = DeterministicCalculator.activityProgressPercent(todaySec, effectiveTargetSec)
    val remaining = DeterministicCalculator.remainingTargetSeconds(todaySec, effectiveTargetSec)

    val weekDates = remember(state.todayDate) { CalendarMath.weekDatesMondayToSunday(state.todayDate).toSet() }
    val weekSec = remember(catSessions, weekDates) { catSessions.filter { it.date in weekDates }.sumOf { it.actualSeconds } }
    val monthPrefix = state.todayDate.take(7)
    val monthSec = remember(catSessions, monthPrefix) { catSessions.filter { it.date.startsWith(monthPrefix) }.sumOf { it.actualSeconds } }

    var subFilter by remember { mutableStateOf(CategoryStatus.ACTIVE) }
    val filteredSubs = remember(subActivities, subFilter) {
        subActivities.filter { it.resolvedStatus() == subFilter }.sortedBy { it.sortOrder }
    }

    var editingSub by remember { mutableStateOf<SubActivity?>(null) }
    var showSubEditor by remember { mutableStateOf(false) }
    var showManualDialog by remember { mutableStateOf(false) }
    var manualSubTarget by remember { mutableStateOf<SubActivity?>(null) }
    var showTargetEditor by remember { mutableStateOf(false) }

    val timerActive = state.activeTimer?.let {
        it.resolvedState() == TimerSessionState.RUNNING || it.resolvedState() == TimerSessionState.PAUSED
    } == true

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 840.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Overview Card
        item {
            GoalFlowCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularCompletionRing(
                        progress = (pct / 100.0).toFloat(),
                        size = 90.dp,
                        progressColor = if (pct >= 100.0) SuccessGreen else accent
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${pct.toInt()}%", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text("today", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(iconForName(category.iconName), contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(category.name, style = MaterialTheme.typography.headlineSmall)
                        }
                        if (category.description.isNotBlank()) {
                            Text(category.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${DeterministicCalculator.formatCompactDuration(todaySec)} / ${DeterministicCalculator.formatCompactDuration(effectiveTargetSec)} (${DeterministicCalculator.formatCompactDuration(remaining)} left)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (remaining == 0 && effectiveTargetSec > 0) SuccessGreen else MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onStartTimer(category, null) },
                        enabled = !timerActive,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("detail_start_timer")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Start Timer")
                    }
                    OutlinedButton(
                        onClick = { manualSubTarget = null; showManualDialog = true },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("+ Manual")
                    }
                    OutlinedButton(
                        onClick = { showTargetEditor = true },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Target")
                    }
                }
            }
        }

        // Weekly / Monthly Stats
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatMetricTile(
                    label = "This Week",
                    value = DeterministicCalculator.formatCompactDuration(weekSec),
                    subtitle = String.format(Locale.US, "%.1f hours", weekSec / 3600.0),
                    accentColor = accent,
                    modifier = Modifier.weight(1f)
                )
                StatMetricTile(
                    label = "This Month",
                    value = DeterministicCalculator.formatCompactDuration(monthSec),
                    subtitle = "${catSessions.count { it.date.startsWith(monthPrefix) }} sessions",
                    accentColor = SuccessGreen,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Sub-Activities Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Sub-Activities (${filteredSubs.size})", style = MaterialTheme.typography.titleLarge)
                Button(
                    onClick = { editingSub = null; showSubEditor = true },
                    modifier = Modifier.testTag("add_subactivity_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Add")
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CategoryStatus.entries.forEach { st ->
                    FilterChip(
                        selected = subFilter == st,
                        onClick = { subFilter = st },
                        label = { Text(st.displayName) }
                    )
                }
            }
        }

        if (filteredSubs.isEmpty()) {
            item {
                GoalFlowCard {
                    Text(
                        "No ${subFilter.displayName.lowercase()} sub-activities yet. Add topics, drills, or modules to track sessions at sub-activity level.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            itemsIndexed(filteredSubs, key = { _, s -> s.id }) { idx, sub ->
                val subTodaySec = catSessions.filter { it.date == state.todayDate && it.subActivityId == sub.id }
                    .sumOf { it.actualSeconds }
                GoalFlowCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(iconForName(sub.iconName), contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(sub.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Today: ${DeterministicCalculator.formatCompactDuration(subTodaySec)} • Target: ${DeterministicCalculator.formatCompactDuration(sub.targetSeconds)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (sub.resolvedStatus() == CategoryStatus.ACTIVE) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilledTonalButton(
                                    onClick = { onStartTimer(category, sub) },
                                    enabled = !timerActive,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Focus")
                                }
                                TextButton(onClick = { manualSubTarget = sub; showManualDialog = true }) {
                                    Text("+ Log")
                                }
                            }
                        } else {
                            Spacer(Modifier.width(1.dp))
                        }
                        Row {
                            IconButton(
                                onClick = { onReorderSubActivities(categoryId, filteredSubs, idx, -1) },
                                enabled = idx > 0
                            ) { Icon(Icons.Filled.ArrowUpward, contentDescription = "Move up") }
                            IconButton(
                                onClick = { onReorderSubActivities(categoryId, filteredSubs, idx, 1) },
                                enabled = idx < filteredSubs.lastIndex
                            ) { Icon(Icons.Filled.ArrowDownward, contentDescription = "Move down") }
                            IconButton(onClick = { editingSub = sub; showSubEditor = true }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit sub-activity")
                            }
                            IconButton(onClick = { onArchiveOrRestoreSubActivity(sub) }) {
                                Icon(
                                    if (sub.resolvedStatus() == CategoryStatus.ARCHIVED) Icons.Filled.Restore else Icons.Filled.Archive,
                                    contentDescription = "Archive or restore"
                                )
                            }
                            IconButton(onClick = { onDeleteSubActivity(categoryId, sub.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete sub-activity", tint = DangerRed)
                            }
                        }
                    }
                }
            }
        }

        // Filtered Session History Preview
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Recent ${category.name} Sessions", style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = { onOpenFilteredHistory(categoryId) }) {
                    Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("View All")
                }
            }
        }
        if (catSessions.isEmpty()) {
            item {
                GoalFlowCard {
                    Text(
                        "No sessions logged for ${category.name} yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(catSessions.take(15), key = { it.id }) { sess ->
                SessionCompactRow(session = sess)
            }
        }
    }

    if (showSubEditor) {
        SubActivityEditorDialog(
            categoryId = categoryId,
            defaultColorHex = category.colorHex,
            defaultIconName = category.iconName,
            initialSubActivity = editingSub,
            defaultSortOrder = subActivities.size,
            onDismiss = { showSubEditor = false },
            onSave = { sub ->
                onSaveSubActivity(sub)
                showSubEditor = false
            }
        )
    }

    if (showManualDialog) {
        ManualSessionDialog(
            category = category,
            subActivities = subActivities.filter { it.resolvedStatus() == CategoryStatus.ACTIVE },
            todayDate = state.todayDate,
            initialSubActivity = manualSubTarget,
            onDismiss = { showManualDialog = false },
            onSubmit = { dateStr, sub, sec, notes ->
                onLogManualSession(category, sub, dateStr, sec, notes)
                showManualDialog = false
            }
        )
    }

    if (showTargetEditor) {
        var minInput by remember { mutableStateOf((effectiveTargetSec / 60).coerceAtLeast(1).toString()) }
        AlertDialog(
            onDismissRequest = { showTargetEditor = false },
            title = { Text("Update ${category.name} Daily Target") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Changes take effect starting today (${state.todayDate}). Historical progress calculations remain preserved.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = minInput,
                        onValueChange = { minInput = it },
                        label = { Text("Daily Target (minutes)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val mins = (minInput.toIntOrNull() ?: 30).coerceIn(1, 1440)
                    onUpdateDailyTargetSeconds(category, mins * 60)
                    showTargetEditor = false
                }) { Text("Save Target") }
            },
            dismissButton = { TextButton(onClick = { showTargetEditor = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun SessionCompactRow(session: ActivitySession) {
    GoalFlowCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = listOfNotNull(
                        session.categoryNameSnapshot,
                        session.subActivityNameSnapshot?.takeIf { it.isNotBlank() }
                    ).joinToString(" • "),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = CalendarMath.prettyDate(session.date) + if (session.manualEntry) " • Manual" else " • Timer",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (session.notes.isNotBlank()) {
                    Text(session.notes, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text(
                text = DeterministicCalculator.formatCompactDuration(session.actualSeconds),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
