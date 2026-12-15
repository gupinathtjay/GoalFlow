package com.example.data

import android.content.Context
import com.example.R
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
import com.example.model.GoalStatus
import com.example.model.MonthlySummaryDoc
import com.example.model.NavigationPreferences
import com.example.model.ReminderItem
import com.example.model.StarterGoals
import com.example.model.SubActivity
import com.example.model.SyncStatusState
import com.example.model.TaskItem
import com.example.model.TimerSessionState
import com.example.model.UserProfile
import com.example.model.UserSettings
import com.example.model.WeeklyPlan
import com.example.model.WeeklySummaryDoc
import com.example.model.YearlyPlan
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.TimeZone

class FirestoreGoalFlowRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) : GoalFlowRepository {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    override val isDemo: Boolean = false

    private fun requireUserId(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        check(uid == expectedUserId) { "Signed-in user mismatch; refusing cross-user access." }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun <T> observeQuery(
        userId: String,
        path: String,
        query: Query,
        clazz: Class<T>
    ): Flow<List<T>> = flow {
        requireUserId(userId)
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    private fun <T> observeCollection(
        userId: String,
        collectionName: String,
        clazz: Class<T>
    ): Flow<List<T>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/$collectionName"
        emitAll(
            observeQuery(uid, path, userDoc(uid).collection(collectionName), clazz)
        )
    }

    override fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    override fun observeSettings(userId: String): Flow<UserSettings?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/settings/preferences"
        emitAll(
            userDoc(uid).collection("settings").document("preferences")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    override fun observeGoals(userId: String): Flow<List<Goal>> =
        observeCollection(userId, "goals", Goal::class.java)
            .map { list -> list.sortedBy { it.sortOrder } }

    override fun observeDailyRecords(userId: String, fromDate: String?): Flow<List<DailyRecord>> = flow {
        val uid = requireUserId(userId)
        val col = userDoc(uid).collection("dailyRecords")
        val query: Query = if (fromDate.isNullOrBlank()) {
            col
        } else {
            col.whereGreaterThanOrEqualTo("date", fromDate)
        }
        emitAll(observeQuery(uid, "users/$uid/dailyRecords", query, DailyRecord::class.java))
    }

    override fun observeTasks(userId: String): Flow<List<TaskItem>> =
        observeCollection(userId, "tasks", TaskItem::class.java)
            .map { list -> list.sortedWith(compareBy<TaskItem> { it.completed }.thenBy { it.dueDate }) }

    override fun observeYearlyPlans(userId: String): Flow<List<YearlyPlan>> =
        observeCollection(userId, "yearlyPlans", YearlyPlan::class.java)

    override fun observeWeeklyPlans(userId: String): Flow<List<WeeklyPlan>> =
        observeCollection(userId, "weeklyPlans", WeeklyPlan::class.java)

    override fun observeReminders(userId: String): Flow<List<ReminderItem>> =
        observeCollection(userId, "notifications", ReminderItem::class.java)

    override fun observeActivityCategories(userId: String): Flow<List<ActivityCategory>> =
        observeCollection(userId, "activityCategories", ActivityCategory::class.java)
            .map { list -> list.sortedBy { it.sortOrder } }

    override fun observeSubActivities(userId: String, categoryId: String): Flow<List<SubActivity>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/activityCategories/$categoryId/subActivities"
        val query = userDoc(uid)
            .collection("activityCategories")
            .document(categoryId)
            .collection("subActivities")
        emitAll(
            observeQuery(uid, path, query, SubActivity::class.java)
                .map { list -> list.sortedBy { it.sortOrder } }
        )
    }

    override fun observeActiveTimerSession(userId: String): Flow<ActiveTimerSession?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/activeSession/current"
        emitAll(
            userDoc(uid).collection("activeSession").document("current")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(ActiveTimerSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    override fun observeRecentActivitySessions(userId: String, limit: Int): Flow<List<ActivitySession>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/activitySessions"
        val query = userDoc(uid).collection("activitySessions")
            .orderBy("startMillis", Query.Direction.DESCENDING)
            .limit(limit.toLong().coerceIn(1L, 300L))
        emitAll(observeQuery(uid, path, query, ActivitySession::class.java))
    }

    override fun observeActivityTargets(userId: String): Flow<List<ActivityTarget>> =
        observeCollection(userId, "activityTargets", ActivityTarget::class.java)

    override fun observeNavigationPreferences(userId: String): Flow<NavigationPreferences?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/navigationPreferences/mobile"
        emitAll(
            userDoc(uid).collection("navigationPreferences").document("mobile")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(NavigationPreferences::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    override fun observeDailySummaries(userId: String, fromDate: String): Flow<List<DailySummaryDoc>> = flow {
        val uid = requireUserId(userId)
        val query = userDoc(uid).collection("dailySummaries")
            .whereGreaterThanOrEqualTo("date", fromDate)
        emitAll(
            observeQuery(uid, "users/$uid/dailySummaries", query, DailySummaryDoc::class.java)
                .map { list -> list.sortedBy { it.date } }
        )
    }

    override fun observeWeeklySummaries(userId: String): Flow<List<WeeklySummaryDoc>> =
        observeCollection(userId, "weeklySummaries", WeeklySummaryDoc::class.java)
            .map { list -> list.sortedBy { it.weekKey } }

    override fun observeMonthlySummaries(userId: String): Flow<List<MonthlySummaryDoc>> =
        observeCollection(userId, "monthlySummaries", MonthlySummaryDoc::class.java)
            .map { list -> list.sortedBy { it.monthKey } }

    override fun observeSyncStatus(userId: String): Flow<SyncStatusState> = flow {
        val uid = requireUserId(userId)
        emitAll(
            userDoc(uid).collection("settings").document("preferences")
                .snapshots(MetadataChanges.INCLUDE)
                .map { snapshot ->
                    when {
                        snapshot.metadata.hasPendingWrites() -> SyncStatusState.SYNCING
                        snapshot.metadata.isFromCache -> SyncStatusState.OFFLINE
                        else -> SyncStatusState.SYNCED
                    }
                }
                .catch {
                    emit(SyncStatusState.SYNC_FAILED)
                }
        )
    }

    override suspend fun loadActivitySessionsPage(
        userId: String,
        categoryId: String?,
        dateFrom: String?,
        dateTo: String?,
        limit: Int,
        cursorSessionId: String?
    ): Result<SessionPageResult> {
        val path = "users/$userId/activitySessions"
        return try {
            val uid = requireUserId(userId)
            val col = userDoc(uid).collection("activitySessions")
            var query: Query = if (!categoryId.isNullOrBlank()) {
                col.whereEqualTo("categoryId", categoryId)
                    .orderBy("startMillis", Query.Direction.DESCENDING)
            } else {
                col.orderBy("startMillis", Query.Direction.DESCENDING)
            }

            if (!cursorSessionId.isNullOrBlank()) {
                val cursorDoc = col.document(cursorSessionId).get().await()
                if (cursorDoc.exists()) {
                    query = query.startAfter(cursorDoc)
                }
            }

            val fetchSize = (limit + 1).toLong().coerceIn(2L, 101L)
            val snap = query.limit(fetchSize).get().await()
            val all = snap.toObjects(ActivitySession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .filter { s ->
                    (dateFrom.isNullOrBlank() || s.date >= dateFrom) &&
                        (dateTo.isNullOrBlank() || s.date <= dateTo)
                }
            val page = all.take(limit)
            val hasMore = snap.size() > limit
            Result.success(
                SessionPageResult(
                    sessions = page,
                    hasMore = hasMore,
                    nextCursorId = snap.documents.getOrNull(page.lastIndex)?.id
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    override suspend fun ensureUserInitialized(
        userId: String,
        displayName: String,
        email: String,
        defaultTimezone: String
    ): Result<Unit> {
        var path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val profileRef = userDoc(uid)
            path = profileRef.path
            if (!profileRef.get().await().exists()) {
                val profile = UserProfile(
                    userId = uid,
                    displayName = displayName.ifBlank { "GoalFlow Member" },
                    email = email
                )
                profileRef.set(profile.toCreateMap(uid)).await()
            }

            val settingsRef = profileRef.collection("settings").document("preferences")
            path = settingsRef.path
            val settingsSnap = settingsRef.get().await()
            if (!settingsSnap.exists()) {
                val settings = UserSettings(
                    userId = uid,
                    timezoneId = defaultTimezone.ifBlank { "UTC" },
                    onboardingCompleted = false,
                    migrationVersion = 4
                )
                settingsRef.set(settings.toCreateMap(uid)).await()
            } else {
                val existingSettings = settingsSnap.toObject(UserSettings::class.java)
                if (existingSettings != null && existingSettings.onboardingCompleted) {
                    runNonDestructiveV4Migration(uid, existingSettings.timezoneId)
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun runNonDestructiveV4Migration(uid: String, timezoneId: String) {
        val navRef = userDoc(uid).collection("navigationPreferences").document("mobile")
        val catsSnap = userDoc(uid).collection("activityCategories").limit(1).get().await()
        val navSnap = navRef.get().await()
        if (catsSnap.isEmpty || !navSnap.exists()) {
            val batch = db.batch()
            if (catsSnap.isEmpty) {
                val startDate = CalendarMath.todayDateString(timezoneId)
                val starterCats = StarterGoals.createStarterActivityCategories(uid, startDate)
                val starterSubs = StarterGoals.createStarterSubActivities(uid)
                starterCats.forEach { cat ->
                    batch.set(userDoc(uid).collection("activityCategories").document(cat.id), cat.toCreateMap(uid))
                }
                starterSubs.forEach { sub ->
                    val ref = userDoc(uid).collection("activityCategories")
                        .document(sub.categoryId)
                        .collection("subActivities")
                        .document(sub.id)
                    batch.set(ref, sub.toCreateMap(uid))
                }
            }
            if (!navSnap.exists()) {
                batch.set(navRef, NavigationPreferences(id = "mobile", userId = uid).toCreateMap(uid))
            }
            batch.update(
                userDoc(uid).collection("settings").document("preferences"),
                mapOf("migrationVersion" to 4, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.commit().await()
        }
    }

    override suspend fun completeOnboarding(
        userId: String,
        useStarterTemplate: Boolean,
        startDate: String
    ): Result<Unit> {
        val path = "users/$userId/settings/preferences"
        return try {
            val uid = requireUserId(userId)
            val batch = db.batch()
            if (useStarterTemplate) {
                val existingGoals = userDoc(uid).collection("goals").limit(1).get().await()
                if (existingGoals.isEmpty) {
                    val starter = StarterGoals.create13StarterGoals(uid, startDate)
                    starter.forEach { goal ->
                        batch.set(userDoc(uid).collection("goals").document(goal.id), goal.toCreateMap(uid))
                    }
                    val defaultReminders = StarterGoals.createDefaultReminders(uid)
                    defaultReminders.forEach { rem ->
                        batch.set(userDoc(uid).collection("notifications").document(rem.id), rem.toCreateMap(uid))
                    }
                }
                val existingCats = userDoc(uid).collection("activityCategories").limit(1).get().await()
                if (existingCats.isEmpty) {
                    val starterCats = StarterGoals.createStarterActivityCategories(uid, startDate)
                    val starterSubs = StarterGoals.createStarterSubActivities(uid)
                    starterCats.forEach { cat ->
                        batch.set(userDoc(uid).collection("activityCategories").document(cat.id), cat.toCreateMap(uid))
                    }
                    starterSubs.forEach { sub ->
                        val subRef = userDoc(uid).collection("activityCategories")
                            .document(sub.categoryId)
                            .collection("subActivities")
                            .document(sub.id)
                        batch.set(subRef, sub.toCreateMap(uid))
                    }
                }
            }
            val navRef = userDoc(uid).collection("navigationPreferences").document("mobile")
            if (!navRef.get().await().exists()) {
                batch.set(navRef, NavigationPreferences(id = "mobile", userId = uid).toCreateMap(uid))
            }

            val settingsRef = userDoc(uid).collection("settings").document("preferences")
            val settingsExists = settingsRef.get().await().exists()
            if (settingsExists) {
                batch.update(
                    settingsRef,
                    mapOf(
                        "onboardingCompleted" to true,
                        "migrationVersion" to 4,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                val newSettings = UserSettings(
                    userId = uid,
                    timezoneId = TimeZone.getDefault().id,
                    onboardingCompleted = true,
                    migrationVersion = 4
                )
                batch.set(settingsRef, newSettings.toCreateMap(uid))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateProfile(
        userId: String,
        displayName: String,
        photoLocalUri: String?
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = userDoc(uid)
            val payload = mutableMapOf<String, Any>(
                "displayName" to displayName.trim().ifBlank { "GoalFlow Member" }.take(80),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            photoLocalUri?.takeIf { it.isNotBlank() }?.let {
                payload["photoLocalUri"] = it.take(500)
            }
            if (docRef.get().await().exists()) {
                docRef.update(payload).await()
            } else {
                val profile = UserProfile(
                    userId = uid,
                    displayName = displayName,
                    email = auth.currentUser?.email.orEmpty(),
                    photoLocalUri = photoLocalUri
                )
                docRef.set(profile.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateSettings(userId: String, settings: UserSettings): Result<Unit> {
        val path = "users/$userId/settings/preferences"
        return try {
            val uid = requireUserId(userId)
            val ref = userDoc(uid).collection("settings").document("preferences")
            if (ref.get().await().exists()) {
                ref.update(settings.toUpdateMap()).await()
            } else {
                ref.set(settings.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun saveGoal(userId: String, goal: Goal): Result<String> {
        var path = "users/$userId/goals"
        return try {
            val uid = requireUserId(userId)
            val col = userDoc(uid).collection("goals")
            val docRef = if (goal.id.isBlank()) col.document() else col.document(goal.id)
            path = docRef.path
            if (goal.id.isNotBlank() && docRef.get().await().exists()) {
                docRef.update(goal.toUpdateMap()).await()
            } else {
                docRef.set(goal.toCreateMap(uid)).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun reorderGoals(userId: String, orderedGoals: List<Goal>): Result<Unit> {
        val path = "users/$userId/goals"
        return try {
            val uid = requireUserId(userId)
            val batch = db.batch()
            orderedGoals.forEachIndexed { index, goal ->
                batch.update(
                    userDoc(uid).collection("goals").document(goal.id),
                    mapOf("sortOrder" to index, "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun setGoalStatus(userId: String, goalId: String, status: String): Result<Unit> {
        val path = "users/$userId/goals/$goalId"
        return try {
            val uid = requireUserId(userId)
            val validStatus = GoalStatus.safeFrom(status).name
            userDoc(uid).collection("goals").document(goalId)
                .update(mapOf("status" to validStatus, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteGoal(userId: String, goalId: String, retainHistory: Boolean): Result<Unit> {
        val path = "users/$userId/goals/$goalId"
        return try {
            val uid = requireUserId(userId)
            if (!retainHistory) {
                val recordsSnap = userDoc(uid).collection("dailyRecords")
                    .whereEqualTo("goalId", goalId)
                    .get()
                    .await()
                for (chunk in recordsSnap.documents.chunked(400)) {
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }
            userDoc(uid).collection("goals").document(goalId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun upsertDailyRecord(userId: String, record: DailyRecord): Result<Unit> {
        val docId = record.id.ifBlank { "${record.date}_${record.goalId}" }
        val path = "users/$userId/dailyRecords/$docId"
        return try {
            val uid = requireUserId(userId)
            val docRef = userDoc(uid).collection("dailyRecords").document(docId)
            if (docRef.get().await().exists()) {
                docRef.update(record.toUpdateMap()).await()
            } else {
                docRef.set(record.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun saveTask(userId: String, task: TaskItem): Result<Unit> {
        var path = "users/$userId/tasks"
        return try {
            val uid = requireUserId(userId)
            val col = userDoc(uid).collection("tasks")
            val docRef = if (task.id.isBlank()) col.document() else col.document(task.id)
            path = docRef.path
            if (task.id.isNotBlank() && docRef.get().await().exists()) {
                docRef.update(task.toUpdateMap()).await()
            } else {
                docRef.set(task.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun toggleTaskCompleted(userId: String, taskId: String, completed: Boolean): Result<Unit> {
        val path = "users/$userId/tasks/$taskId"
        return try {
            val uid = requireUserId(userId)
            userDoc(uid).collection("tasks").document(taskId)
                .update(mapOf("completed" to completed, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteTask(userId: String, taskId: String): Result<Unit> {
        val path = "users/$userId/tasks/$taskId"
        return try {
            val uid = requireUserId(userId)
            userDoc(uid).collection("tasks").document(taskId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun saveYearlyPlan(userId: String, plan: YearlyPlan): Result<Unit> {
        val docId = plan.id.ifBlank { plan.year.toString() }
        val path = "users/$userId/yearlyPlans/$docId"
        return try {
            val uid = requireUserId(userId)
            val docRef = userDoc(uid).collection("yearlyPlans").document(docId)
            if (docRef.get().await().exists()) {
                docRef.update(plan.toUpdateMap()).await()
            } else {
                docRef.set(plan.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun saveWeeklyPlan(userId: String, plan: WeeklyPlan): Result<Unit> {
        val docId = plan.id.ifBlank { plan.weekKey }
        val path = "users/$userId/weeklyPlans/$docId"
        return try {
            val uid = requireUserId(userId)
            val docRef = userDoc(uid).collection("weeklyPlans").document(docId)
            if (docRef.get().await().exists()) {
                docRef.update(plan.toUpdateMap()).await()
            } else {
                docRef.set(plan.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun saveReminder(userId: String, reminder: ReminderItem): Result<Unit> {
        var path = "users/$userId/notifications"
        return try {
            val uid = requireUserId(userId)
            val col = userDoc(uid).collection("notifications")
            val docRef = if (reminder.id.isBlank()) col.document() else col.document(reminder.id)
            path = docRef.path
            if (reminder.id.isNotBlank() && docRef.get().await().exists()) {
                docRef.update(reminder.toUpdateMap()).await()
            } else {
                docRef.set(reminder.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun toggleReminder(userId: String, reminderId: String, enabled: Boolean): Result<Unit> {
        val path = "users/$userId/notifications/$reminderId"
        return try {
            val uid = requireUserId(userId)
            userDoc(uid).collection("notifications").document(reminderId)
                .update(mapOf("enabled" to enabled, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteReminder(userId: String, reminderId: String): Result<Unit> {
        val path = "users/$userId/notifications/$reminderId"
        return try {
            val uid = requireUserId(userId)
            userDoc(uid).collection("notifications").document(reminderId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // V4 Activity Categories & Sub-Activities
    override suspend fun saveActivityCategory(userId: String, category: ActivityCategory): Result<String> {
        var path = "users/$userId/activityCategories"
        return try {
            val uid = requireUserId(userId)
            val col = userDoc(uid).collection("activityCategories")
            val docRef = if (category.id.isBlank()) col.document() else col.document(category.id)
            path = docRef.path
            if (category.id.isNotBlank() && docRef.get().await().exists()) {
                docRef.update(category.toUpdateMap()).await()
            } else {
                docRef.set(category.toCreateMap(uid)).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun reorderActivityCategories(userId: String, orderedCategories: List<ActivityCategory>): Result<Unit> {
        val path = "users/$userId/activityCategories"
        return try {
            val uid = requireUserId(userId)
            val batch = db.batch()
            orderedCategories.forEachIndexed { idx, cat ->
                batch.update(
                    userDoc(uid).collection("activityCategories").document(cat.id),
                    mapOf("sortOrder" to idx, "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun setActivityCategoryStatus(userId: String, categoryId: String, status: String): Result<Unit> {
        val path = "users/$userId/activityCategories/$categoryId"
        return try {
            val uid = requireUserId(userId)
            val valid = CategoryStatus.safeFrom(status).name
            userDoc(uid).collection("activityCategories").document(categoryId)
                .update(mapOf("status" to valid, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteActivityCategory(userId: String, categoryId: String, retainSessions: Boolean): Result<Unit> {
        val path = "users/$userId/activityCategories/$categoryId"
        return try {
            val uid = requireUserId(userId)
            val subSnap = userDoc(uid).collection("activityCategories")
                .document(categoryId)
                .collection("subActivities")
                .get()
                .await()
            for (chunk in subSnap.documents.chunked(400)) {
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            if (!retainSessions) {
                val sessSnap = userDoc(uid).collection("activitySessions")
                    .whereEqualTo("categoryId", categoryId)
                    .get()
                    .await()
                for (chunk in sessSnap.documents.chunked(400)) {
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }
            userDoc(uid).collection("activityCategories").document(categoryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun saveSubActivity(userId: String, subActivity: SubActivity): Result<String> {
        var path = "users/$userId/activityCategories/${subActivity.categoryId}/subActivities"
        return try {
            val uid = requireUserId(userId)
            val col = userDoc(uid).collection("activityCategories")
                .document(subActivity.categoryId)
                .collection("subActivities")
            val docRef = if (subActivity.id.isBlank()) col.document() else col.document(subActivity.id)
            path = docRef.path
            if (subActivity.id.isNotBlank() && docRef.get().await().exists()) {
                docRef.update(subActivity.toUpdateMap()).await()
            } else {
                docRef.set(subActivity.toCreateMap(uid)).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun reorderSubActivities(userId: String, categoryId: String, orderedSubActivities: List<SubActivity>): Result<Unit> {
        val path = "users/$userId/activityCategories/$categoryId/subActivities"
        return try {
            val uid = requireUserId(userId)
            val batch = db.batch()
            val col = userDoc(uid).collection("activityCategories").document(categoryId).collection("subActivities")
            orderedSubActivities.forEachIndexed { idx, sub ->
                batch.update(
                    col.document(sub.id),
                    mapOf("sortOrder" to idx, "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun setSubActivityStatus(userId: String, categoryId: String, subActivityId: String, status: String): Result<Unit> {
        val path = "users/$userId/activityCategories/$categoryId/subActivities/$subActivityId"
        return try {
            val uid = requireUserId(userId)
            userDoc(uid).collection("activityCategories").document(categoryId)
                .collection("subActivities").document(subActivityId)
                .update(mapOf("status" to CategoryStatus.safeFrom(status).name, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteSubActivity(userId: String, categoryId: String, subActivityId: String): Result<Unit> {
        val path = "users/$userId/activityCategories/$categoryId/subActivities/$subActivityId"
        return try {
            val uid = requireUserId(userId)
            userDoc(uid).collection("activityCategories").document(categoryId)
                .collection("subActivities").document(subActivityId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun saveActivityTarget(userId: String, target: ActivityTarget): Result<Unit> {
        val docId = target.id.ifBlank { "${target.categoryId}_${target.effectiveFromDate}" }
        val path = "users/$userId/activityTargets/$docId"
        return try {
            val uid = requireUserId(userId)
            val targetRef = userDoc(uid).collection("activityTargets").document(docId)
            val exists = targetRef.get().await().exists()
            val batch = db.batch()
            if (exists) {
                batch.update(targetRef, target.copy(id = docId).toUpdateMap())
            } else {
                batch.set(targetRef, target.copy(id = docId).toCreateMap(uid))
            }

            val catRef = userDoc(uid).collection("activityCategories").document(target.categoryId)
            val catUpdate = mutableMapOf<String, Any>(
                "dailyTargetSeconds" to target.dailyTargetSeconds.coerceIn(0, 86400),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            target.weeklyTargetSeconds?.let { catUpdate["weeklyTargetSeconds"] = it.coerceIn(0, 604800) }
            target.monthlyTargetSeconds?.let { catUpdate["monthlyTargetSeconds"] = it.coerceIn(0, 2678400) }
            batch.update(catRef, catUpdate)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // Exclusive Atomic Cross-Device Timer State Machine
    override suspend fun startTimerSession(
        userId: String,
        category: ActivityCategory,
        subActivity: SubActivity?,
        effectiveTargetSeconds: Int,
        notes: String,
        nowMillis: Long
    ): Result<ActiveTimerSession> {
        val path = "users/$userId/activeSession/current"
        return try {
            val uid = requireUserId(userId)
            val ref = userDoc(uid).collection("activeSession").document("current")
            val resultSession = db.runTransaction { tx ->
                val snap = tx.get(ref)
                val existing = if (snap.exists()) snap.toObject(ActiveTimerSession::class.java) else null
                if (existing != null && (existing.resolvedState() == TimerSessionState.RUNNING || existing.resolvedState() == TimerSessionState.PAUSED)) {
                    throw IllegalStateException("Finish or cancel \"${existing.categoryNameSnapshot}\" before starting another timer.")
                }
                val next = ActiveTimerSession(
                    id = "current",
                    userId = uid,
                    state = TimerSessionState.RUNNING.name,
                    categoryId = category.id,
                    categoryNameSnapshot = category.name,
                    subActivityId = subActivity?.id,
                    subActivityNameSnapshot = subActivity?.name,
                    targetSeconds = effectiveTargetSeconds.coerceIn(0, 86400),
                    startedAtMillis = nowMillis,
                    lastResumedAtMillis = nowMillis,
                    accumulatedSeconds = 0L,
                    notes = notes.take(1000),
                    revision = (existing?.revision ?: 0L) + 1L,
                    updatedByDevice = "android"
                )
                if (snap.exists()) {
                    tx.update(ref, next.toUpdateMap())
                } else {
                    tx.set(ref, next.toCreateMap(uid))
                }
                next
            }.await()
            Result.success(resultSession)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun pauseTimerSession(userId: String, nowMillis: Long): Result<ActiveTimerSession> {
        val path = "users/$userId/activeSession/current"
        return try {
            val uid = requireUserId(userId)
            val ref = userDoc(uid).collection("activeSession").document("current")
            val updated = db.runTransaction { tx ->
                val snap = tx.get(ref)
                val existing = snap.toObject(ActiveTimerSession::class.java)
                    ?: throw IllegalStateException("No active timer session")
                if (existing.resolvedState() != TimerSessionState.RUNNING) return@runTransaction existing
                val elapsed = DeterministicCalculator.computeTimerElapsedSeconds(existing, nowMillis)
                val next = existing.copy(
                    state = TimerSessionState.PAUSED.name,
                    accumulatedSeconds = elapsed,
                    revision = existing.revision + 1L,
                    updatedByDevice = "android"
                )
                tx.update(ref, next.toUpdateMap())
                next
            }.await()
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun resumeTimerSession(userId: String, nowMillis: Long): Result<ActiveTimerSession> {
        val path = "users/$userId/activeSession/current"
        return try {
            val uid = requireUserId(userId)
            val ref = userDoc(uid).collection("activeSession").document("current")
            val updated = db.runTransaction { tx ->
                val snap = tx.get(ref)
                val existing = snap.toObject(ActiveTimerSession::class.java)
                    ?: throw IllegalStateException("No active timer session")
                if (existing.resolvedState() != TimerSessionState.PAUSED) return@runTransaction existing
                val next = existing.copy(
                    state = TimerSessionState.RUNNING.name,
                    lastResumedAtMillis = nowMillis,
                    revision = existing.revision + 1L,
                    updatedByDevice = "android"
                )
                tx.update(ref, next.toUpdateMap())
                next
            }.await()
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateActiveTimerNotes(userId: String, notes: String): Result<Unit> {
        val path = "users/$userId/activeSession/current"
        return try {
            val uid = requireUserId(userId)
            val ref = userDoc(uid).collection("activeSession").document("current")
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                val existing = snap.toObject(ActiveTimerSession::class.java) ?: return@runTransaction
                tx.update(
                    ref,
                    mapOf(
                        "notes" to notes.take(1000),
                        "revision" to existing.revision + 1L,
                        "updatedByDevice" to "android",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun finishTimerSession(
        userId: String,
        dateString: String,
        nowMillis: Long,
        notesOverride: String?
    ): Result<ActivitySession> {
        val path = "users/$userId/activeSession/current"
        return try {
            val uid = requireUserId(userId)
            val activeRef = userDoc(uid).collection("activeSession").document("current")
            val sessionRef = userDoc(uid).collection("activitySessions").document()
            val dailySummaryRef = userDoc(uid).collection("dailySummaries").document(dateString)

            val savedSession = db.runTransaction { tx ->
                // 1. All Reads First
                val activeSnap = tx.get(activeRef)
                val active = activeSnap.toObject(ActiveTimerSession::class.java)
                    ?: throw IllegalStateException("No active timer session to finish")
                if (active.resolvedState() != TimerSessionState.RUNNING && active.resolvedState() != TimerSessionState.PAUSED) {
                    throw IllegalStateException("Timer session is not active")
                }

                val catRef = userDoc(uid).collection("activityCategories").document(active.categoryId)
                val catSnap = tx.get(catRef)
                val category = if (catSnap.exists()) catSnap.toObject(ActivityCategory::class.java) else null

                val summarySnap = tx.get(dailySummaryRef)
                val existingSummary = if (summarySnap.exists()) summarySnap.toObject(DailySummaryDoc::class.java) else null

                val linkedGoalId = category?.linkedGoalId?.takeIf { it.isNotBlank() }
                val linkedGoalRef = linkedGoalId?.let { userDoc(uid).collection("goals").document(it) }
                val linkedGoalSnap = linkedGoalRef?.let { tx.get(it) }
                val linkedGoal = if (linkedGoalSnap?.exists() == true) linkedGoalSnap.toObject(Goal::class.java) else null

                val recId = linkedGoal?.let { "${dateString}_${it.id}" }
                val recRef = recId?.let { userDoc(uid).collection("dailyRecords").document(it) }
                val recSnap = recRef?.let { tx.get(it) }
                val existingRec = if (recSnap?.exists() == true) recSnap.toObject(DailyRecord::class.java) else null

                // 2. Deterministic Computation
                val actualSeconds = DeterministicCalculator.computeTimerElapsedSeconds(active, nowMillis)
                    .toInt()
                    .coerceIn(1, 604800)
                val finalNotes = (notesOverride ?: active.notes).take(1000)

                val newSession = ActivitySession(
                    id = sessionRef.id,
                    userId = uid,
                    date = dateString,
                    categoryId = active.categoryId,
                    categoryNameSnapshot = active.categoryNameSnapshot,
                    subActivityId = active.subActivityId,
                    subActivityNameSnapshot = active.subActivityNameSnapshot,
                    startMillis = active.startedAtMillis.coerceAtLeast((nowMillis - actualSeconds * 1000L).coerceAtLeast(0L)),
                    endMillis = nowMillis.coerceAtLeast(active.startedAtMillis),
                    actualSeconds = actualSeconds,
                    targetSeconds = active.targetSeconds,
                    notes = finalNotes,
                    status = TimerSessionState.COMPLETED.name,
                    manualEntry = false
                )

                val idleReset = active.copy(
                    state = TimerSessionState.IDLE.name,
                    accumulatedSeconds = 0L,
                    startedAtMillis = 0L,
                    lastResumedAtMillis = 0L,
                    notes = "",
                    subActivityId = null,
                    subActivityNameSnapshot = null,
                    revision = active.revision + 1L,
                    updatedByDevice = "android"
                )

                val updatedCatSeconds = (existingSummary?.categorySeconds ?: emptyMap()).toMutableMap()
                updatedCatSeconds[active.categoryId] = (updatedCatSeconds[active.categoryId] ?: 0) + actualSeconds
                val nextSummary = (existingSummary ?: DailySummaryDoc(id = dateString, userId = uid, date = dateString)).copy(
                    totalFocusedSeconds = (existingSummary?.totalFocusedSeconds ?: 0) + actualSeconds,
                    completedSessionsCount = (existingSummary?.completedSessionsCount ?: 0) + 1,
                    categorySeconds = updatedCatSeconds
                )

                // 3. All Writes Last
                tx.set(sessionRef, newSession.toCreateMap(uid))
                tx.update(activeRef, idleReset.toUpdateMap())
                if (summarySnap.exists()) {
                    tx.update(dailySummaryRef, nextSummary.toUpdateMap())
                } else {
                    tx.set(dailySummaryRef, nextSummary.toCreateMap(uid))
                }

                if (linkedGoal != null && recRef != null) {
                    val minutesAdded = actualSeconds / 60.0
                    val nextActual = ((existingRec?.actualValue ?: 0.0) + minutesAdded).coerceAtLeast(0.0)
                    val mergedNote = listOfNotNull(
                        existingRec?.notes?.takeIf { it.isNotBlank() },
                        finalNotes.takeIf { it.isNotBlank() }
                    ).joinToString(" • ").take(1000)
                    val nextRec = DailyRecord(
                        id = recRef.id,
                        userId = uid,
                        date = dateString,
                        goalId = linkedGoal.id,
                        goalTitleSnapshot = linkedGoal.title,
                        trackingType = linkedGoal.trackingType,
                        targetValue = linkedGoal.dailyTarget.coerceAtLeast(1.0),
                        actualValue = nextActual,
                        completed = nextActual >= linkedGoal.dailyTarget.coerceAtLeast(1.0),
                        notes = mergedNote,
                        practiceTags = existingRec?.practiceTags ?: emptyList(),
                        checklistDoneIndices = existingRec?.checklistDoneIndices ?: emptyList()
                    )
                    if (recSnap?.exists() == true) {
                        tx.update(recRef, nextRec.toUpdateMap())
                    } else {
                        tx.set(recRef, nextRec.toCreateMap(uid))
                    }
                }

                newSession
            }.await()

            Result.success(savedSession)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun cancelTimerSession(userId: String): Result<Unit> {
        val path = "users/$userId/activeSession/current"
        return try {
            val uid = requireUserId(userId)
            val ref = userDoc(uid).collection("activeSession").document("current")
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                val existing = snap.toObject(ActiveTimerSession::class.java) ?: return@runTransaction
                val idleReset = existing.copy(
                    state = TimerSessionState.IDLE.name,
                    accumulatedSeconds = 0L,
                    startedAtMillis = 0L,
                    lastResumedAtMillis = 0L,
                    notes = "",
                    subActivityId = null,
                    subActivityNameSnapshot = null,
                    revision = existing.revision + 1L,
                    updatedByDevice = "android"
                )
                tx.update(ref, idleReset.toUpdateMap())
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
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
        val path = "users/$userId/activitySessions"
        return try {
            val uid = requireUserId(userId)
            val sessionRef = userDoc(uid).collection("activitySessions").document()
            val dailySummaryRef = userDoc(uid).collection("dailySummaries").document(dateString)
            val safeSec = durationSeconds.coerceIn(1, 86400)

            val savedSession = db.runTransaction { tx ->
                val summarySnap = tx.get(dailySummaryRef)
                val existingSummary = if (summarySnap.exists()) summarySnap.toObject(DailySummaryDoc::class.java) else null

                val linkedGoalId = category.linkedGoalId?.takeIf { it.isNotBlank() }
                val linkedGoalRef = linkedGoalId?.let { userDoc(uid).collection("goals").document(it) }
                val linkedGoalSnap = linkedGoalRef?.let { tx.get(it) }
                val linkedGoal = if (linkedGoalSnap?.exists() == true) linkedGoalSnap.toObject(Goal::class.java) else null

                val recRef = linkedGoal?.let { userDoc(uid).collection("dailyRecords").document("${dateString}_${it.id}") }
                val recSnap = recRef?.let { tx.get(it) }
                val existingRec = if (recSnap?.exists() == true) recSnap.toObject(DailyRecord::class.java) else null

                val session = ActivitySession(
                    id = sessionRef.id,
                    userId = uid,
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

                val updatedCatSeconds = (existingSummary?.categorySeconds ?: emptyMap()).toMutableMap()
                updatedCatSeconds[category.id] = (updatedCatSeconds[category.id] ?: 0) + safeSec
                val nextSummary = (existingSummary ?: DailySummaryDoc(id = dateString, userId = uid, date = dateString)).copy(
                    totalFocusedSeconds = (existingSummary?.totalFocusedSeconds ?: 0) + safeSec,
                    completedSessionsCount = (existingSummary?.completedSessionsCount ?: 0) + 1,
                    categorySeconds = updatedCatSeconds
                )

                tx.set(sessionRef, session.toCreateMap(uid))
                if (summarySnap.exists()) {
                    tx.update(dailySummaryRef, nextSummary.toUpdateMap())
                } else {
                    tx.set(dailySummaryRef, nextSummary.toCreateMap(uid))
                }

                if (linkedGoal != null && recRef != null) {
                    val minutesAdded = safeSec / 60.0
                    val nextActual = ((existingRec?.actualValue ?: 0.0) + minutesAdded).coerceAtLeast(0.0)
                    val mergedNote = listOfNotNull(
                        existingRec?.notes?.takeIf { it.isNotBlank() },
                        notes.takeIf { it.isNotBlank() }
                    ).joinToString(" • ").take(1000)
                    val nextRec = DailyRecord(
                        id = recRef.id,
                        userId = uid,
                        date = dateString,
                        goalId = linkedGoal.id,
                        goalTitleSnapshot = linkedGoal.title,
                        trackingType = linkedGoal.trackingType,
                        targetValue = linkedGoal.dailyTarget.coerceAtLeast(1.0),
                        actualValue = nextActual,
                        completed = nextActual >= linkedGoal.dailyTarget.coerceAtLeast(1.0),
                        notes = mergedNote,
                        practiceTags = existingRec?.practiceTags ?: emptyList(),
                        checklistDoneIndices = existingRec?.checklistDoneIndices ?: emptyList()
                    )
                    if (recSnap?.exists() == true) {
                        tx.update(recRef, nextRec.toUpdateMap())
                    } else {
                        tx.set(recRef, nextRec.toCreateMap(uid))
                    }
                }

                session
            }.await()

            Result.success(savedSession)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateActivitySession(userId: String, session: ActivitySession): Result<Unit> {
        val path = "users/$userId/activitySessions/${session.id}"
        return try {
            val uid = requireUserId(userId)
            userDoc(uid).collection("activitySessions").document(session.id)
                .update(session.toUpdateMap())
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteActivitySession(userId: String, session: ActivitySession): Result<Unit> {
        val path = "users/$userId/activitySessions/${session.id}"
        return try {
            val uid = requireUserId(userId)
            userDoc(uid).collection("activitySessions").document(session.id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun saveNavigationPreferences(userId: String, prefs: NavigationPreferences): Result<Unit> {
        val path = "users/$userId/navigationPreferences/mobile"
        return try {
            val uid = requireUserId(userId)
            val ref = userDoc(uid).collection("navigationPreferences").document("mobile")
            if (ref.get().await().exists()) {
                ref.update(prefs.toUpdateMap()).await()
            } else {
                ref.set(prefs.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun restoreDefaultNavigationPreferences(userId: String): Result<Unit> =
        saveNavigationPreferences(userId, NavigationPreferences(id = "mobile", userId = userId))

    override suspend fun rebuildAllSummaries(userId: String, todayDate: String): Result<Int> {
        val path = "users/$userId/dailySummaries"
        return try {
            val uid = requireUserId(userId)
            val settingsSnap = userDoc(uid).collection("settings").document("preferences").get().await()
            val settings = settingsSnap.toObject(UserSettings::class.java) ?: UserSettings(userId = uid)
            val goals = userDoc(uid).collection("goals").get().await().toObjects(Goal::class.java)
            val records = userDoc(uid).collection("dailyRecords").get().await().toObjects(DailyRecord::class.java)
            val sessions = userDoc(uid).collection("activitySessions").get().await().toObjects(ActivitySession::class.java)

            val rebuilt = DeterministicCalculator.rebuildDailyWeeklyMonthlySummaries(
                userId = uid,
                todayDate = todayDate,
                goals = goals,
                records = records,
                sessions = sessions,
                settings = settings
            )

            val existingDailyIds = userDoc(uid).collection("dailySummaries").get().await().documents.map { it.id }.toSet()
            val existingWeeklyIds = userDoc(uid).collection("weeklySummaries").get().await().documents.map { it.id }.toSet()
            val existingMonthlyIds = userDoc(uid).collection("monthlySummaries").get().await().documents.map { it.id }.toSet()

            var count = 0
            for (chunk in rebuilt.daily.chunked(350)) {
                val batch = db.batch()
                chunk.forEach { d ->
                    val ref = userDoc(uid).collection("dailySummaries").document(d.id)
                    if (d.id in existingDailyIds) batch.update(ref, d.toUpdateMap())
                    else batch.set(ref, d.toCreateMap(uid))
                    count++
                }
                batch.commit().await()
            }
            for (chunk in rebuilt.weekly.chunked(350)) {
                val batch = db.batch()
                chunk.forEach { w ->
                    val ref = userDoc(uid).collection("weeklySummaries").document(w.id)
                    if (w.id in existingWeeklyIds) batch.update(ref, w.toUpdateMap())
                    else batch.set(ref, w.toCreateMap(uid))
                    count++
                }
                batch.commit().await()
            }
            for (chunk in rebuilt.monthly.chunked(350)) {
                val batch = db.batch()
                chunk.forEach { m ->
                    val ref = userDoc(uid).collection("monthlySummaries").document(m.id)
                    if (m.id in existingMonthlyIds) batch.update(ref, m.toUpdateMap())
                    else batch.set(ref, m.toCreateMap(uid))
                    count++
                }
                batch.commit().await()
            }
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun importData(
        userId: String,
        goalsToCreate: List<Goal>,
        recordsToInsert: List<DailyRecord>,
        existingRecordIds: Set<String>
    ): Result<Int> {
        val path = "users/$userId/dailyRecords"
        return try {
            val uid = requireUserId(userId)
            var importedCount = 0
            for (chunk in goalsToCreate.chunked(400)) {
                val batch = db.batch()
                chunk.forEach { g ->
                    batch.set(userDoc(uid).collection("goals").document(g.id), g.toCreateMap(uid))
                    importedCount++
                }
                batch.commit().await()
            }
            val newRecords = recordsToInsert.filter { rec ->
                val id = rec.id.ifBlank { "${rec.date}_${rec.goalId}" }
                id !in existingRecordIds
            }
            for (chunk in newRecords.chunked(400)) {
                val batch = db.batch()
                chunk.forEach { rec ->
                    val docId = rec.id.ifBlank { "${rec.date}_${rec.goalId}" }
                    batch.set(userDoc(uid).collection("dailyRecords").document(docId), rec.toCreateMap(uid))
                    importedCount++
                }
                batch.commit().await()
            }
            Result.success(importedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun resetDemoData(): Result<Unit> = Result.success(Unit)
}
