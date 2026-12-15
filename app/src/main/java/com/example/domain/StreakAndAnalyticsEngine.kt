package com.example.domain

import com.example.model.DailyRecord
import com.example.model.Goal
import com.example.model.GoalStatus
import com.example.model.TaskItem
import com.example.model.UserSettings

enum class CalendarDayState {
    PERFECT,
    COMPLETED,
    PARTIAL,
    MISSED,
    REST,
    FUTURE,
    NONE
}

data class DailySummary(
    val date: String,
    val applicableGoalsCount: Int,
    val completedGoalsCount: Int,
    val missedGoalsCount: Int,
    val completionPercent: Double,
    val isPerfectDay: Boolean,
    val isRestDay: Boolean,
    val dayState: CalendarDayState
)

data class GuitarAnalytics(
    val guitarGoal: Goal?,
    val todayMinutes: Double,
    val targetMinutes: Double,
    val weeklyMinutes: Double,
    val monthlyMinutes: Double,
    val lifetimeMinutes: Double,
    val currentStreak: Int,
    val longestStreak: Int,
    val recentSessions: List<DailyRecord>
)

data class GoalPerformanceStat(
    val goalId: String,
    val title: String,
    val colorHex: String,
    val completedDays: Int,
    val scheduledDaysCount: Int,
    val completionRate: Double,
    val totalLoggedValue: Double,
    val unit: String
)

data class MonthlyBreakdownStat(
    val year: Int,
    val month: Int,
    val completionPercent: Double,
    val completedEntries: Int,
    val missedEntries: Int,
    val perfectDays: Int
)

data class StreakAnalyticsSummary(
    val currentStreak: Int,
    val longestStreak: Int,
    val totalActiveDays: Int,
    val perfectDaysTotal: Int,
    val weeklyConsistencyPercent: Double,
    val monthlyConsistencyPercent: Double
)

data class RecentActivityItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val date: String,
    val isCompleted: Boolean
)

object StreakAndAnalyticsEngine {

    fun applicableGoalsForDate(
        goals: List<Goal>,
        date: String,
        restDays: List<Int>
    ): List<Goal> {
        val dow = CalendarMath.isoDayOfWeek(date)
        if (restDays.contains(dow)) return emptyList()
        return goals.filter { goal ->
            goal.resolvedStatus() == GoalStatus.ACTIVE &&
                goal.startDate <= date &&
                (goal.scheduledDays.isEmpty() || goal.scheduledDays.contains(dow))
        }
    }

