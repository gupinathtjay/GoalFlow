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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.CalendarMath
import com.example.domain.DeterministicCalculator
import com.example.model.ActivityCategory
import com.example.model.CategoryStatus
import com.example.model.SubActivity
import com.example.model.TimerSessionState
import com.example.ui.components.ActivityCategoryEditorDialog
import com.example.ui.components.CircularCompletionRing
import com.example.ui.components.DeleteCategoryDialog
import com.example.ui.components.GoalFlowCard
import com.example.ui.components.ManualSessionDialog
import com.example.ui.components.StatMetricTile
import com.example.ui.components.SyncStatusBadge
import com.example.ui.components.iconForName
import com.example.ui.components.parseHexColor
import com.example.ui.theme.DangerRed
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.viewmodel.GoalFlowUiState
import java.util.Locale

@Composable
fun ActivityStudioScreen(
    state: GoalFlowUiState.Ready,
    activeTimerElapsedSeconds: Long,
    onOpenCategory: (String) -> Unit,
    onOpenSessionHistory: () -> Unit,
    onSaveCategory: (ActivityCategory) -> Unit,
    onReorderCategories: (List<ActivityCategory>, Int, Int) -> Unit,
    onArchiveOrRestoreCategory: (ActivityCategory) -> Unit,
    onDeleteCategory: (String, Boolean) -> Unit,
    onStartTimer: (ActivityCategory, SubActivity?) -> Unit,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit,
    onUpdateTimerNotes: (String) -> Unit,
    onFinishTimer: (String?) -> Unit,
    onCancelTimer: () -> Unit,
    onLogManualSession: (ActivityCategory, String, Int, String) -> Unit
) {
    var statusFilter by remember { mutableStateOf(CategoryStatus.ACTIVE) }
    var editingCategory by remember { mutableStateOf<ActivityCategory?>(null) }
    var showCategoryEditor by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<ActivityCategory?>(null) }
    var manualCategory by remember { mutableStateOf<ActivityCategory?>(null) }

    val filteredCategories = remember(state.activityCategories, statusFilter) {
        state.activityCategories.filter { it.resolvedStatus() == statusFilter }.sortedBy { it.sortOrder }
    }
    val activeCategories = remember(state.activityCategories) {
        state.activityCategories.filter { it.resolvedStatus() == CategoryStatus.ACTIVE }.sortedBy { it.sortOrder }
    }

    val todaySessions = remember(state.recentSessions, state.todayDate) {
        DeterministicCalculator.completedSessionsForDate(state.recentSessions, state.todayDate)
    }
    val todayFocusedSec = remember(todaySessions, state.dailySummaries, state.todayDate) {
        val fromSummary = state.dailySummaries.firstOrNull { it.date == state.todayDate }?.totalFocusedSeconds
        maxOf(fromSummary ?: 0, todaySessions.sumOf { it.actualSeconds })
    }
    val todayTotalTargetSec = remember(activeCategories, state.activityTargets, state.todayDate) {
        activeCategories.sumOf {
            DeterministicCalculator.resolveEffectiveDailyTargetSeconds(it, state.activityTargets, state.todayDate)
        }
    }
    val todayPct = remember(todayFocusedSec, todayTotalTargetSec) {
        DeterministicCalculator.activityProgressPercent(todayFocusedSec, todayTotalTargetSec)
    }
    val todaySessionsCount = todaySessions.size
    val topCategoryName = remember(todaySessions, state.recentSessions) {
        val pool = if (todaySessions.isNotEmpty()) todaySessions else state.recentSessions
        pool.groupBy { it.categoryNameSnapshot }
            .maxByOrNull { (_, list) -> list.sumOf { it.actualSeconds } }
            ?.key ?: "—"
    }

    val weekKey = remember(state.todayDate) { CalendarMath.weekKey(state.todayDate) }
    val monthKey = remember(state.todayDate) { state.todayDate.take(7) }
    val weeklySec = remember(state.weeklySummaries, weekKey, state.recentSessions, state.todayDate) {
        val fromDoc = state.weeklySummaries.firstOrNull { it.weekKey == weekKey }?.totalFocusedSeconds
        val weekDates = CalendarMath.weekDatesMondayToSunday(state.todayDate).toSet()
        val fromRecent = state.recentSessions.filter { it.date in weekDates && it.status != TimerSessionState.CANCELLED.name }
            .sumOf { it.actualSeconds }
        maxOf(fromDoc ?: 0, fromRecent)
    }
    val monthlySec = remember(state.monthlySummaries, monthKey, state.recentSessions) {
        val fromDoc = state.monthlySummaries.firstOrNull { it.monthKey == monthKey }?.totalFocusedSeconds
        val fromRecent = state.recentSessions.filter { it.date.startsWith(monthKey) && it.status != TimerSessionState.CANCELLED.name }
            .sumOf { it.actualSeconds }
        maxOf(fromDoc ?: 0, fromRecent)
    }

    val todaySecByCat = remember(todaySessions) {
        todaySessions.groupBy { it.categoryId }.mapValues { (_, list) -> list.sumOf { it.actualSeconds } }
    }

    val activeTimer = state.activeTimer
    val timerRunningOrPaused = activeTimer != null &&
        (activeTimer.resolvedState() == TimerSessionState.RUNNING || activeTimer.resolvedState() == TimerSessionState.PAUSED)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 840.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Activity Studio", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Universal focus timer, unlimited categories & deep analytics",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                SyncStatusBadge(status = state.syncStatus, lowDataMode = state.settings.lowDataMode)
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { editingCategory = null; showCategoryEditor = true },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("studio_add_category_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("New Category")
                }
                OutlinedButton(
                    onClick = onOpenSessionHistory,
                    modifier = Modifier.height(48.dp).testTag("studio_session_history_button")
                ) {
                    Icon(Icons.Filled.History, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("History")
                }
            }
        }

        // Studio Daily Summary Ring Card
        item {
            GoalFlowCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularCompletionRing(
                        progress = (todayPct / 100.0).toFloat(),
                        size = 92.dp,
                        progressColor = if (todayPct >= 100.0) SuccessGreen else MaterialTheme.colorScheme.primary
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${todayPct.toInt()}%", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text("target", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Today's Focus", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "${DeterministicCalculator.formatCompactDuration(todayFocusedSec)} / ${DeterministicCalculator.formatCompactDuration(todayTotalTargetSec)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "$todaySessionsCount sessions today • Top: $topCategoryName",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Weekly & Monthly Focus KPIs
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatMetricTile(
                    label = "Weekly Focus",
                    value = String.format(Locale.US, "%.1fh", weeklySec / 3600.0),
                    subtitle = DeterministicCalculator.formatCompactDuration(weeklySec),
                    modifier = Modifier.weight(1f)
                )
                StatMetricTile(
                    label = "Monthly Focus",
                    value = String.format(Locale.US, "%.1fh", monthlySec / 3600.0),
                    subtitle = DeterministicCalculator.formatCompactDuration(monthlySec),
                    accentColor = SuccessGreen,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Active Cross-Device Focus Timer Console
        if (timerRunningOrPaused && activeTimer != null) {
            item {
                var notesDraft by remember(activeTimer.notes, activeTimer.revision) { mutableStateOf(activeTimer.notes) }
                val isPaused = activeTimer.resolvedState() == TimerSessionState.PAUSED
                GoalFlowCard(borderColor = MaterialTheme.colorScheme.primary) {
                    Text(
                        text = "ACTIVE CROSS-DEVICE TIMER",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = listOfNotNull(activeTimer.categoryNameSnapshot, activeTimer.subActivityNameSnapshot).joinToString(" • "),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = DeterministicCalculator.formatDurationClock(activeTimerElapsedSeconds),
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = notesDraft,
                        onValueChange = { notesDraft = it },
                        label = { Text("Session Notes") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (isPaused) {
                            Button(
                                onClick = onResumeTimer,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("studio_timer_resume")
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Resume")
                            }
                        } else {
                            FilledTonalButton(
                                onClick = {
                                    onUpdateTimerNotes(notesDraft)
                                    onPauseTimer()
                                },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("studio_timer_pause")
                            ) {
                                Icon(Icons.Filled.Pause, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Pause")
                            }
                        }
                        Button(
                            onClick = { onFinishTimer(notesDraft) },
                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("studio_timer_finish")
                        ) {
                            Icon(Icons.Filled.Stop, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Finish")
                        }
                        IconButton(
                            onClick = onCancelTimer,
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("studio_timer_cancel")
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Cancel timer", tint = DangerRed)
                        }
                    }
                }
            }
        }

        // Category Filter Chips
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Categories (${filteredCategories.size})", style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CategoryStatus.entries.forEach { st ->
                        FilterChip(
                            selected = statusFilter == st,
                            onClick = { statusFilter = st },
                            label = { Text(st.displayName) }
                        )
                    }
                }
            }
        }

        if (filteredCategories.isEmpty()) {
            item {
                GoalFlowCard {
                    Text(
                        text = if (statusFilter == CategoryStatus.ACTIVE) {
                            "No active categories yet. Tap New Category to create Study, Coding, Meditation, Guitar, or any custom activity."
                        } else {
                            "No archived categories."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            itemsIndexed(filteredCategories, key = { _, c -> c.id }) { index, category ->
                val accent = parseHexColor(category.colorHex)
                val todayCatSec = todaySecByCat[category.id] ?: 0
                val targetSec = DeterministicCalculator.resolveEffectiveDailyTargetSeconds(category, state.activityTargets, state.todayDate)
                val catPct = DeterministicCalculator.activityProgressPercent(todayCatSec, targetSec)
                val remaining = DeterministicCalculator.remainingTargetSeconds(todayCatSec, targetSec)
                val isThisTimerActive = timerRunningOrPaused && activeTimer?.categoryId == category.id

                GoalFlowCard(
                    onClick = { onOpenCategory(category.id) },
                    borderColor = if (isThisTimerActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.testTag("studio_category_card_${category.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(iconForName(category.iconName), contentDescription = category.name, tint = accent)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(category.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = "${DeterministicCalculator.formatCompactDuration(todayCatSec)} / ${DeterministicCalculator.formatCompactDuration(targetSec)} • ${catPct.toInt()}%",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (remaining > 0) {
                                Text(
                                    text = "${DeterministicCalculator.formatCompactDuration(remaining)} remaining today",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarningAmber
                                )
                            } else if (targetSec > 0) {
                                Text(
                                    text = "Daily target complete!",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SuccessGreen
                                )
                            }
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Open category details")
                    }

                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { (catPct / 100.0).toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(999.dp)),
                        color = if (catPct >= 100.0) SuccessGreen else accent,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (category.resolvedStatus() == CategoryStatus.ACTIVE) {
                                FilledTonalButton(
                                    onClick = { onStartTimer(category, null) },
                                    enabled = !timerRunningOrPaused,
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("start_timer_${category.id}")
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isThisTimerActive) "Active" else "Start")
                                }
                                TextButton(
                                    onClick = { manualCategory = category },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text("+ Log")
                                }
                            }
                        }
                        Row {
                            IconButton(
                                onClick = { onReorderCategories(filteredCategories, index, -1) },
                                enabled = index > 0
                            ) {
                                Icon(Icons.Filled.ArrowUpward, contentDescription = "Move up")
                            }
                            IconButton(
                                onClick = { onReorderCategories(filteredCategories, index, 1) },
                                enabled = index < filteredCategories.lastIndex
                            ) {
                                Icon(Icons.Filled.ArrowDownward, contentDescription = "Move down")
                            }
                            IconButton(onClick = { editingCategory = category; showCategoryEditor = true }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit category")
                            }
                            IconButton(onClick = { onArchiveOrRestoreCategory(category) }) {
                                Icon(
                                    if (category.resolvedStatus() == CategoryStatus.ARCHIVED) Icons.Filled.Restore else Icons.Filled.Archive,
                                    contentDescription = if (category.resolvedStatus() == CategoryStatus.ARCHIVED) "Restore" else "Archive"
                                )
                            }
                            IconButton(onClick = { deleteCandidate = category }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete category", tint = DangerRed)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCategoryEditor) {
        ActivityCategoryEditorDialog(
            initialCategory = editingCategory,
            goals = state.goals,
            defaultSortOrder = state.activityCategories.size,
            todayDate = state.todayDate,
            onDismiss = { showCategoryEditor = false },
            onSave = { cat ->
                onSaveCategory(cat)
                showCategoryEditor = false
            }
        )
    }

    manualCategory?.let { cat ->
        ManualSessionDialog(
            category = cat,
            subActivities = emptyList(),
            todayDate = state.todayDate,
            onDismiss = { manualCategory = null },
            onSubmit = { dateStr, _, durationSec, notes ->
                onLogManualSession(cat, dateStr, durationSec, notes)
                manualCategory = null
            }
        )
    }

    deleteCandidate?.let { cat ->
        DeleteCategoryDialog(
            category = cat,
            onDismiss = { deleteCandidate = null },
            onArchiveInstead = {
                onArchiveOrRestoreCategory(cat)
                deleteCandidate = null
            },
            onDeleteConfirm = { retain ->
                onDeleteCategory(cat.id, retain)
                deleteCandidate = null
            }
        )
    }
}
