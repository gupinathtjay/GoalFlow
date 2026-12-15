package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.CalendarMath
import com.example.model.DailyRecord
import com.example.model.Goal
import com.example.model.GoalKind
import com.example.model.GoalPriority
import com.example.model.GoalStatus
import com.example.model.TaskItem
import com.example.model.TrackingType
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber

fun parseHexColor(hex: String, fallback: Color = ElectricBlue): Color {
    return try {
        val clean = hex.removePrefix("#")
        val value = clean.toLong(16)
        when (clean.length) {
            6 -> Color((0xFF000000L or value).toInt())
            8 -> Color(value.toInt())
            else -> fallback
        }
    } catch (_: Exception) {
        fallback
    }
}

fun iconForName(name: String): ImageVector = when (name) {
    "fitness" -> Icons.Filled.FitnessCenter
    "school" -> Icons.Filled.School
    "menu_book" -> Icons.AutoMirrored.Filled.MenuBook
    "record_voice_over" -> Icons.Filled.RecordVoiceOver
    "code" -> Icons.Filled.Code
    "language" -> Icons.Filled.Language
    "wb_sunny" -> Icons.Filled.WbSunny
    "self_improvement" -> Icons.Filled.SelfImprovement
    "do_not_disturb_on" -> Icons.Filled.DoNotDisturbOn
    "rocket_launch" -> Icons.Filled.RocketLaunch
    "savings" -> Icons.Filled.Savings
    "volunteer_activism" -> Icons.Filled.VolunteerActivism
    "music_note" -> Icons.Filled.MusicNote
    "edit_note" -> Icons.Filled.EditNote
    "timer" -> Icons.Filled.Timer
    "dashboard" -> Icons.Filled.Dashboard
    "calendar" -> Icons.Filled.CalendarMonth
    "analytics" -> Icons.Filled.Analytics
    "menu" -> Icons.Filled.Menu
    "star" -> Icons.Filled.Star
    "history" -> Icons.Filled.History
    "tune" -> Icons.Filled.Tune
    "sparkles" -> Icons.Filled.AutoAwesome
    else -> Icons.Filled.Flag
}

val GOAL_COLOR_SWATCHES = listOf(
    "#2563EB", "#16A34A", "#D97706", "#7C3AED",
    "#0891B2", "#EA580C", "#EC4899", "#0D9488", "#EF4444"
)

val GOAL_ICON_OPTIONS = listOf(
    "flag", "timer", "school", "menu_book", "edit_note",
    "code", "language", "music_note", "fitness",
    "self_improvement", "rocket_launch", "savings",
    "record_voice_over", "wb_sunny", "volunteer_activism", "star"
)

@Composable
fun GoalFlowCard(
    modifier: Modifier = Modifier,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
fun CircularCompletionRing(
    progress: Float,
    size: Dp = 84.dp,
    strokeWidth: Dp = 9.dp,
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    progressColor: Color = MaterialTheme.colorScheme.primary,
    centerContent: @Composable () -> Unit
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 450),
        label = "ringProgress"
    )
    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = progressColor,
                startAngle = -90f,
                sweepAngle = 360f * animated,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        centerContent()
    }
}

