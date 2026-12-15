package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.CalendarDayState
import com.example.domain.CalendarMath
import com.example.domain.StreakAndAnalyticsEngine
import com.example.model.Goal
import com.example.model.GoalStatus
import com.example.model.WeeklyPlan
import com.example.model.YearlyPlan
import com.example.ui.components.GoalFlowCard
import com.example.ui.components.GoalTrackingRow
import com.example.ui.components.MonthlyProgressBarChart
import com.example.ui.components.StatMetricTile
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.viewmodel.GoalFlowUiState

enum class PlannerTab(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly"),
    CALENDAR("Calendar")
}

@Composable
fun PlannersHubScreen(
    state: GoalFlowUiState.Ready,
    selectedDate: String,
    initialTab: PlannerTab = PlannerTab.DAILY,
    onSelectDate: (String) -> Unit,
    onLogProgress: (String, Goal, Double, String, List<Int>) -> Unit,
    onSaveWeeklyPlan: (WeeklyPlan) -> Unit,
    onSaveYearlyPlan: (YearlyPlan) -> Unit,
    onQuickAddGoal: () -> Unit
) {
    var currentTab by remember(initialTab) { mutableStateOf(initialTab) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 900.dp)
    ) {
        ScrollableTabRow(
            selectedTabIndex = currentTab.ordinal,
            edgePadding = 16.dp
        ) {
            PlannerTab.entries.forEach { tab ->
                Tab(
                    selected = currentTab == tab,
                    onClick = { currentTab = tab },
                    text = { Text(tab.label) },
                    modifier = Modifier.testTag("planner_tab_${tab.name.lowercase()}")
                )
            }
        }

        when (currentTab) {
            PlannerTab.DAILY -> DailyTrackerView(
                state = state,
                selectedDate = selectedDate,
                onSelectDate = onSelectDate,
                onLogProgress = onLogProgress
            )
            PlannerTab.WEEKLY -> WeeklyPlannerView(
                state = state,
                selectedDate = selectedDate,
                onSelectDate = {
                    onSelectDate(it)
                    currentTab = PlannerTab.DAILY
                },
                onSaveWeeklyPlan = onSaveWeeklyPlan
            )
            PlannerTab.MONTHLY -> MonthlyPlannerView(
                state = state,
                selectedDate = selectedDate,
                onSelectDate = {
                    onSelectDate(it)
                    currentTab = PlannerTab.DAILY
                }
            )
            PlannerTab.YEARLY -> YearlyPlannerView(
                state = state,
                onSaveYearlyPlan = onSaveYearlyPlan,
                onQuickAddGoal = onQuickAddGoal
            )
            PlannerTab.CALENDAR -> CalendarHistoryView(
                state = state,
                selectedDate = selectedDate,
                onOpenDayInTracker = {
                    onSelectDate(it)
                    currentTab = PlannerTab.DAILY
                }
            )
        }
    }
}

