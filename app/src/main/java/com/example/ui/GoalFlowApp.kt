package com.example.ui

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.model.Goal
import com.example.model.GoalKind
import com.example.model.NavItemPref
import com.example.model.NavigationPreferences
import com.example.model.TaskItem
import com.example.notifications.ReminderScheduler
import com.example.ui.components.ActiveFocusTimerBanner
import com.example.ui.components.GoalEditorDialog
import com.example.ui.components.TaskEditorDialog
import com.example.ui.components.iconForName
import com.example.ui.screens.ActivityStudioScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.CalendarHistoryView
import com.example.ui.screens.CategoryDetailScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.GoalManagementScreen
import com.example.ui.screens.GuitarPracticeScreen
import com.example.ui.screens.ImportExportScreen
import com.example.ui.screens.MoreHubScreen
import com.example.ui.screens.NavCustomizerScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PlannerTab
import com.example.ui.screens.PlannersHubScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.SessionHistoryScreen
import com.example.ui.screens.TaskManagerScreen
import com.example.ui.theme.WarningAmber
import com.example.viewmodel.GoalFlowUiState
import com.example.viewmodel.GoalFlowViewModel
import kotlinx.coroutines.launch

object Routes {
    const val DASHBOARD = "dashboard"
    const val PLANNERS = "planners"
    const val STUDIO = "studio"
    const val GUITAR = "guitar"
    const val ANALYTICS = "analytics"
    const val MORE = "more"
    const val GOALS = "goals"
    const val HABITS = "habits"
    const val TASKS = "tasks"
    const val CALENDAR = "calendar"
    const val NOTIFICATIONS = "notifications"
    const val SETTINGS = "settings"
    const val IMPORT_EXPORT = "import_export"
    const val CATEGORY_DETAIL = "category/{categoryId}"
    const val SESSION_HISTORY = "session_history?catId={catId}"
    const val NAV_CUSTOMIZER = "nav_customizer"

    fun categoryDetailRoute(categoryId: String): String = "category/${Uri.encode(categoryId)}"
    fun sessionHistoryRoute(categoryId: String? = null): String =
        if (categoryId.isNullOrBlank()) "session_history" else "session_history?catId=${Uri.encode(categoryId)}"
}

private fun NavItemPref.targetRoute(): String =
    if (destinationType == "CATEGORY") Routes.categoryDetailRoute(routeOrCategoryId) else routeOrCategoryId

