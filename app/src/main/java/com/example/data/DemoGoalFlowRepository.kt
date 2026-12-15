package com.example.data

import com.example.domain.CalendarMath
import com.example.domain.DeterministicCalculator
import com.example.model.ActiveTimerSession
import com.example.model.ActivityCategory
import com.example.model.ActivitySession
import com.example.model.ActivityTarget
import com.example.model.CategoryStatus
import com.example.model.DailyRecord
import com.example.model.DailySummaryDoc
import com.example.model.Goal
import com.example.model.MonthlySummaryDoc
import com.example.model.NavigationPreferences
import com.example.model.ReminderItem
import com.example.model.StarterGoals
import com.example.model.SubActivity
import com.example.model.SyncStatusState
import com.example.model.TaskItem
import com.example.model.ThemeMode
import com.example.model.TimerSessionState
import com.example.model.UserProfile
import com.example.model.UserSettings
import com.example.model.WeeklyPlan
import com.example.model.WeeklySummaryDoc
import com.example.model.YearlyPlan
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.util.TimeZone
import java.util.UUID

class DemoGoalFlowRepository : GoalFlowRepository {

    override val isDemo: Boolean = true

    private val profileFlow = MutableStateFlow<UserProfile?>(null)
    private val settingsFlow = MutableStateFlow<UserSettings?>(null)
    private val goalsFlow = MutableStateFlow<List<Goal>>(emptyList())
    private val recordsFlow = MutableStateFlow<List<DailyRecord>>(emptyList())
    private val tasksFlow = MutableStateFlow<List<TaskItem>>(emptyList())
    private val yearlyPlansFlow = MutableStateFlow<List<YearlyPlan>>(emptyList())
    private val weeklyPlansFlow = MutableStateFlow<List<WeeklyPlan>>(emptyList())
    private val remindersFlow = MutableStateFlow<List<ReminderItem>>(emptyList())

    private val categoriesFlow = MutableStateFlow<List<ActivityCategory>>(emptyList())
    private val subActivitiesFlow = MutableStateFlow<List<SubActivity>>(emptyList())
    private val activeTimerFlow = MutableStateFlow<ActiveTimerSession?>(null)
    private val sessionsFlow = MutableStateFlow<List<ActivitySession>>(emptyList())
    private val targetsFlow = MutableStateFlow<List<ActivityTarget>>(emptyList())
    private val navPrefsFlow = MutableStateFlow<NavigationPreferences?>(null)
    private val dailySummariesFlow = MutableStateFlow<List<DailySummaryDoc>>(emptyList())
    private val weeklySummariesFlow = MutableStateFlow<List<WeeklySummaryDoc>>(emptyList())
    private val monthlySummariesFlow = MutableStateFlow<List<MonthlySummaryDoc>>(emptyList())
    private val syncStatusFlow = MutableStateFlow(SyncStatusState.SYNCED)

    init {
        seedDemoWorkspace()
    }

