package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class CategoryStatus(val displayName: String) {
    ACTIVE("Active"),
    ARCHIVED("Archived");

    companion object {
        fun safeFrom(raw: String?): CategoryStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ACTIVE
    }
}

enum class TimerSessionState {
    IDLE,
    RUNNING,
    PAUSED,
    COMPLETED,
    CANCELLED;

    companion object {
        fun safeFrom(raw: String?): TimerSessionState =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: IDLE
    }
}

enum class SyncStatusState(val label: String) {
    SYNCED("Synced"),
    SYNCING("Syncing"),
    OFFLINE("Offline"),
    SYNC_FAILED("Sync failed")
}

@Keep
@IgnoreExtraProperties
data class ActivityCategory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val description: String = "",
    val iconName: String = "timer",
    val colorHex: String = "#2563EB",
    val dailyTargetSeconds: Int = 1800,
    val weeklyTargetSeconds: Int? = null,
    val monthlyTargetSeconds: Int? = null,
    val startDate: String = "2026-01-01",
    val endDate: String? = null,
    val sortOrder: Int = 0,
    val status: String = CategoryStatus.ACTIVE.name,
    val linkedGoalId: String? = null,
    val starterKey: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun resolvedStatus(): CategoryStatus = CategoryStatus.safeFrom(status)

    fun toCreateMap(uid: String): Map<String, Any> =
        mapOf(
            "userId" to uid,
            "name" to name.trim().ifBlank { "Untitled Activity" }.take(80),
            "description" to description.trim().take(500),
            "iconName" to iconName.ifBlank { "timer" }.take(40),
            "colorHex" to colorHex.ifBlank { "#2563EB" }.take(12),
            "dailyTargetSeconds" to dailyTargetSeconds.coerceIn(0, 86400),
            "weeklyTargetSeconds" to weeklyTargetSeconds?.coerceIn(0, 604800),
            "monthlyTargetSeconds" to monthlyTargetSeconds?.coerceIn(0, 2678400),
            "startDate" to startDate.take(10),
            "endDate" to endDate?.takeIf { it.length == 10 },
            "sortOrder" to sortOrder.coerceIn(0, 10000),
            "status" to resolvedStatus().name,
            "linkedGoalId" to linkedGoalId?.takeIf { it.isNotBlank() }?.take(128),
            "starterKey" to starterKey?.takeIf { it.isNotBlank() }?.take(40),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }.mapValues { it.value!! }

    fun toUpdateMap(): Map<String, Any> {
        val base = mutableMapOf<String, Any>(
            "name" to name.trim().ifBlank { "Untitled Activity" }.take(80),
            "description" to description.trim().take(500),
            "iconName" to iconName.ifBlank { "timer" }.take(40),
            "colorHex" to colorHex.ifBlank { "#2563EB" }.take(12),
            "dailyTargetSeconds" to dailyTargetSeconds.coerceIn(0, 86400),
            "startDate" to startDate.take(10),
            "sortOrder" to sortOrder.coerceIn(0, 10000),
            "status" to resolvedStatus().name,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        weeklyTargetSeconds?.let { base["weeklyTargetSeconds"] = it.coerceIn(0, 604800) }
        monthlyTargetSeconds?.let { base["monthlyTargetSeconds"] = it.coerceIn(0, 2678400) }
        endDate?.takeIf { it.length == 10 }?.let { base["endDate"] = it }
        linkedGoalId?.takeIf { it.isNotBlank() }?.let { base["linkedGoalId"] = it.take(128) }
        starterKey?.takeIf { it.isNotBlank() }?.let { base["starterKey"] = it.take(40) }
        return base
    }
}

@Keep
@IgnoreExtraProperties
data class SubActivity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val categoryId: String = "",
    val name: String = "",
    val description: String = "",
    val iconName: String = "flag",
    val colorHex: String = "#2563EB",
    val targetSeconds: Int = 1800,
    val notes: String = "",
    val sortOrder: Int = 0,
    val status: String = CategoryStatus.ACTIVE.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun resolvedStatus(): CategoryStatus = CategoryStatus.safeFrom(status)

    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "categoryId" to categoryId.take(128),
        "name" to name.trim().ifBlank { "Untitled Sub-Activity" }.take(80),
        "description" to description.trim().take(500),
        "iconName" to iconName.ifBlank { "flag" }.take(40),
        "colorHex" to colorHex.ifBlank { "#2563EB" }.take(12),
        "targetSeconds" to targetSeconds.coerceIn(0, 86400),
        "notes" to notes.trim().take(1000),
        "sortOrder" to sortOrder.coerceIn(0, 10000),
        "status" to resolvedStatus().name,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "name" to name.trim().ifBlank { "Untitled Sub-Activity" }.take(80),
        "description" to description.trim().take(500),
        "iconName" to iconName.ifBlank { "flag" }.take(40),
        "colorHex" to colorHex.ifBlank { "#2563EB" }.take(12),
        "targetSeconds" to targetSeconds.coerceIn(0, 86400),
        "notes" to notes.trim().take(1000),
        "sortOrder" to sortOrder.coerceIn(0, 10000),
        "status" to resolvedStatus().name,
        "updatedAt" to FieldValue.serverTimestamp(),
    )
}