    fun evaluateDay(
        date: String,
        today: String,
        goals: List<Goal>,
        recordsByDateAndGoal: Map<String, DailyRecord>,
        settings: UserSettings
    ): DailySummary {
        val dow = CalendarMath.isoDayOfWeek(date)
        val isFuture = CalendarMath.isFutureDate(date, today)
        val isRest = settings.restDays.contains(dow)
        val applicable = if (isRest) emptyList() else applicableGoalsForDate(goals, date, settings.restDays)

        if (isFuture) {
            return DailySummary(
                date = date,
                applicableGoalsCount = applicable.size,
                completedGoalsCount = 0,
                missedGoalsCount = 0,
                completionPercent = 0.0,
                isPerfectDay = false,
                isRestDay = isRest,
                dayState = CalendarDayState.FUTURE
            )
        }

        if (isRest) {
            return DailySummary(
                date = date,
                applicableGoalsCount = 0,
                completedGoalsCount = 0,
                missedGoalsCount = 0,
                completionPercent = 100.0,
                isPerfectDay = false,
                isRestDay = true,
                dayState = CalendarDayState.REST
            )
        }

        if (applicable.isEmpty()) {
            // Fall back to historical records if goals were later archived/deleted
            val historicalOnDay = recordsByDateAndGoal.values.filter { it.date == date }
            if (historicalOnDay.isEmpty()) {
                return DailySummary(
                    date = date,
                    applicableGoalsCount = 0,
                    completedGoalsCount = 0,
                    missedGoalsCount = 0,
                    completionPercent = 0.0,
                    isPerfectDay = false,
                    isRestDay = false,
                    dayState = CalendarDayState.NONE
                )
            }
            val completedCount = historicalOnDay.count { it.completed }
            val avg = historicalOnDay.map { it.progressPercent() }.average()
            val perfect = completedCount == historicalOnDay.size
            val state = when {
                perfect -> CalendarDayState.PERFECT
                completedCount > 0 || avg > 0.0 -> CalendarDayState.PARTIAL
                else -> CalendarDayState.MISSED
            }
            return DailySummary(
                date = date,
                applicableGoalsCount = historicalOnDay.size,
                completedGoalsCount = completedCount,
                missedGoalsCount = (historicalOnDay.size - completedCount).coerceAtLeast(0),
                completionPercent = avg,
                isPerfectDay = perfect,
                isRestDay = false,
                dayState = state
            )
        }

        var completedCount = 0
        var sumProgress = 0.0
        for (goal in applicable) {
            val rec = recordsByDateAndGoal["${date}_${goal.id}"]
            if (rec != null) {
                if (rec.completed) completedCount++
                sumProgress += rec.progressPercent()
            }
        }
        val pct = (sumProgress / applicable.size).coerceIn(0.0, 100.0)
        val perfect = completedCount == applicable.size && applicable.isNotEmpty()
        val missedCount = if (date < today) (applicable.size - completedCount).coerceAtLeast(0) else 0
        val state = when {
            perfect -> CalendarDayState.PERFECT
            completedCount > 0 && pct >= 80.0 -> CalendarDayState.COMPLETED
            sumProgress > 0.0 -> CalendarDayState.PARTIAL
            date == today -> CalendarDayState.NONE
            else -> CalendarDayState.MISSED
        }

        return DailySummary(
            date = date,
            applicableGoalsCount = applicable.size,
            completedGoalsCount = completedCount,
            missedGoalsCount = missedCount,
            completionPercent = pct,
            isPerfectDay = perfect,
            isRestDay = false,
            dayState = state
        )
    }

    fun computeStreaks(
        today: String,
        goals: List<Goal>,
        records: List<DailyRecord>,
        settings: UserSettings
    ): StreakAnalyticsSummary {
        val byKey = records.associateBy { "${it.date}_${it.goalId}" }
        val earliestGoal = goals.minOfOrNull { it.startDate } ?: today
        val earliestRecord = records.minOfOrNull { it.date } ?: today
        val start = minOf(earliestGoal, earliestRecord, CalendarMath.addDays(today, -90))
        val dates = CalendarMath.dateRange(start, today)

        var longest = 0
        var running = 0
        var activeDays = 0
        var perfectDays = 0

        for (d in dates) {
            val summary = evaluateDay(d, today, goals, byKey, settings)
            if (summary.isRestDay) {
                // Rest days do not break an active streak
                continue
            }
            if (summary.isPerfectDay) perfectDays++
            val isActive = summary.completedGoalsCount > 0 || summary.completionPercent >= 50.0
            if (isActive) {
                activeDays++
                running++
                if (running > longest) longest = running
            } else if (d < today) {
                running = 0
            }
        }

        // Current streak checks backwards from today (if today isn't completed yet, allow yesterday's active streak)
        var current = 0
        var cursor = today
        var started = false
        for (i in 0 until 400) {
            if (cursor < start) break
            val summary = evaluateDay(cursor, today, goals, byKey, settings)
            if (summary.isRestDay) {
                cursor = CalendarMath.addDays(cursor, -1)
                continue
            }
            val isActive = summary.completedGoalsCount > 0 || summary.completionPercent >= 50.0
            if (isActive) {
                current++
                started = true
            } else if (cursor == today && !started) {
                // Today is still in progress; don't reset streak until tomorrow
            } else {
                break
            }
            cursor = CalendarMath.addDays(cursor, -1)
        }

        val weekDates = CalendarMath.weekDatesMondayToSunday(today).filter { it <= today }
        val weeklyConsistency = if (weekDates.isEmpty()) 0.0 else {
            val summaries = weekDates.map { evaluateDay(it, today, goals, byKey, settings) }
                .filter { !it.isRestDay && it.applicableGoalsCount > 0 }
            if (summaries.isEmpty()) 0.0 else summaries.map { it.completionPercent }.average()
        }

        val parsedToday = CalendarMath.parseYearMonthDay(today)
        val monthlyConsistency = if (parsedToday == null) 0.0 else {
            val mDates = CalendarMath.datesInMonth(parsedToday.first, parsedToday.second)
                .filter { it <= today }
            val summaries = mDates.map { evaluateDay(it, today, goals, byKey, settings) }
                .filter { !it.isRestDay && it.applicableGoalsCount > 0 }
            if (summaries.isEmpty()) 0.0 else summaries.map { it.completionPercent }.average()
        }

        return StreakAnalyticsSummary(
            currentStreak = current,
            longestStreak = longest,
            totalActiveDays = activeDays,
            perfectDaysTotal = perfectDays,
            weeklyConsistencyPercent = weeklyConsistency,
            monthlyConsistencyPercent = monthlyConsistency
        )
    }