    private fun seedDemoWorkspace() {
        val tz = TimeZone.getDefault().id
        val today = CalendarMath.todayDateString(tz)
        val startDate = CalendarMath.addDays(today, -60)
        val goals = StarterGoals.create13StarterGoals("demo", startDate)
        val records = StarterGoals.generateDemoRecords(goals, today)
        val tasks = StarterGoals.generateDemoTasks(today)
        val reminders = StarterGoals.createDefaultReminders("demo")
        val categories = StarterGoals.createStarterActivityCategories("demo", startDate)
        val subActivities = StarterGoals.createStarterSubActivities("demo")
        val sessions = StarterGoals.generateDemoActivitySessions(today, categories, subActivities)
        val year = CalendarMath.parseYearMonthDay(today)?.first ?: 2026
        val weekKey = CalendarMath.weekKey(today)

        val settings = UserSettings(
            id = "preferences",
            userId = "demo",
            themeMode = ThemeMode.SYSTEM.name,
            timezoneId = tz,
            onboardingCompleted = true,
            defaultDashboardTab = "TODAY",
            restDays = emptyList(),
            showWeeklySummary = true,
            showRecentActivity = true,
            lowDataMode = false,
            migrationVersion = 4
        )

        profileFlow.value = UserProfile(
            id = "demo",
            userId = "demo",
            displayName = "Alex (Demo Mode)",
            email = "demo@goalflow.local"
        )
        settingsFlow.value = settings
        goalsFlow.value = goals
        recordsFlow.value = records
        tasksFlow.value = tasks
        yearlyPlansFlow.value = listOf(
            YearlyPlan(
                id = year.toString(),
                userId = "demo",
                year = year,
                focusTheme = "Deep Consistency & Daily Guitar Mastery",
                targetGoalsCount = goals.size,
                notes = "Stay consistent on all 13 core habits and ship personal software projects."
            )
        )
        weeklyPlansFlow.value = listOf(
            WeeklyPlan(
                id = weekKey,
                userId = "demo",
                weekKey = weekKey,
                reflection = "Guitar Practice and Daily Reading are building great momentum. Keep evening social media off.",
                focusGoalIds = listOf("starter_13_guitar", "starter_05_cp", "starter_03_reading")
            )
        )
        remindersFlow.value = reminders
        categoriesFlow.value = categories
        subActivitiesFlow.value = subActivities
        activeTimerFlow.value = null
        sessionsFlow.value = sessions
        targetsFlow.value = emptyList()
        navPrefsFlow.value = NavigationPreferences(id = "mobile", userId = "demo")

        val rebuilt = DeterministicCalculator.rebuildDailyWeeklyMonthlySummaries(
            userId = "demo",
            todayDate = today,
            goals = goals,
            records = records,
            sessions = sessions,
            settings = settings
        )
        dailySummariesFlow.value = rebuilt.daily
        weeklySummariesFlow.value = rebuilt.weekly
        monthlySummariesFlow.value = rebuilt.monthly
    }

    override fun observeProfile(userId: String): Flow<UserProfile?> = profileFlow
    override fun observeSettings(userId: String): Flow<UserSettings?> = settingsFlow
    override fun observeGoals(userId: String): Flow<List<Goal>> = goalsFlow
    override fun observeDailyRecords(userId: String, fromDate: String?): Flow<List<DailyRecord>> =
        if (fromDate.isNullOrBlank()) recordsFlow
        else recordsFlow.map { list -> list.filter { it.date >= fromDate } }

    override fun observeTasks(userId: String): Flow<List<TaskItem>> = tasksFlow
    override fun observeYearlyPlans(userId: String): Flow<List<YearlyPlan>> = yearlyPlansFlow
    override fun observeWeeklyPlans(userId: String): Flow<List<WeeklyPlan>> = weeklyPlansFlow
    override fun observeReminders(userId: String): Flow<List<ReminderItem>> = remindersFlow

    override fun observeActivityCategories(userId: String): Flow<List<ActivityCategory>> =
        categoriesFlow.map { it.sortedBy { c -> c.sortOrder } }

    override fun observeSubActivities(userId: String, categoryId: String): Flow<List<SubActivity>> =
        subActivitiesFlow.map { list -> list.filter { it.categoryId == categoryId }.sortedBy { it.sortOrder } }

    override fun observeActiveTimerSession(userId: String): Flow<ActiveTimerSession?> = activeTimerFlow

    override fun observeRecentActivitySessions(userId: String, limit: Int): Flow<List<ActivitySession>> =
        sessionsFlow.map { it.sortedByDescending { s -> s.startMillis }.take(limit) }

    override fun observeActivityTargets(userId: String): Flow<List<ActivityTarget>> = targetsFlow
    override fun observeNavigationPreferences(userId: String): Flow<NavigationPreferences?> = navPrefsFlow
    override fun observeDailySummaries(userId: String, fromDate: String): Flow<List<DailySummaryDoc>> =
        dailySummariesFlow.map { list -> list.filter { it.date >= fromDate }.sortedBy { it.date } }

    override fun observeWeeklySummaries(userId: String): Flow<List<WeeklySummaryDoc>> = weeklySummariesFlow
    override fun observeMonthlySummaries(userId: String): Flow<List<MonthlySummaryDoc>> = monthlySummariesFlow
    override fun observeSyncStatus(userId: String): Flow<SyncStatusState> = syncStatusFlow

