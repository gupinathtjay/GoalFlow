package com.example.viewmodel

import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GoalFlowRepository
import com.example.domain.CalendarMath
import com.example.domain.DailySummary
import com.example.domain.DeterministicCalculator
import com.example.domain.GuitarAnalytics
import com.example.domain.RecentActivityItem
import com.example.domain.StreakAnalyticsSummary
import com.example.domain.StreakAndAnalyticsEngine
import com.example.model.ActiveTimerSession
import com.example.model.ActivityCategory
import com.example.model.ActivitySession
import com.example.model.ActivityTarget
import com.example.model.CategoryStatus
import com.example.model.DailyRecord
import com.example.model.DailySummaryDoc
import com.example.model.Goal
import com.example.model.GoalStatus
import com.example.model.MonthlySummaryDoc
import com.example.model.NavigationPreferences
import com.example.model.ReminderItem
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
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.TimeZone

sealed interface GoalFlowUiState {
    data object Loading : GoalFlowUiState
    data class Error(val message: String) : GoalFlowUiState
    data class Ready(
        val isDemo: Boolean,
        val userId: String,
        val profile: UserProfile?,
        val settings: UserSettings,
        val goals: List<Goal>,
        val records: List<DailyRecord>,
        val tasks: List<TaskItem>,
        val yearlyPlans: List<YearlyPlan>,
        val weeklyPlans: List<WeeklyPlan>,
        val reminders: List<ReminderItem>,
        val todayDate: String,
        val todaySummary: DailySummary,
        val streakSummary: StreakAnalyticsSummary,
        val guitarAnalytics: GuitarAnalytics,
        val recentActivity: List<RecentActivityItem>,
        val recordsByKey: Map<String, DailyRecord>,
        // V4 Activity Studio, Timer & Customization
        val activityCategories: List<ActivityCategory> = emptyList(),
        val activeTimer: ActiveTimerSession? = null,
        val recentSessions: List<ActivitySession> = emptyList(),
        val activityTargets: List<ActivityTarget> = emptyList(),
        val navigationPreferences: NavigationPreferences = NavigationPreferences(),
        val dailySummaries: List<DailySummaryDoc> = emptyList(),
        val weeklySummaries: List<WeeklySummaryDoc> = emptyList(),
        val monthlySummaries: List<MonthlySummaryDoc> = emptyList(),
        val syncStatus: SyncStatusState = SyncStatusState.SYNCED
    ) : GoalFlowUiState
}

data class GuitarTimerState(
    val isRunning: Boolean = false,
    val accumulatedMillis: Long = 0L,
    val startedAtElapsedRealtime: Long = 0L,
    val displaySeconds: Long = 0L,
    val selectedTags: Set<String> = emptySet(),
    val notes: String = ""
)

