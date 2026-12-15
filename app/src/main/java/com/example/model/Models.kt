package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class GoalKind {
    GOAL,
    HABIT;

    companion object {
        fun safeFrom(raw: String?): GoalKind =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: HABIT
    }
}

enum class TrackingType(val displayName: String, val defaultUnit: String) {
    BOOLEAN("Checkmark", "done"),
    DURATION("Duration", "minutes"),
    QUANTITY("Quantity", "items"),
    NUMERIC("Numeric", "units"),
    PERCENTAGE("Percentage", "%"),
    CHECKLIST("Checklist", "steps");

    companion object {
        fun safeFrom(raw: String?): TrackingType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: BOOLEAN
    }
}

enum class GoalPriority(val displayName: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High");

    companion object {
        fun safeFrom(raw: String?): GoalPriority =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MEDIUM
    }
}

enum class GoalStatus(val displayName: String) {
    ACTIVE("Active"),
    ARCHIVED("Archived"),
    COMPLETED("Completed");

    companion object {
        fun safeFrom(raw: String?): GoalStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ACTIVE
    }
}

enum class ThemeMode(val displayName: String) {
    SYSTEM("System Default"),
    LIGHT("Light Mode"),
    DARK("OLED Dark");

    companion object {
        fun safeFrom(raw: String?): ThemeMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SYSTEM
    }
}

enum class TaskFilter(val label: String) {
    TODAY("Today"),
    UPCOMING("Upcoming"),
    COMPLETED("Completed"),
    OVERDUE("Overdue"),
    ALL("All")
}

enum class ExportFormat(val label: String, val extension: String, val mimeType: String) {
    XLSX("Excel Workbook (.xlsx)", "xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
    CSV("CSV Spreadsheet (.csv)", "csv", "text/csv"),
    PDF("PDF Report (.pdf)", "pdf", "application/pdf"),
    JSON("JSON Backup (.json)", "json", "application/json")
}

enum class ExportScope(val label: String) {
    DATE_RANGE("Date Range"),
    MONTH("Selected Month"),
    YEAR("Selected Year"),
    SINGLE_GOAL("Single Goal"),
    FULL_ACCOUNT("Full Account Backup")
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoLocalUri: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(uid: String): Map<String, Any> =
        mapOf(
            "userId" to uid,
            "displayName" to displayName.ifBlank { "GoalFlow Member" }.take(80),
            "email" to email.take(160),
            "photoLocalUri" to photoLocalUri?.take(500),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
data class UserSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val themeMode: String = ThemeMode.SYSTEM.name,
    val timezoneId: String = "America/Los_Angeles",
    val onboardingCompleted: Boolean = false,
    val defaultDashboardTab: String = "TODAY",
    val restDays: List<Int> = emptyList(),
    val showWeeklySummary: Boolean = true,
    val showRecentActivity: Boolean = true,
    val lowDataMode: Boolean = false,
    val migrationVersion: Int = 4,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun resolvedThemeMode(): ThemeMode = ThemeMode.safeFrom(themeMode)

    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "themeMode" to ThemeMode.safeFrom(themeMode).name,
        "timezoneId" to timezoneId.ifBlank { "UTC" }.take(64),
        "onboardingCompleted" to onboardingCompleted,
        "defaultDashboardTab" to defaultDashboardTab.ifBlank { "TODAY" }.take(32),
        "restDays" to restDays.distinct().filter { it in 1..7 }.take(7),
        "showWeeklySummary" to showWeeklySummary,
        "showRecentActivity" to showRecentActivity,
        "lowDataMode" to lowDataMode,
        "migrationVersion" to migrationVersion.coerceIn(0, 1000),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "themeMode" to ThemeMode.safeFrom(themeMode).name,
        "timezoneId" to timezoneId.ifBlank { "UTC" }.take(64),
        "onboardingCompleted" to onboardingCompleted,
        "defaultDashboardTab" to defaultDashboardTab.ifBlank { "TODAY" }.take(32),
        "restDays" to restDays.distinct().filter { it in 1..7 }.take(7),
        "showWeeklySummary" to showWeeklySummary,
        "showRecentActivity" to showRecentActivity,
        "lowDataMode" to lowDataMode,
        "migrationVersion" to migrationVersion.coerceIn(0, 1000),
        "updatedAt" to FieldValue.serverTimestamp(),
    )
}

@Keep
@IgnoreExtraProperties
data class Goal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "Personal",
    val iconName: String = "flag",
    val colorHex: String = "#2563EB",
    val kind: String = GoalKind.HABIT.name,
    val trackingType: String = TrackingType.BOOLEAN.name,
    val dailyTarget: Double = 1.0,
    val weeklyTarget: Double? = null,
    val monthlyTarget: Double? = null,
    val unit: String = "",
    val priority: String = GoalPriority.MEDIUM.name,
    val status: String = GoalStatus.ACTIVE.name,
    val scheduledDays: List<Int> = listOf(1, 2, 3, 4, 5, 6, 7),
    val checklistItems: List<String> = emptyList(),
    val sortOrder: Int = 0,
    val startDate: String = "2026-01-01",
    val targetDate: String? = null,
    val starterKey: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun resolvedKind(): GoalKind = GoalKind.safeFrom(kind)
    fun resolvedTrackingType(): TrackingType = TrackingType.safeFrom(trackingType)
    fun resolvedPriority(): GoalPriority = GoalPriority.safeFrom(priority)
    fun resolvedStatus(): GoalStatus = GoalStatus.safeFrom(status)