    override suspend fun loadActivitySessionsPage(
        userId: String,
        categoryId: String?,
        dateFrom: String?,
        dateTo: String?,
        limit: Int,
        cursorSessionId: String?
    ): Result<SessionPageResult> {
        val filtered = sessionsFlow.value
            .filter { s ->
                (categoryId.isNullOrBlank() || s.categoryId == categoryId) &&
                    (dateFrom.isNullOrBlank() || s.date >= dateFrom) &&
                    (dateTo.isNullOrBlank() || s.date <= dateTo)
            }
            .sortedByDescending { it.startMillis }

        val startIdx = if (cursorSessionId == null) 0 else {
            val found = filtered.indexOfFirst { it.id == cursorSessionId }
            if (found >= 0) found + 1 else filtered.size
        }
        val slice = filtered.drop(startIdx).take(limit)
        val hasMore = startIdx + slice.size < filtered.size
        return Result.success(
            SessionPageResult(
                sessions = slice,
                hasMore = hasMore,
                nextCursorId = slice.lastOrNull()?.id
            )
        )
    }

    override suspend fun ensureUserInitialized(
        userId: String,
        displayName: String,
        email: String,
        defaultTimezone: String
    ): Result<Unit> = Result.success(Unit)

    override suspend fun completeOnboarding(
        userId: String,
        useStarterTemplate: Boolean,
        startDate: String
    ): Result<Unit> {
        if (useStarterTemplate) {
            goalsFlow.value = StarterGoals.create13StarterGoals("demo", startDate)
            categoriesFlow.value = StarterGoals.createStarterActivityCategories("demo", startDate)
            subActivitiesFlow.value = StarterGoals.createStarterSubActivities("demo")
        } else {
            goalsFlow.value = emptyList()
            categoriesFlow.value = emptyList()
            subActivitiesFlow.value = emptyList()
        }
        settingsFlow.update { it?.copy(onboardingCompleted = true) }
        return Result.success(Unit)
    }

    override suspend fun updateProfile(
        userId: String,
        displayName: String,
        photoLocalUri: String?
    ): Result<Unit> {
        profileFlow.update { current ->
            current?.copy(
                displayName = displayName.ifBlank { current.displayName },
                photoLocalUri = photoLocalUri ?: current.photoLocalUri
            )
        }
        return Result.success(Unit)
    }

    override suspend fun updateSettings(userId: String, settings: UserSettings): Result<Unit> {
        settingsFlow.value = settings
        return Result.success(Unit)
    }

    override suspend fun saveGoal(userId: String, goal: Goal): Result<String> {
        val finalId = goal.id.ifBlank { "demo_goal_${UUID.randomUUID().toString().take(8)}" }
        val saved = goal.copy(id = finalId, userId = "demo")
        goalsFlow.update { current ->
            val idx = current.indexOfFirst { it.id == finalId }
            if (idx >= 0) current.toMutableList().apply { set(idx, saved) } else current + saved
        }
        return Result.success(finalId)
    }

    override suspend fun reorderGoals(userId: String, orderedGoals: List<Goal>): Result<Unit> {
        val reordered = orderedGoals.mapIndexed { index, goal -> goal.copy(sortOrder = index) }.associateBy { it.id }
        goalsFlow.update { current -> current.map { reordered[it.id] ?: it }.sortedBy { it.sortOrder } }
        return Result.success(Unit)
    }

    override suspend fun setGoalStatus(userId: String, goalId: String, status: String): Result<Unit> {
        goalsFlow.update { current -> current.map { if (it.id == goalId) it.copy(status = status) else it } }
        return Result.success(Unit)
    }

    override suspend fun deleteGoal(userId: String, goalId: String, retainHistory: Boolean): Result<Unit> {
        goalsFlow.update { current -> current.filterNot { it.id == goalId } }
        if (!retainHistory) {
            recordsFlow.update { current -> current.filterNot { it.goalId == goalId } }
        }
        return Result.success(Unit)
    }

    override suspend fun upsertDailyRecord(userId: String, record: DailyRecord): Result<Unit> {
        val finalId = record.id.ifBlank { "${record.date}_${record.goalId}" }
        val saved = record.copy(id = finalId, userId = "demo")
        recordsFlow.update { current ->
            val idx = current.indexOfFirst { it.id == finalId }
            if (idx >= 0) current.toMutableList().apply { set(idx, saved) } else current + saved
        }
        return Result.success(Unit)
    }

