package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.CalendarMath
import com.example.model.CategoryStatus
import com.example.model.ExportFormat
import com.example.model.ExportScope
import com.example.model.Goal
import com.example.model.GoalKind
import com.example.model.GoalStatus
import com.example.model.ReminderItem
import com.example.model.TaskFilter
import com.example.model.TaskItem
import com.example.model.ThemeMode
import com.example.notifications.ReminderScheduler
import com.example.portability.ImportPreviewTable
import com.example.portability.PortabilityManager
import com.example.portability.ValidatedImportResult
import com.example.ui.components.DeleteGoalDialog
import com.example.ui.components.GoalFlowCard
import com.example.ui.components.iconForName
import com.example.ui.components.parseHexColor
import com.example.ui.theme.DangerRed
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.viewmodel.GoalFlowUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
fun MoreHubScreen(
    state: GoalFlowUiState.Ready,
    onNavigateGoals: () -> Unit,
    onNavigateHabits: () -> Unit,
    onNavigateTasks: () -> Unit,
    onNavigateCalendar: () -> Unit,
    onNavigateNotifications: () -> Unit,
    onNavigateImportExport: () -> Unit,
    onNavigateProfileSettings: () -> Unit,
    onNavigateStudio: () -> Unit = {},
    onNavigateSessionHistory: () -> Unit = {},
    onNavigateNavCustomizer: () -> Unit = {},
    onNavigateGuitar: () -> Unit = {}
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 840.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("Workspace & Tools", style = MaterialTheme.typography.headlineMedium)
            Text(
                text = state.profile?.email?.ifBlank { "Local Demo Workspace" } ?: "",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
        }
        item {
            MoreMenuRow(
                icon = Icons.Filled.Timer,
                title = "Activity Studio",
                subtitle = "${state.activityCategories.count { it.resolvedStatus() == CategoryStatus.ACTIVE }} active categories • Universal focus timers",
                onClick = onNavigateStudio
            )
        }
        item {
            MoreMenuRow(
                icon = Icons.Filled.History,
                title = "Session History",
                subtitle = "Paginated timer & manual focus session log",
                onClick = onNavigateSessionHistory
            )
        }
        item {
            MoreMenuRow(
                icon = Icons.Filled.Tune,
                title = "Customize Navigation",
                subtitle = "Rename, reorder, icons & category shortcuts",
                onClick = onNavigateNavCustomizer
            )
        }
        item {
            MoreMenuRow(
                icon = Icons.Filled.MusicNote,
                title = "Guitar Practice Stopwatch (#13)",
                subtitle = "${state.guitarAnalytics.todayMinutes.toInt()}m today • Goal #13 quick timer & tags",
                onClick = onNavigateGuitar
            )
        }
        item {
            MoreMenuRow(
                icon = Icons.Filled.Flag,
                title = "Goal Management",
                subtitle = "${state.goals.count { it.resolvedKind() == GoalKind.GOAL }} long-term goals • Unlimited",
                onClick = onNavigateGoals
            )
        }
        item {
            MoreMenuRow(
                icon = Icons.Filled.Refresh,
                title = "Habit Management",
                subtitle = "${state.goals.count { it.resolvedKind() == GoalKind.HABIT }} recurring habits • Reorder & archive",
                onClick = onNavigateHabits
            )
        }
        item {
            MoreMenuRow(
                icon = Icons.Filled.TaskAlt,
                title = "Task Manager",
                subtitle = "${state.tasks.count { !it.completed }} open tasks",
                onClick = onNavigateTasks
            )
        }
        item {
            MoreMenuRow(
                icon = Icons.Filled.CalendarMonth,
                title = "Calendar & History",
                subtitle = "Full month & year archive",
                onClick = onNavigateCalendar
            )
        }
        item {
            MoreMenuRow(
                icon = Icons.Filled.Notifications,
                title = "Notifications & Reminders",
                subtitle = "${state.reminders.count { it.enabled }} active reminders",
                onClick = onNavigateNotifications
            )
        }
        item {
            MoreMenuRow(
                icon = Icons.Filled.FileOpen,
                title = "Import & Export",
                subtitle = "Excel (.xlsx), CSV, PDF report & JSON backup",
                onClick = onNavigateImportExport
            )
        }
        item {
            MoreMenuRow(
                icon = Icons.Filled.Settings,
                title = "Profile & Settings",
                subtitle = "Theme, low data mode, rest days & account",
                onClick = onNavigateProfileSettings
            )
        }
    }
}