    fun isGuitarGoal(): Boolean =
        starterKey == "guitar_practice" || title.contains("guitar", ignoreCase = true)

    fun toCreateMap(uid: String): Map<String, Any> =
        mapOf(
            "userId" to uid,
            "title" to title.trim().ifBlank { "Untitled Goal" }.take(120),
            "description" to description.trim().take(500),
            "category" to category.trim().ifBlank { "General" }.take(60),
            "iconName" to iconName.ifBlank { "flag" }.take(40),
            "colorHex" to colorHex.ifBlank { "#2563EB" }.take(12),
            "kind" to resolvedKind().name,
            "trackingType" to resolvedTrackingType().name,
            "dailyTarget" to dailyTarget.coerceIn(0.0, 100000.0),
            "weeklyTarget" to weeklyTarget?.coerceIn(0.0, 1000000.0),
            "monthlyTarget" to monthlyTarget?.coerceIn(0.0, 1000000.0),
            "unit" to unit.trim().take(40),
            "priority" to resolvedPriority().name,
            "status" to resolvedStatus().name,
            "scheduledDays" to scheduledDays.distinct().filter { it in 1..7 }.take(7),
            "checklistItems" to checklistItems.map { it.trim().take(80) }.filter { it.isNotEmpty() }.take(20),
            "sortOrder" to sortOrder.coerceIn(0, 10000),
            "startDate" to startDate.take(10),
            "targetDate" to targetDate?.takeIf { it.length == 10 },
            "starterKey" to starterKey?.takeIf { it.isNotBlank() }?.take(40),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }.mapValues { it.value!! }

    fun toUpdateMap(): Map<String, Any> {
        val base = mutableMapOf<String, Any>(
            "title" to title.trim().ifBlank { "Untitled Goal" }.take(120),
            "description" to description.trim().take(500),
            "category" to category.trim().ifBlank { "General" }.take(60),
            "iconName" to iconName.ifBlank { "flag" }.take(40),
            "colorHex" to colorHex.ifBlank { "#2563EB" }.take(12),
            "kind" to resolvedKind().name,
            "trackingType" to resolvedTrackingType().name,
            "dailyTarget" to dailyTarget.coerceIn(0.0, 100000.0),
            "unit" to unit.trim().take(40),
            "priority" to resolvedPriority().name,
            "status" to resolvedStatus().name,
            "scheduledDays" to scheduledDays.distinct().filter { it in 1..7 }.take(7),
            "checklistItems" to checklistItems.map { it.trim().take(80) }.filter { it.isNotEmpty() }.take(20),
            "sortOrder" to sortOrder.coerceIn(0, 10000),
            "startDate" to startDate.take(10),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        weeklyTarget?.let { base["weeklyTarget"] = it.coerceIn(0.0, 1000000.0) }
        monthlyTarget?.let { base["monthlyTarget"] = it.coerceIn(0.0, 1000000.0) }
        targetDate?.takeIf { it.length == 10 }?.let { base["targetDate"] = it }
        starterKey?.takeIf { it.isNotBlank() }?.let { base["starterKey"] = it.take(40) }
        return base
    }
}

@Keep
@IgnoreExtraProperties
data class DailyRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val date: String = "",
    val goalId: String = "",
    val goalTitleSnapshot: String = "",
    val trackingType: String = TrackingType.BOOLEAN.name,
    val targetValue: Double = 1.0,
    val actualValue: Double = 0.0,
    val completed: Boolean = false,
    val notes: String = "",
    val practiceTags: List<String> = emptyList(),
    val checklistDoneIndices: List<Int> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun resolvedTrackingType(): TrackingType = TrackingType.safeFrom(trackingType)

    fun progressFraction(): Float {
        if (targetValue <= 0.0) return if (completed) 1f else 0f
        return (actualValue / targetValue).toFloat().coerceIn(0f, 1f)
    }