    override suspend fun saveTask(userId: String, task: TaskItem): Result<Unit> {
        val finalId = task.id.ifBlank { "demo_task_${UUID.randomUUID().toString().take(8)}" }
        val saved = task.copy(id = finalId, userId = "demo")
        tasksFlow.update { current ->
            val idx = current.indexOfFirst { it.id == finalId }
            if (idx >= 0) current.toMutableList().apply { set(idx, saved) } else current + saved
        }
        return Result.success(Unit)
    }

    override suspend fun toggleTaskCompleted(userId: String, taskId: String, completed: Boolean): Result<Unit> {
        tasksFlow.update { current -> current.map { if (it.id == taskId) it.copy(completed = completed) else it } }
        return Result.success(Unit)
    }

    override suspend fun deleteTask(userId: String, taskId: String): Result<Unit> {
        tasksFlow.update { current -> current.filterNot { it.id == taskId } }
        return Result.success(Unit)
    }

    override suspend fun saveYearlyPlan(userId: String, plan: YearlyPlan): Result<Unit> {
        val finalId = plan.id.ifBlank { plan.year.toString() }
        val saved = plan.copy(id = finalId, userId = "demo")
        yearlyPlansFlow.update { current ->
            val idx = current.indexOfFirst { it.id == finalId }
            if (idx >= 0) current.toMutableList().apply { set(idx, saved) } else current + saved
        }
        return Result.success(Unit)
    }

    override suspend fun saveWeeklyPlan(userId: String, plan: WeeklyPlan): Result<Unit> {
        val finalId = plan.id.ifBlank { plan.weekKey }
        val saved = plan.copy(id = finalId, userId = "demo")
        weeklyPlansFlow.update { current ->
            val idx = current.indexOfFirst { it.id == finalId }
            if (idx >= 0) current.toMutableList().apply { set(idx, saved) } else current + saved
        }
        return Result.success(Unit)
    }

    override suspend fun saveReminder(userId: String, reminder: ReminderItem): Result<Unit> {
        val finalId = reminder.id.ifBlank { "demo_rem_${UUID.randomUUID().toString().take(8)}" }
        val saved = reminder.copy(id = finalId, userId = "demo")
        remindersFlow.update { current ->
            val idx = current.indexOfFirst { it.id == finalId }
            if (idx >= 0) current.toMutableList().apply { set(idx, saved) } else current + saved
        }
        return Result.success(Unit)
    }

    override suspend fun toggleReminder(userId: String, reminderId: String, enabled: Boolean): Result<Unit> {
        remindersFlow.update { current -> current.map { if (it.id == reminderId) it.copy(enabled = enabled) else it } }
        return Result.success(Unit)
    }

    override suspend fun deleteReminder(userId: String, reminderId: String): Result<Unit> {
        remindersFlow.update { current -> current.filterNot { it.id == reminderId } }
        return Result.success(Unit)
    }

    override suspend fun saveActivityCategory(userId: String, category: ActivityCategory): Result<String> {
        val finalId = category.id.ifBlank { "demo_cat_${UUID.randomUUID().toString().take(8)}" }
        val saved = category.copy(id = finalId, userId = "demo")
        categoriesFlow.update { current ->
            val idx = current.indexOfFirst { it.id == finalId }
            if (idx >= 0) current.toMutableList().apply { set(idx, saved) } else current + saved
        }
        return Result.success(finalId)
    }

    override suspend fun reorderActivityCategories(userId: String, orderedCategories: List<ActivityCategory>): Result<Unit> {
        val map = orderedCategories.mapIndexed { idx, cat -> cat.copy(sortOrder = idx) }.associateBy { it.id }
        categoriesFlow.update { current -> current.map { map[it.id] ?: it }.sortedBy { it.sortOrder } }
        return Result.success(Unit)
    }

    override suspend fun setActivityCategoryStatus(userId: String, categoryId: String, status: String): Result<Unit> {
        categoriesFlow.update { current ->
            current.map { if (it.id == categoryId) it.copy(status = CategoryStatus.safeFrom(status).name) else it }
        }
        return Result.success(Unit)
    }