@Keep
@IgnoreExtraProperties
data class ActiveTimerSession(
    @DocumentId val id: String = "current",
    val userId: String = "",
    val state: String = TimerSessionState.IDLE.name,
    val categoryId: String = "",
    val categoryNameSnapshot: String = "",
    val subActivityId: String? = null,
    val subActivityNameSnapshot: String? = null,
    val targetSeconds: Int = 1800,
    val startedAtMillis: Long = 0L,
    val lastResumedAtMillis: Long = 0L,
    val accumulatedSeconds: Long = 0L,
    val notes: String = "",
    val revision: Long = 0L,
    val updatedByDevice: String = "android",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun resolvedState(): TimerSessionState = TimerSessionState.safeFrom(state)

    fun toCreateMap(uid: String): Map<String, Any> =
        mapOf(
            "userId" to uid,
            "state" to resolvedState().name,
            "categoryId" to categoryId.take(128),
            "categoryNameSnapshot" to categoryNameSnapshot.take(80),
            "subActivityId" to subActivityId?.takeIf { it.isNotBlank() }?.take(128),
            "subActivityNameSnapshot" to subActivityNameSnapshot?.takeIf { it.isNotBlank() }?.take(80),
            "targetSeconds" to targetSeconds.coerceIn(0, 86400),
            "startedAtMillis" to startedAtMillis.coerceAtLeast(0L),
            "lastResumedAtMillis" to lastResumedAtMillis.coerceAtLeast(0L),
            "accumulatedSeconds" to accumulatedSeconds.coerceIn(0L, 604800L),
            "notes" to notes.take(1000),
            "revision" to revision.coerceAtLeast(0L),
            "updatedByDevice" to updatedByDevice.ifBlank { "android" }.take(40),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }.mapValues { it.value!! }

    fun toUpdateMap(): Map<String, Any> {
        val base = mutableMapOf<String, Any>(
            "state" to resolvedState().name,
            "categoryId" to categoryId.take(128),
            "categoryNameSnapshot" to categoryNameSnapshot.take(80),
            "targetSeconds" to targetSeconds.coerceIn(0, 86400),
            "startedAtMillis" to startedAtMillis.coerceAtLeast(0L),
            "lastResumedAtMillis" to lastResumedAtMillis.coerceAtLeast(0L),
            "accumulatedSeconds" to accumulatedSeconds.coerceIn(0L, 604800L),
            "notes" to notes.take(1000),
            "revision" to revision.coerceAtLeast(0L),
            "updatedByDevice" to updatedByDevice.ifBlank { "android" }.take(40),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        val cleanSubId = subActivityId?.takeIf { it.isNotBlank() }?.take(128)
        val cleanSubName = subActivityNameSnapshot?.takeIf { it.isNotBlank() }?.take(80)
        base["subActivityId"] = cleanSubId ?: FieldValue.delete()
        base["subActivityNameSnapshot"] = cleanSubName ?: FieldValue.delete()
        return base
    }
}

@Keep
@IgnoreExtraProperties
data class ActivitySession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val date: String = "",
    val categoryId: String = "",
    val categoryNameSnapshot: String = "",
    val subActivityId: String? = null,
    val subActivityNameSnapshot: String? = null,
    val startMillis: Long = 0L,
    val endMillis: Long = 0L,
    val actualSeconds: Int = 0,
    val targetSeconds: Int = 1800,
    val notes: String = "",
    val status: String = TimerSessionState.COMPLETED.name,
    val manualEntry: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(uid: String): Map<String, Any> =
        mapOf(
            "userId" to uid,
            "date" to date.take(10),
            "categoryId" to categoryId.take(128),
            "categoryNameSnapshot" to categoryNameSnapshot.ifBlank { "Activity" }.take(80),
            "subActivityId" to subActivityId?.takeIf { it.isNotBlank() }?.take(128),
            "subActivityNameSnapshot" to subActivityNameSnapshot?.takeIf { it.isNotBlank() }?.take(80),
            "startMillis" to startMillis.coerceAtLeast(0L),
            "endMillis" to endMillis.coerceAtLeast(startMillis.coerceAtLeast(0L)),
            "actualSeconds" to actualSeconds.coerceIn(0, 604800),
            "targetSeconds" to targetSeconds.coerceIn(0, 86400),
            "notes" to notes.take(1000),
            "status" to if (status == TimerSessionState.CANCELLED.name) TimerSessionState.CANCELLED.name else TimerSessionState.COMPLETED.name,
            "manualEntry" to manualEntry,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }.mapValues { it.value!! }

    fun toUpdateMap(): Map<String, Any> {
        val base = mutableMapOf<String, Any>(
            "date" to date.take(10),
            "categoryId" to categoryId.take(128),
            "categoryNameSnapshot" to categoryNameSnapshot.ifBlank { "Activity" }.take(80),
            "startMillis" to startMillis.coerceAtLeast(0L),
            "endMillis" to endMillis.coerceAtLeast(startMillis.coerceAtLeast(0L)),
            "actualSeconds" to actualSeconds.coerceIn(0, 604800),
            "targetSeconds" to targetSeconds.coerceIn(0, 86400),
            "notes" to notes.take(1000),
            "status" to if (status == TimerSessionState.CANCELLED.name) TimerSessionState.CANCELLED.name else TimerSessionState.COMPLETED.name,
            "manualEntry" to manualEntry,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        subActivityId?.takeIf { it.isNotBlank() }?.let { base["subActivityId"] = it.take(128) }
        subActivityNameSnapshot?.takeIf { it.isNotBlank() }?.let { base["subActivityNameSnapshot"] = it.take(80) }
        return base
    }
}

@Keep
@IgnoreExtraProperties
data class ActivityTarget(
    @DocumentId val id: String = "",
    val userId: String = "",
    val categoryId: String = "",
    val effectiveFromDate: String = "",
    val dailyTargetSeconds: Int = 1800,
    val weeklyTargetSeconds: Int? = null,
    val monthlyTargetSeconds: Int? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(uid: String): Map<String, Any> =
        mapOf(
            "userId" to uid,
            "categoryId" to categoryId.take(128),
            "effectiveFromDate" to effectiveFromDate.take(10),
            "dailyTargetSeconds" to dailyTargetSeconds.coerceIn(0, 86400),
            "weeklyTargetSeconds" to weeklyTargetSeconds?.coerceIn(0, 604800),
            "monthlyTargetSeconds" to monthlyTargetSeconds?.coerceIn(0, 2678400),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }.mapValues { it.value!! }

    fun toUpdateMap(): Map<String, Any> {
        val base = mutableMapOf<String, Any>(
            "categoryId" to categoryId.take(128),
            "effectiveFromDate" to effectiveFromDate.take(10),
            "dailyTargetSeconds" to dailyTargetSeconds.coerceIn(0, 86400),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        weeklyTargetSeconds?.let { base["weeklyTargetSeconds"] = it.coerceIn(0, 604800) }
        monthlyTargetSeconds?.let { base["monthlyTargetSeconds"] = it.coerceIn(0, 2678400) }
        return base
    }
}

@Keep
@IgnoreExtraProperties
data class NavItemPref(
    val id: String = "",
    val label: String = "",
    val iconName: String = "dashboard",
    val destinationType: String = "ROUTE", // ROUTE | CATEGORY
    val routeOrCategoryId: String = "dashboard",
    val visible: Boolean = true,
    val order: Int = 0
) {
    fun toMap(): Map<String, Any> = mapOf(
        "id" to id.ifBlank { "slot_$order" }.take(64),
        "label" to label.trim().ifBlank { "Tab" }.take(24),
        "iconName" to iconName.ifBlank { "dashboard" }.take(40),
        "destinationType" to if (destinationType == "CATEGORY") "CATEGORY" else "ROUTE",
        "routeOrCategoryId" to routeOrCategoryId.ifBlank { "dashboard" }.take(128),
        "visible" to visible,
        "order" to order.coerceIn(0, 20),
    )
}

@Keep
@IgnoreExtraProperties
data class NavigationPreferences(
    @DocumentId val id: String = "mobile",
    val userId: String = "",
    val items: List<NavItemPref> = defaultNavItems(),
    val favoriteCategoryIds: List<String> = emptyList(),
    val version: Int = 1,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "items" to items.take(12).mapIndexed { idx, it -> it.copy(order = idx).toMap() },
        "favoriteCategoryIds" to favoriteCategoryIds.distinct().take(20),
        "version" to version.coerceAtLeast(1),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "items" to items.take(12).mapIndexed { idx, it -> it.copy(order = idx).toMap() },
        "favoriteCategoryIds" to favoriteCategoryIds.distinct().take(20),
        "version" to version.coerceAtLeast(1),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    companion object {
        fun defaultNavItems(): List<NavItemPref> = listOf(
            NavItemPref(id = "home", label = "Home", iconName = "dashboard", destinationType = "ROUTE", routeOrCategoryId = "dashboard", visible = true, order = 0),
            NavItemPref(id = "planner", label = "Planner", iconName = "calendar", destinationType = "ROUTE", routeOrCategoryId = "planners", visible = true, order = 1),
            NavItemPref(id = "studio", label = "Studio", iconName = "timer", destinationType = "ROUTE", routeOrCategoryId = "studio", visible = true, order = 2),
            NavItemPref(id = "analytics", label = "Analytics", iconName = "analytics", destinationType = "ROUTE", routeOrCategoryId = "analytics", visible = true, order = 3),
            NavItemPref(id = "more", label = "More", iconName = "menu", destinationType = "ROUTE", routeOrCategoryId = "more", visible = true, order = 4),
        )
    }
}

@Keep
@IgnoreExtraProperties
data class DailySummaryDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val date: String = "",
    val totalFocusedSeconds: Int = 0,
    val completedSessionsCount: Int = 0,
    val goalsCompleted: Int = 0,
    val goalsPlanned: Int = 0,
    val completionPercent: Double = 0.0,
    val perfectDay: Boolean = false,
    val categorySeconds: Map<String, Int> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "date" to date.take(10),
        "totalFocusedSeconds" to totalFocusedSeconds.coerceAtLeast(0),
        "completedSessionsCount" to completedSessionsCount.coerceAtLeast(0),
        "goalsCompleted" to goalsCompleted.coerceAtLeast(0),
        "goalsPlanned" to goalsPlanned.coerceAtLeast(0),
        "completionPercent" to completionPercent.coerceIn(0.0, 100.0),
        "perfectDay" to perfectDay,
        "categorySeconds" to categorySeconds,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "date" to date.take(10),
        "totalFocusedSeconds" to totalFocusedSeconds.coerceAtLeast(0),
        "completedSessionsCount" to completedSessionsCount.coerceAtLeast(0),
        "goalsCompleted" to goalsCompleted.coerceAtLeast(0),
        "goalsPlanned" to goalsPlanned.coerceAtLeast(0),
        "completionPercent" to completionPercent.coerceIn(0.0, 100.0),
        "perfectDay" to perfectDay,
        "categorySeconds" to categorySeconds,
        "updatedAt" to FieldValue.serverTimestamp(),
    )
}

