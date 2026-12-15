package com.example.domain

import com.example.model.ActiveTimerSession
import com.example.model.ActivityCategory
import com.example.model.ActivitySession
import com.example.model.ActivityTarget
import com.example.model.DailyRecord
import com.example.model.DailySummaryDoc
import com.example.model.Goal
import com.example.model.MonthlySummaryDoc
import com.example.model.TimerSessionState
import com.example.model.UserSettings
import com.example.model.WeeklySummaryDoc
import java.util.Locale

data class RebuiltSummariesBundle(
    val daily: List<DailySummaryDoc>,
    val weekly: List<WeeklySummaryDoc>,
    val monthly: List<MonthlySummaryDoc>
)

object DeterministicCalculator {

    fun goalCompletionPercent(completed: Int, totalPlanned: Int): Double {
        if (totalPlanned <= 0) return 0.0
        return ((completed.toDouble() / totalPlanned.toDouble()) * 100.0).coerceIn(0.0, 100.0)
    }

    fun activityProgressPercent(actualSeconds: Int, targetSeconds: Int): Double {
        if (targetSeconds <= 0) return if (actualSeconds > 0) 100.0 else 0.0
        return ((actualSeconds.toDouble() / targetSeconds.toDouble()) * 100.0).coerceIn(0.0, 100.0)
    }

    fun remainingTargetSeconds(actualSeconds: Int, targetSeconds: Int): Int =
        (targetSeconds - actualSeconds).coerceAtLeast(0)

    fun computeTimerElapsedSeconds(session: ActiveTimerSession?, nowMillis: Long): Long {
        if (session == null) return 0L
        return when (session.resolvedState()) {
            TimerSessionState.RUNNING -> {
                val deltaSec = ((nowMillis - session.lastResumedAtMillis).coerceAtLeast(0L)) / 1000L
                (session.accumulatedSeconds + deltaSec).coerceAtLeast(0L)
            }
            TimerSessionState.PAUSED -> session.accumulatedSeconds.coerceAtLeast(0L)
            else -> 0L
        }
    }

    fun formatDurationClock(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val hours = safe / 3600L
        val mins = (safe % 3600L) / 60L
        val secs = safe % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%02d:%02d:%02d", hours, mins, secs)
        } else {
            String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }

    fun formatCompactDuration(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val hours = safe / 3600
        val mins = (safe % 3600) / 60
        val secs = safe % 60
        return when {
            hours > 0 && mins > 0 -> "${hours}h ${mins}m"
            hours > 0 -> "${hours}h"
            mins > 0 -> "${mins}m"
            safe > 0 -> "${secs}s"
            else -> "0m"
        }
    }

    fun resolveEffectiveDailyTargetSeconds(
        category: ActivityCategory,
        targets: List<ActivityTarget>,
        date: String
    ): Int {
        val historical = targets
            .filter { it.categoryId == category.id && it.effectiveFromDate <= date }
            .maxByOrNull { it.effectiveFromDate }
        return (historical?.dailyTargetSeconds ?: category.dailyTargetSeconds).coerceAtLeast(0)
    }

    fun completedSessionsForDate(sessions: List<ActivitySession>, date: String): List<ActivitySession> =
        sessions.filter { it.date == date && it.status != TimerSessionState.CANCELLED.name }

    fun rebuildDailyWeeklyMonthlySummaries(
        userId: String,
        todayDate: String,
        goals: List<Goal>,
        records: List<DailyRecord>,
        sessions: List<ActivitySession>,
        settings: UserSettings
    ): RebuiltSummariesBundle {
        val validSessions = sessions.filter { it.status != TimerSessionState.CANCELLED.name && it.date.length == 10 }
        val byKey = records.associateBy { "${it.date}_${it.goalId}" }
        val allDates = (records.map { it.date } + validSessions.map { it.date } + listOf(todayDate))
            .filter { it.length == 10 && it <= todayDate }
            .distinct()
            .sorted()

        val sessionsByDate = validSessions.groupBy { it.date }

        val dailyDocs = allDates.map { date ->
            val daySummary = StreakAndAnalyticsEngine.evaluateDay(
                date = date,
                today = todayDate,
                goals = goals,
                recordsByDateAndGoal = byKey,
                settings = settings
            )
            val daySessions = sessionsByDate[date].orEmpty()
            val catSeconds = mutableMapOf<String, Int>()
            daySessions.forEach { s ->
                catSeconds[s.categoryId] = (catSeconds[s.categoryId] ?: 0) + s.actualSeconds.coerceAtLeast(0)
            }
            DailySummaryDoc(
                id = date,
                userId = userId,
                date = date,
                totalFocusedSeconds = daySessions.sumOf { it.actualSeconds.coerceAtLeast(0) },
                completedSessionsCount = daySessions.size,
                goalsCompleted = daySummary.completedGoalsCount,
                goalsPlanned = daySummary.applicableGoalsCount,
                completionPercent = daySummary.completionPercent,
                perfectDay = daySummary.isPerfectDay,
                categorySeconds = catSeconds
            )
        }

        val weeklyDocs = dailyDocs
            .groupBy { CalendarMath.weekKey(it.date) }
            .map { (weekKey, days) ->
                val nonRestDays = days.filter { !settings.restDays.contains(CalendarMath.isoDayOfWeek(it.date)) && it.goalsPlanned > 0 }
                val avgConsistency = if (nonRestDays.isEmpty()) 0.0 else nonRestDays.map { it.completionPercent }.average()
                val activeCount = days.count { it.goalsCompleted > 0 || it.completedSessionsCount > 0 }.coerceIn(0, 7)
                WeeklySummaryDoc(
                    id = weekKey,
                    userId = userId,
                    weekKey = weekKey,
                    totalFocusedSeconds = days.sumOf { it.totalFocusedSeconds },
                    completedSessionsCount = days.sumOf { it.completedSessionsCount },
                    consistencyPercent = avgConsistency.coerceIn(0.0, 100.0),
                    activeDaysCount = activeCount
                )
            }
            .sortedBy { it.weekKey }

        val monthlyDocs = dailyDocs
            .groupBy { it.date.take(7) }
            .map { (monthKey, days) ->
                val nonRestDays = days.filter { !settings.restDays.contains(CalendarMath.isoDayOfWeek(it.date)) && it.goalsPlanned > 0 }
                val avgConsistency = if (nonRestDays.isEmpty()) 0.0 else nonRestDays.map { it.completionPercent }.average()
                MonthlySummaryDoc(
                    id = monthKey,
                    userId = userId,
                    monthKey = monthKey,
                    totalFocusedSeconds = days.sumOf { it.totalFocusedSeconds },
                    completedSessionsCount = days.sumOf { it.completedSessionsCount },
                    consistencyPercent = avgConsistency.coerceIn(0.0, 100.0),
                    perfectDaysCount = days.count { it.perfectDay }.coerceIn(0, 31)
                )
            }
            .sortedBy { it.monthKey }

        return RebuiltSummariesBundle(dailyDocs, weeklyDocs, monthlyDocs)
    }
}