    override suspend fun deleteActivityCategory(userId: String, categoryId: String, retainSessions: Boolean): Result<Unit> {
        categoriesFlow.update { current -> current.filterNot { it.id == categoryId } }
        subActivitiesFlow.update { current -> current.filterNot { it.categoryId == categoryId } }
        if (!retainSessions) {
            sessionsFlow.update { current -> current.filterNot { it.categoryId == categoryId } }
        }
        return Result.success(Unit)
    }

    override suspend fun saveSubActivity(userId: String, subActivity: SubActivity): Result<String> {
        val finalId = subActivity.id.ifBlank { "demo_sub_${UUID.randomUUID().toString().take(8)}" }
        val saved = subActivity.copy(id = finalId, userId = "demo")
        subActivitiesFlow.update { current ->
            val idx = current.indexOfFirst { it.id == finalId }
            if (idx >= 0) current.toMutableList().apply { set(idx, saved) } else current + saved
        }
        return Result.success(finalId)
    }

    override suspend fun reorderSubActivities(userId: String, categoryId: String, orderedSubActivities: List<SubActivity>): Result<Unit> {
        val map = orderedSubActivities.mapIndexed { idx, s -> s.copy(sortOrder = idx) }.associateBy { it.id }
        subActivitiesFlow.update { current -> current.map { map[it.id] ?: it } }
        return Result.success(Unit)
    }

    override suspend fun setSubActivityStatus(userId: String, categoryId: String, subActivityId: String, status: String): Result<Unit> {
        subActivitiesFlow.update { current ->
            current.map {
                if (it.id == subActivityId && it.categoryId == categoryId) it.copy(status = CategoryStatus.safeFrom(status).name)
                else it
            }
        }
        return Result.success(Unit)
    }

    override suspend fun deleteSubActivity(userId: String, categoryId: String, subActivityId: String): Result<Unit> {
        subActivitiesFlow.update { current -> current.filterNot { it.id == subActivityId && it.categoryId == categoryId } }
        return Result.success(Unit)
    }

    override suspend fun saveActivityTarget(userId: String, target: ActivityTarget): Result<Unit> {
        val finalId = target.id.ifBlank { "${target.categoryId}_${target.effectiveFromDate}" }
        val saved = target.copy(id = finalId, userId = "demo")
        targetsFlow.update { current ->
            val idx = current.indexOfFirst { it.id == finalId }
            if (idx >= 0) current.toMutableList().apply { set(idx, saved) } else current + saved
        }
        categoriesFlow.update { cats ->
            cats.map { c ->
                if (c.id == target.categoryId) c.copy(dailyTargetSeconds = target.dailyTargetSeconds) else c
            }
        }
        return Result.success(Unit)
    }

    override suspend fun startTimerSession(
        userId: String,
        category: ActivityCategory,
        subActivity: SubActivity?,
        effectiveTargetSeconds: Int,
        notes: String,
        nowMillis: Long
    ): Result<ActiveTimerSession> {
        val current = activeTimerFlow.value
        if (current != null && (current.resolvedState() == TimerSessionState.RUNNING || current.resolvedState() == TimerSessionState.PAUSED)) {
            return Result.failure(IllegalStateException("Finish or cancel the active \"${current.categoryNameSnapshot}\" session first."))
        }
        val next = ActiveTimerSession(
            id = "current",
            userId = "demo",
            state = TimerSessionState.RUNNING.name,
            categoryId = category.id,
            categoryNameSnapshot = category.name,
            subActivityId = subActivity?.id,
            subActivityNameSnapshot = subActivity?.name,
            targetSeconds = effectiveTargetSeconds.coerceIn(0, 86400),
            startedAtMillis = nowMillis,
            lastResumedAtMillis = nowMillis,
            accumulatedSeconds = 0L,
            notes = notes,
            revision = (current?.revision ?: 0L) + 1L,
            updatedByDevice = "android-demo"
        )
        activeTimerFlow.value = next
        return Result.success(next)
    }

    override suspend fun pauseTimerSession(userId: String, nowMillis: Long): Result<ActiveTimerSession> {
        val current = activeTimerFlow.value ?: return Result.failure(IllegalStateException("No active timer"))
        if (current.resolvedState() != TimerSessionState.RUNNING) return Result.success(current)
        val elapsed = DeterministicCalculator.computeTimerElapsedSeconds(current, nowMillis)
        val paused = current.copy(
            state = TimerSessionState.PAUSED.name,
            accumulatedSeconds = elapsed,
            revision = current.revision + 1L
        )
        activeTimerFlow.value = paused
        return Result.success(paused)
    }

