package com.example

import com.example.data.DemoGoalFlowRepository
import com.example.domain.CalendarDayState
import com.example.domain.CalendarMath
import com.example.domain.StreakAndAnalyticsEngine
import com.example.model.DailyRecord
import com.example.model.Goal
import com.example.model.GoalKind
import com.example.model.GoalPriority
import com.example.model.GoalStatus
import com.example.model.StarterGoals
import com.example.model.TrackingType
import com.example.model.UserSettings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GoalFlowDomainTest {

    @Test
    fun starterGoals_has13DefaultGoals_and13thIsGuitar30Minutes() {
        val goals = StarterGoals.create13StarterGoals("u1", "2026-01-01")
        assertEquals(13, goals.size)
        val thirteenth = goals[12]
        assertEquals("guitar_practice", thirteenth.starterKey)
        assertEquals("Guitar Practice – 30 Minutes Daily", thirteenth.title)
        assertEquals(TrackingType.DURATION.name, thirteenth.trackingType)
        assertEquals(30.0, thirteenth.dailyTarget, 0.001)
        assertEquals("minutes", thirteenth.unit)
        assertTrue(thirteenth.isGuitarGoal())
    }

    @Test
    fun calendarMath_handlesLeapYearsAndMonthLengthsDynamically() {
        assertEquals(29, CalendarMath.daysInMonth(2024, 2))
        assertEquals(28, CalendarMath.daysInMonth(2026, 2))
        assertEquals(31, CalendarMath.daysInMonth(2026, 12))
        assertEquals(30, CalendarMath.daysInMonth(2026, 11))

        assertEquals("2024-02-29", CalendarMath.addDays("2024-02-28", 1))
        assertEquals("2024-03-01", CalendarMath.addDays("2024-02-29", 1))
        assertEquals("2026-03-01", CalendarMath.addDays("2026-02-28", 1))

        val weekDays = CalendarMath.weekDatesMondayToSunday("2026-12-01")
        assertEquals(7, weekDays.size)
        assertEquals("2026-11-30", weekDays.first())
        assertEquals("2026-12-06", weekDays.last())
    }

    @Test
    fun streakAndAnalytics_respectsRestDays_partialProgress_futureExclusion_andGuitarUncappedMinutes() {
        val guitar = StarterGoals.create13StarterGoals("u1", "2026-11-01").last()
        val reading = StarterGoals.create13StarterGoals("u1", "2026-11-01")[2]
        val goals = listOf(reading, guitar)
        val settings = UserSettings(userId = "u1", restDays = listOf(7)) // Sunday rest day

        // Today = 2026-12-01 (Tuesday). Mon = 2026-11-30, Sun = 2026-11-29 (rest), Sat = 2026-11-28.
        val records = listOf(
            DailyRecord(
                id = "2026-11-28_${guitar.id}",
                userId = "u1",
                date = "2026-11-28",
                goalId = guitar.id,
                goalTitleSnapshot = guitar.title,
                trackingType = TrackingType.DURATION.name,
                targetValue = 30.0,
                actualValue = 45.0,
                completed = true
            ),
            DailyRecord(
                id = "2026-11-30_${guitar.id}",
                userId = "u1",
                date = "2026-11-30",
                goalId = guitar.id,
                goalTitleSnapshot = guitar.title,
                trackingType = TrackingType.DURATION.name,
                targetValue = 30.0,
                actualValue = 60.0,
                completed = true
            ),
            DailyRecord(
                id = "2026-12-01_${guitar.id}",
                userId = "u1",
                date = "2026-12-01",
                goalId = guitar.id,
                goalTitleSnapshot = guitar.title,
                trackingType = TrackingType.DURATION.name,
                targetValue = 30.0,
                actualValue = 15.0, // 50% partial progress today
                completed = false
            )
        )
        val byKey = records.associateBy { "${it.date}_${it.goalId}" }

        // Future date must be marked FUTURE and 0 missed
        val futureSummary = StreakAndAnalyticsEngine.evaluateDay(
            date = "2026-12-05",
            today = "2026-12-01",
            goals = goals,
            recordsByDateAndGoal = byKey,
            settings = settings
        )
        assertEquals(CalendarDayState.FUTURE, futureSummary.dayState)
        assertEquals(0, futureSummary.missedGoalsCount)

        // Rest day (Sunday 2026-11-29) must be REST
        val restSummary = StreakAndAnalyticsEngine.evaluateDay(
            date = "2026-11-29",
            today = "2026-12-01",
            goals = goals,
            recordsByDateAndGoal = byKey,
            settings = settings
        )
        assertEquals(CalendarDayState.REST, restSummary.dayState)
        assertTrue(restSummary.isRestDay)

        // Today partial progress: reading=0%, guitar=50% => 25% overall
        val todaySummary = StreakAndAnalyticsEngine.evaluateDay(
            date = "2026-12-01",
            today = "2026-12-01",
            goals = goals,
            recordsByDateAndGoal = byKey,
            settings = settings
        )
        assertEquals(25.0, todaySummary.completionPercent, 0.1)
        assertEquals(CalendarDayState.PARTIAL, todaySummary.dayState)

        // Uncapped guitar total minutes = 45 + 60 + 15 = 120 minutes
        val guitarStats = StreakAndAnalyticsEngine.computeGuitarAnalytics(
            today = "2026-12-01",
            goals = goals,
            records = records
        )
        assertEquals(120.0, guitarStats.lifetimeMinutes, 0.01)
        assertEquals(15.0, guitarStats.todayMinutes, 0.01)
        assertEquals(30.0, guitarStats.targetMinutes, 0.01)
        assertEquals(1, guitarStats.currentStreak) // yesterday (11-30) hit >=30m; 11-29 was unlogged
    }

    @Test
    fun demoRepository_supportsUnlimitedGoals_andHistoryRetentionOnDelete() = runBlocking {
        val repo = DemoGoalFlowRepository()
        val initialGoals = repo.observeGoals("demo").first()
        assertEquals(13, initialGoals.size)

        // Add a 14th custom goal dynamically
        val customGoal = Goal(
            id = "custom_14_test",
            userId = "demo",
            title = "Hydration 3L",
            category = "Health",
            kind = GoalKind.HABIT.name,
            trackingType = TrackingType.QUANTITY.name,
            dailyTarget = 3.0,
            unit = "liters",
            priority = GoalPriority.MEDIUM.name,
            status = GoalStatus.ACTIVE.name,
            sortOrder = 13,
            startDate = "2026-12-01"
        )
        repo.saveGoal("demo", customGoal)
        val afterAdd = repo.observeGoals("demo").first()
        assertEquals(14, afterAdd.size)

        // Log a record for the 14th goal, then delete while retaining history
        repo.upsertDailyRecord(
            "demo",
            DailyRecord(
                id = "2026-12-01_custom_14_test",
                userId = "demo",
                date = "2026-12-01",
                goalId = "custom_14_test",
                goalTitleSnapshot = "Hydration 3L",
                trackingType = TrackingType.QUANTITY.name,
                targetValue = 3.0,
                actualValue = 3.0,
                completed = true
            )
        )
        repo.deleteGoal("demo", "custom_14_test", retainHistory = true)
        val afterDelete = repo.observeGoals("demo").first()
        val records = repo.observeDailyRecords("demo").first()
        assertEquals(13, afterDelete.size)
        assertTrue(records.any { it.goalId == "custom_14_test" })

        // Reset demo data preserves starter template cleanly
        repo.resetDemoData()
        assertEquals(13, repo.observeGoals("demo").first().size)
    }
}
