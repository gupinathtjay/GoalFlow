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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CategoryStatus
import com.example.model.NavItemPref
import com.example.model.NavigationPreferences
import com.example.ui.components.GOAL_ICON_OPTIONS
import com.example.ui.components.GoalFlowCard
import com.example.ui.components.iconForName
import com.example.ui.theme.DangerRed
import com.example.viewmodel.GoalFlowUiState
import java.util.UUID

private val CORE_ROUTE_CHOICES = listOf(
    "dashboard" to "Home",
    "planners" to "Planner",
    "studio" to "Studio",
    "analytics" to "Analytics",
    "more" to "More",
    "goals" to "Goals",
    "habits" to "Habits",
    "tasks" to "Tasks",
    "calendar" to "Calendar",
    "notifications" to "Reminders",
    "settings" to "Settings"
)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun NavCustomizerScreen(
    state: GoalFlowUiState.Ready,
    onSavePreferences: (NavigationPreferences) -> Unit,
    onRestoreDefaults: () -> Unit
) {
    val savedPrefs = state.navigationPreferences
    var draftItems by remember(savedPrefs.version, savedPrefs.items) {
        mutableStateOf(savedPrefs.items.sortedBy { it.order })
    }
    var favoriteCatIds by remember(savedPrefs.version, savedPrefs.favoriteCategoryIds) {
        mutableStateOf(savedPrefs.favoriteCategoryIds.toSet())
    }
    var editingItem by remember { mutableStateOf<NavItemPref?>(null) }

    val previewTabs = remember(draftItems) {
        val visible = draftItems.filter { it.visible }.take(5)
        if (visible.isEmpty()) NavigationPreferences.defaultNavItems() else visible
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 840.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Customize Navigation", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Rename, reorder, hide, or pin any Activity Category shortcut into your top 5 primary tabs.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Live Preview Bar
        item {
            GoalFlowCard {
                Text("Live Bottom Bar Preview (First 5 Visible)", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                NavigationBar {
                    previewTabs.forEachIndexed { idx, tab ->
                        NavigationBarItem(
                            selected = idx == 0,
                            onClick = {},
                            icon = { Icon(iconForName(tab.iconName), contentDescription = tab.label) },
                            label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        onSavePreferences(
                            savedPrefs.copy(
                                items = draftItems.mapIndexed { idx, item -> item.copy(order = idx) },
                                favoriteCategoryIds = favoriteCatIds.toList()
                            )
                        )
                    },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("save_nav_prefs_button")
                ) {
                    Text("Save Layout")
                }
                OutlinedButton(
                    onClick = {
                        draftItems = NavigationPreferences.defaultNavItems()
                        favoriteCatIds = emptySet()
                        onRestoreDefaults()
                    },
                    modifier = Modifier.height(48.dp).testTag("restore_nav_defaults_button")
                ) {
                    Icon(Icons.Filled.Restore, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Defaults")
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Navigation Items (${draftItems.size}/12)", style = MaterialTheme.typography.titleLarge)
                if (draftItems.size < 12) {
                    TextButton(onClick = {
                        val nextId = "slot_${UUID.randomUUID().toString().take(6)}"
                        editingItem = NavItemPref(
                            id = nextId,
                            label = "Focus",
                            iconName = "star",
                            destinationType = "ROUTE",
                            routeOrCategoryId = "studio",
                            visible = true,
                            order = draftItems.size
                        )
                    }) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Add Shortcut")
                    }
                }
            }
        }

        itemsIndexed(draftItems, key = { _, item -> item.id }) { index, item ->
            GoalFlowCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(iconForName(item.iconName), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.label, style = MaterialTheme.typography.titleMedium)
                        val destText = if (item.destinationType == "CATEGORY") {
                            val catName = state.activityCategories.firstOrNull { it.id == item.routeOrCategoryId }?.name ?: item.routeOrCategoryId
                            "Category Shortcut -> $catName"
                        } else {
                            "Screen -> ${item.routeOrCategoryId}"
                        }
                        Text(destText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = item.visible,
                        onCheckedChange = { checked ->
                            draftItems = draftItems.mapIndexed { i, it -> if (i == index) it.copy(visible = checked) else it }
                        }
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    IconButton(
                        onClick = {
                            if (index > 0) {
                                val mutable = draftItems.toMutableList()
                                val moved = mutable.removeAt(index)
                                mutable.add(index - 1, moved)
                                draftItems = mutable
                            }
                        },
                        enabled = index > 0
                    ) { Icon(Icons.Filled.ArrowUpward, contentDescription = "Move up") }
                    IconButton(
                        onClick = {
                            if (index < draftItems.lastIndex) {
                                val mutable = draftItems.toMutableList()
                                val moved = mutable.removeAt(index)
                                mutable.add(index + 1, moved)
                                draftItems = mutable
                            }
                        },
                        enabled = index < draftItems.lastIndex
                    ) { Icon(Icons.Filled.ArrowDownward, contentDescription = "Move down") }
                    IconButton(onClick = { editingItem = item }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit tab")
                    }
                    if (draftItems.size > 2 && item.routeOrCategoryId != "more") {
                        IconButton(onClick = {
                            draftItems = draftItems.filterNot { it.id == item.id }
                        }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Remove tab", tint = DangerRed)
                        }
                    }
                }
            }
        }

        // Favorite Activity Categories pinned to Dashboard / Studio
        item {
            GoalFlowCard {
                Text("Favorite Activity Categories", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.activityCategories
                        .filter { it.resolvedStatus() == CategoryStatus.ACTIVE }
                        .forEach { cat ->
                            val selected = cat.id in favoriteCatIds
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    favoriteCatIds = if (selected) favoriteCatIds - cat.id else favoriteCatIds + cat.id
                                },
                                label = { Text(cat.name) }
                            )
                        }
                }
            }
        }
    }

    editingItem?.let { item ->
        var label by remember(item.id) { mutableStateOf(item.label) }
        var iconName by remember(item.id) { mutableStateOf(item.iconName) }
        var destType by remember(item.id) { mutableStateOf(item.destinationType) }
        var destTarget by remember(item.id) { mutableStateOf(item.routeOrCategoryId) }
        var menuOpen by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { editingItem = null },
            title = { Text("Configure Navigation Item") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text("Tab Label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = destType == "ROUTE",
                            onClick = {
                                destType = "ROUTE"
                                if (CORE_ROUTE_CHOICES.none { it.first == destTarget }) destTarget = "dashboard"
                            },
                            label = { Text("Core Screen") }
                        )
                        FilterChip(
                            selected = destType == "CATEGORY",
                            onClick = {
                                destType = "CATEGORY"
                                val firstCat = state.activityCategories.firstOrNull()?.id
                                if (firstCat != null) destTarget = firstCat
                            },
                            enabled = state.activityCategories.isNotEmpty(),
                            label = { Text("Activity Category") }
                        )
                    }
                    ExposedDropdownMenuBox(expanded = menuOpen, onExpandedChange = { menuOpen = it }) {
                        val displayDest = if (destType == "CATEGORY") {
                            state.activityCategories.firstOrNull { it.id == destTarget }?.name ?: destTarget
                        } else {
                            CORE_ROUTE_CHOICES.firstOrNull { it.first == destTarget }?.second ?: destTarget
                        }
                        OutlinedTextField(
                            value = displayDest,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Destination") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuOpen) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            if (destType == "CATEGORY") {
                                state.activityCategories.forEach { cat ->
                                    DropdownMenuItem(text = { Text(cat.name) }, onClick = { destTarget = cat.id; menuOpen = false })
                                }
                            } else {
                                CORE_ROUTE_CHOICES.forEach { (r, title) ->
                                    DropdownMenuItem(text = { Text(title) }, onClick = { destTarget = r; menuOpen = false })
                                }
                            }
                        }
                    }
                    Text("Icon", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("dashboard", "calendar", "timer", "analytics", "menu", "star", "school", "music_note", "menu_book", "edit_note", "code", "fitness").forEach { ic ->
                            FilterChip(
                                selected = iconName == ic,
                                onClick = { iconName = ic },
                                label = { Icon(iconForName(ic), contentDescription = ic, modifier = Modifier.size(18.dp)) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val updated = item.copy(
                            label = label.trim().ifBlank { "Tab" }.take(24),
                            iconName = iconName,
                            destinationType = destType,
                            routeOrCategoryId = destTarget
                        )
                        val exists = draftItems.any { it.id == updated.id }
                        draftItems = if (exists) {
                            draftItems.map { if (it.id == updated.id) updated else it }
                        } else {
                            draftItems + updated
                        }
                        editingItem = null
                    },
                    enabled = label.isNotBlank()
                ) { Text("Apply") }
            },
            dismissButton = { TextButton(onClick = { editingItem = null }) { Text("Cancel") } }
        )
    }
}
