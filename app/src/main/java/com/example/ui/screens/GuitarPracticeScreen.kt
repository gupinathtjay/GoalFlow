package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.CalendarMath
import com.example.model.StarterGoals
import com.example.ui.components.CircularCompletionRing
import com.example.ui.components.GoalFlowCard
import com.example.ui.components.StatMetricTile
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.viewmodel.GoalFlowUiState
import com.example.viewmodel.GuitarTimerState
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GuitarPracticeScreen(
    state: GoalFlowUiState.Ready,
    timerState: GuitarTimerState,
    onStartOrResume: () -> Unit,
    onPause: () -> Unit,
    onFinishSession: () -> Unit,
    onAddManualMinutes: (Double, List<String>, String) -> Unit,
    onToggleTag: (String) -> Unit,
    onUpdateNotes: (String) -> Unit
) {
    val analytics = state.guitarAnalytics
    val targetMin = analytics.targetMinutes.coerceAtLeast(1.0)
    val todayMin = analytics.todayMinutes
    val progress = (todayMin / targetMin).toFloat().coerceIn(0f, 1f)
    val goalReached = todayMin >= targetMin

    var manualInput by remember { mutableStateOf("15") }

    val minsPart = timerState.displaySeconds / 60L
    val secsPart = timerState.displaySeconds % 60L
    val formattedClock = String.format(Locale.US, "%02d:%02d", minsPart, secsPart)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 840.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(145.dp)
                    .clip(MaterialTheme.shapes.large)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_guitar_studio),
                    contentDescription = "Guitar practice studio artwork",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC0B1120)))
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Surface(color = Color(0xFFD97706), shape = RoundedCornerShape(999.dp)) {
                        Text(
                            text = "GOAL #13 • DAILY HABIT",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = analytics.guitarGoal?.title ?: "Guitar Practice – 30 Minutes Daily",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                }
            }
        }

        // Daily Target Visual & Live Stopwatch
        item {
            GoalFlowCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularCompletionRing(
                        progress = progress,
                        size = 110.dp,
                        strokeWidth = 11.dp,
                        progressColor = if (goalReached) SuccessGreen else Color(0xFFD97706)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${todayMin.toInt()}/${targetMin.toInt()}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text("min", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (goalReached) "Daily Target Complete!" else "Today's Session Timer",
                            style = MaterialTheme.typography.titleLarge,
                            color = if (goalReached) SuccessGreen else MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = formattedClock,
                            style = MaterialTheme.typography.displayLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Extra minutes beyond ${targetMin.toInt()}m are saved uncapped.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!timerState.isRunning) {
                        Button(
                            onClick = onStartOrResume,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("guitar_start_button")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (timerState.displaySeconds > 0) "Resume" else "Start Session")
                        }
                    } else {
                        FilledTonalButton(
                            onClick = onPause,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("guitar_pause_button")
                        ) {
                            Icon(Icons.Filled.Pause, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Pause")
                        }
                    }

                    OutlinedButton(
                        onClick = onFinishSession,
                        enabled = timerState.displaySeconds > 0 || timerState.isRunning,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("guitar_finish_button"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SuccessGreen)
                    ) {
                        Icon(Icons.Filled.Stop, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Finish & Log")
                    }
                }
            }
        }

        // Optional practice tags & notes + manual minute entry
        item {
            GoalFlowCard {
                Text("Practice Focus & Manual Entry", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StarterGoals.GUITAR_PRACTICE_TAGS.forEach { tag ->
                        val selected = tag in timerState.selectedTags
                        FilterChip(
                            selected = selected,
                            onClick = { onToggleTag(tag) },
                            label = { Text(tag) },
                            leadingIcon = if (selected) {
                                { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = timerState.notes,
                    onValueChange = onUpdateNotes,
                    label = { Text("Optional Practice Notes") },
                    placeholder = { Text("e.g., Barre chord transitions at 90 BPM") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = manualInput,
                        onValueChange = { manualInput = it },
                        label = { Text("Manual Minutes") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val mins = manualInput.toDoubleOrNull()?.coerceAtLeast(1.0) ?: return@Button
                            onAddManualMinutes(mins, timerState.selectedTags.toList(), timerState.notes)
                        },
                        modifier = Modifier
                            .height(52.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("guitar_manual_log_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Log")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(10, 15, 30, 45).forEach { preset ->
                        FilledTonalButton(
                            onClick = { onAddManualMinutes(preset.toDouble(), timerState.selectedTags.toList(), timerState.notes) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("+${preset}m")
                        }
                    }
                }
            }
        }

        // Guitar Stats Grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatMetricTile(
                    label = "This Week",
                    value = "${analytics.weeklyMinutes.toInt()}m",
                    subtitle = "Guitar practice",
                    modifier = Modifier.weight(1f)
                )
                StatMetricTile(
                    label = "This Month",
                    value = "${analytics.monthlyMinutes.toInt()}m",
                    subtitle = "Target ${targetMin.toInt() * 30}m",
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val lifetimeHours = analytics.lifetimeMinutes / 60.0
                StatMetricTile(
                    label = "Lifetime Hours",
                    value = String.format(Locale.US, "%.1fh", lifetimeHours),
                    subtitle = "${analytics.lifetimeMinutes.toInt()} total mins",
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                StatMetricTile(
                    label = "Guitar Streak",
                    value = "${analytics.currentStreak}d",
                    subtitle = "Longest: ${analytics.longestStreak}d",
                    accentColor = WarningAmber,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Practice History
        item {
            Text("Practice History", style = MaterialTheme.typography.titleLarge)
        }
        if (analytics.recentSessions.isEmpty()) {
            item {
                GoalFlowCard {
                    Text(
                        "No guitar sessions logged yet. Start the timer or enter minutes above!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(analytics.recentSessions, key = { it.id }) { session ->
                GoalFlowCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.MusicNote,
                            contentDescription = null,
                            tint = if (session.completed) SuccessGreen else Color(0xFFD97706)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(CalendarMath.prettyDate(session.date), style = MaterialTheme.typography.titleMedium)
                            val tagsStr = session.practiceTags.joinToString(", ")
                            if (tagsStr.isNotBlank() || session.notes.isNotBlank()) {
                                Text(
                                    text = listOf(tagsStr, session.notes).filter { it.isNotBlank() }.joinToString(" • "),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = "${session.actualValue.toInt()} min",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (session.completed) SuccessGreen else MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}
