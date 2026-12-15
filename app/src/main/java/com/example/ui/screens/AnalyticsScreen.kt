package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.domain.CalendarMath
import com.example.domain.DeterministicCalculator
import com.example.domain.StreakAndAnalyticsEngine
import com.example.model.GoalStatus
import com.example.model.TimerSessionState
import com.example.ui.components.CalendarHeatmapGrid
import com.example.ui.components.DailyCompletionLineChart
import com.example.ui.components.GoalFlowCard
import com.example.ui.components.GoalPerformanceBars
import com.example.ui.components.MonthlyProgressBarChart
import com.example.ui.components.StatMetricTile
import com.example.ui.components.parseHexColor
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.viewmodel.GoalFlowUiState

private data class CategoryDistributionEntry(
    val categoryId: String,
    val name: String,
    val colorHex: String,
    val totalSeconds: Int
)

@Composable
fun AnalyticsScreen(state: GoalFlowUiState.Ready) {
    val activeGoals = state.goals.filter { it.resolvedStatus() == GoalStatus.ACTIVE }
    val parsedToday = CalendarMath.parseYearMonthDay(state.todayDate)
    val currentYear = parsedToday?.first ?: 2026
    val currentMonth = parsedToday?.second ?: 1

    var selectedTab by remember { mutableIntStateOf(0) } // 0=Daily,1=Weekly,2=Monthly,3=Yearly

    val last30Dates = remember(state.todayDate) {
        (29 downTo 0).map { CalendarMath.addDays(state.todayDate, -it) }
    }
    val last30Summaries = remember(last30Dates, state.recordsByKey, state.goals, state.settings) {
        last30Dates.map {
            StreakAndAnalyticsEngine.evaluateDay(it, state.todayDate, state.goals, state.recordsByKey, state.settings)
        }
    }
    val heatmapDays = remember(state.todayDate, state.recordsByKey, state.goals, state.settings) {
        (83 downTo 0).map {
            val d = CalendarMath.addDays(state.todayDate, -it)
            StreakAndAnalyticsEngine.evaluateDay(d, state.todayDate, state.goals, state.recordsByKey, state.settings)
        }
    }
    val weekDates = remember(state.todayDate) { CalendarMath.weekDatesMondayToSunday(state.todayDate) }
    val monthDates = remember(currentYear, currentMonth) { CalendarMath.datesInMonth(currentYear, currentMonth) }
    val yearlyBreakdowns = remember(currentYear, state.todayDate, state.goals, state.records, state.settings) {
        StreakAndAnalyticsEngine.computeMonthlyBreakdownsForYear(
            currentYear, state.todayDate, state.goals, state.records, state.settings
        )
    }

    val scopeDates = when (selectedTab) {
        0 -> listOf(state.todayDate)
        1 -> weekDates
        2 -> monthDates
        else -> (1..12).flatMap { CalendarMath.datesInMonth(currentYear, it) }
    }
    val goalPerf = remember(activeGoals, state.records, scopeDates, state.todayDate) {
        StreakAndAnalyticsEngine.computeGoalPerformance(activeGoals, state.records, scopeDates, state.todayDate)
            .sortedByDescending { it.completionRate }
    }
    val mostConsistentGoal = goalPerf.firstOrNull()
    val bestMonth = yearlyBreakdowns.filter { it.completedEntries > 0 }.maxByOrNull { it.completionPercent }

    val focusDistribution = remember(scopeDates, state.dailySummaries, state.recentSessions, state.activityCategories) {
        val scopeSet = scopeDates.toSet()
        val totals = mutableMapOf<String, Int>()
        val nameHints = mutableMapOf<String, String>()
        val summariesByDate = state.dailySummaries.associateBy { it.date }
        val datesWithSummary = mutableSetOf<String>()

        scopeDates.forEach { d ->
            val sumDoc = summariesByDate[d]
            if (sumDoc != null && sumDoc.categorySeconds.isNotEmpty()) {
                datesWithSummary.add(d)
                sumDoc.categorySeconds.forEach { (catId, sec) ->
                    totals[catId] = (totals[catId] ?: 0) + sec.coerceAtLeast(0)
                }
            }
        }
        state.recentSessions.forEach { s ->
            if (s.status != TimerSessionState.CANCELLED.name && s.date in scopeSet) {
                if (s.categoryNameSnapshot.isNotBlank()) {
                    nameHints.putIfAbsent(s.categoryId, s.categoryNameSnapshot)
                }
                if (s.date !in datesWithSummary) {
                    totals[s.categoryId] = (totals[s.categoryId] ?: 0) + s.actualSeconds.coerceAtLeast(0)
                }
            }
        }

        val catMap = state.activityCategories.associateBy { it.id }
        totals.entries
            .filter { it.value > 0 }
            .map { (catId, sec) ->
                val cat = catMap[catId]
                CategoryDistributionEntry(
                    categoryId = catId,
                    name = cat?.name ?: nameHints[catId] ?: catId,
                    colorHex = cat?.colorHex ?: "#2563EB",
                    totalSeconds = sec
                )
            }
            .sortedByDescending { it.totalSeconds }
    }
    val totalFocusSecondsInScope = remember(focusDistribution) { focusDistribution.sumOf { it.totalSeconds } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 840.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Analytics & Productivity Insights", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Daily", "Weekly", "Monthly", "Yearly").forEachIndexed { idx, label ->
                    FilterChip(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        label = { Text(label) }
                    )
                }
            }
        }

        // Top KPI Row tailored to tab
        item {
            when (selectedTab) {
                0 -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatMetricTile(
                        label = "Completed Today",
                        value = "${state.todaySummary.completedGoalsCount}/${state.todaySummary.applicableGoalsCount}",
                        subtitle = "${state.todaySummary.completionPercent.toInt()}% daily score",
                        accentColor = SuccessGreen,
                        modifier = Modifier.weight(1f)
                    )
                    StatMetricTile(
                        label = "Remaining Today",
                        value = "${(state.todaySummary.applicableGoalsCount - state.todaySummary.completedGoalsCount).coerceAtLeast(0)}",
                        subtitle = "Active scheduled goals",
                        modifier = Modifier.weight(1f)
                    )
                }

                1 -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val weekCompleted = weekDates.filter { it <= state.todayDate }.sumOf { d ->
                        StreakAndAnalyticsEngine.evaluateDay(d, state.todayDate, state.goals, state.recordsByKey, state.settings).completedGoalsCount
                    }
                    StatMetricTile(
                        label = "Weekly Completion",
                        value = "${state.streakSummary.weeklyConsistencyPercent.toInt()}%",
                        subtitle = "$weekCompleted activities completed",
                        modifier = Modifier.weight(1f)
                    )
                    StatMetricTile(
                        label = "Most Consistent",
                        value = mostConsistentGoal?.let { "${it.completionRate.toInt()}%" } ?: "—",
                        subtitle = mostConsistentGoal?.title ?: "No data yet",
                        accentColor = SuccessGreen,
                        modifier = Modifier.weight(1f)
                    )
                }

                2 -> {
                    val monthStats = yearlyBreakdowns.getOrNull(currentMonth - 1)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatMetricTile(
                            label = CalendarMath.monthName(currentMonth),
                            value = "${(monthStats?.completionPercent ?: 0.0).toInt()}%",
                            subtitle = "${monthStats?.perfectDays ?: 0} perfect days",
                            modifier = Modifier.weight(1f)
                        )
                        StatMetricTile(
                            label = "Done vs Missed",
                            value = "${monthStats?.completedEntries ?: 0}",
                            subtitle = "${monthStats?.missedEntries ?: 0} missed entries",
                            accentColor = WarningAmber,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                else -> {
                    val activeMonths = yearlyBreakdowns.filter { it.completedEntries > 0 || it.missedEntries > 0 }
                    val yearAvg = if (activeMonths.isEmpty()) 0.0 else activeMonths.map { it.completionPercent }.average()
                    val totalYearDone = yearlyBreakdowns.sumOf { it.completedEntries }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatMetricTile(
                            label = "$currentYear Overall",
                            value = "${yearAvg.toInt()}%",
                            subtitle = "$totalYearDone completed logs",
                            modifier = Modifier.weight(1f)
                        )
                        StatMetricTile(
                            label = "Best Month",
                            value = bestMonth?.let { CalendarMath.shortMonthName(it.month) } ?: "—",
                            subtitle = bestMonth?.let { "${it.completionPercent.toInt()}% avg" } ?: "No logs yet",
                            accentColor = SuccessGreen,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Daily completion line chart
        item {
            GoalFlowCard {
                Text("30-Day Completion Trend", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                DailyCompletionLineChart(points = last30Summaries)
            }
        }

        // Monthly comparison bar chart
        item {
            GoalFlowCard {
                Text("$currentYear Monthly Comparison", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                MonthlyProgressBarChart(months = yearlyBreakdowns)
            }
        }

        // Calendar heatmap
        item {
            GoalFlowCard {
                Text("12-Week Consistency Heatmap", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                CalendarHeatmapGrid(days = heatmapDays)
            }
        }

        // Activity Studio Focus Time Distribution
        item {
            GoalFlowCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Focus Studio Time Breakdown", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = DeterministicCalculator.formatCompactDuration(totalFocusSecondsInScope),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.height(10.dp))
                if (focusDistribution.isEmpty()) {
                    Text(
                        "No focus sessions recorded in this period yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        focusDistribution.forEach { entry ->
                            val frac = if (totalFocusSecondsInScope > 0) {
                                entry.totalSeconds.toFloat() / totalFocusSecondsInScope.toFloat()
                            } else 0f
                            val pct = (frac * 100f).toInt()
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(entry.name, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        "${DeterministicCalculator.formatCompactDuration(entry.totalSeconds)} ($pct%)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { frac.coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
                                    color = parseHexColor(entry.colorHex),
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Goal-wise performance
        item {
            GoalFlowCard {
                Text("Goal-Wise Performance", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                GoalPerformanceBars(stats = goalPerf)
            }
        }
    }
}