    fun computeGuitarAnalytics(
        today: String,
        goals: List<Goal>,
        records: List<DailyRecord>
    ): GuitarAnalytics {
        val guitarGoal = goals.firstOrNull { it.isGuitarGoal() && it.resolvedStatus() != GoalStatus.ARCHIVED }
            ?: goals.firstOrNull { it.isGuitarGoal() }

        val guitarRecords = if (guitarGoal != null) {
            records.filter { it.goalId == guitarGoal.id }
        } else {
            records.filter { it.goalTitleSnapshot.contains("guitar", ignoreCase = true) }
        }
        val byDate = guitarRecords.associateBy { it.date }
        val target = guitarGoal?.dailyTarget?.takeIf { it > 0.0 } ?: 30.0
        val todayMinutes = byDate[today]?.actualValue ?: 0.0

        val weekDates = CalendarMath.weekDatesMondayToSunday(today).toSet()
        val weeklyMinutes = guitarRecords.filter { it.date in weekDates }.sumOf { it.actualValue }

        val parsed = CalendarMath.parseYearMonthDay(today)
        val monthPrefix = if (parsed != null) {
            String.format("%04d-%02d-", parsed.first, parsed.second)
        } else ""
        val monthlyMinutes = guitarRecords.filter { it.date.startsWith(monthPrefix) }.sumOf { it.actualValue }
        val lifetimeMinutes = guitarRecords.sumOf { it.actualValue }

        // Streaks specifically for Guitar >= target (or completed)
        val sortedAsc = guitarRecords.filter { it.date <= today && (it.completed || it.actualValue >= target) }
            .map { it.date }
            .distinct()
            .sorted()

        var longest = 0
        var run = 0
        var prev: String? = null
        for (d in sortedAsc) {
            if (prev != null && CalendarMath.addDays(prev, 1) == d) {
                run++
            } else {
                run = 1
            }
            if (run > longest) longest = run
            prev = d
        }

        var current = 0
        var cursor = today
        val completedSet = sortedAsc.toSet()
        if (cursor !in completedSet) {
            cursor = CalendarMath.addDays(today, -1)
        }
        while (cursor in completedSet) {
            current++
            cursor = CalendarMath.addDays(cursor, -1)
        }

        return GuitarAnalytics(
            guitarGoal = guitarGoal,
            todayMinutes = todayMinutes,
            targetMinutes = target,
            weeklyMinutes = weeklyMinutes,
            monthlyMinutes = monthlyMinutes,
            lifetimeMinutes = lifetimeMinutes,
            currentStreak = current,
            longestStreak = longest,
            recentSessions = guitarRecords.sortedByDescending { it.date }.take(30)
        )
    }