    override suspend fun resumeTimerSession(userId: String, nowMillis: Long): Result<ActiveTimerSession> {
        val current = activeTimerFlow.value ?: return Result.failure(IllegalStateException("No active timer"))
        if (current.resolvedState() != TimerSessionState.PAUSED) return Result.success(current)
        val resumed = current.copy(
            state = TimerSessionState.RUNNING.name,
            lastResumedAtMillis = nowMillis,
            revision = current.revision + 1L
        )
        activeTimerFlow.value = resumed
        return Result.success(resumed)
    }

    override suspend fun updateActiveTimerNotes(userId: String, notes: String): Result<Unit> {
        activeTimerFlow.update { it?.copy(notes = notes.take(1000)) }
        return Result.success(Unit)
    }

    override suspend fun finishTimerSession(
        userId: String,
        dateString: String,
        nowMillis: Long,
        notesOverride: String?
    ): Result<ActivitySession> {
        val current = activeTimerFlow.value ?: return Result.failure(IllegalStateException("No active timer session"))
        val totalSec = DeterministicCalculator.computeTimerElapsedSeconds(current, nowMillis)
            .toInt()
            .coerceAtLeast(1)
        val session = ActivitySession(
            id = "demo_sess_${UUID.randomUUID().toString().take(8)}",
            userId = "demo",
            date = dateString,
            categoryId = current.categoryId,
            categoryNameSnapshot = current.categoryNameSnapshot,
            subActivityId = current.subActivityId,
            subActivityNameSnapshot = current.subActivityNameSnapshot,
            startMillis = current.startedAtMillis.coerceAtLeast(nowMillis - totalSec * 1000L),
            endMillis = nowMillis.coerceAtLeast(current.startedAtMillis),
            actualSeconds = totalSec,
            targetSeconds = current.targetSeconds,
            notes = (notesOverride ?: current.notes).take(1000),
            status = TimerSessionState.COMPLETED.name,
            manualEntry = false
        )
        sessionsFlow.update { listOf(session) + it }
        activeTimerFlow.value = current.copy(
            state = TimerSessionState.IDLE.name,
            accumulatedSeconds = 0L,
            startedAtMillis = 0L,
            lastResumedAtMillis = 0L,
            notes = "",
            revision = current.revision + 1L
        )
        syncLinkedGoalIfApplicable(current.categoryId, dateString, totalSec, session.notes)
        rebuildAllSummaries("demo", dateString)
        return Result.success(session)
    }

    override suspend fun cancelTimerSession(userId: String): Result<Unit> {
        val current = activeTimerFlow.value ?: return Result.success(Unit)
        activeTimerFlow.value = current.copy(
            state = TimerSessionState.IDLE.name,
            accumulatedSeconds = 0L,
            startedAtMillis = 0L,
            lastResumedAtMillis = 0L,
            notes = "",
            revision = current.revision + 1L
        )
        return Result.success(Unit)
    }

    override suspend fun logManualActivitySession(
        userId: String,
        category: ActivityCategory,
        subActivity: SubActivity?,
        dateString: String,
        durationSeconds: Int,
        effectiveTargetSeconds: Int,
        notes: String,
        nowMillis: Long
    ): Result<ActivitySession> {
        val safeSec = durationSeconds.coerceIn(1, 86400)
        val session = ActivitySession(
            id = "demo_sess_${UUID.randomUUID().toString().take(8)}",
            userId = "demo",
            date = dateString,
            categoryId = category.id,
            categoryNameSnapshot = category.name,
            subActivityId = subActivity?.id,
            subActivityNameSnapshot = subActivity?.name,
            startMillis = (nowMillis - safeSec * 1000L).coerceAtLeast(0L),
            endMillis = nowMillis,
            actualSeconds = safeSec,
            targetSeconds = effectiveTargetSeconds.coerceIn(0, 86400),
            notes = notes.take(1000),
            status = TimerSessionState.COMPLETED.name,
            manualEntry = true
        )
        sessionsFlow.update { listOf(session) + it }
        syncLinkedGoalIfApplicable(category.id, dateString, safeSec, notes)
        rebuildAllSummaries("demo", dateString)
        return Result.success(session)
    }