@Composable
private fun MoreMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    GoalFlowCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Open")
        }
    }
}

@Composable
fun GoalManagementScreen(
    state: GoalFlowUiState.Ready,
    kindFilter: GoalKind?,
    onAddGoal: () -> Unit,
    onEditGoal: (Goal) -> Unit,
    onReorderGoal: (List<Goal>, Int, Int) -> Unit,
    onArchiveOrRestore: (Goal) -> Unit,
    onDeleteGoal: (String, Boolean) -> Unit
) {
    var statusFilter by remember { mutableStateOf(GoalStatus.ACTIVE) }
    var deleteCandidate by remember { mutableStateOf<Goal?>(null) }

    val filtered = remember(state.goals, kindFilter, statusFilter) {
        state.goals.filter { goal ->
            (kindFilter == null || goal.resolvedKind() == kindFilter) &&
                goal.resolvedStatus() == statusFilter
        }.sortedBy { it.sortOrder }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 840.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when (kindFilter) {
                        GoalKind.GOAL -> "Goals (${filtered.size})"
                        GoalKind.HABIT -> "Habits (${filtered.size})"
                        null -> "All Goals & Habits (${state.goals.size})"
                    },
                    style = MaterialTheme.typography.headlineMedium
                )
                Button(onClick = onAddGoal, modifier = Modifier.testTag("add_goal_button")) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Add")
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GoalStatus.entries.forEach { st ->
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = st },
                        label = { Text(st.displayName) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                GoalFlowCard {
                    Text(
                        "No ${statusFilter.displayName.lowercase()} items here. Tap Add to create unlimited custom goals.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            itemsIndexed(filtered, key = { _, g -> g.id }) { index, goal ->
                val accent = parseHexColor(goal.colorHex)
                GoalFlowCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(iconForName(goal.iconName), contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(goal.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${goal.category} • ${goal.resolvedTrackingType().displayName} (${goal.dailyTarget.toInt()} ${goal.unit})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(
                            onClick = { onReorderGoal(filtered, index, -1) },
                            enabled = index > 0
                        ) {
                            Icon(Icons.Filled.ArrowUpward, contentDescription = "Move up")
                        }
                        IconButton(
                            onClick = { onReorderGoal(filtered, index, 1) },
                            enabled = index < filtered.lastIndex
                        ) {
                            Icon(Icons.Filled.ArrowDownward, contentDescription = "Move down")
                        }
                        IconButton(onClick = { onEditGoal(goal) }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit")
                        }
                        IconButton(onClick = { onArchiveOrRestore(goal) }) {
                            Icon(
                                if (goal.resolvedStatus() == GoalStatus.ARCHIVED) Icons.Filled.Restore else Icons.Filled.Archive,
                                contentDescription = if (goal.resolvedStatus() == GoalStatus.ARCHIVED) "Restore" else "Archive"
                            )
                        }
                        IconButton(onClick = { deleteCandidate = goal }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = DangerRed)
                        }
                    }
                }
            }
        }
    }

    deleteCandidate?.let { candidate ->
        DeleteGoalDialog(
            goal = candidate,
            onDismiss = { deleteCandidate = null },
            onArchiveInstead = {
                onArchiveOrRestore(candidate)
                deleteCandidate = null
            },
            onDeleteConfirm = { retainHistory ->
                onDeleteGoal(candidate.id, retainHistory)
                deleteCandidate = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskManagerScreen(
    state: GoalFlowUiState.Ready,
    onAddTask: () -> Unit,
    onEditTask: (TaskItem) -> Unit,
    onToggleTask: (TaskItem) -> Unit,
    onDeleteTask: (String) -> Unit
) {
    var filter by remember { mutableStateOf(TaskFilter.TODAY) }
    val filtered = remember(state.tasks, filter, state.todayDate) {
        when (filter) {
            TaskFilter.TODAY -> state.tasks.filter { it.dueDate == state.todayDate }
            TaskFilter.UPCOMING -> state.tasks.filter { !it.completed && it.dueDate > state.todayDate }
            TaskFilter.COMPLETED -> state.tasks.filter { it.completed }
            TaskFilter.OVERDUE -> state.tasks.filter { !it.completed && it.dueDate < state.todayDate }
            TaskFilter.ALL -> state.tasks
        }
    }
    val goalNameMap = remember(state.goals) { state.goals.associate { it.id to it.title } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 840.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Task Manager", style = MaterialTheme.typography.headlineMedium)
                Button(onClick = onAddTask, modifier = Modifier.testTag("add_task_button")) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("New Task")
                }
            }
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TaskFilter.entries.forEach { f ->
                    FilterChip(
                        selected = filter == f,
                        onClick = { filter = f },
                        label = { Text(f.label) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                GoalFlowCard {
                    Text(
                        "No ${filter.label.lowercase()} tasks.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { task ->
                val linkedName = task.goalId?.let { goalNameMap[it] }
                GoalFlowCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { onToggleTask(task) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                if (task.completed) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                contentDescription = "Toggle task",
                                tint = if (task.completed) SuccessGreen else MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.titleMedium,
                                textDecoration = if (task.completed) TextDecoration.LineThrough else null
                            )
                            val meta = listOfNotNull(
                                task.resolvedPriority().displayName,
                                "Due ${CalendarMath.prettyDate(task.dueDate)}",
                                linkedName?.let { "Goal: $it" }
                            ).joinToString(" • ")
                            Text(meta, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (task.description.isNotBlank()) {
                                Text(task.description, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        IconButton(onClick = { onEditTask(task) }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit task")
                        }
                        IconButton(onClick = { onDeleteTask(task.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete task", tint = DangerRed)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationsScreen(
    state: GoalFlowUiState.Ready,
    onSaveReminder: (ReminderItem) -> Unit,
    onToggleReminder: (ReminderItem) -> Unit,
    onDeleteReminder: (String) -> Unit
) {
    val context = LocalContext.current
    var hasPermission by remember { mutableStateOf(ReminderScheduler.hasNotificationPermission(context)) }
    var showAddDialog by remember { mutableStateOf(false) }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (granted) {
            ReminderScheduler.syncReminders(context, state.reminders)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 840.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Reminders", style = MaterialTheme.typography.headlineMedium)
                Button(onClick = { showAddDialog = true }) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Add")
                }
            }
        }

        item {
            GoalFlowCard {
                Text(
                    text = if (hasPermission) "Notification Permission Active" else "Notification Permission Required",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (hasPermission) SuccessGreen else WarningAmber
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (hasPermission) "Local Android reminders are permitted and scheduled automatically when toggled on."
                    else "Android requires notification permission before scheduled habit reminders can appear.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    Spacer(Modifier.height(10.dp))
                    FilledTonalButton(onClick = { permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                        Text("Grant Notification Permission")
                    }
                }
            }
        }

        items(state.reminders, key = { it.id }) { rem ->
            GoalFlowCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(rem.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            String.format(Locale.US, "%02d:%02d • %s", rem.hour, rem.minute, rem.message),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = rem.enabled,
                        onCheckedChange = {
                            if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            onToggleReminder(rem)
                        }
                    )
                    IconButton(onClick = { onDeleteReminder(rem.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete reminder", tint = DangerRed)
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("Daily Review Reminder") }
        var message by remember { mutableStateOf("Log your daily habits before bed!") }
        var hourText by remember { mutableStateOf("20") }
        var minText by remember { mutableStateOf("30") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("New Reminder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text("Message") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = hourText, onValueChange = { hourText = it }, label = { Text("Hour (0-23)") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = minText, onValueChange = { minText = it }, label = { Text("Min (0-59)") }, modifier = Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val h = (hourText.toIntOrNull() ?: 20).coerceIn(0, 23)
                    val m = (minText.toIntOrNull() ?: 0).coerceIn(0, 59)
                    onSaveReminder(
                        ReminderItem(
                            userId = state.userId,
                            title = title.ifBlank { "Goal Reminder" },
                            message = message,
                            hour = h,
                            minute = m,
                            enabled = true
                        )
                    )
                    showAddDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ProfileSettingsScreen(
    state: GoalFlowUiState.Ready,
    onUpdateProfile: (String, String?) -> Unit,
    onUpdateSettings: (com.example.model.UserSettings) -> Unit,
    onResetDemo: () -> Unit,
    onSignOut: () -> Unit,
    onOpenNavCustomizer: () -> Unit = {},
    onRebuildSummaries: () -> Unit = {}
) {
    var displayName by remember(state.profile?.displayName) {
        mutableStateOf(state.profile?.displayName ?: "GoalFlow Member")
    }
    var photoUri by remember(state.profile?.photoLocalUri) {
        mutableStateOf(state.profile?.photoLocalUri)
    }
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            photoUri = uri.toString()
            onUpdateProfile(displayName, photoUri)
        }
    }

    val timezones = remember {
        listOf(
            "America/Los_Angeles", "America/New_York", "America/Chicago",
            "Europe/London", "Europe/Berlin", "Asia/Kolkata", "Asia/Dhaka", "Asia/Tokyo", "UTC"
        )
    }
    var tzExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 840.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Profile & Settings", style = MaterialTheme.typography.headlineMedium)
        }

        item {
            GoalFlowCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .clickable {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (!photoUri.isNullOrBlank()) {
                            AsyncImage(
                                model = photoUri,
                                contentDescription = "Profile photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(Icons.Filled.Person, contentDescription = "Select avatar", modifier = Modifier.size(32.dp), tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(state.profile?.email.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }) {
                            Text("Change Photo (Android Photo Picker)")
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { onUpdateProfile(displayName, photoUri) },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Save Profile")
                }
            }
        }

        item {
            GoalFlowCard {
                Text("Appearance", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = state.settings.resolvedThemeMode() == mode,
                            onClick = { onUpdateSettings(state.settings.copy(themeMode = mode.name)) },
                            label = { Text(mode.displayName) }
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                ExposedDropdownMenuBox(expanded = tzExpanded, onExpandedChange = { tzExpanded = it }) {
                    OutlinedTextField(
                        value = state.settings.timezoneId,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Timezone") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = tzExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = tzExpanded, onDismissRequest = { tzExpanded = false }) {
                        timezones.forEach { tz ->
                            DropdownMenuItem(
                                text = { Text(tz) },
                                onClick = {
                                    onUpdateSettings(state.settings.copy(timezoneId = tz))
                                    tzExpanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text("Rest Days (Protected from Streak Loss)", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..7).forEach { dow ->
                        val active = dow in state.settings.restDays
                        FilterChip(
                            selected = active,
                            onClick = {
                                val next = if (active) state.settings.restDays - dow else state.settings.restDays + dow
                                onUpdateSettings(state.settings.copy(restDays = next.sorted()))
                            },
                            label = { Text(CalendarMath.shortDayName(dow)) }
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Show Weekly & Monthly Cards on Dashboard")
                    Switch(
                        checked = state.settings.showWeeklySummary,
                        onCheckedChange = { onUpdateSettings(state.settings.copy(showWeeklySummary = it)) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Show Recent Activity Feed on Dashboard")
                    Switch(
                        checked = state.settings.showRecentActivity,
                        onCheckedChange = { onUpdateSettings(state.settings.copy(showRecentActivity = it)) }
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Low Data Mode")
                        Text(
                            "Scopes cloud listeners to recent 35 days and 20 sessions to save mobile data & RAM.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = state.settings.lowDataMode,
                        onCheckedChange = { onUpdateSettings(state.settings.copy(lowDataMode = it)) },
                        modifier = Modifier.testTag("low_data_mode_switch")
                    )
                }
            }
        }

        item {
            GoalFlowCard {
                Text("Navigation & Data Maintenance", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onOpenNavCustomizer,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Filled.Tune, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Customize Bottom Navigation")
                }
                Spacer(Modifier.height(8.dp))
                FilledTonalButton(
                    onClick = onRebuildSummaries,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Rebuild Deterministic Summaries")
                }
            }
        }

        item {
            GoalFlowCard {
                if (state.isDemo) {
                    OutlinedButton(
                        onClick = onResetDemo,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("reset_demo_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Reset Demo Data")
                    }
                    Spacer(Modifier.height(10.dp))
                }
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (state.isDemo) "Exit Demo Mode" else "Sign Out")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ImportExportScreen(
    state: GoalFlowUiState.Ready,
    onImportCommitted: (List<Goal>, List<com.example.model.DailyRecord>, Set<String>) -> Unit,
    onFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    val ioScope = rememberCoroutineScope()
    var previewTable by remember { mutableStateOf<ImportPreviewTable?>(null) }
    var dateCol by remember { mutableIntStateOf(0) }
    var goalCol by remember { mutableIntStateOf(1) }
    var actualCol by remember { mutableIntStateOf(2) }
    var validationResult by remember { mutableStateOf<ValidatedImportResult?>(null) }
    var importedFileLabel by remember { mutableStateOf<String?>(null) }

    var exportFormat by remember { mutableStateOf(ExportFormat.XLSX) }
    var exportScope by remember { mutableStateOf(ExportScope.FULL_ACCOUNT) }
    var selectedGoalId by remember { mutableStateOf(state.goals.firstOrNull()?.id) }
    val parsedToday = CalendarMath.parseYearMonthDay(state.todayDate)
    var exportYear by remember { mutableIntStateOf(parsedToday?.first ?: 2026) }
    var exportMonth by remember { mutableIntStateOf(parsedToday?.second ?: 12) }

    val importPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            ioScope.launch {
                val mime = context.contentResolver.getType(uri).orEmpty()
                val seg = uri.lastPathSegment ?: "import"
                val isJson = seg.endsWith(".json", ignoreCase = true) || mime.contains("json", ignoreCase = true)
                if (isJson) {
                    val jsonRes = withContext(Dispatchers.IO) {
                        PortabilityManager.parseJsonBackup(
                            context = context,
                            uri = uri,
                            userId = state.userId,
                            existingGoals = state.goals,
                            existingRecordIds = state.recordsByKey.keys
                        )
                    }
                    jsonRes.onSuccess { v ->
                        previewTable = null
                        importedFileLabel = seg
                        validationResult = v
                    }.onFailure { err ->
                        onFeedback(err.localizedMessage ?: "Failed to read JSON backup")
                    }
                } else {
                    val res = withContext(Dispatchers.IO) {
                        PortabilityManager.parseFileForPreview(context, uri, seg)
                    }
                    res.onSuccess { table ->
                        previewTable = table
                        importedFileLabel = null
                        dateCol = table.suggestedDateCol
                        goalCol = table.suggestedGoalCol
                        actualCol = table.suggestedActualCol
                        validationResult = null
                    }.onFailure { err ->
                        onFeedback(err.localizedMessage ?: "Failed to read file")
                    }
                }
            }
        }
    }

    val exportSaver = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(exportFormat.mimeType)
    ) { uri ->
        if (uri != null) {
            ioScope.launch {
                val res = withContext(Dispatchers.IO) {
                    PortabilityManager.exportToUri(
                        context = context,
                        uri = uri,
                        format = exportFormat,
                        scope = exportScope,
                        startDate = CalendarMath.addDays(state.todayDate, -30),
                        endDate = state.todayDate,
                        selectedYear = exportYear,
                        selectedMonth = exportMonth,
                        selectedGoalId = selectedGoalId,
                        goals = state.goals,
                        records = state.records,
                        tasks = state.tasks,
                        categories = state.activityCategories,
                        sessions = state.recentSessions
                    )
                }
                res.onSuccess { count ->
                    onFeedback("Exported $count records to ${exportFormat.extension.uppercase(Locale.US)}")
                }.onFailure { err ->
                    onFeedback(err.localizedMessage ?: "Export failed")
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 840.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Import & Export", style = MaterialTheme.typography.headlineMedium)
        }

        // Import Card
        item {
            GoalFlowCard {
                Text("Import Workbook or JSON (.xlsx / .csv / .json)", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Select an Excel (.xlsx), CSV spreadsheet, or GoalFlow JSON backup to validate dates & values and safely merge without overwriting existing records.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Button(onClick = {
                    importPicker.launch(
                        arrayOf(
                            "text/csv",
                            "text/comma-separated-values",
                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                            "application/json"
                        )
                    )
                }) {
                    Icon(Icons.Filled.FileOpen, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Choose File")
                }

                val table = previewTable
                if (table != null) {
                    Spacer(Modifier.height(12.dp))
                    Text("Preview: ${table.rows.size} rows found", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text("Map Columns:", style = MaterialTheme.typography.labelLarge)
                    ColumnMapperRow("Date Column", table.headers, dateCol) { dateCol = it; validationResult = null }
                    ColumnMapperRow("Goal Column", table.headers, goalCol) { goalCol = it; validationResult = null }
                    ColumnMapperRow("Actual Value Column", table.headers, actualCol) { actualCol = it; validationResult = null }

                    Spacer(Modifier.height(8.dp))
                    table.rows.take(3).forEach { r ->
                        Text(
                            text = r.joinToString(" | "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            validationResult = PortabilityManager.validateMappedImport(
                                preview = table,
                                dateCol = dateCol,
                                goalCol = goalCol,
                                actualCol = actualCol,
                                targetCol = table.suggestedTargetCol,
                                notesCol = table.suggestedNotesCol,
                                userId = state.userId,
                                existingGoals = state.goals,
                                existingRecordIds = state.recordsByKey.keys
                            )
                        }) {
                            Text("Validate")
                        }
                        val v = validationResult
                        if (v != null && (v.newGoalsToCreate.isNotEmpty() || v.recordsToInsert.isNotEmpty())) {
                            Button(onClick = {
                                onImportCommitted(v.newGoalsToCreate, v.recordsToInsert, state.recordsByKey.keys)
                                previewTable = null
                                validationResult = null
                                importedFileLabel = null
                            }) {
                                Text("Import ${v.recordsToInsert.size} Records")
                            }
                        }
                    }

                    validationResult?.let { v ->
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Ready: ${v.recordsToInsert.size} new records, ${v.newGoalsToCreate.size} new goals • Skipped duplicates: ${v.skippedDuplicates} • Invalid: ${v.invalidRows}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SuccessGreen
                        )
                    }
                } else {
                    val v = validationResult
                    if (v != null) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "JSON Backup Ready (${importedFileLabel ?: "backup.json"})",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Ready: ${v.recordsToInsert.size} new records, ${v.newGoalsToCreate.size} new goals • Skipped duplicates: ${v.skippedDuplicates} • Invalid: ${v.invalidRows}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SuccessGreen
                        )
                        if (v.newGoalsToCreate.isNotEmpty() || v.recordsToInsert.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Button(onClick = {
                                onImportCommitted(v.newGoalsToCreate, v.recordsToInsert, state.recordsByKey.keys)
                                validationResult = null
                                importedFileLabel = null
                            }) {
                                Text("Import ${v.recordsToInsert.size} Records & ${v.newGoalsToCreate.size} Goals")
                            }
                        }
                    }
                }
            }
        }

        // Export Card
        item {
            GoalFlowCard {
                Text("Export Data & Reports", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Text("Format", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExportFormat.entries.forEach { fmt ->
                        FilterChip(
                            selected = exportFormat == fmt,
                            onClick = { exportFormat = fmt },
                            label = { Text(fmt.extension.uppercase(Locale.US)) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Scope", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExportScope.entries.forEach { sc ->
                        FilterChip(
                            selected = exportScope == sc,
                            onClick = { exportScope = sc },
                            label = { Text(sc.label) }
                        )
                    }
                }
                if (exportScope == ExportScope.SINGLE_GOAL && state.goals.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.goals.take(8).forEach { g ->
                            FilterChip(
                                selected = selectedGoalId == g.id,
                                onClick = { selectedGoalId = g.id },
                                label = { Text(g.title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        exportSaver.launch("GoalFlow_Export_${state.todayDate}.${exportFormat.extension}")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Export ${exportFormat.label}")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ColumnMapperRow(
    label: String,
    headers: List<String>,
    selectedIdx: Int,
    onSelect: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = Modifier.padding(vertical = 4.dp)
    ) {
        OutlinedTextField(
            value = headers.getOrElse(selectedIdx) { "Column 1" },
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            headers.forEachIndexed { idx, h ->
                DropdownMenuItem(
                    text = { Text(h) },
                    onClick = { onSelect(idx); expanded = false }
                )
            }
        }
    }
}