data class SessionHistoryState(
    val sessions: List<ActivitySession> = emptyList(),
    val hasMore: Boolean = false,
    val nextCursorId: String? = null,
    val isLoading: Boolean = false,
    val filterCategoryId: String? = null,
    val filterDateFrom: String? = null,
    val filterDateTo: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class GoalFlowViewModel(
    private val repository: GoalFlowRepository,
    private val currentUserId: String,
    initialDisplayName: String,
    initialEmail: String
) : ViewModel() {

    private val _events = MutableSharedFlow<String>()
    val events = _events.asSharedFlow()

    private val _selectedDate = MutableStateFlow(CalendarMath.todayDateString())
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    private val _guitarTimer = MutableStateFlow(GuitarTimerState())
    val guitarTimer: StateFlow<GuitarTimerState> = _guitarTimer.asStateFlow()

    private val _activeTimerElapsedSeconds = MutableStateFlow(0L)
    val activeTimerElapsedSeconds: StateFlow<Long> = _activeTimerElapsedSeconds.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _observedCategoryId = MutableStateFlow<String?>(null)
    val observedSubActivities: StateFlow<List<SubActivity>> = _observedCategoryId
        .flatMapLatest { catId ->
            if (catId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeSubActivities(currentUserId, catId)
        }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _sessionHistory = MutableStateFlow(SessionHistoryState())
    val sessionHistory: StateFlow<SessionHistoryState> = _sessionHistory.asStateFlow()

    private val settingsFlow = repository.observeSettings(currentUserId)

    private val lowDataFlagFlow = settingsFlow
        .distinctUntilChanged { old, new -> (old?.lowDataMode ?: false) == (new?.lowDataMode ?: false) && (old?.timezoneId == new?.timezoneId) }

    private val recordsFlow: Flow<List<DailyRecord>> = lowDataFlagFlow.flatMapLatest { settings ->
        val tz = settings?.timezoneId ?: TimeZone.getDefault().id
        val fromDate = if (settings?.lowDataMode == true) {
            CalendarMath.addDays(CalendarMath.todayDateString(tz), -35)
        } else null
        repository.observeDailyRecords(currentUserId, fromDate)
    }

    private val recentSessionsFlow: Flow<List<ActivitySession>> = lowDataFlagFlow.flatMapLatest { settings ->
        val limit = if (settings?.lowDataMode == true) 20 else 60
        repository.observeRecentActivitySessions(currentUserId, limit)
    }

    private val dailySummariesFlow: Flow<List<DailySummaryDoc>> = lowDataFlagFlow.flatMapLatest { settings ->
        val tz = settings?.timezoneId ?: TimeZone.getDefault().id
        val daysBack = if (settings?.lowDataMode == true) -35 else -90
        val fromDate = CalendarMath.addDays(CalendarMath.todayDateString(tz), daysBack)
        repository.observeDailySummaries(currentUserId, fromDate)
    }

    private val coreStreams = combine(
        repository.observeProfile(currentUserId),
        settingsFlow,
        repository.observeGoals(currentUserId),
        recordsFlow,
        repository.observeTasks(currentUserId)
    ) { profile, settings, goals, records, tasks ->
        CoreBundle(profile, settings, goals, records, tasks)
    }

    private val planStreams = combine(
        repository.observeYearlyPlans(currentUserId),
        repository.observeWeeklyPlans(currentUserId),
        repository.observeReminders(currentUserId)
    ) { yearly, weekly, reminders ->
        PlanBundle(yearly, weekly, reminders)
    }

    private val studioPrimaryStreams = combine(
        repository.observeActivityCategories(currentUserId),
        repository.observeActiveTimerSession(currentUserId),
        recentSessionsFlow,
        repository.observeActivityTargets(currentUserId),
        repository.observeNavigationPreferences(currentUserId)
    ) { categories, activeTimer, sessions, targets, navPrefs ->
        StudioPrimaryBundle(categories, activeTimer, sessions, targets, navPrefs)
    }

    private val studioSummaryStreams = combine(
        dailySummariesFlow,
        repository.observeWeeklySummaries(currentUserId),
        repository.observeMonthlySummaries(currentUserId),
        repository.observeSyncStatus(currentUserId)
    ) { daily, weekly, monthly, sync ->
        StudioSummaryBundle(daily, weekly, monthly, sync)
    }

    val uiState: StateFlow<GoalFlowUiState> = combine(
        coreStreams,
        planStreams,
        studioPrimaryStreams,
        studioSummaryStreams
    ) { core, plans, studio, summaries ->
        val effectiveSettings = core.settings ?: UserSettings(
            userId = currentUserId,
            timezoneId = TimeZone.getDefault().id,
            onboardingCompleted = repository.isDemo
        )
        val today = CalendarMath.todayDateString(effectiveSettings.timezoneId)
        val recordsByKey = core.records.associateBy { "${it.date}_${it.goalId}" }
        val todaySummary = StreakAndAnalyticsEngine.evaluateDay(
            date = today,
            today = today,
            goals = core.goals,
            recordsByDateAndGoal = recordsByKey,
            settings = effectiveSettings
        )
        val streaks = StreakAndAnalyticsEngine.computeStreaks(
            today = today,
            goals = core.goals,
            records = core.records,
            settings = effectiveSettings
        )
        val guitar = StreakAndAnalyticsEngine.computeGuitarAnalytics(
            today = today,
            goals = core.goals,
            records = core.records
        )
        val recent = StreakAndAnalyticsEngine.buildRecentActivity(core.records, core.tasks)

        GoalFlowUiState.Ready(
            isDemo = repository.isDemo,
            userId = currentUserId,
            profile = core.profile,
            settings = effectiveSettings,
            goals = core.goals,
            records = core.records,
            tasks = core.tasks,
            yearlyPlans = plans.yearlyPlans,
            weeklyPlans = plans.weeklyPlans,
            reminders = plans.reminders,
            todayDate = today,
            todaySummary = todaySummary,
            streakSummary = streaks,
            guitarAnalytics = guitar,
            recentActivity = recent,
            recordsByKey = recordsByKey,
            activityCategories = studio.categories,
            activeTimer = studio.activeTimer,
            recentSessions = studio.sessions,
            activityTargets = studio.targets,
            navigationPreferences = studio.navPrefs ?: NavigationPreferences(id = "mobile", userId = currentUserId),
            dailySummaries = summaries.daily,
            weeklySummaries = summaries.weekly,
            monthlySummaries = summaries.monthly,
            syncStatus = summaries.syncStatus
        ) as GoalFlowUiState
    }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing GoalFlow workspace", rootError)
            emit(GoalFlowUiState.Error(rootError.localizedMessage ?: "Failed to sync workspace"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = GoalFlowUiState.Loading
        )

    init {
        if (!repository.isDemo) {
            viewModelScope.launch {
                val res = repository.ensureUserInitialized(
                    userId = currentUserId,
                    displayName = initialDisplayName,
                    email = initialEmail,
                    defaultTimezone = TimeZone.getDefault().id
                )
                if (res.isFailure) {
                    _events.emit(res.exceptionOrNull()?.localizedMessage ?: "Failed to initialize account")
                }
            }
        }
        // Lightweight UI-only ticker (never writes to Firestore on tick!)
        viewModelScope.launch {
            while (true) {
                delay(500L)
                val gt = _guitarTimer.value
                if (gt.isRunning) {
                    val elapsed = gt.accumulatedMillis + (SystemClock.elapsedRealtime() - gt.startedAtElapsedRealtime)
                    _guitarTimer.update { it.copy(displaySeconds = (elapsed / 1000L).coerceAtLeast(0L)) }
                }
                val active = (uiState.value as? GoalFlowUiState.Ready)?.activeTimer
                _activeTimerElapsedSeconds.value = DeterministicCalculator.computeTimerElapsedSeconds(
                    active,
                    System.currentTimeMillis()
                )
            }
        }
    }

    fun selectDate(date: String) {
        _selectedDate.value = date
    }

    fun selectStudioCategoryForObservation(categoryId: String?) {
        _observedCategoryId.value = categoryId
    }

    fun completeOnboarding(useStarterTemplate: Boolean) {
        viewModelScope.launch {
            _isBusy.value = true
            val tz = (uiState.value as? GoalFlowUiState.Ready)?.settings?.timezoneId ?: TimeZone.getDefault().id
            val startDate = CalendarMath.todayDateString(tz)
            val res = repository.completeOnboarding(currentUserId, useStarterTemplate, startDate)
            _isBusy.value = false
            if (res.isFailure) {
                _events.emit(res.exceptionOrNull()?.localizedMessage ?: "Could not save onboarding choice")
            }
        }
    }

    // Legacy / Core Goal & Habit CRUD (Preserved intact)
    fun saveGoal(goal: Goal) {
        viewModelScope.launch {
            val res = repository.saveGoal(currentUserId, goal)
            if (res.isSuccess) _events.emit("Saved \"${goal.title}\"")
            else _events.emit(res.exceptionOrNull()?.localizedMessage ?: "Failed to save goal")
        }
    }

    fun moveGoalOrder(goals: List<Goal>, index: Int, delta: Int) {
        val targetIndex = index + delta
        if (index !in goals.indices || targetIndex !in goals.indices) return
        val mutable = goals.toMutableList()
        val item = mutable.removeAt(index)
        mutable.add(targetIndex, item)
        viewModelScope.launch {
            val res = repository.reorderGoals(currentUserId, mutable)
            if (res.isFailure) _events.emit(res.exceptionOrNull()?.localizedMessage ?: "Failed to reorder goals")
        }
    }

    fun archiveOrRestoreGoal(goal: Goal) {
        val nextStatus = if (goal.resolvedStatus() == GoalStatus.ARCHIVED) GoalStatus.ACTIVE.name else GoalStatus.ARCHIVED.name
        viewModelScope.launch {
            val res = repository.setGoalStatus(currentUserId, goal.id, nextStatus)
            if (res.isSuccess) _events.emit(if (nextStatus == GoalStatus.ARCHIVED.name) "Archived \"${goal.title}\"" else "Restored \"${goal.title}\"")
            else _events.emit(res.exceptionOrNull()?.localizedMessage ?: "Failed to update goal status")
        }
    }

    fun deleteGoal(goalId: String, retainHistory: Boolean) {
        viewModelScope.launch {
            val res = repository.deleteGoal(currentUserId, goalId, retainHistory)
            if (res.isSuccess) _events.emit(if (retainHistory) "Goal deleted (history retained)" else "Goal and history deleted")
            else _events.emit(res.exceptionOrNull()?.localizedMessage ?: "Failed to delete goal")
        }
    }

    fun logDailyProgress(
        date: String,
        goal: Goal,
        actualValue: Double,
        notes: String = "",
        practiceTags: List<String> = emptyList(),
        checklistDoneIndices: List<Int> = emptyList()
    ) {
        val target = goal.dailyTarget.coerceAtLeast(1.0)
        val completed = actualValue >= target
        val record = DailyRecord(
            id = "${date}_${goal.id}",
            userId = currentUserId,
            date = date,
            goalId = goal.id,
            goalTitleSnapshot = goal.title,
            trackingType = goal.trackingType,
            targetValue = target,
            actualValue = actualValue.coerceAtLeast(0.0),
            completed = completed,
            notes = notes,
            practiceTags = practiceTags,
            checklistDoneIndices = checklistDoneIndices
        )
        viewModelScope.launch {
            val res = repository.upsertDailyRecord(currentUserId, record)
            if (res.isFailure) _events.emit(res.exceptionOrNull()?.localizedMessage ?: "Failed to save progress")
        }
    }

    // Legacy Guitar Stopwatch Controls (Preserved intact)
    fun startOrResumeGuitarTimer() {
        _guitarTimer.update { state ->
            if (state.isRunning) state
            else state.copy(isRunning = true, startedAtElapsedRealtime = SystemClock.elapsedRealtime())
        }
    }

    fun pauseGuitarTimer() {
        _guitarTimer.update { state ->
            if (!state.isRunning) state
            else {
                val totalMs = state.accumulatedMillis + (SystemClock.elapsedRealtime() - state.startedAtElapsedRealtime)
                state.copy(isRunning = false, accumulatedMillis = totalMs, displaySeconds = totalMs / 1000L)
            }
        }
    }

    fun toggleGuitarTag(tag: String) {
        _guitarTimer.update { state ->
            val next = if (tag in state.selectedTags) state.selectedTags - tag else state.selectedTags + tag
            state.copy(selectedTags = next)
        }
    }

    fun updateGuitarNotes(notes: String) {
        _guitarTimer.update { it.copy(notes = notes) }
    }

    fun finishGuitarTimerSession(guitarGoal: Goal?, existingTodayRecord: DailyRecord?, today: String) {
        val state = _guitarTimer.value
        val totalMs = if (state.isRunning) {
            state.accumulatedMillis + (SystemClock.elapsedRealtime() - state.startedAtElapsedRealtime)
        } else {
            state.accumulatedMillis
        }
        val sessionMinutes = (totalMs / 60000.0).coerceAtLeast(if (totalMs > 0L) 1.0 else 0.0)
        _guitarTimer.value = GuitarTimerState()
        if (sessionMinutes <= 0.0) {
            viewModelScope.launch { _events.emit("Start the timer or enter minutes manually to log practice") }
            return
        }
        addGuitarMinutes(guitarGoal, existingTodayRecord, today, sessionMinutes, state.selectedTags.toList(), state.notes)
    }

    fun addGuitarMinutes(
        guitarGoal: Goal?,
        existingTodayRecord: DailyRecord?,
        today: String,
        minutesToAdd: Double,
        extraTags: List<String> = emptyList(),
        extraNote: String = ""
    ) {
        if (guitarGoal == null) {
            viewModelScope.launch { _events.emit("Create or restore a Guitar Practice goal first") }
            return
        }
        val prev = existingTodayRecord?.actualValue ?: 0.0
        val newTotal = (prev + minutesToAdd).coerceAtLeast(0.0)
        val mergedTags = ((existingTodayRecord?.practiceTags ?: emptyList()) + extraTags).distinct().take(10)
        val mergedNote = listOfNotNull(
            existingTodayRecord?.notes?.takeIf { it.isNotBlank() },
            extraNote.takeIf { it.isNotBlank() }
        ).joinToString(" • ").take(1000)

        logDailyProgress(today, guitarGoal, newTotal, mergedNote, mergedTags)
        viewModelScope.launch {
            _events.emit("Logged ${minutesToAdd.toInt()} min of Guitar Practice (Total today: ${newTotal.toInt()} min)")
        }
    }

    // V4 Activity Studio Categories & Sub-Activities
    fun saveActivityCategory(category: ActivityCategory) {
        viewModelScope.launch {
            val res = repository.saveActivityCategory(currentUserId, category)
            if (res.isSuccess) _events.emit("Saved \"${category.name}\"")
            else _events.emit(res.exceptionOrNull()?.localizedMessage ?: "Failed to save activity category")
        }
    }

    fun moveActivityCategoryOrder(categories: List<ActivityCategory>, index: Int, delta: Int) {
        val targetIdx = index + delta
        if (index !in categories.indices || targetIdx !in categories.indices) return
        val mutable = categories.toMutableList()
        val moved = mutable.removeAt(index)
        mutable.add(targetIdx, moved)
        viewModelScope.launch {
            val res = repository.reorderActivityCategories(currentUserId, mutable)
            if (res.isFailure) _events.emit(res.exceptionOrNull()?.localizedMessage ?: "Failed to reorder categories")
        }
    }

    fun archiveOrRestoreCategory(category: ActivityCategory) {
        val next = if (category.resolvedStatus() == CategoryStatus.ARCHIVED) CategoryStatus.ACTIVE.name else CategoryStatus.ARCHIVED.name
        viewModelScope.launch {
            val res = repository.setActivityCategoryStatus(currentUserId, category.id, next)
            if (res.isSuccess) _events.emit(if (next == CategoryStatus.ARCHIVED.name) "Archived \"${category.name}\"" else "Restored \"${category.name}\"")
            else _events.emit(res.exceptionOrNull()?.localizedMessage ?: "Failed to update category")
        }
    }

    fun deleteActivityCategory(categoryId: String, retainSessions: Boolean) {
        viewModelScope.launch {
            val res = repository.deleteActivityCategory(currentUserId, categoryId, retainSessions)
            if (res.isSuccess) _events.emit(if (retainSessions) "Category deleted (session history kept)" else "Category and sessions deleted")
            else _events.emit(res.exceptionOrNull()?.localizedMessage ?: "Failed to delete category")
        }
    }

    fun saveSubActivity(subActivity: SubActivity) {
        viewModelScope.launch {
            val res = repository.saveSubActivity(currentUserId, subActivity)
            if (res.isSuccess) _events.emit("Saved \"${subActivity.name}\"")
            else _events.emit(res.exceptionOrNull()?.localizedMessage ?: "Failed to save sub-activity")
        }
    }

    fun moveSubActivityOrder(categoryId: String, list: List<SubActivity>, index: Int, delta: Int) {
        val targetIdx = index + delta
        if (index !in list.indices || targetIdx !in list.indices) return
        val mutable = list.toMutableList()
        val moved = mutable.removeAt(index)
        mutable.add(targetIdx, moved)
        viewModelScope.launch {
            val res = repository.reorderSubActivities(currentUserId, categoryId, mutable)
            if (res.isFailure) _events.emit(res.exceptionOrNull()?.localizedMessage ?: "Failed to reorder sub-activities")
        }
    }

    fun archiveOrRestoreSubActivity(subActivity: SubActivity) {
        val next = if (subActivity.resolvedStatus() == CategoryStatus.ARCHIVED) CategoryStatus.ACTIVE.name else CategoryStatus.ARCHIVED.name
        viewModelScope.launch {
            val res = repository.setSubActivityStatus(currentUserId, subActivity.categoryId, subActivity.id, next)
            if (res.isFailure) _events.emit(res.exceptionOrNull()?.localizedMessage ?: "Failed to update sub-activity")
        }
    }

    fun deleteSubActivity(categoryId: String, subActivityId: String) {
        viewModelScope.launch {
            val res = repository.deleteSubActivity(currentUserId, categoryId, subActivityId)
            if (res.isSuccess) _events.emit("Sub-activity deleted")
            else _events.emit(res.exceptionOrNull()?.localizedMessage ?: "Failed to delete sub-activity")
        }
    }

    fun updateCategoryDailyTarget(category: ActivityCategory, newDailySeconds: Int) {
        val today = (uiState.value as? GoalFlowUiState.Ready)?.todayDate ?: CalendarMath.todayDateString()
        val target = ActivityTarget(
            id = "${category.id}_$today",
            userId = currentUserId,
            categoryId = category.id,
            effectiveFromDate = today,
            dailyTargetSeconds = newDailySeconds.coerceIn(0, 86400),
            weeklyTargetSeconds = category.weeklyTargetSeconds,
            monthlyTargetSeconds = category.monthlyTargetSeconds
        )
        viewModelScope.launch {
            val res = repository.saveActivityTarget(currentUserId, target)
            if (res.isSuccess) _events.emit("Updated target effective today ($today)")
            else _events.emit(res.exceptionOrNull()?.localizedMessage ?: "Failed to update target")
        }
    }

    // V4 Cross-Device Exclusive Focus Timer Actions
    fun startCategoryTimer(category: ActivityCategory, subActivity: SubActivity?, notes: String = "") {
        val ready = uiState.value as? GoalFlowUiState.Ready
        val today = ready?.todayDate ?: CalendarMath.todayDateString()
        val targetSec = subActivity?.targetSeconds?.takeIf { it > 0 }
            ?: DeterministicCalculator.resolveEffectiveDailyTargetSeconds(category, ready?.activityTargets.orEmpty(), today)
        viewModelScope.launch {
            val res = repository.startTimerSession(
                userId = currentUserId,
                category = category,
                subActivity = subActivity,
                effectiveTargetSeconds = targetSec,
                notes = notes
            )
            if (res.isFailure) {
                _events.emit(res.exceptionOrNull()?.localizedMessage ?: "Could not start timer")
            } else {
                _events.emit("Focus timer started for ${subActivity?.name ?: category.name}")
            }
        }
    }

    fun pauseCategoryTimer() {
        viewModelScope.launch {
            val res = repository.pauseTimerSession(currentUserId)
            if (res.isFailure) _events.emit(res.exceptionOrNull()?.localizedMessage ?: "Could not pause timer")
        }
    }

    fun resumeCategoryTimer() {
        viewModelScope.launch {
            val res = repository.resumeTimerSession(currentUserId)
            if (res.isFailure) _events.emit(res.exceptionOrNull()?.localizedMessage ?: "Could not resume timer")
        }
    }

    fun updateActiveTimerNotes(notes: String) {
        viewModelScope.launch {
            repository.updateActiveTimerNotes(currentUserId, notes)
        }
    }

    fun finishCategoryTimer(notesOverride: String? = null) {
        val today = (uiState.value as? GoalFlowUiState.Ready)?.todayDate ?: CalendarMath.todayDateString()
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.finishTimerSession(currentUserId, today, notesOverride = notesOverride)
            _isBusy.value = false
            res.onSuccess { sess ->
                _events.emit("Logged ${DeterministicCalculator.formatCompactDuration(sess.actualSeconds)} to ${sess.categoryNameSnapshot}")
            }.onFailure { err ->
                _events.emit(err.localizedMessage ?: "Failed to save focus session")
            }
        }
    }

    fun cancelCategoryTimer() {
        viewModelScope.launch {
            val res = repository.cancelTimerSession(currentUserId)
            if (res.isSuccess) _events.emit("Active timer discarded")
            else _events.emit(res.exceptionOrNull()?.localizedMessage ?: "Failed to cancel timer")
        }
    }

    fun logManualCategorySession(
        category: ActivityCategory,
        subActivity: SubActivity?,
        dateString: String,
        durationSeconds: Int,
        notes: String
    ) {
        val ready = uiState.value as? GoalFlowUiState.Ready
        val targetSec = subActivity?.targetSeconds?.takeIf { it > 0 }
            ?: DeterministicCalculator.resolveEffectiveDailyTargetSeconds(category, ready?.activityTargets.orEmpty(), dateString)
        viewModelScope.launch {
            val res = repository.logManualActivitySession(
                userId = currentUserId,
                category = category,
                subActivity = subActivity,
                dateString = dateString,
                durationSeconds = durationSeconds,
                effectiveTargetSeconds = targetSec,
                notes = notes
            )
            res.onSuccess {
                _events.emit("Logged ${DeterministicCalculator.formatCompactDuration(durationSeconds)} to ${subActivity?.name ?: category.name}")
            }.onFailure { err ->
                _events.emit(err.localizedMessage ?: "Failed to log manual session")
            }
        }
    }

    fun updateActivitySession(session: ActivitySession) {
        viewModelScope.launch {
            val res = repository.updateActivitySession(currentUserId, session)
            if (res.isSuccess) {
                loadInitialSessionsPage(_sessionHistory.value.filterCategoryId, _sessionHistory.value.filterDateFrom, _sessionHistory.value.filterDateTo)
                _events.emit("Session updated")
            } else {
                _events.emit(res.exceptionOrNull()?.localizedMessage ?: "Failed to update session")
            }
        }
    }

    fun deleteActivitySession(session: ActivitySession) {
        viewModelScope.launch {
            val res = repository.deleteActivitySession(currentUserId, session)
            if (res.isSuccess) {
                _sessionHistory.update { cur -> cur.copy(sessions = cur.sessions.filterNot { it.id == session.id }) }
                _events.emit("Session deleted")
            } else {
                _events.emit(res.exceptionOrNull()?.localizedMessage ?: "Failed to delete session")
            }
        }
    }

    fun loadInitialSessionsPage(categoryId: String? = null, dateFrom: String? = null, dateTo: String? = null) {
        viewModelScope.launch {
            _sessionHistory.update {
                it.copy(isLoading = true, filterCategoryId = categoryId, filterDateFrom = dateFrom, filterDateTo = dateTo)
            }
            val res = repository.loadActivitySessionsPage(
                userId = currentUserId,
                categoryId = categoryId,
                dateFrom = dateFrom,
                dateTo = dateTo,
                limit = 25,
                cursorSessionId = null
            )
            res.onSuccess { page ->
                _sessionHistory.update {
                    it.copy(sessions = page.sessions, hasMore = page.hasMore, nextCursorId = page.nextCursorId, isLoading = false)
                }
            }.onFailure { err ->
                _sessionHistory.update { it.copy(isLoading = false) }
                _events.emit(err.localizedMessage ?: "Failed to load session history")
            }
        }
    }

    fun loadMoreSessionsPage() {
        val current = _sessionHistory.value
        if (current.isLoading || !current.hasMore || current.nextCursorId == null) return
        viewModelScope.launch {
            _sessionHistory.update { it.copy(isLoading = true) }
            val res = repository.loadActivitySessionsPage(
                userId = currentUserId,
                categoryId = current.filterCategoryId,
                dateFrom = current.filterDateFrom,
                dateTo = current.filterDateTo,
                limit = 25,
                cursorSessionId = current.nextCursorId
            )
            res.onSuccess { page ->
                _sessionHistory.update { cur ->
                    val merged = (cur.sessions + page.sessions).distinctBy { it.id }
                    cur.copy(sessions = merged, hasMore = page.hasMore, nextCursorId = page.nextCursorId, isLoading = false)
                }
            }.onFailure { err ->
                _sessionHistory.update { it.copy(isLoading = false) }
                _events.emit(err.localizedMessage ?: "Failed to load more sessions")
            }
        }
    }

    fun saveNavigationPreferences(prefs: NavigationPreferences) {
        viewModelScope.launch {
            val res = repository.saveNavigationPreferences(currentUserId, prefs)
            if (res.isSuccess) _events.emit("Navigation layout updated")
            else _events.emit(res.exceptionOrNull()?.localizedMessage ?: "Failed to save navigation preferences")
        }
    }

    fun restoreDefaultNavigationPreferences() {
        viewModelScope.launch {
            val res = repository.restoreDefaultNavigationPreferences(currentUserId)
            if (res.isSuccess) _events.emit("Navigation restored to defaults")
            else _events.emit(res.exceptionOrNull()?.localizedMessage ?: "Failed to restore navigation")
        }
    }

    fun rebuildAllSummaries() {
        val today = (uiState.value as? GoalFlowUiState.Ready)?.todayDate ?: CalendarMath.todayDateString()
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.rebuildAllSummaries(currentUserId, today)
            _isBusy.value = false
            res.onSuccess { count ->
                _events.emit("Rebuilt $count deterministic daily, weekly & monthly summaries")
            }.onFailure { err ->
                _events.emit(err.localizedMessage ?: "Failed to rebuild summaries")
            }
        }
    }

    // Tasks, Plans, Reminders, Settings, Profile, Import/Export (Preserved intact)
    fun saveTask(task: TaskItem) {
        viewModelScope.launch {
            val res = repository.saveTask(currentUserId, task)
            if (res.isSuccess) _events.emit("Task saved")
            else _events.emit(res.exceptionOrNull()?.localizedMessage ?: "Failed to save task")
        }
    }

    fun toggleTask(task: TaskItem) {
        viewModelScope.launch {
            val res = repository.toggleTaskCompleted(currentUserId, task.id, !task.completed)
            if (res.isFailure) _events.emit(res.exceptionOrNull()?.localizedMessage ?: "Failed to update task")
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            val res = repository.deleteTask(currentUserId, taskId)
            if (res.isSuccess) _events.emit("Task deleted")
            else _events.emit(res.exceptionOrNull()?.localizedMessage ?: "Failed to delete task")
        }
    }

    fun saveYearlyPlan(plan: YearlyPlan) {
        viewModelScope.launch {
            val res = repository.saveYearlyPlan(currentUserId, plan)
            if (res.isSuccess) _events.emit("Saved ${plan.year} yearly plan")
            else _events.emit(res.exceptionOrNull()?.localizedMessage ?: "Failed to save yearly plan")
        }
    }

    fun saveWeeklyPlan(plan: WeeklyPlan) {
        viewModelScope.launch {
            val res = repository.saveWeeklyPlan(currentUserId, plan)
            if (res.isSuccess) _events.emit("Weekly reflection saved")
            else _events.emit(res.exceptionOrNull()?.localizedMessage ?: "Failed to save weekly plan")
        }
    }

    fun saveReminder(reminder: ReminderItem, onSynced: (List<ReminderItem>) -> Unit) {
        viewModelScope.launch {
            val res = repository.saveReminder(currentUserId, reminder)
            if (res.isSuccess) {
                val ready = uiState.value as? GoalFlowUiState.Ready
                onSynced(ready?.reminders ?: emptyList())
                _events.emit("Reminder saved")
            } else {
                _events.emit(res.exceptionOrNull()?.localizedMessage ?: "Failed to save reminder")
            }
        }
    }

    fun toggleReminder(reminder: ReminderItem, onSynced: (List<ReminderItem>) -> Unit) {
        viewModelScope.launch {
            val res = repository.toggleReminder(currentUserId, reminder.id, !reminder.enabled)
            if (res.isSuccess) {
                val ready = uiState.value as? GoalFlowUiState.Ready
                val updated = (ready?.reminders ?: emptyList()).map {
                    if (it.id == reminder.id) it.copy(enabled = !reminder.enabled) else it
                }
                onSynced(updated)
            } else {
                _events.emit(res.exceptionOrNull()?.localizedMessage ?: "Failed to toggle reminder")
            }
        }
    }

    fun deleteReminder(reminderId: String, onSynced: (List<ReminderItem>) -> Unit) {
        viewModelScope.launch {
            val res = repository.deleteReminder(currentUserId, reminderId)
            if (res.isSuccess) {
                val ready = uiState.value as? GoalFlowUiState.Ready
                onSynced((ready?.reminders ?: emptyList()).filterNot { it.id == reminderId })
                _events.emit("Reminder deleted")
            } else {
                _events.emit(res.exceptionOrNull()?.localizedMessage ?: "Failed to delete reminder")
            }
        }
    }

    fun updateSettings(settings: UserSettings) {
        viewModelScope.launch {
            val res = repository.updateSettings(currentUserId, settings)
            if (res.isFailure) _events.emit(res.exceptionOrNull()?.localizedMessage ?: "Failed to update settings")
        }
    }

    fun updateTheme(themeMode: ThemeMode) {
        val current = (uiState.value as? GoalFlowUiState.Ready)?.settings ?: return
        updateSettings(current.copy(themeMode = themeMode.name))
    }

    fun updateProfile(displayName: String, photoLocalUri: String?) {
        viewModelScope.launch {
            val res = repository.updateProfile(currentUserId, displayName, photoLocalUri)
            if (res.isSuccess) _events.emit("Profile updated")
            else _events.emit(res.exceptionOrNull()?.localizedMessage ?: "Failed to update profile")
        }
    }

    fun importValidatedData(
        newGoals: List<Goal>,
        newRecords: List<DailyRecord>,
        existingRecordIds: Set<String>
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.importData(currentUserId, newGoals, newRecords, existingRecordIds)
            _isBusy.value = false
            if (res.isSuccess) _events.emit("Imported ${res.getOrDefault(0)} items safely")
            else _events.emit(res.exceptionOrNull()?.localizedMessage ?: "Import failed")
        }
    }

    fun resetDemoData() {
        viewModelScope.launch {
            repository.resetDemoData()
            _guitarTimer.value = GuitarTimerState()
            _events.emit("Demo workspace reset to default 13 starter goals & Activity Studio")
        }
    }

    private data class CoreBundle(
        val profile: UserProfile?,
        val settings: UserSettings?,
        val goals: List<Goal>,
        val records: List<DailyRecord>,
        val tasks: List<TaskItem>
    )

    private data class PlanBundle(
        val yearlyPlans: List<YearlyPlan>,
        val weeklyPlans: List<WeeklyPlan>,
        val reminders: List<ReminderItem>
    )

    private data class StudioPrimaryBundle(
        val categories: List<ActivityCategory>,
        val activeTimer: ActiveTimerSession?,
        val sessions: List<ActivitySession>,
        val targets: List<ActivityTarget>,
        val navPrefs: NavigationPreferences?
    )

    private data class StudioSummaryBundle(
        val daily: List<DailySummaryDoc>,
        val weekly: List<WeeklySummaryDoc>,
        val monthly: List<MonthlySummaryDoc>,
        val syncStatus: SyncStatusState
    )

    private companion object {
        const val TAG = "GoalFlowVM"
    }
}