@Composable
fun StatMetricTile(
    label: String,
    value: String,
    subtitle: String,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    GoalFlowCard(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = accentColor
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GoalTrackingRow(
    goal: Goal,
    record: DailyRecord?,
    isFutureDate: Boolean,
    onUpdateProgress: (actualValue: Double, notes: String, checklistIndices: List<Int>) -> Unit,
    modifier: Modifier = Modifier
) {
    val trackingType = goal.resolvedTrackingType()
    val target = goal.dailyTarget.coerceAtLeast(1.0)
    val actual = record?.actualValue ?: 0.0
    val completed = record?.completed ?: false
    val accent = parseHexColor(goal.colorHex)
    val progressFraction = if (target > 0.0) (actual / target).toFloat().coerceIn(0f, 1f) else if (completed) 1f else 0f

    var showCustomInputDialog by remember(goal.id, record?.date) { mutableStateOf(false) }

    val statusLabel = when {
        completed -> "Completed"
        actual > 0.0 -> "In Progress"
        isFutureDate -> "Scheduled"
        else -> "Not Started"
    }
    val statusColor = when {
        completed -> SuccessGreen
        actual > 0.0 -> WarningAmber
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    GoalFlowCard(modifier = modifier.testTag("goal_track_card_${goal.id}")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = iconForName(goal.iconName),
                    contentDescription = goal.category,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = goal.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val targetText = when (trackingType) {
                    TrackingType.BOOLEAN -> "Daily check-in"
                    TrackingType.PERCENTAGE -> "${actual.toInt()}% / ${target.toInt()}%"
                    else -> "${actual.toInt()} / ${target.toInt()} ${goal.unit}"
                }
                Text(
                    text = "${goal.category} • $targetText",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = statusColor.copy(alpha = 0.14f)
            ) {
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { progressFraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = if (completed) SuccessGreen else accent,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
        Spacer(Modifier.height(10.dp))

        when (trackingType) {
            TrackingType.BOOLEAN -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = {
                            val next = if (completed) 0.0 else target
                            onUpdateProgress(next, record?.notes.orEmpty(), emptyList())
                        },
                        enabled = !isFutureDate,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("toggle_goal_${goal.id}"),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = if (completed) SuccessGreen.copy(alpha = 0.16f) else MaterialTheme.colorScheme.primaryContainer
                        )
                    ) {
                        Icon(
                            imageVector = if (completed) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                            contentDescription = if (completed) "Completed" else "Mark complete",
                            tint = if (completed) SuccessGreen else MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(if (completed) "Completed" else "Mark Complete")
                    }
                    IconButton(
                        onClick = { showCustomInputDialog = true },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Filled.EditNote, contentDescription = "Add daily note")
                    }
                }
            }

            TrackingType.DURATION, TrackingType.QUANTITY, TrackingType.NUMERIC -> {
                val step = if (trackingType == TrackingType.DURATION) 10.0 else 1.0
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                onUpdateProgress((actual - step).coerceAtLeast(0.0), record?.notes.orEmpty(), emptyList())
                            },
                            enabled = !isFutureDate && actual > 0.0,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Filled.Remove, contentDescription = "Decrease")
                        }
                        Text(
                            text = "${actual.toInt()} ${goal.unit}",
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                        IconButton(
                            onClick = {
                                onUpdateProgress(actual + step, record?.notes.orEmpty(), emptyList())
                            },
                            enabled = !isFutureDate,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Increase")
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!completed && !isFutureDate) {
                            TextButton(
                                onClick = { onUpdateProgress(target, record?.notes.orEmpty(), emptyList()) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("Hit Target")
                            }
                        }
                        IconButton(
                            onClick = { showCustomInputDialog = true },
                            enabled = !isFutureDate,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Filled.EditNote, contentDescription = "Edit value and note")
                        }
                    }
                }
            }

            TrackingType.PERCENTAGE -> {
                var sliderVal by remember(actual) { mutableDoubleStateOf(actual.coerceIn(0.0, 100.0)) }
                Column {
                    Slider(
                        value = sliderVal.toFloat(),
                        onValueChange = { sliderVal = it.toDouble() },
                        onValueChangeFinished = {
                            onUpdateProgress(sliderVal.toInt().toDouble(), record?.notes.orEmpty(), emptyList())
                        },
                        valueRange = 0f..100f,
                        enabled = !isFutureDate
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${sliderVal.toInt()}% complete", style = MaterialTheme.typography.labelMedium)
                        IconButton(onClick = { showCustomInputDialog = true }, enabled = !isFutureDate) {
                            Icon(Icons.Filled.EditNote, contentDescription = "Edit note")
                        }
                    }
                }
            }

            TrackingType.CHECKLIST -> {
                val items = goal.checklistItems.ifEmpty { listOf("Step 1", "Step 2", "Step 3") }
                val checked = record?.checklistDoneIndices?.toSet() ?: emptySet()
                Column {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items.forEachIndexed { idx, label ->
                            val isChecked = idx in checked
                            FilterChip(
                                selected = isChecked,
                                onClick = {
                                    if (!isFutureDate) {
                                        val nextSet = if (isChecked) checked - idx else checked + idx
                                        val pctVal = (nextSet.size.toDouble() / items.size) * target
                                        onUpdateProgress(pctVal, record?.notes.orEmpty(), nextSet.sorted())
                                    }
                                },
                                label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                leadingIcon = if (isChecked) {
                                    { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null
                            )
                        }
                    }
                }
            }
        }

        if (!record?.notes.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Note: ${record.notes}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    if (showCustomInputDialog) {
        var valueInput by remember { mutableStateOf(if (actual > 0) actual.toInt().toString() else "") }
        var noteInput by remember { mutableStateOf(record?.notes.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showCustomInputDialog = false },
            title = { Text("Update ${goal.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (trackingType != TrackingType.BOOLEAN) {
                        OutlinedTextField(
                            value = valueInput,
                            onValueChange = { valueInput = it },
                            label = { Text("Actual (${goal.unit.ifBlank { "value" }})") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { noteInput = it },
                        label = { Text("Optional Note") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val parsed = if (trackingType == TrackingType.BOOLEAN) {
                        actual
                    } else {
                        valueInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: actual
                    }
                    onUpdateProgress(parsed, noteInput, record?.checklistDoneIndices ?: emptyList())
                    showCustomInputDialog = false
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomInputDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GoalEditorDialog(
    initialGoal: Goal?,
    defaultSortOrder: Int,
    todayDate: String,
    onDismiss: () -> Unit,
    onSave: (Goal) -> Unit
) {
    var title by remember { mutableStateOf(initialGoal?.title.orEmpty()) }
    var description by remember { mutableStateOf(initialGoal?.description.orEmpty()) }
    var category by remember { mutableStateOf(initialGoal?.category ?: "Personal") }
    var kind by remember { mutableStateOf(initialGoal?.resolvedKind() ?: GoalKind.HABIT) }
    var trackingType by remember { mutableStateOf(initialGoal?.resolvedTrackingType() ?: TrackingType.DURATION) }
    var dailyTargetText by remember { mutableStateOf((initialGoal?.dailyTarget ?: 30.0).toInt().toString()) }
    var weeklyTargetText by remember { mutableStateOf(initialGoal?.weeklyTarget?.toInt()?.toString().orEmpty()) }
    var monthlyTargetText by remember { mutableStateOf(initialGoal?.monthlyTarget?.toInt()?.toString().orEmpty()) }
    var unit by remember { mutableStateOf(initialGoal?.unit ?: trackingType.defaultUnit) }
    var priority by remember { mutableStateOf(initialGoal?.resolvedPriority() ?: GoalPriority.MEDIUM) }
    var colorHex by remember { mutableStateOf(initialGoal?.colorHex ?: "#2563EB") }
    var iconName by remember { mutableStateOf(initialGoal?.iconName ?: "flag") }
    var scheduledDays by remember { mutableStateOf(initialGoal?.scheduledDays?.toSet() ?: setOf(1, 2, 3, 4, 5, 6, 7)) }
    var checklistText by remember { mutableStateOf(initialGoal?.checklistItems?.joinToString(", ").orEmpty()) }
    var trackingDropdownExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialGoal == null) "Create Goal / Habit" else "Edit Goal") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("goal_title_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Type", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GoalKind.entries.forEach { k ->
                        FilterChip(
                            selected = kind == k,
                            onClick = { kind = k },
                            label = { Text(if (k == GoalKind.GOAL) "Goal" else "Habit") }
                        )
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = trackingDropdownExpanded,
                    onExpandedChange = { trackingDropdownExpanded = it }
                ) {
                    OutlinedTextField(
                        value = trackingType.displayName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Tracking Type") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = trackingDropdownExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = trackingDropdownExpanded,
                        onDismissRequest = { trackingDropdownExpanded = false }
                    ) {
                        TrackingType.entries.forEach { tt ->
                            DropdownMenuItem(
                                text = { Text("${tt.displayName} (${tt.defaultUnit})") },
                                onClick = {
                                    trackingType = tt
                                    unit = tt.defaultUnit
                                    if (tt == TrackingType.BOOLEAN) dailyTargetText = "1"
                                    if (tt == TrackingType.PERCENTAGE) dailyTargetText = "100"
                                    trackingDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dailyTargetText,
                        onValueChange = { dailyTargetText = it },
                        label = { Text("Daily Target") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text("Unit") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = weeklyTargetText,
                        onValueChange = { weeklyTargetText = it },
                        label = { Text("Weekly (opt)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = monthlyTargetText,
                        onValueChange = { monthlyTargetText = it },
                        label = { Text("Monthly (opt)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (trackingType == TrackingType.CHECKLIST) {
                    OutlinedTextField(
                        value = checklistText,
                        onValueChange = { checklistText = it },
                        label = { Text("Checklist items (comma separated)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Text("Priority", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GoalPriority.entries.forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(p.displayName) }
                        )
                    }
                }

                Text("Schedule Days", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..7).forEach { dow ->
                        val active = dow in scheduledDays
                        FilterChip(
                            selected = active,
                            onClick = {
                                scheduledDays = if (active && scheduledDays.size > 1) scheduledDays - dow else scheduledDays + dow
                            },
                            label = { Text(CalendarMath.shortDayName(dow)) }
                        )
                    }
                }

                Text("Accent Color", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GOAL_COLOR_SWATCHES.forEach { hex ->
                        val c = parseHexColor(hex)
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(c)
                                .clickable { colorHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (colorHex == hex) {
                                Icon(Icons.Filled.Check, contentDescription = "Selected color", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                Text("Icon", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GOAL_ICON_OPTIONS.forEach { ic ->
                        FilterChip(
                            selected = iconName == ic,
                            onClick = { iconName = ic },
                            label = {
                                Icon(iconForName(ic), contentDescription = ic, modifier = Modifier.size(18.dp))
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val dailyVal = dailyTargetText.toDoubleOrNull()?.coerceAtLeast(1.0) ?: 1.0
                    val weeklyVal = weeklyTargetText.toDoubleOrNull()
                    val monthlyVal = monthlyTargetText.toDoubleOrNull()
                    val checklist = checklistText.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    val updated = Goal(
                        id = initialGoal?.id.orEmpty(),
                        userId = initialGoal?.userId.orEmpty(),
                        title = title.trim().ifBlank { "New Goal" },
                        description = description.trim(),
                        category = category.trim().ifBlank { "Personal" },
                        iconName = iconName,
                        colorHex = colorHex,
                        kind = kind.name,
                        trackingType = trackingType.name,
                        dailyTarget = dailyVal,
                        weeklyTarget = weeklyVal,
                        monthlyTarget = monthlyVal,
                        unit = unit.trim(),
                        priority = priority.name,
                        status = initialGoal?.status ?: GoalStatus.ACTIVE.name,
                        scheduledDays = scheduledDays.sorted(),
                        checklistItems = checklist,
                        sortOrder = initialGoal?.sortOrder ?: defaultSortOrder,
                        startDate = initialGoal?.startDate ?: todayDate,
                        targetDate = initialGoal?.targetDate,
                        starterKey = initialGoal?.starterKey
                    )
                    onSave(updated)
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("save_goal_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditorDialog(
    initialTask: TaskItem?,
    goals: List<Goal>,
    todayDate: String,
    onDismiss: () -> Unit,
    onSave: (TaskItem) -> Unit
) {
    var title by remember { mutableStateOf(initialTask?.title.orEmpty()) }
    var description by remember { mutableStateOf(initialTask?.description.orEmpty()) }
    var dueDate by remember { mutableStateOf(initialTask?.dueDate ?: todayDate) }
    var priority by remember { mutableStateOf(initialTask?.resolvedPriority() ?: GoalPriority.MEDIUM) }
    var linkedGoalId by remember { mutableStateOf(initialTask?.goalId) }
    var goalMenuOpen by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialTask == null) "New Task" else "Edit Task") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task Title") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_title_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dueDate,
                    onValueChange = { dueDate = it },
                    label = { Text("Due Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = dueDate == todayDate, onClick = { dueDate = todayDate }, label = { Text("Today") })
                    val tomorrow = CalendarMath.addDays(todayDate, 1)
                    FilterChip(selected = dueDate == tomorrow, onClick = { dueDate = tomorrow }, label = { Text("Tomorrow") })
                }

                Text("Priority", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GoalPriority.entries.forEach { p ->
                        FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p.displayName) })
                    }
                }

                ExposedDropdownMenuBox(expanded = goalMenuOpen, onExpandedChange = { goalMenuOpen = it }) {
                    val linkedName = goals.firstOrNull { it.id == linkedGoalId }?.title ?: "No linked goal"
                    OutlinedTextField(
                        value = linkedName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Connect to Goal (Optional)") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = goalMenuOpen) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = goalMenuOpen, onDismissRequest = { goalMenuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("None") },
                            onClick = { linkedGoalId = null; goalMenuOpen = false }
                        )
                        goals.forEach { g ->
                            DropdownMenuItem(
                                text = { Text(g.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                onClick = { linkedGoalId = g.id; goalMenuOpen = false }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanDue = if (Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(dueDate.trim())) dueDate.trim() else todayDate
                    onSave(
                        TaskItem(
                            id = initialTask?.id.orEmpty(),
                            userId = initialTask?.userId.orEmpty(),
                            title = title.trim(),
                            description = description.trim(),
                            dueDate = cleanDue,
                            priority = priority.name,
                            goalId = linkedGoalId,
                            completed = initialTask?.completed ?: false
                        )
                    )
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("save_task_button")
            ) {
                Text("Save Task")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun DeleteGoalDialog(
    goal: Goal,
    onDismiss: () -> Unit,
    onArchiveInstead: () -> Unit,
    onDeleteConfirm: (retainHistory: Boolean) -> Unit
) {
    var retainHistory by remember { mutableStateOf(true) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete \"${goal.title}\"?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Archiving is recommended so your past calendar and analytics stay intact. If you delete permanently, choose how to handle historical records:",
                    style = MaterialTheme.typography.bodyMedium
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { retainHistory = !retainHistory }
                ) {
                    Checkbox(checked = retainHistory, onCheckedChange = { retainHistory = it })
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (retainHistory) "Retain historical daily records in analytics & calendar"
                        else "Permanently delete all historical daily records for this goal",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onDeleteConfirm(retainHistory) },
                colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
            ) {
                Text("Delete")
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onArchiveInstead) { Text("Archive Instead") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}