    private fun syncLinkedGoalIfApplicable(categoryId: String, dateString: String, addedSeconds: Int, note: String) {
        val category = categoriesFlow.value.firstOrNull { it.id == categoryId } ?: return
        val goalId = category.linkedGoalId ?: return
        val goal = goalsFlow.value.firstOrNull { it.id == goalId } ?: return
        val recId = "${dateString}_${goal.id}"
        val existing = recordsFlow.value.firstOrNull { it.id == recId }
        val addedMinutes = addedSeconds / 60.0
        val newActual = ((existing?.actualValue ?: 0.0) + addedMinutes).coerceAtLeast(0.0)
        val mergedNote = listOfNotNull(existing?.notes?.takeIf { it.isNotBlank() }, note.takeIf { it.isNotBlank() })
            .joinToString(" • ").take(1000)
        val updatedRec = DailyRecord(
            id = recId,
            userId = "demo",
            date = dateString,
            goalId = goal.id,
            goalTitleSnapshot = goal.title,
            trackingType = goal.trackingType,
            targetValue = goal.dailyTarget.coerceAtLeast(1.0),
            actualValue = newActual,
            completed = newActual >= goal.dailyTarget.coerceAtLeast(1.0),
            notes = mergedNote
        )
        recordsFlow.update { current ->
            val idx = current.indexOfFirst { it.id == recId }
            if (idx >= 0) current.toMutableList().apply { set(idx, updatedRec) } else current + updatedRec
        }
    }

    override suspend fun updateActivitySession(userId: String, session: ActivitySession): Result<Unit> {
        sessionsFlow.update { current ->
            current.map { if (it.id == session.id) session else it }
        }
        rebuildAllSummaries("demo", CalendarMath.todayDateString())
        return Result.success(Unit)
    }

    override suspend fun deleteActivitySession(userId: String, session: ActivitySession): Result<Unit> {
        sessionsFlow.update { current -> current.filterNot { it.id == session.id } }
        rebuildAllSummaries("demo", CalendarMath.todayDateString())
        return Result.success(Unit)
    }

    override suspend fun saveNavigationPreferences(userId: String, prefs: NavigationPreferences): Result<Unit> {
        navPrefsFlow.value = prefs.copy(id = "mobile", userId = "demo", version = prefs.version + 1)
        return Result.success(Unit)
    }

    override suspend fun restoreDefaultNavigationPreferences(userId: String): Result<Unit> {
        navPrefsFlow.value = NavigationPreferences(id = "mobile", userId = "demo")
        return Result.success(Unit)
    }

    override suspend fun rebuildAllSummaries(userId: String, todayDate: String): Result<Int> {
        val settings = settingsFlow.value ?: UserSettings(userId = "demo")
        val rebuilt = DeterministicCalculator.rebuildDailyWeeklyMonthlySummaries(
            userId = "demo",
            todayDate = todayDate,
            goals = goalsFlow.value,
            records = recordsFlow.value,
            sessions = sessionsFlow.value,
            settings = settings
        )
        dailySummariesFlow.value = rebuilt.daily
        weeklySummariesFlow.value = rebuilt.weekly
        monthlySummariesFlow.value = rebuilt.monthly
        return Result.success(rebuilt.daily.size + rebuilt.weekly.size + rebuilt.monthly.size)
    }

    override suspend fun importData(
        userId: String,
        goalsToCreate: List<Goal>,
        recordsToInsert: List<DailyRecord>,
        existingRecordIds: Set<String>
    ): Result<Int> {
        var count = 0
        if (goalsToCreate.isNotEmpty()) {
            goalsFlow.update { current -> current + goalsToCreate.map { it.copy(userId = "demo") } }
            count += goalsToCreate.size
        }
        val newRecords = recordsToInsert.filter {
            val id = it.id.ifBlank { "${it.date}_${it.goalId}" }
            id !in existingRecordIds
        }
        if (newRecords.isNotEmpty()) {
            recordsFlow.update { current -> current + newRecords.map { it.copy(userId = "demo") } }
            count += newRecords.size
        }
        return Result.success(count)
    }

    override suspend fun resetDemoData(): Result<Unit> {
        seedDemoWorkspace()
        return Result.success(Unit)
    }
}