@Composable
fun DailyTrackerView(
    state: GoalFlowUiState.Ready,
    selectedDate: String,
    onSelectDate: (String) -> Unit,
    onLogProgress: (String, Goal, Double, String, List<Int>) -> Unit
) {
    val isFuture = CalendarMath.isFutureDate(selectedDate, state.todayDate)
    val daySummary = remember(selectedDate, state.todayDate, state.goals, state.recordsByKey, state.settings) {
        StreakAndAnalyticsEngine.evaluateDay(selectedDate, state.todayDate, state.goals, state.recordsByKey, state.settings)
    }
    val applicableGoals = remember(selectedDate, state.goals, state.settings.restDays) {
        StreakAndAnalyticsEngine.applicableGoalsForDate(state.goals, selectedDate, state.settings.restDays)
    }
    val historicalRecords = remember(selectedDate, state.records, applicableGoals) {
        val activeIds = applicableGoals.map { it.id }.toSet()
        state.records.filter { it.date == selectedDate && it.goalId !in activeIds }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GoalFlowCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = { onSelectDate(CalendarMath.addDays(selectedDate, -1)) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous day")
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(CalendarMath.prettyDate(selectedDate), style = MaterialTheme.typography.titleLarge)
                        val subtitle = when {
                            isFuture -> "Future date (not marked missed)"
                            daySummary.isRestDay -> "Configured Rest Day"
                            daySummary.isPerfectDay -> "Perfect Day • 100%"
                            else -> "${daySummary.completedGoalsCount}/${daySummary.applicableGoalsCount} completed • ${daySummary.completionPercent.toInt()}%"
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (daySummary.isPerfectDay) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { onSelectDate(CalendarMath.addDays(selectedDate, 1)) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next day")
                    }
                }
                if (selectedDate != state.todayDate) {
                    Spacer(Modifier.height(6.dp))
                    TextButton(
                        onClick = { onSelectDate(state.todayDate) },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Icon(Icons.Filled.Today, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Jump to Today")
                    }
                }
            }
        }

        if (applicableGoals.isEmpty()) {
            item {
                GoalFlowCard {
                    Text(
                        text = if (daySummary.isRestDay) "Rest Day configured for ${CalendarMath.shortDayName(CalendarMath.isoDayOfWeek(selectedDate))}. Habits won't penalize your streak."
                        else "No active goals scheduled for ${CalendarMath.prettyDate(selectedDate)}.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(applicableGoals, key = { it.id }) { goal ->
                val rec = state.recordsByKey["${selectedDate}_${goal.id}"]
                GoalTrackingRow(
                    goal = goal,
                    record = rec,
                    isFutureDate = isFuture,
                    onUpdateProgress = { actual, notes, checklist ->
                        onLogProgress(selectedDate, goal, actual, notes, checklist)
                    }
                )
            }
        }

        if (historicalRecords.isNotEmpty()) {
            item {
                Text("Archived / Historical Entries on This Day", style = MaterialTheme.typography.titleMedium)
            }
            items(historicalRecords, key = { it.id }) { rec ->
                GoalFlowCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rec.goalTitleSnapshot, style = MaterialTheme.typography.titleMedium)
                            if (rec.notes.isNotBlank()) {
                                Text(rec.notes, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Text(
                            text = "${rec.actualValue.toInt()} / ${rec.targetValue.toInt()}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (rec.completed) SuccessGreen else MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WeeklyPlannerView(
    state: GoalFlowUiState.Ready,
    selectedDate: String,
    onSelectDate: (String) -> Unit,
    onSaveWeeklyPlan: (WeeklyPlan) -> Unit
) {
    val weekDates = remember(selectedDate) { CalendarMath.weekDatesMondayToSunday(selectedDate) }
    val weekKey = remember(selectedDate) { CalendarMath.weekKey(selectedDate) }
    val existingPlan = state.weeklyPlans.firstOrNull { it.weekKey == weekKey }
    var reflectionText by remember(weekKey, existingPlan?.reflection) {
        mutableStateOf(existingPlan?.reflection.orEmpty())
    }

    val activeGoals = state.goals.filter { it.resolvedStatus() == GoalStatus.ACTIVE }
    val weekPerf = remember(activeGoals, state.records, weekDates, state.todayDate) {
        StreakAndAnalyticsEngine.computeGoalPerformance(activeGoals, state.records, weekDates, state.todayDate)
    }
    val improving = weekPerf.filter { it.completionRate >= 70.0 }.sortedByDescending { it.completionRate }
    val needsAttention = weekPerf.filter { it.completionRate < 70.0 }.sortedBy { it.completionRate }
    val weekTasks = state.tasks.filter { it.dueDate in weekDates.first()..weekDates.last() }

    val weekSummaries = weekDates.map {
        StreakAndAnalyticsEngine.evaluateDay(it, state.todayDate, state.goals, state.recordsByKey, state.settings)
    }
    val validSummaries = weekSummaries.filter { it.date <= state.todayDate && !it.isRestDay && it.applicableGoalsCount > 0 }
    val weekAvg = if (validSummaries.isEmpty()) 0.0 else validSummaries.map { it.completionPercent }.average()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GoalFlowCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Week $weekKey", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "${CalendarMath.prettyDate(weekDates.first())} – ${CalendarMath.prettyDate(weekDates.last())}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        "${weekAvg.toInt()}%",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    weekSummaries.forEach { sum ->
                        val bg = when (sum.dayState) {
                            CalendarDayState.PERFECT -> SuccessGreen.copy(alpha = 0.2f)
                            CalendarDayState.COMPLETED -> ElectricBlue.copy(alpha = 0.2f)
                            CalendarDayState.PARTIAL -> WarningAmber.copy(alpha = 0.2f)
                            CalendarDayState.MISSED -> DangerRed.copy(alpha = 0.16f)
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(bg)
                                .clickable { onSelectDate(sum.date) }
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                CalendarMath.shortDayName(CalendarMath.isoDayOfWeek(sum.date)).take(3),
                                style = MaterialTheme.typography.labelSmall
                            )
                            Text(
                                sum.date.takeLast(2),
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                if (sum.dayState == CalendarDayState.FUTURE) "—" else "${sum.completionPercent.toInt()}%",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GoalFlowCard(modifier = Modifier.weight(1f)) {
                    Text("Improving", style = MaterialTheme.typography.titleMedium, color = SuccessGreen)
                    Spacer(Modifier.height(6.dp))
                    if (improving.isEmpty()) {
                        Text("Log consistent days to unlock highlights.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        improving.take(4).forEach {
                            Text("• ${it.title} (${it.completionRate.toInt()}%)", style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                GoalFlowCard(modifier = Modifier.weight(1f)) {
                    Text("Needs Attention", style = MaterialTheme.typography.titleMedium, color = WarningAmber)
                    Spacer(Modifier.height(6.dp))
                    if (needsAttention.isEmpty()) {
                        Text("Everything is on track!", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        needsAttention.take(4).forEach {
                            Text("• ${it.title} (${it.completionRate.toInt()}%)", style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        item {
            GoalFlowCard {
                Text("Weekly Tasks (${weekTasks.count { it.completed }}/${weekTasks.size} done)", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                if (weekTasks.isEmpty()) {
                    Text("No tasks scheduled this week.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    weekTasks.forEach { t ->
                        Text(
                            text = "${if (t.completed) "✓" else "○"} ${t.title} (${t.dueDate})",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }
        }

        item {
            GoalFlowCard {
                Text("Weekly Reflection", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = reflectionText,
                    onValueChange = { reflectionText = it },
                    label = { Text("Wins, blockers & adjustments for next week") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        onSaveWeeklyPlan(
                            WeeklyPlan(
                                id = weekKey,
                                userId = state.userId,
                                weekKey = weekKey,
                                reflection = reflectionText.trim(),
                                focusGoalIds = activeGoals.take(5).map { it.id }
                            )
                        )
                    },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Reflection")
                }
            }
        }
    }
}

@Composable
fun MonthlyPlannerView(
    state: GoalFlowUiState.Ready,
    selectedDate: String,
    onSelectDate: (String) -> Unit
) {
    val parsed = CalendarMath.parseYearMonthDay(selectedDate) ?: Triple(2026, 12, 1)
    var year by remember { mutableIntStateOf(parsed.first) }
    var month by remember { mutableIntStateOf(parsed.second) }

    val dates = remember(year, month) { CalendarMath.datesInMonth(year, month) }
    val summaries = remember(dates, state.todayDate, state.goals, state.recordsByKey, state.settings) {
        dates.map {
            StreakAndAnalyticsEngine.evaluateDay(it, state.todayDate, state.goals, state.recordsByKey, state.settings)
        }
    }
    val pastOrToday = summaries.filter { it.date <= state.todayDate && !it.isRestDay && it.applicableGoalsCount > 0 }
    val monthPct = if (pastOrToday.isEmpty()) 0.0 else pastOrToday.map { it.completionPercent }.average()
    val completedGoalsCount = summaries.sumOf { it.completedGoalsCount }
    val missedGoalsCount = summaries.sumOf { it.missedGoalsCount }
    val perfectDaysCount = summaries.count { it.isPerfectDay }

    val activeGoals = state.goals.filter { it.resolvedStatus() == GoalStatus.ACTIVE }
    val monthGoalStats = remember(activeGoals, state.records, dates, state.todayDate) {
        StreakAndAnalyticsEngine.computeGoalPerformance(activeGoals, state.records, dates, state.todayDate)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GoalFlowCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        if (month == 1) { month = 12; year-- } else month--
                    }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${CalendarMath.monthName(month)} $year", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "${CalendarMath.daysInMonth(year, month)} days${if (month == 2 && CalendarMath.isLeapYear(year)) " (Leap Year)" else ""}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = {
                        if (month == 12) { month = 1; year++ } else month++
                    }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (1..12).forEach { m ->
                        FilterChip(
                            selected = month == m,
                            onClick = { month = m },
                            label = { Text(CalendarMath.shortMonthName(m)) }
                        )
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatMetricTile(
                    label = "Monthly Score",
                    value = "${monthPct.toInt()}%",
                    subtitle = "$perfectDaysCount perfect days",
                    modifier = Modifier.weight(1f)
                )
                StatMetricTile(
                    label = "Completed / Missed",
                    value = "$completedGoalsCount",
                    subtitle = "$missedGoalsCount missed",
                    accentColor = SuccessGreen,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            CalendarMonthGridCard(
                year = year,
                month = month,
                summaries = summaries,
                selectedDate = selectedDate,
                onDateClick = onSelectDate
            )
        }

        item {
            GoalFlowCard {
                Text("Monthly Goal Targets (${CalendarMath.shortMonthName(month)})", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                if (monthGoalStats.isEmpty()) {
                    Text("No active goals yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        monthGoalStats.forEach { stat ->
                            Column {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(stat.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    Text("${stat.completionRate.toInt()}%", style = MaterialTheme.typography.labelLarge)
                                }
                                LinearProgressIndicator(
                                    progress = { (stat.completionRate / 100.0).toFloat().coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun YearlyPlannerView(
    state: GoalFlowUiState.Ready,
    onSaveYearlyPlan: (YearlyPlan) -> Unit,
    onQuickAddGoal: () -> Unit
) {
    val currentYear = CalendarMath.parseYearMonthDay(state.todayDate)?.first ?: 2026
    var selectedYear by remember { mutableIntStateOf(currentYear) }

    val existingPlan = state.yearlyPlans.firstOrNull { it.year == selectedYear }
    var focusTheme by remember(selectedYear, existingPlan?.focusTheme) {
        mutableStateOf(existingPlan?.focusTheme.orEmpty())
    }
    var yearlyNotes by remember(selectedYear, existingPlan?.notes) {
        mutableStateOf(existingPlan?.notes.orEmpty())
    }

    val breakdowns = remember(selectedYear, state.todayDate, state.goals, state.records, state.settings) {
        StreakAndAnalyticsEngine.computeMonthlyBreakdownsForYear(
            selectedYear, state.todayDate, state.goals, state.records, state.settings
        )
    }
    val yearDates = remember(selectedYear) {
        (1..12).flatMap { CalendarMath.datesInMonth(selectedYear, it) }
    }
    val goalStats = remember(state.goals, state.records, yearDates, state.todayDate) {
        StreakAndAnalyticsEngine.computeGoalPerformance(state.goals, state.records, yearDates, state.todayDate)
    }
    val activeMonths = breakdowns.filter { it.completedEntries > 0 || it.missedEntries > 0 }
    val overallPct = if (activeMonths.isEmpty()) 0.0 else activeMonths.map { it.completionPercent }.average()
    val completedGoalsCount = state.goals.count { it.resolvedStatus() == GoalStatus.COMPLETED }
    val remainingGoalsCount = state.goals.count { it.resolvedStatus() == GoalStatus.ACTIVE }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GoalFlowCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { selectedYear-- }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous year")
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$selectedYear Yearly Overview", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Overall: ${overallPct.toInt()}% • $completedGoalsCount completed • $remainingGoalsCount active",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { selectedYear++ }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next year")
                    }
                }
            }
        }

        item {
            GoalFlowCard {
                Text("January – December Progress", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                MonthlyProgressBarChart(months = breakdowns)
            }
        }

        item {
            GoalFlowCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Yearly Goal Breakdown", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = onQuickAddGoal) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Goal")
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (state.goals.isEmpty()) {
                    Text("No goals created yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    val statById = goalStats.associateBy { it.goalId }
                    state.goals.forEach { goal ->
                        val st = statById[goal.id]
                        Column(modifier = Modifier.padding(vertical = 6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(goal.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${goal.category} • Target ${goal.dailyTarget.toInt()} ${goal.unit}/day • ${goal.resolvedStatus().displayName}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    "${(st?.completionRate ?: 0.0).toInt()}%",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { ((st?.completionRate ?: 0.0) / 100.0).toFloat().coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                        }
                    }
                }
            }
        }

        item {
            GoalFlowCard {
                Text("$selectedYear Yearly Focus & Notes", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = focusTheme,
                    onValueChange = { focusTheme = it },
                    label = { Text("Year Theme") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = yearlyNotes,
                    onValueChange = { yearlyNotes = it },
                    label = { Text("Yearly Strategy Notes") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        onSaveYearlyPlan(
                            YearlyPlan(
                                id = selectedYear.toString(),
                                userId = state.userId,
                                year = selectedYear,
                                focusTheme = focusTheme.trim(),
                                targetGoalsCount = state.goals.size,
                                notes = yearlyNotes.trim()
                            )
                        )
                    },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Save $selectedYear Plan")
                }
            }
        }
    }
}

@Composable
fun CalendarHistoryView(
    state: GoalFlowUiState.Ready,
    selectedDate: String,
    onOpenDayInTracker: (String) -> Unit
) {
    val parsed = CalendarMath.parseYearMonthDay(selectedDate) ?: Triple(2026, 12, 1)
    var year by remember { mutableIntStateOf(parsed.first) }
    var month by remember { mutableIntStateOf(parsed.second) }
    var pickedDate by remember { mutableStateOf(selectedDate) }

    val dates = remember(year, month) { CalendarMath.datesInMonth(year, month) }
    val summaries = remember(dates, state.todayDate, state.goals, state.recordsByKey, state.settings) {
        dates.map {
            StreakAndAnalyticsEngine.evaluateDay(it, state.todayDate, state.goals, state.recordsByKey, state.settings)
        }
    }
    val pickedRecords = state.records.filter { it.date == pickedDate }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GoalFlowCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { if (month == 1) { month = 12; year-- } else month-- }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
                    }
                    Text("${CalendarMath.monthName(month)} $year", style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = { if (month == 12) { month = 1; year++ } else month++ }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
                    }
                }
            }
        }

        item {
            CalendarMonthGridCard(
                year = year,
                month = month,
                summaries = summaries,
                selectedDate = pickedDate,
                onDateClick = { pickedDate = it }
            )
        }

        item {
            GoalFlowCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(CalendarMath.prettyDate(pickedDate), style = MaterialTheme.typography.titleMedium)
                    Button(onClick = { onOpenDayInTracker(pickedDate) }) {
                        Text("Open Day Tracker")
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (pickedRecords.isEmpty()) {
                    Text(
                        "No entries recorded on this date yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    pickedRecords.forEach { rec ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(rec.goalTitleSnapshot, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${rec.actualValue.toInt()}/${rec.targetValue.toInt()}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (rec.completed) SuccessGreen else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarMonthGridCard(
    year: Int,
    month: Int,
    summaries: List<com.example.domain.DailySummary>,
    selectedDate: String,
    onDateClick: (String) -> Unit
) {
    val firstDow = CalendarMath.isoDayOfWeek(CalendarMath.formatDate(year, month, 1)) // 1..7
    val leadingBlanks = firstDow - 1
    val cells: List<com.example.domain.DailySummary?> = List(leadingBlanks) { null } + summaries
    val rows = cells.chunked(7)

    GoalFlowCard {
        Row(modifier = Modifier.fillMaxWidth()) {
            (1..7).forEach { dow ->
                Text(
                    text = CalendarMath.shortDayName(dow).take(2),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            rows.forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (col in 0 until 7) {
                        val item = week.getOrNull(col)
                        if (item == null) {
                            Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                        } else {
                            val isSelected = item.date == selectedDate
                            val bg = when (item.dayState) {
                                CalendarDayState.PERFECT -> SuccessGreen.copy(alpha = 0.24f)
                                CalendarDayState.COMPLETED -> ElectricBlue.copy(alpha = 0.22f)
                                CalendarDayState.PARTIAL -> WarningAmber.copy(alpha = 0.22f)
                                CalendarDayState.MISSED -> DangerRed.copy(alpha = 0.16f)
                                CalendarDayState.REST -> MaterialTheme.colorScheme.secondaryContainer
                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(bg)
                                    .then(
                                        if (isSelected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp))
                                        else Modifier
                                    )
                                    .clickable { onDateClick(item.date) },
                                contentAlignment = Alignment.Center
                            ) {
                                val dayNum = item.date.takeLast(2).toIntOrNull() ?: 1
                                Text(
                                    text = dayNum.toString(),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isSelected || item.isPerfectDay) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CalendarLegendDot("Perfect", SuccessGreen)
            CalendarLegendDot("Done", ElectricBlue)
            CalendarLegendDot("Partial", WarningAmber)
            CalendarLegendDot("Missed", DangerRed)
            CalendarLegendDot("Future", MaterialTheme.colorScheme.outline)
        }
    }
}

@Composable
private fun CalendarLegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
