package com.example.data

import com.example.model.ActiveTimerSession
import com.example.model.ActivityCategory
import com.example.model.ActivitySession
import com.example.model.ActivityTarget
import com.example.model.DailyRecord
import com.example.model.DailySummaryDoc
import com.example.model.Goal
import com.example.model.MonthlySummaryDoc
import com.example.model.NavigationPreferences
import com.example.model.ReminderItem
import com.example.model.SubActivity
import com.example.model.SyncStatusState
import com.example.model.TaskItem
import com.example.model.UserProfile
import com.example.model.UserSettings
import com.example.model.WeeklyPlan
import com.example.model.WeeklySummaryDoc
import com.example.model.YearlyPlan
import kotlinx.coroutines.flow.Flow

data class SessionPageResult(
    val sessions: List<ActivitySession>,
    val hasMore: Boolean,
    val nextCursorId: String?
)

interface GoalFlowRepository {
    val isDemo: Boolean

    fun observeProfile(userId: String): Flow<UserProfile?>
    fun observeSettings(userId: String): Flow<UserSettings?>
    fun observeGoals(userId: String): Flow<List<Goal>>
    fun observeDailyRecords(userId: String, fromDate: String? = null): Flow<List<DailyRecord>>
    fun observeTasks(userId: String): Flow<List<TaskItem>>
    fun observeYearlyPlans(userId: String): Flow<List<YearlyPlan>>
    fun observeWeeklyPlans(userId: String): Flow<List<WeeklyPlan>>
    fun observeReminders(userId: String): Flow<List<ReminderItem>>

    // V4 Activity Studio, Timer, Nav Preferences & Summaries
    fun observeActivityCategories(userId: String): Flow<List<ActivityCategory>>
    fun observeSubActivities(userId: String, categoryId: String): Flow<List<SubActivity>>
    fun observeActiveTimerSession(userId: String): Flow<ActiveTimerSession?>
    fun observeRecentActivitySessions(userId: String, limit: Int = 50): Flow<List<ActivitySession>>
    fun observeActivityTargets(userId: String): Flow<List<ActivityTarget>>
    fun observeNavigationPreferences(userId: String): Flow<NavigationPreferences?>
    fun observeDailySummaries(userId: String, fromDate: String): Flow<List<DailySummaryDoc>>
    fun observeWeeklySummaries(userId: String): Flow<List<WeeklySummaryDoc>>
    fun observeMonthlySummaries(userId: String): Flow<List<MonthlySummaryDoc>>
    fun observeSyncStatus(userId: String): Flow<SyncStatusState>

    suspend fun loadActivitySessionsPage(
        userId: String,
        categoryId: String? = null,
        dateFrom: String? = null,
        dateTo: String? = null,
        limit: Int = 25,
        cursorSessionId: String? = null
    ): Result<SessionPageResult>

    suspend fun ensureUserInitialized(
        userId: String,
        displayName: String,
        email: String,
        defaultTimezone: String
    ): Result<Unit>

    suspend fun completeOnboarding(userId: String, useStarterTemplate: Boolean, startDate: String): Result<Unit>

    suspend fun updateProfile(userId: String, displayName: String, photoLocalUri: String?): Result<Unit>
    suspend fun updateSettings(userId: String, settings: UserSettings): Result<Unit>

    suspend fun saveGoal(userId: String, goal: Goal): Result<String>
    suspend fun reorderGoals(userId: String, orderedGoals: List<Goal>): Result<Unit>
    suspend fun setGoalStatus(userId: String, goalId: String, status: String): Result<Unit>
    suspend fun deleteGoal(userId: String, goalId: String, retainHistory: Boolean): Result<Unit>

    suspend fun upsertDailyRecord(userId: String, record: DailyRecord): Result<Unit>

    suspend fun saveTask(userId: String, task: TaskItem): Result<Unit>
    suspend fun toggleTaskCompleted(userId: String, taskId: String, completed: Boolean): Result<Unit>
    suspend fun deleteTask(userId: String, taskId: String): Result<Unit>

    suspend fun saveYearlyPlan(userId: String, plan: YearlyPlan): Result<Unit>
    suspend fun saveWeeklyPlan(userId: String, plan: WeeklyPlan): Result<Unit>

    suspend fun saveReminder(userId: String, reminder: ReminderItem): Result<Unit>
    suspend fun toggleReminder(userId: String, reminderId: String, enabled: Boolean): Result<Unit>
    suspend fun deleteReminder(userId: String, reminderId: String): Result<Unit>

    // V4 Activity Studio & Timer Mutations
    suspend fun saveActivityCategory(userId: String, category: ActivityCategory): Result<String>
    suspend fun reorderActivityCategories(userId: String, orderedCategories: List<ActivityCategory>): Result<Unit>
    suspend fun setActivityCategoryStatus(userId: String, categoryId: String, status: String): Result<Unit>
    suspend fun deleteActivityCategory(userId: String, categoryId: String, retainSessions: Boolean): Result<Unit>

    suspend fun saveSubActivity(userId: String, subActivity: SubActivity): Result<String>
    suspend fun reorderSubActivities(userId: String, categoryId: String, orderedSubActivities: List<SubActivity>): Result<Unit>
    suspend fun setSubActivityStatus(userId: String, categoryId: String, subActivityId: String, status: String): Result<Unit>
    suspend fun deleteSubActivity(userId: String, categoryId: String, subActivityId: String): Result<Unit>

    suspend fun saveActivityTarget(userId: String, target: ActivityTarget): Result<Unit>

    suspend fun startTimerSession(
        userId: String,
        category: ActivityCategory,
        subActivity: SubActivity?,
        effectiveTargetSeconds: Int,
        notes: String = "",
        nowMillis: Long = System.currentTimeMillis()
    ): Result<ActiveTimerSession>

    suspend fun pauseTimerSession(userId: String, nowMillis: Long = System.currentTimeMillis()): Result<ActiveTimerSession>
    suspend fun resumeTimerSession(userId: String, nowMillis: Long = System.currentTimeMillis()): Result<ActiveTimerSession>
    suspend fun updateActiveTimerNotes(userId: String, notes: String): Result<Unit>

    suspend fun finishTimerSession(
        userId: String,
        dateString: String,
        nowMillis: Long = System.currentTimeMillis(),
        notesOverride: String? = null
    ): Result<ActivitySession>

    suspend fun cancelTimerSession(userId: String): Result<Unit>

    suspend fun logManualActivitySession(
        userId: String,
        category: ActivityCategory,
        subActivity: SubActivity?,
        dateString: String,
        durationSeconds: Int,
        effectiveTargetSeconds: Int,
        notes: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Result<ActivitySession>

    suspend fun updateActivitySession(userId: String, session: ActivitySession): Result<Unit>
    suspend fun deleteActivitySession(userId: String, session: ActivitySession): Result<Unit>

    suspend fun saveNavigationPreferences(userId: String, prefs: NavigationPreferences): Result<Unit>
    suspend fun restoreDefaultNavigationPreferences(userId: String): Result<Unit>

    suspend fun rebuildAllSummaries(userId: String, todayDate: String): Result<Int>

    suspend fun importData(
        userId: String,
        goalsToCreate: List<Goal>,
        recordsToInsert: List<DailyRecord>,
        existingRecordIds: Set<String>
    ): Result<Int>

    suspend fun resetDemoData(): Result<Unit>
}