    fun progressPercent(): Double {
        if (targetValue <= 0.0) return if (completed) 100.0 else 0.0
        return ((actualValue / targetValue) * 100.0).coerceIn(0.0, 100.0)
    }

    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "date" to date.take(10),
        "goalId" to goalId.take(128),
        "goalTitleSnapshot" to goalTitleSnapshot.ifBlank { "Goal" }.take(120),
        "trackingType" to resolvedTrackingType().name,
        "targetValue" to targetValue.coerceIn(0.0, 1000000.0),
        "actualValue" to actualValue.coerceIn(0.0, 1000000.0),
        "completed" to completed,
        "notes" to notes.take(1000),
        "practiceTags" to practiceTags.distinct().take(10),
        "checklistDoneIndices" to checklistDoneIndices.distinct().take(20),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "date" to date.take(10),
        "goalId" to goalId.take(128),
        "goalTitleSnapshot" to goalTitleSnapshot.ifBlank { "Goal" }.take(120),
        "trackingType" to resolvedTrackingType().name,
        "targetValue" to targetValue.coerceIn(0.0, 1000000.0),
        "actualValue" to actualValue.coerceIn(0.0, 1000000.0),
        "completed" to completed,
        "notes" to notes.take(1000),
        "practiceTags" to practiceTags.distinct().take(10),
        "checklistDoneIndices" to checklistDoneIndices.distinct().take(20),
        "updatedAt" to FieldValue.serverTimestamp(),
    )
}

@Keep
@IgnoreExtraProperties
data class TaskItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val dueDate: String = "2026-12-01",
    val priority: String = GoalPriority.MEDIUM.name,
    val goalId: String? = null,
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun resolvedPriority(): GoalPriority = GoalPriority.safeFrom(priority)

    fun toCreateMap(uid: String): Map<String, Any> =
        mapOf(
            "userId" to uid,
            "title" to title.trim().ifBlank { "Untitled Task" }.take(160),
            "description" to description.trim().take(1000),
            "dueDate" to dueDate.take(10),
            "priority" to resolvedPriority().name,
            "goalId" to goalId?.takeIf { it.isNotBlank() }?.take(128),
            "completed" to completed,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }.mapValues { it.value!! }

    fun toUpdateMap(): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "title" to title.trim().ifBlank { "Untitled Task" }.take(160),
            "description" to description.trim().take(1000),
            "dueDate" to dueDate.take(10),
            "priority" to resolvedPriority().name,
            "completed" to completed,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        goalId?.takeIf { it.isNotBlank() }?.let { map["goalId"] = it.take(128) }
        return map
    }
}

@Keep
@IgnoreExtraProperties
data class YearlyPlan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val year: Int = 2026,
    val focusTheme: String = "",
    val targetGoalsCount: Int = 0,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "year" to year.coerceIn(1970, 2100),
        "focusTheme" to focusTheme.take(160),
        "targetGoalsCount" to targetGoalsCount.coerceIn(0, 1000),
        "notes" to notes.take(2000),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "year" to year.coerceIn(1970, 2100),
        "focusTheme" to focusTheme.take(160),
        "targetGoalsCount" to targetGoalsCount.coerceIn(0, 1000),
        "notes" to notes.take(2000),
        "updatedAt" to FieldValue.serverTimestamp(),
    )
}

@Keep
@IgnoreExtraProperties
data class WeeklyPlan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val weekKey: String = "",
    val reflection: String = "",
    val focusGoalIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "weekKey" to weekKey.take(16),
        "reflection" to reflection.take(2000),
        "focusGoalIds" to focusGoalIds.distinct().take(30),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "weekKey" to weekKey.take(16),
        "reflection" to reflection.take(2000),
        "focusGoalIds" to focusGoalIds.distinct().take(30),
        "updatedAt" to FieldValue.serverTimestamp(),
    )
}

@Keep
@IgnoreExtraProperties
data class ReminderItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val goalId: String? = null,
    val categoryId: String? = null,
    val hour: Int = 9,
    val minute: Int = 0,
    val daysOfWeek: List<Int> = listOf(1, 2, 3, 4, 5, 6, 7),
    val enabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(uid: String): Map<String, Any> =
        mapOf(
            "userId" to uid,
            "title" to title.trim().ifBlank { "Goal Reminder" }.take(120),
            "message" to message.trim().take(240),
            "goalId" to goalId?.takeIf { it.isNotBlank() }?.take(128),
            "categoryId" to categoryId?.takeIf { it.isNotBlank() }?.take(128),
            "hour" to hour.coerceIn(0, 23),
            "minute" to minute.coerceIn(0, 59),
            "daysOfWeek" to daysOfWeek.distinct().filter { it in 1..7 }.take(7),
            "enabled" to enabled,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }.mapValues { it.value!! }

    fun toUpdateMap(): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "title" to title.trim().ifBlank { "Goal Reminder" }.take(120),
            "message" to message.trim().take(240),
            "hour" to hour.coerceIn(0, 23),
            "minute" to minute.coerceIn(0, 59),
            "daysOfWeek" to daysOfWeek.distinct().filter { it in 1..7 }.take(7),
            "enabled" to enabled,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        goalId?.takeIf { it.isNotBlank() }?.let { map["goalId"] = it.take(128) }
        categoryId?.takeIf { it.isNotBlank() }?.let { map["categoryId"] = it.take(128) }
        return map
    }
}
