package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.CalendarMath
import com.example.domain.DeterministicCalculator
import com.example.domain.StreakAndAnalyticsEngine
import com.example.model.CategoryStatus
import com.example.model.Goal
import com.example.model.GoalStatus
import com.example.model.TaskItem
import com.example.ui.components.CircularCompletionRing
import com.example.ui.components.GoalFlowCard
import com.example.ui.components.GoalTrackingRow
import com.example.ui.components.StatMetricTile
import com.example.ui.components.SyncStatusBadge
import com.example.ui.components.iconForName
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.viewmodel.GoalFlowUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    state: GoalFlowUiState.Ready,
    onQuickAddGoal: () -> Unit,
    onQuickAddTask: () -> Unit,
    onLogProgress: (Goal, Double, String, List<Int>) -> Unit,
    onToggleTask: (TaskItem) -> Unit,
    onOpenGuitarTracker: () -> Unit,
    onOpenDailyTracker: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenStudio: () -> Unit = {},
    onOpenCategory: (String) -> Unit = {}
) {
    val firstName = state.profile?.displayName?.substringBefore(" ")?.ifBlank { "there" } ?: "there"
    val activeGoals = state.goals.filter { it.resolvedStatus() == GoalStatus.ACTIVE }
    val todayApplicable = StreakAndAnalyticsEngine.applicableGoalsForDate(
        activeGoals,
        state.todayDate,
        state.settings.restDays
    )
    val todayTasks = state.tasks.filter { it.dueDate == state.todayDate || (!it.completed && it.dueDate < state.todayDate) }
    val todayFocusSeconds = DeterministicCalculator
        .completedSessionsForDate(state.recentSessions, state.todayDate)
        .sumOf { it.actualSeconds.coerceAtLeast(0) }
    val activeCategories = state.activityCategories.filter { it.resolvedStatus() == CategoryStatus.ACTIVE }
    val favoriteCategories = if (state.navigationPreferences.favoriteCategoryIds.isNotEmpty()) {
        val favSet = state.navigationPreferences.favoriteCategoryIds.toSet()
        activeCategories.filter { it.id in favSet }
    } else {
        activeCategories.take(4)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 840.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Welcome message, 2. Current date & Sync Status Badge
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Welcome back, $firstName",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = CalendarMath.prettyDate(state.todayDate),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (state.isDemo) {
                        Surface(
                            color = WarningAmber.copy(alpha = 0.16f),
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                text = "DEMO",
                                style = MaterialTheme.typography.labelSmall,
                                color = WarningAmber,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    SyncStatusBadge(
                        status = state.syncStatus,
                        lowDataMode = state.settings.lowDataMode
                    )
                }
            }
        }

        // 3. Today's progress & 4. Daily completion percentage
        item {
            GoalFlowCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularCompletionRing(
                        progress = (state.todaySummary.completionPercent / 100.0).toFloat(),
                        size = 86.dp,
                        progressColor = if (state.todaySummary.isPerfectDay) SuccessGreen else MaterialTheme.colorScheme.primary
                    ) {
                        Text(
                            text = "${state.todaySummary.completionPercent.toInt()}%",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Today's Progress", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(4.dp))
                        val subtitle = if (state.todaySummary.isRestDay) {
                            "Configured rest day — streak protected"
                        } else {
                            "${state.todaySummary.completedGoalsCount} of ${state.todaySummary.applicableGoalsCount} scheduled goals completed"
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(
                                onClick = onOpenDailyTracker,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("Full Daily Sheet")
                            }
                            OutlinedButton(
                                onClick = onOpenGuitarTracker,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Filled.MusicNote, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("${state.guitarAnalytics.todayMinutes.toInt()}m")
                            }
                        }
                    }
                }
            }
        }

        // Focus Studio Quick Summary & Pinned Categories
        item {
            GoalFlowCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Focus Studio", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${DeterministicCalculator.formatCompactDuration(todayFocusSeconds)} focused today across ${activeCategories.size} categories",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = onOpenStudio,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("dashboard_open_studio")
                    ) {
                        Icon(Icons.Filled.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Studio")
                    }
                }
                if (favoriteCategories.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        favoriteCategories.forEach { cat ->
                            AssistChip(
                                onClick = { onOpenCategory(cat.id) },
                                label = { Text(cat.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                leadingIcon = {
                                    Icon(
                                        iconForName(cat.iconName),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        // 7. Weekly overview, 8. Monthly progress, 9. Current streak, 10. Perfect days
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatMetricTile(
                    label = "Current Streak",
                    value = "${state.streakSummary.currentStreak}d",
                    subtitle = "Best: ${state.streakSummary.longestStreak}d",
                    accentColor = WarningAmber,
                    modifier = Modifier.weight(1f)
                )
                StatMetricTile(
                    label = "Perfect Days",
                    value = "${state.streakSummary.perfectDaysTotal}",
                    subtitle = "${state.streakSummary.totalActiveDays} active days",
                    accentColor = SuccessGreen,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (state.settings.showWeeklySummary) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatMetricTile(
                        label = "Weekly Overview",
                        value = "${state.streakSummary.weeklyConsistencyPercent.toInt()}%",
                        subtitle = "Mon–Sun consistency",
                        modifier = Modifier.weight(1f)
                    )
                    StatMetricTile(
                        label = "Monthly Progress",
                        value = "${state.streakSummary.monthlyConsistencyPercent.toInt()}%",
                        subtitle = "This month avg",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 11. Quick-add goal button & 12. Quick-add task button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onQuickAddGoal,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("dashboard_quick_add_goal")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Quick-Add Goal")
                }
                OutlinedButton(
                    onClick = onQuickAddTask,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("dashboard_quick_add_task")
                ) {
                    Icon(Icons.Filled.TaskAlt, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Quick-Add Task")
                }
            }
        }

        // 5. Active goals
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Active Goals (${activeGoals.size})",
                    style = MaterialTheme.typography.titleLarge
                )
                TextButton(onClick = onOpenDailyTracker) {
                    Text("View All")
                }
            }
        }

        if (todayApplicable.isEmpty()) {
            item {
                GoalFlowCard {
                    Text(
                        text = if (activeGoals.isEmpty()) "No active goals yet. Tap Quick-Add Goal to create your first habit or milestone."
                        else "No goals scheduled for today (Rest Day).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(todayApplicable.take(6), key = { it.id }) { goal ->
                val record = state.recordsByKey["${state.todayDate}_${goal.id}"]
                GoalTrackingRow(
                    goal = goal,
                    record = record,
                    isFutureDate = false,
                    onUpdateProgress = { actual, notes, checklist ->
                        onLogProgress(goal, actual, notes, checklist)
                    }
                )
            }
        }

        // 6. Today's tasks
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Today's Tasks (${todayTasks.size})", style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = onOpenTasks) { Text("Manage Tasks") }
            }
        }

        if (todayTasks.isEmpty()) {
            item {
                GoalFlowCard {
                    Text(
                        text = "No tasks due today. Use Quick-Add Task to plan an action item.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(todayTasks.take(5), key = { it.id }) { task ->
                GoalFlowCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { onToggleTask(task) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = if (task.completed) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                contentDescription = if (task.completed) "Completed" else "Complete task",
                                tint = if (task.completed) SuccessGreen else MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.titleMedium,
                                textDecoration = if (task.completed) TextDecoration.LineThrough else null,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${task.resolvedPriority().displayName} • Due ${CalendarMath.prettyDate(task.dueDate)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // 13. Recent activity
        if (state.settings.showRecentActivity) {
            item {
                Text("Recent Activity", style = MaterialTheme.typography.titleLarge)
            }
            if (state.recentActivity.isEmpty()) {
                item {
                    GoalFlowCard {
                        Text(
                            "Complete a habit or task to see your live activity log.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                item {
                    GoalFlowCard {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            state.recentActivity.take(6).forEach { act ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (act.isCompleted) Icons.Filled.WorkspacePremium else Icons.Filled.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = if (act.isCompleted) SuccessGreen else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(act.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(act.subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
