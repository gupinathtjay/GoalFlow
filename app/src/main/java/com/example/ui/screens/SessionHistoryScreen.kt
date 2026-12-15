package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.CalendarMath
import com.example.domain.DeterministicCalculator
import com.example.model.ActivitySession
import com.example.ui.components.GoalFlowCard
import com.example.ui.theme.DangerRed
import com.example.viewmodel.GoalFlowUiState
import com.example.viewmodel.SessionHistoryState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SessionHistoryScreen(
    state: GoalFlowUiState.Ready,
    historyState: SessionHistoryState,
    initialCategoryFilterId: String? = null,
    onLoadInitial: (String?) -> Unit,
    onLoadMore: () -> Unit,
    onUpdateSession: (ActivitySession) -> Unit,
    onDeleteSession: (ActivitySession) -> Unit
) {
    LaunchedEffect(initialCategoryFilterId) {
        onLoadInitial(initialCategoryFilterId)
    }

    var editingSession by remember { mutableStateOf<ActivitySession?>(null) }
    var deleteCandidate by remember { mutableStateOf<ActivitySession?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 840.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("Session History", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Paginated log of focus timer and manual sessions",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = historyState.filterCategoryId == null,
                    onClick = { onLoadInitial(null) },
                    label = { Text("All") }
                )
                state.activityCategories.forEach { cat ->
                    FilterChip(
                        selected = historyState.filterCategoryId == cat.id,
                        onClick = { onLoadInitial(cat.id) },
                        label = { Text(cat.name) }
                    )
                }
            }
        }

        if (historyState.isLoading && historyState.sessions.isEmpty()) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator()
                }
            }
        } else if (historyState.sessions.isEmpty()) {
            item {
                GoalFlowCard {
                    Text(
                        "No sessions found for this filter.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(historyState.sessions, key = { it.id }) { sess ->
                GoalFlowCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = listOfNotNull(
                                    sess.categoryNameSnapshot,
                                    sess.subActivityNameSnapshot?.takeIf { it.isNotBlank() }
                                ).joinToString(" • "),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "${CalendarMath.prettyDate(sess.date)} • ${DeterministicCalculator.formatCompactDuration(sess.actualSeconds)} • ${if (sess.manualEntry) "Manual" else "Timer"}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (sess.notes.isNotBlank()) {
                                Text(sess.notes, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = { editingSession = sess }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit session")
                        }
                        IconButton(onClick = { deleteCandidate = sess }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete session", tint = DangerRed)
                        }
                    }
                }
            }

            if (historyState.hasMore) {
                item {
                    OutlinedButton(
                        onClick = onLoadMore,
                        enabled = !historyState.isLoading,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("load_more_sessions_button")
                    ) {
                        Text(if (historyState.isLoading) "Loading..." else "Load More Sessions")
                    }
                }
            }
        }
    }

    editingSession?.let { sess ->
        var minsText by remember(sess.id) { mutableStateOf((sess.actualSeconds / 60).coerceAtLeast(1).toString()) }
        var notesText by remember(sess.id) { mutableStateOf(sess.notes) }
        AlertDialog(
            onDismissRequest = { editingSession = null },
            title = { Text("Edit ${sess.categoryNameSnapshot} Session") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = minsText,
                        onValueChange = { minsText = it },
                        label = { Text("Duration (minutes)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = notesText,
                        onValueChange = { notesText = it },
                        label = { Text("Notes") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val sec = ((minsText.toIntOrNull() ?: 1).coerceIn(1, 1440)) * 60
                    onUpdateSession(
                        sess.copy(
                            actualSeconds = sec,
                            endMillis = sess.startMillis + (sec * 1000L),
                            notes = notesText.trim()
                        )
                    )
                    editingSession = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingSession = null }) { Text("Cancel") } }
        )
    }

    deleteCandidate?.let { sess ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Delete Session?") },
            text = { Text("Remove ${DeterministicCalculator.formatCompactDuration(sess.actualSeconds)} from ${sess.categoryNameSnapshot} on ${sess.date}?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSession(sess)
                        deleteCandidate = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") } }
        )
    }
}