private fun NavItemPref.matchesCurrent(currentRoute: String, currentCategoryArg: String?): Boolean =
    if (destinationType == "CATEGORY") {
        currentRoute == Routes.CATEGORY_DETAIL && currentCategoryArg == routeOrCategoryId
    } else {
        currentRoute == routeOrCategoryId
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalFlowAppShell(
    viewModel: GoalFlowViewModel,
    onSignOutOrExitDemo: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val guitarTimer by viewModel.guitarTimer.collectAsStateWithLifecycle()
    val activeTimerElapsedSeconds by viewModel.activeTimerElapsedSeconds.collectAsStateWithLifecycle()
    val observedSubActivities by viewModel.observedSubActivities.collectAsStateWithLifecycle()
    val sessionHistory by viewModel.sessionHistory.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val uiScope = rememberCoroutineScope()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    when (val state = uiState) {
        is GoalFlowUiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(12.dp))
                    Text("Syncing GoalFlow workspace...", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        is GoalFlowUiState.Error -> {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Workspace Sync Error", style = MaterialTheme.typography.titleLarge)
                    Text(state.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                    Button(onClick = onSignOutOrExitDemo) {
                        Text("Return to Sign In")
                    }
                }
            }
        }

        is GoalFlowUiState.Ready -> {
            if (!state.settings.onboardingCompleted) {
                OnboardingScreen(
                    isBusy = isBusy,
                    onSelectStarterGoals = { viewModel.completeOnboarding(useStarterTemplate = true) },
                    onSelectBlankPlanner = { viewModel.completeOnboarding(useStarterTemplate = false) }
                )
                return
            }

            val navController = rememberNavController()
            val backStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = backStackEntry?.destination?.route ?: Routes.DASHBOARD
            val currentCategoryArg = backStackEntry?.arguments?.getString("categoryId")

            var plannerInitialTab by remember { mutableStateOf(PlannerTab.DAILY) }
            var editingGoal by remember { mutableStateOf<Goal?>(null) }
            var showGoalEditor by remember { mutableStateOf(false) }
            var editingTask by remember { mutableStateOf<TaskItem?>(null) }
            var showTaskEditor by remember { mutableStateOf(false) }

            val visibleNavItems = remember(state.navigationPreferences.items) {
                val filtered = state.navigationPreferences.items
                    .sortedBy { it.order }
                    .filter { it.visible }
                    .take(5)
                if (filtered.isEmpty()) NavigationPreferences.defaultNavItems() else filtered
            }
            val isPrimaryRoute = visibleNavItems.any { it.matchesCurrent(currentRoute, currentCategoryArg) }

            fun navigatePrimary(route: String) {
                navController.navigate(route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 700.dp

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        Column {
                            if (state.isDemo) {
                                Surface(
                                    color = WarningAmber.copy(alpha = 0.16f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "Demo Mode — sample data only",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = WarningAmber
                                        )
                                        Row {
                                            TextButton(onClick = { viewModel.resetDemoData() }) {
                                                Text("Reset")
                                            }
                                            TextButton(onClick = onSignOutOrExitDemo) {
                                                Text("Sign In")
                                            }
                                        }
                                    }
                                }
                            }
                            if (!isPrimaryRoute) {
                                val topBarTitle = when (currentRoute) {
                                    Routes.STUDIO -> "Activity Studio"
                                    Routes.GUITAR -> "Guitar Practice Stopwatch"
                                    Routes.CATEGORY_DETAIL -> {
                                        state.activityCategories.firstOrNull { it.id == currentCategoryArg }?.name ?: "Activity Detail"
                                    }
                                    Routes.SESSION_HISTORY -> "Session History"
                                    Routes.NAV_CUSTOMIZER -> "Customize Navigation"
                                    Routes.GOALS -> "Goal Management"
                                    Routes.HABITS -> "Habit Management"
                                    Routes.TASKS -> "Task Manager"
                                    Routes.CALENDAR -> "Calendar & History"
                                    Routes.NOTIFICATIONS -> "Notifications"
                                    Routes.SETTINGS -> "Profile & Settings"
                                    Routes.IMPORT_EXPORT -> "Import & Export"
                                    Routes.PLANNERS -> "Planners"
                                    Routes.ANALYTICS -> "Analytics"
                                    Routes.MORE -> "More"
                                    else -> "GoalFlow"
                                }
                                TopAppBar(
                                    title = { Text(topBarTitle, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    navigationIcon = {
                                        IconButton(onClick = { navController.popBackStack() }) {
                                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                                        }
                                    }
                                )
                            }
                            if (currentRoute != Routes.STUDIO) {
                                ActiveFocusTimerBanner(
                                    activeTimer = state.activeTimer,
                                    elapsedSeconds = activeTimerElapsedSeconds,
                                    onPause = { viewModel.pauseCategoryTimer() },
                                    onResume = { viewModel.resumeCategoryTimer() },
                                    onFinish = { viewModel.finishCategoryTimer() },
                                    onCancel = { viewModel.cancelCategoryTimer() },
                                    onOpenStudio = { navigatePrimary(Routes.STUDIO) }
                                )
                            }
                        }
                    },
                    bottomBar = {
                        if (!useRail && isPrimaryRoute) {
                            NavigationBar {
                                visibleNavItems.forEach { item ->
                                    val selected = item.matchesCurrent(currentRoute, currentCategoryArg)
                                    val icon = iconForName(item.iconName)
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigatePrimary(item.targetRoute()) },
                                        icon = {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = item.label
                                            )
                                        },
                                        label = { Text(item.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        modifier = Modifier.testTag("nav_${item.id}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .background(MaterialTheme.colorScheme.background)
                    ) {
                        if (useRail) {
                            NavigationRail {
                                visibleNavItems.forEach { item ->
                                    val selected = item.matchesCurrent(currentRoute, currentCategoryArg)
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigatePrimary(item.targetRoute()) },
                                        icon = {
                                            Icon(
                                                imageVector = iconForName(item.iconName),
                                                contentDescription = item.label
                                            )
                                        },
                                        label = { Text(item.label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier.weight(1f).fillMaxSize(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            NavHost(
                                navController = navController,
                                startDestination = Routes.DASHBOARD,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                composable(Routes.DASHBOARD) {
                                    DashboardScreen(
                                        state = state,
                                        onQuickAddGoal = {
                                            editingGoal = null
                                            showGoalEditor = true
                                        },
                                        onQuickAddTask = {
                                            editingTask = null
                                            showTaskEditor = true
                                        },
                                        onLogProgress = { goal, actual, notes, checklist ->
                                            viewModel.logDailyProgress(state.todayDate, goal, actual, notes, checklistDoneIndices = checklist)
                                        },
                                        onToggleTask = { viewModel.toggleTask(it) },
                                        onOpenGuitarTracker = { navController.navigate(Routes.GUITAR) },
                                        onOpenDailyTracker = {
                                            plannerInitialTab = PlannerTab.DAILY
                                            navigatePrimary(Routes.PLANNERS)
                                        },
                                        onOpenTasks = { navController.navigate(Routes.TASKS) },
                                        onOpenStudio = { navigatePrimary(Routes.STUDIO) },
                                        onOpenCategory = { catId -> navController.navigate(Routes.categoryDetailRoute(catId)) }
                                    )
                                }

                                composable(Routes.PLANNERS) {
                                    PlannersHubScreen(
                                        state = state,
                                        selectedDate = selectedDate,
                                        initialTab = plannerInitialTab,
                                        onSelectDate = { viewModel.selectDate(it) },
                                        onLogProgress = { date, goal, actual, notes, checklist ->
                                            viewModel.logDailyProgress(date, goal, actual, notes, checklistDoneIndices = checklist)
                                        },
                                        onSaveWeeklyPlan = { viewModel.saveWeeklyPlan(it) },
                                        onSaveYearlyPlan = { viewModel.saveYearlyPlan(it) },
                                        onQuickAddGoal = {
                                            editingGoal = null
                                            showGoalEditor = true
                                        }
                                    )
                                }

                                composable(Routes.STUDIO) {
                                    ActivityStudioScreen(
                                        state = state,
                                        activeTimerElapsedSeconds = activeTimerElapsedSeconds,
                                        onOpenCategory = { catId -> navController.navigate(Routes.categoryDetailRoute(catId)) },
                                        onOpenSessionHistory = { navController.navigate(Routes.sessionHistoryRoute()) },
                                        onSaveCategory = { viewModel.saveActivityCategory(it) },
                                        onReorderCategories = { list, idx, delta -> viewModel.moveActivityCategoryOrder(list, idx, delta) },
                                        onArchiveOrRestoreCategory = { viewModel.archiveOrRestoreCategory(it) },
                                        onDeleteCategory = { catId, retain -> viewModel.deleteActivityCategory(catId, retain) },
                                        onStartTimer = { cat, sub -> viewModel.startCategoryTimer(cat, sub) },
                                        onPauseTimer = { viewModel.pauseCategoryTimer() },
                                        onResumeTimer = { viewModel.resumeCategoryTimer() },
                                        onUpdateTimerNotes = { viewModel.updateActiveTimerNotes(it) },
                                        onFinishTimer = { notes -> viewModel.finishCategoryTimer(notesOverride = notes) },
                                        onCancelTimer = { viewModel.cancelCategoryTimer() },
                                        onLogManualSession = { cat, dateStr, sec, notes ->
                                            viewModel.logManualCategorySession(cat, null, dateStr, sec, notes)
                                        }
                                    )
                                }

                                composable(
                                    route = Routes.CATEGORY_DETAIL,
                                    arguments = listOf(navArgument("categoryId") { type = NavType.StringType })
                                ) { entry ->
                                    val catId = Uri.decode(entry.arguments?.getString("categoryId").orEmpty())
                                    CategoryDetailScreen(
                                        state = state,
                                        categoryId = catId,
                                        subActivities = observedSubActivities,
                                        onObserveCategory = { viewModel.selectStudioCategoryForObservation(it) },
                                        onStartTimer = { cat, sub -> viewModel.startCategoryTimer(cat, sub) },
                                        onLogManualSession = { cat, sub, dateStr, sec, notes ->
                                            viewModel.logManualCategorySession(cat, sub, dateStr, sec, notes)
                                        },
                                        onUpdateDailyTargetSeconds = { cat, sec -> viewModel.updateCategoryDailyTarget(cat, sec) },
                                        onSaveSubActivity = { viewModel.saveSubActivity(it) },
                                        onReorderSubActivities = { cId, list, idx, delta -> viewModel.moveSubActivityOrder(cId, list, idx, delta) },
                                        onArchiveOrRestoreSubActivity = { viewModel.archiveOrRestoreSubActivity(it) },
                                        onDeleteSubActivity = { cId, subId -> viewModel.deleteSubActivity(cId, subId) },
                                        onOpenFilteredHistory = { cId -> navController.navigate(Routes.sessionHistoryRoute(cId)) }
                                    )
                                }

                                composable(
                                    route = Routes.SESSION_HISTORY,
                                    arguments = listOf(navArgument("catId") { type = NavType.StringType; nullable = true; defaultValue = null })
                                ) { entry ->
                                    val filterCat = entry.arguments?.getString("catId")?.let { Uri.decode(it) }
                                    SessionHistoryScreen(
                                        state = state,
                                        historyState = sessionHistory,
                                        initialCategoryFilterId = filterCat,
                                        onLoadInitial = { cId -> viewModel.loadInitialSessionsPage(categoryId = cId) },
                                        onLoadMore = { viewModel.loadMoreSessionsPage() },
                                        onUpdateSession = { viewModel.updateActivitySession(it) },
                                        onDeleteSession = { viewModel.deleteActivitySession(it) }
                                    )
                                }

                                composable(Routes.NAV_CUSTOMIZER) {
                                    NavCustomizerScreen(
                                        state = state,
                                        onSavePreferences = { viewModel.saveNavigationPreferences(it) },
                                        onRestoreDefaults = { viewModel.restoreDefaultNavigationPreferences() }
                                    )
                                }

                                composable(Routes.GUITAR) {
                                    GuitarPracticeScreen(
                                        state = state,
                                        timerState = guitarTimer,
                                        onStartOrResume = { viewModel.startOrResumeGuitarTimer() },
                                        onPause = { viewModel.pauseGuitarTimer() },
                                        onFinishSession = {
                                            val gGoal = state.guitarAnalytics.guitarGoal
                                            val todayRec = gGoal?.let { state.recordsByKey["${state.todayDate}_${it.id}"] }
                                            viewModel.finishGuitarTimerSession(gGoal, todayRec, state.todayDate)
                                        },
                                        onAddManualMinutes = { mins, tags, note ->
                                            val gGoal = state.guitarAnalytics.guitarGoal
                                            val todayRec = gGoal?.let { state.recordsByKey["${state.todayDate}_${it.id}"] }
                                            viewModel.addGuitarMinutes(gGoal, todayRec, state.todayDate, mins, tags, note)
                                        },
                                        onToggleTag = { viewModel.toggleGuitarTag(it) },
                                        onUpdateNotes = { viewModel.updateGuitarNotes(it) }
                                    )
                                }

                                composable(Routes.ANALYTICS) {
                                    AnalyticsScreen(state = state)
                                }

                                composable(Routes.MORE) {
                                    MoreHubScreen(
                                        state = state,
                                        onNavigateGoals = { navController.navigate(Routes.GOALS) },
                                        onNavigateHabits = { navController.navigate(Routes.HABITS) },
                                        onNavigateTasks = { navController.navigate(Routes.TASKS) },
                                        onNavigateCalendar = { navController.navigate(Routes.CALENDAR) },
                                        onNavigateNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                                        onNavigateImportExport = { navController.navigate(Routes.IMPORT_EXPORT) },
                                        onNavigateProfileSettings = { navController.navigate(Routes.SETTINGS) },
                                        onNavigateStudio = { navigatePrimary(Routes.STUDIO) },
                                        onNavigateSessionHistory = { navController.navigate(Routes.sessionHistoryRoute()) },
                                        onNavigateNavCustomizer = { navController.navigate(Routes.NAV_CUSTOMIZER) },
                                        onNavigateGuitar = { navController.navigate(Routes.GUITAR) }
                                    )
                                }

                                composable(Routes.GOALS) {
                                    GoalManagementScreen(
                                        state = state,
                                        kindFilter = GoalKind.GOAL,
                                        onAddGoal = { editingGoal = null; showGoalEditor = true },
                                        onEditGoal = { editingGoal = it; showGoalEditor = true },
                                        onReorderGoal = { list, idx, delta -> viewModel.moveGoalOrder(list, idx, delta) },
                                        onArchiveOrRestore = { viewModel.archiveOrRestoreGoal(it) },
                                        onDeleteGoal = { id, retain -> viewModel.deleteGoal(id, retain) }
                                    )
                                }

                                composable(Routes.HABITS) {
                                    GoalManagementScreen(
                                        state = state,
                                        kindFilter = GoalKind.HABIT,
                                        onAddGoal = { editingGoal = null; showGoalEditor = true },
                                        onEditGoal = { editingGoal = it; showGoalEditor = true },
                                        onReorderGoal = { list, idx, delta -> viewModel.moveGoalOrder(list, idx, delta) },
                                        onArchiveOrRestore = { viewModel.archiveOrRestoreGoal(it) },
                                        onDeleteGoal = { id, retain -> viewModel.deleteGoal(id, retain) }
                                    )
                                }

                                composable(Routes.TASKS) {
                                    TaskManagerScreen(
                                        state = state,
                                        onAddTask = { editingTask = null; showTaskEditor = true },
                                        onEditTask = { editingTask = it; showTaskEditor = true },
                                        onToggleTask = { viewModel.toggleTask(it) },
                                        onDeleteTask = { viewModel.deleteTask(it) }
                                    )
                                }

                                composable(Routes.CALENDAR) {
                                    CalendarHistoryView(
                                        state = state,
                                        selectedDate = selectedDate,
                                        onOpenDayInTracker = { date ->
                                            viewModel.selectDate(date)
                                            plannerInitialTab = PlannerTab.DAILY
                                            navigatePrimary(Routes.PLANNERS)
                                        }
                                    )
                                }

                                composable(Routes.NOTIFICATIONS) {
                                    NotificationsScreen(
                                        state = state,
                                        onSaveReminder = { rem ->
                                            viewModel.saveReminder(rem) { updated ->
                                                ReminderScheduler.syncReminders(context, updated)
                                            }
                                        },
                                        onToggleReminder = { rem ->
                                            viewModel.toggleReminder(rem) { updated ->
                                                ReminderScheduler.syncReminders(context, updated)
                                            }
                                        },
                                        onDeleteReminder = { id ->
                                            viewModel.deleteReminder(id) { updated ->
                                                ReminderScheduler.syncReminders(context, updated)
                                            }
                                        }
                                    )
                                }

                                composable(Routes.SETTINGS) {
                                    ProfileSettingsScreen(
                                        state = state,
                                        onUpdateProfile = { name, photo -> viewModel.updateProfile(name, photo) },
                                        onUpdateSettings = { viewModel.updateSettings(it) },
                                        onResetDemo = { viewModel.resetDemoData() },
                                        onSignOut = onSignOutOrExitDemo,
                                        onOpenNavCustomizer = { navController.navigate(Routes.NAV_CUSTOMIZER) },
                                        onRebuildSummaries = { viewModel.rebuildAllSummaries() }
                                    )
                                }

                                composable(Routes.IMPORT_EXPORT) {
                                    ImportExportScreen(
                                        state = state,
                                        onImportCommitted = { goals, recs, existingIds ->
                                            viewModel.importValidatedData(goals, recs, existingIds)
                                        },
                                        onFeedback = { msg ->
                                            uiScope.launch { snackbarHostState.showSnackbar(msg) }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                if (showGoalEditor) {
                    GoalEditorDialog(
                        initialGoal = editingGoal,
                        defaultSortOrder = state.goals.size,
                        todayDate = state.todayDate,
                        onDismiss = { showGoalEditor = false },
                        onSave = { g ->
                            viewModel.saveGoal(g)
                            showGoalEditor = false
                        }
                    )
                }

                if (showTaskEditor) {
                    TaskEditorDialog(
                        initialTask = editingTask,
                        goals = state.goals,
                        todayDate = state.todayDate,
                        onDismiss = { showTaskEditor = false },
                        onSave = { t ->
                            viewModel.saveTask(t)
                            showTaskEditor = false
                        }
                    )
                }
            }
        }
    }
}
