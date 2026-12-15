package com.example

import com.example.data.DemoGoalFlowRepository
import com.example.domain.CalendarDayState
import com.example.domain.CalendarMath
import com.example.domain.DeterministicCalculator
import com.example.domain.StreakAndAnalyticsEngine
import com.example.model.ActiveTimerSession
import com.example.model.ActivityCategory
import com.example.model.DailyRecord
import com.example.model.Goal
import com.example.model.GoalStatus
import com.example.model.TimerSessionState
import com.example.model.TrackingType
import com.example.model.UserSettings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class DeterministicVectorsTest {

    private fun loadSharedVectorsJson(): Map<String, Any?> {
        val candidates = listOf(
            File("shared/deterministic-vectors.json"),
            File("../shared/deterministic-vectors.json"),
            File("../../shared/deterministic-vectors.json")
        )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("Could not locate shared/deterministic-vectors.json from ${File(".").absolutePath}")
        @Suppress("UNCHECKED_CAST")
        return SimpleJsonParser(file.readText()).parseValue() as Map<String, Any?>
    }

    @Suppress("UNCHECKED_CAST")
    private fun objList(map: Map<String, Any?>, key: String): List<Map<String, Any?>> =
        (map[key] as List<Any?>).map { it as Map<String, Any?> }

    @Suppress("UNCHECKED_CAST")
    private fun obj(map: Map<String, Any?>, key: String): Map<String, Any?> =
        map[key] as Map<String, Any?>

    private fun str(map: Map<String, Any?>, key: String): String = map[key] as String
    private fun intVal(map: Map<String, Any?>, key: String): Int = (map[key] as Number).toInt()
    private fun longVal(map: Map<String, Any?>, key: String): Long = (map[key] as Number).toLong()
    private fun doubleVal(map: Map<String, Any?>, key: String): Double = (map[key] as Number).toDouble()
    private fun boolVal(map: Map<String, Any?>, key: String): Boolean = map[key] as Boolean

    @Suppress("UNCHECKED_CAST")
    private fun intList(map: Map<String, Any?>, key: String): List<Int> =
        (map[key] as List<Any?>).map { (it as Number).toInt() }

    @Test
    fun sharedDeterministicVectors_matchKotlinCalculatorAndCalendar() {
        val root = loadSharedVectorsJson()

        for (c in objList(root, "goalCompletionCases")) {
            val actual = DeterministicCalculator.goalCompletionPercent(
                completed = intVal(c, "completed"),
                totalPlanned = intVal(c, "totalPlanned")
            )
            assertEquals(str(c, "name"), doubleVal(c, "expectedPercent"), actual, 1e-6)
        }

        for (c in objList(root, "activityProgressCases")) {
            val actualSec = intVal(c, "actualSeconds")
            val targetSec = intVal(c, "targetSeconds")
            assertEquals(
                str(c, "name"),
                doubleVal(c, "expectedPercent"),
                DeterministicCalculator.activityProgressPercent(actualSec, targetSec),
                1e-6
            )
            assertEquals(
                str(c, "name"),
                intVal(c, "expectedRemainingSeconds"),
                DeterministicCalculator.remainingTargetSeconds(actualSec, targetSec)
            )
        }

        for (c in objList(root, "timerElapsedCases")) {
            val session = ActiveTimerSession(
                state = str(c, "state"),
                accumulatedSeconds = longVal(c, "accumulatedSeconds"),
                lastResumedAtMillis = longVal(c, "lastResumedAtMillis")
            )
            val actualElapsed = DeterministicCalculator.computeTimerElapsedSeconds(
                session = session,
                nowMillis = longVal(c, "nowMillis")
            )
            assertEquals(str(c, "name"), longVal(c, "expectedSeconds"), actualElapsed)
        }

        for (c in objList(root, "calendarAndLeapYearCases")) {
            val year = intVal(c, "year")
            val month = intVal(c, "month")
            assertEquals("leap_$year", boolVal(c, "expectedLeap"), CalendarMath.isLeapYear(year))
            assertEquals("days_${year}_$month", intVal(c, "expectedDays"), CalendarMath.daysInMonth(year, month))
        }

        val scenario = obj(root, "streakAndPerfectDayScenario")
        val todayDate = str(scenario, "todayDate")
        val settings = UserSettings(userId = "vec", restDays = intList(scenario, "restDays"))

        val goals = objList(scenario, "goals").map { g ->
            Goal(
                id = str(g, "id"),
                userId = "vec",
                title = str(g, "id"),
                trackingType = TrackingType.DURATION.name,
                dailyTarget = doubleVal(g, "dailyTarget"),
                status = GoalStatus.ACTIVE.name,
                startDate = str(g, "startDate"),
                scheduledDays = intList(g, "scheduledDays")
            )
        }

        val records = objList(scenario, "records").map { r ->
            val date = str(r, "date")
            val goalId = str(r, "goalId")
            DailyRecord(
                id = "${date}_${goalId}",
                userId = "vec",
                date = date,
                goalId = goalId,
                goalTitleSnapshot = goalId,
                trackingType = TrackingType.DURATION.name,
                targetValue = doubleVal(r, "targetValue"),
                actualValue = doubleVal(r, "actualValue"),
                completed = boolVal(r, "completed")
            )
        }
        val byKey = records.associateBy { "${it.date}_${it.goalId}" }
        val expected = obj(scenario, "expected")

        val streakSummary = StreakAndAnalyticsEngine.computeStreaks(todayDate, goals, records, settings)
        assertEquals(intVal(expected, "currentStreak"), streakSummary.currentStreak)
        assertEquals(intVal(expected, "longestStreak"), streakSummary.longestStreak)
        assertEquals(intVal(expected, "perfectDaysTotal"), streakSummary.perfectDaysTotal)

        val todayEval = StreakAndAnalyticsEngine.evaluateDay(todayDate, todayDate, goals, byKey, settings)
        assertEquals(doubleVal(expected, "todayCompletionPercent"), todayEval.completionPercent, 1e-4)

        val futureEval = StreakAndAnalyticsEngine.evaluateDay("2026-12-05", todayDate, goals, byKey, settings)
        assertEquals(CalendarDayState.valueOf(str(expected, "futureDateState")), futureEval.dayState)

        val restEval = StreakAndAnalyticsEngine.evaluateDay("2026-11-29", todayDate, goals, byKey, settings)
        assertEquals(CalendarDayState.valueOf(str(expected, "restDayState")), restEval.dayState)
    }

    @Test
    fun demoRepository_v4TimerStateMachine_andLinkedGoalSync() = runBlocking {
        val repo = DemoGoalFlowRepository()
        val categories = repo.observeActivityCategories("demo").first()
        assertTrue(categories.size >= 4)
        val guitarCat = categories.firstOrNull { it.linkedGoalId != null } ?: ActivityCategory(
            id = "cat_guitar",
            userId = "demo",
            name = "Guitar",
            dailyTargetSeconds = 1800,
            linkedGoalId = "starter_13_guitar_practice"
        )

        val startRes = repo.startTimerSession(
            userId = "demo",
            category = guitarCat,
            subActivity = null,
            effectiveTargetSeconds = 1800,
            notes = "Chord transitions",
            nowMillis = 1_700_000_000_000L
        )
        assertTrue(startRes.isSuccess)
        val activeAfterStart = repo.observeActiveTimerSession("demo").first()
        assertNotNull(activeAfterStart)
        assertEquals(TimerSessionState.RUNNING.name, activeAfterStart!!.state)
        assertEquals(1L, activeAfterStart.revision)

        val pauseRes = repo.pauseTimerSession("demo", nowMillis = 1_700_000_120_000L)
        assertTrue(pauseRes.isSuccess)
        val activeAfterPause = repo.observeActiveTimerSession("demo").first()!!
        assertEquals(TimerSessionState.PAUSED.name, activeAfterPause.state)
        assertEquals(120L, activeAfterPause.accumulatedSeconds)
        assertEquals(2L, activeAfterPause.revision)

        val resumeRes = repo.resumeTimerSession("demo", nowMillis = 1_700_000_150_000L)
        assertTrue(resumeRes.isSuccess)
        val activeAfterResume = repo.observeActiveTimerSession("demo").first()!!
        assertEquals(TimerSessionState.RUNNING.name, activeAfterResume.state)
        assertEquals(3L, activeAfterResume.revision)

        val today = CalendarMath.todayDateString()
        val finishRes = repo.finishTimerSession(
            userId = "demo",
            dateString = today,
            nowMillis = 1_700_000_210_000L,
            notesOverride = "Completed drills"
        )
        assertTrue(finishRes.isSuccess)
        val loggedSession = finishRes.getOrThrow()
        assertEquals(180, loggedSession.actualSeconds)
        assertEquals("Completed drills", loggedSession.notes)
        val afterFinish = repo.observeActiveTimerSession("demo").first()
        assertEquals(TimerSessionState.IDLE.name, afterFinish?.state)
        assertEquals(0L, afterFinish?.accumulatedSeconds)

        val summaries = repo.observeDailySummaries("demo", today).first()
        assertTrue(summaries.any { it.date == today && it.completedSessionsCount >= 1 })
    }

    /** Minimal pure-Kotlin JSON parser so unit tests run cleanly without org.json Android stubs. */
    private class SimpleJsonParser(private val src: String) {
        private var pos = 0

        fun parseValue(): Any? {
            skipWs()
            if (pos >= src.length) error("Unexpected EOF")
            return when (src[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't', 'f' -> parseBoolean()
                'n' -> { pos += 4; null }
                else -> parseNumber()
            }
        }

        private fun parseObject(): Map<String, Any?> {
            pos++ // '{'
            val map = LinkedHashMap<String, Any?>()
            skipWs()
            if (src[pos] == '}') { pos++; return map }
            while (true) {
                skipWs()
                val key = parseString()
                skipWs()
                require(src[pos] == ':')
                pos++
                val value = parseValue()
                map[key] = value
                skipWs()
                if (src[pos] == '}') { pos++; return map }
                require(src[pos] == ',')
                pos++
            }
        }

        private fun parseArray(): List<Any?> {
            pos++ // '['
            val list = ArrayList<Any?>()
            skipWs()
            if (src[pos] == ']') { pos++; return list }
            while (true) {
                list.add(parseValue())
                skipWs()
                if (src[pos] == ']') { pos++; return list }
                require(src[pos] == ',')
                pos++
            }
        }

        private fun parseString(): String {
            require(src[pos] == '"')
            pos++
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                if (ch == '"') return sb.toString()
                if (ch == '\\') {
                    val esc = src[pos++]
                    when (esc) {
                        '"', '\\', '/' -> sb.append(esc)
                        'b' -> sb.append('\b')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            sb.append(src.substring(pos, pos + 4).toInt(16).toChar())
                            pos += 4
                        }
                        else -> sb.append(esc)
                    }
                } else {
                    sb.append(ch)
                }
            }
            error("Unterminated string")
        }

        private fun parseBoolean(): Boolean {
            return if (src.startsWith("true", pos)) { pos += 4; true } else { pos += 5; false }
        }

        private fun parseNumber(): Number {
            val start = pos
            while (pos < src.length && src[pos] in "-0123456789.eE+") pos++
            val token = src.substring(start, pos)
            return if ('.' in token || 'e' in token || 'E' in token) token.toDouble() else token.toLong()
        }

        private fun skipWs() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }
    }
}