    fun computeMonthlyBreakdownsForYear(
        year: Int,
        today: String,
        goals: List<Goal>,
        records: List<DailyRecord>,
        settings: UserSettings
    ): List<MonthlyBreakdownStat> {
        val byKey = records.associateBy { "${it.date}_${it.goalId}" }
        return (1..12).map { month ->
            val dates = CalendarMath.datesInMonth(year, month).filter { it <= today }
            if (dates.isEmpty()) {
                MonthlyBreakdownStat(year, month, 0.0, 0, 0, 0)
            } else {
                val summaries = dates.map { evaluateDay(it, today, goals, byKey, settings) }
                val activeSummaries = summaries.filter { !it.isRestDay && it.applicableGoalsCount > 0 }
                val pct = if (activeSummaries.isEmpty()) 0.0 else activeSummaries.map { it.completionPercent }.average()
                MonthlyBreakdownStat(
                    year = year,
                    month = month,
                    completionPercent = pct,
                    completedEntries = summaries.sumOf { it.completedGoalsCount },
                    missedEntries = summaries.sumOf { it.missedGoalsCount },
                    perfectDays = summaries.count { it.isPerfectDay }
                )
            }
        }
    }

    fun computeGoalPerformance(
        goals: List<Goal>,
        records: List<DailyRecord>,
        dates: List<String>,
        today: String
    ): List<GoalPerformanceStat> {
        val validDates = dates.filter { it <= today }
        val byKey = records.associateBy { "${it.date}_${it.goalId}" }
        return goals.map { goal ->
            val scheduledDates = validDates.filter { d ->
                d >= goal.startDate &&
                    (goal.scheduledDays.isEmpty() || goal.scheduledDays.contains(CalendarMath.isoDayOfWeek(d)))
            }
            var completedDays = 0
            var totalPct = 0.0
            var totalVal = 0.0
            for (d in scheduledDates) {
                val rec = byKey["${d}_${goal.id}"]
                if (rec != null) {
                    if (rec.completed) completedDays++
                    totalPct += rec.progressPercent()
                    totalVal += rec.actualValue
                }
            }
            val rate = if (scheduledDates.isEmpty()) 0.0 else totalPct / scheduledDates.size
            GoalPerformanceStat(
                goalId = goal.id,
                title = goal.title,
                colorHex = goal.colorHex,
                completedDays = completedDays,
                scheduledDaysCount = scheduledDates.size,
                completionRate = rate,
                totalLoggedValue = totalVal,
                unit = goal.unit
            )
        }
    }

    fun buildRecentActivity(
        records: List<DailyRecord>,
        tasks: List<TaskItem>
    ): List<RecentActivityItem> {
        val recItems = records
            .filter { it.actualValue > 0.0 || it.completed }
            .sortedByDescending { it.date }
            .take(10)
            .map { rec ->
                val valueDesc = if (rec.targetValue > 1.0) {
                    "${rec.actualValue.toInt()} / ${rec.targetValue.toInt()}"
                } else if (rec.completed) "Completed" else "Logged"
                RecentActivityItem(
                    id = "rec_${rec.id}",
                    title = rec.goalTitleSnapshot,
                    subtitle = "$valueDesc • ${CalendarMath.prettyDate(rec.date)}",
                    date = rec.date,
                    isCompleted = rec.completed
                )
            }
        val taskItems = tasks
            .filter { it.completed }
            .sortedByDescending { it.dueDate }
            .take(5)
            .map { task ->
                RecentActivityItem(
                    id = "task_${task.id}",
                    title = task.title,
                    subtitle = "Task completed • ${CalendarMath.prettyDate(task.dueDate)}",
                    date = task.dueDate,
                    isCompleted = true
                )
            }
        return (recItems + taskItems).sortedByDescending { it.date }.take(12)
    }
}