@Keep
@IgnoreExtraProperties
data class WeeklySummaryDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val weekKey: String = "",
    val totalFocusedSeconds: Int = 0,
    val completedSessionsCount: Int = 0,
    val consistencyPercent: Double = 0.0,
    val activeDaysCount: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "weekKey" to weekKey.take(16),
        "totalFocusedSeconds" to totalFocusedSeconds.coerceAtLeast(0),
        "completedSessionsCount" to completedSessionsCount.coerceAtLeast(0),
        "consistencyPercent" to consistencyPercent.coerceIn(0.0, 100.0),
        "activeDaysCount" to activeDaysCount.coerceIn(0, 7),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "weekKey" to weekKey.take(16),
        "totalFocusedSeconds" to totalFocusedSeconds.coerceAtLeast(0),
        "completedSessionsCount" to completedSessionsCount.coerceAtLeast(0),
        "consistencyPercent" to consistencyPercent.coerceIn(0.0, 100.0),
        "activeDaysCount" to activeDaysCount.coerceIn(0, 7),
        "updatedAt" to FieldValue.serverTimestamp(),
    )
}

@Keep
@IgnoreExtraProperties
data class MonthlySummaryDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val monthKey: String = "",
    val totalFocusedSeconds: Int = 0,
    val completedSessionsCount: Int = 0,
    val consistencyPercent: Double = 0.0,
    val perfectDaysCount: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "monthKey" to monthKey.take(7),
        "totalFocusedSeconds" to totalFocusedSeconds.coerceAtLeast(0),
        "completedSessionsCount" to completedSessionsCount.coerceAtLeast(0),
        "consistencyPercent" to consistencyPercent.coerceIn(0.0, 100.0),
        "perfectDaysCount" to perfectDaysCount.coerceIn(0, 31),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "monthKey" to monthKey.take(7),
        "totalFocusedSeconds" to totalFocusedSeconds.coerceAtLeast(0),
        "completedSessionsCount" to completedSessionsCount.coerceAtLeast(0),
        "consistencyPercent" to consistencyPercent.coerceIn(0.0, 100.0),
        "perfectDaysCount" to perfectDaysCount.coerceIn(0, 31),
        "updatedAt" to FieldValue.serverTimestamp(),
    )
}
