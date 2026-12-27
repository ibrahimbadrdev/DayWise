package com.example.ui

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.repository.DayWiseDataRepository
import com.example.domain.DateUtils
import com.example.domain.Expense
import com.example.domain.ExpenseCategory
import com.example.domain.FormatUtils
import com.example.domain.Habit
import com.example.domain.UserPreferences
import com.example.ui.components.BudgetEditDialog
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.ExpenseEditorSheet
import com.example.ui.components.FloatingBottomNavBar
import com.example.ui.components.HabitEditorSheet
import com.example.ui.components.LocalBottomBarInset
import com.example.ui.screens.ExpensesScreen
import com.example.ui.screens.HabitsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.viewmodels.ExpensesViewModel
import com.example.ui.viewmodels.HabitsViewModel
import com.example.ui.viewmodels.HomeViewModel
import com.example.ui.viewmodels.ScreenViewModelFactory
import com.example.ui.viewmodels.SettingsViewModel
import com.example.ui.viewmodels.StatsViewModel

enum class DayWiseDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home),
    HABITS("habits", R.string.nav_habits, Icons.Rounded.CheckCircle, Icons.Outlined.CheckCircle),
    EXPENSES("expenses", R.string.nav_expenses, Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    STATS("stats", R.string.nav_stats, Icons.Rounded.BarChart, Icons.Outlined.BarChart),
    SETTINGS("settings", R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings)
}

@Composable
fun DayWiseApp(
    userId: String,
    repository: DayWiseDataRepository,
    initialPreferences: UserPreferences,
    currentPreferences: UserPreferences,
    userDisplayName: String?,
    userEmail: String?,
    onSignOut: () -> Unit,
    openQuickAddExpense: Boolean = false,
    onConsumeQuickAddExpense: () -> Unit = {}
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: DayWiseDestination.HOME.route
    val snackbarHostState = remember { SnackbarHostState() }
    val syncErrorText = stringResource(R.string.sync_error_generic)
    val saveErrorText = stringResource(R.string.sync_error_save)
    val layoutDirection = LocalLayoutDirection.current
    val todayKey = remember { DateUtils.todayKey() }

    val vmFactory = remember(userId, repository) {
        ScreenViewModelFactory(userId, repository, initialPreferences)
    }

    // One dedicated ViewModel per screen; each screen route collects only its own StateFlow
    // so updates on one tab never trigger recomposition on unrelated tabs.
    val homeViewModel: HomeViewModel = viewModel(key = "${userId}_home", factory = vmFactory)
    val habitsViewModel: HabitsViewModel = viewModel(key = "${userId}_habits", factory = vmFactory)
    val expensesViewModel: ExpensesViewModel = viewModel(key = "${userId}_expenses", factory = vmFactory)
    val statsViewModel: StatsViewModel = viewModel(key = "${userId}_stats", factory = vmFactory)
    val settingsViewModel: SettingsViewModel = viewModel(key = "${userId}_settings", factory = vmFactory)

    // Keep the exact same smooth startup fade-in once Home data is ready
    val homeUiState by homeViewModel.uiState.collectAsStateWithLifecycle()

    // Shared modal state across screens
    var showHabitSheet by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<Habit?>(null) }
    var deletingHabit by remember { mutableStateOf<Habit?>(null) }

    var showExpenseSheet by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<Expense?>(null) }
    var deletingExpense by remember { mutableStateOf<Expense?>(null) }

    var showBudgetDialog by remember { mutableStateOf(false) }

    val navigateTo = remember(navController) {
        { destination: DayWiseDestination ->
            navController.navigate(destination.route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    LaunchedEffect(openQuickAddExpense) {
        if (openQuickAddExpense) {
            navigateTo(DayWiseDestination.EXPENSES)
            editingExpense = null
            showExpenseSheet = true
            onConsumeQuickAddExpense()
        }
    }

    val destinations = remember { DayWiseDestination.entries }

    AnimatedVisibility(
        visible = homeUiState.isReady,
        enter = fadeIn(animationSpec = tween(220))
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        FloatingBottomNavBar(
                            destinations = destinations,
                            currentRoute = currentRoute,
                            onSelect = navigateTo
                        )
                    }
                }
            ) { innerPadding ->
                val bottomInset = innerPadding.calculateBottomPadding()

                CompositionLocalProvider(LocalBottomBarInset provides bottomInset) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                top = innerPadding.calculateTopPadding(),
                                start = innerPadding.calculateStartPadding(layoutDirection),
                                end = innerPadding.calculateEndPadding(layoutDirection),
                                bottom = if (useRail) bottomInset else 0.dp
                            )
                    ) {
                        if (useRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                destinations.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateTo(dest) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = stringResource(dest.labelRes)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(dest.labelRes),
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1
                                            )
                                        },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primary,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        modifier = Modifier.testTag("rail_${dest.route}")
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            NavHost(
                                navController = navController,
                                startDestination = DayWiseDestination.HOME.route,
                                enterTransition = {
                                    fadeIn(animationSpec = tween(160, easing = FastOutSlowInEasing))
                                },
                                exitTransition = {
                                    fadeOut(animationSpec = tween(100, easing = FastOutSlowInEasing))
                                },
                                popEnterTransition = {
                                    fadeIn(animationSpec = tween(160, easing = FastOutSlowInEasing))
                                },
                                popExitTransition = {
                                    fadeOut(animationSpec = tween(100, easing = FastOutSlowInEasing))
                                },
                                modifier = Modifier.fillMaxSize()
                            ) {
                                composable(DayWiseDestination.HOME.route) {
                                    val state by homeViewModel.uiState.collectAsStateWithLifecycle()
                                    LaunchedEffect(state.hasSyncError, state.hasSaveError) {
                                        if (state.hasSaveError) {
                                            snackbarHostState.showSnackbar(saveErrorText)
                                            homeViewModel.dismissErrors()
                                        } else if (state.hasSyncError) {
                                            snackbarHostState.showSnackbar(syncErrorText)
                                            homeViewModel.dismissErrors()
                                        }
                                    }
                                    HomeScreen(
                                        uiState = state,
                                        onToggleHabit = homeViewModel::toggleHabit,
                                        onAddHabit = {
                                            editingHabit = null
                                            showHabitSheet = true
                                        },
                                        onAddExpense = {
                                            editingExpense = null
                                            showExpenseSheet = true
                                        },
                                        onNavigateToHabits = { navigateTo(DayWiseDestination.HABITS) },
                                        onNavigateToExpenses = { navigateTo(DayWiseDestination.EXPENSES) }
                                    )
                                }

                                composable(DayWiseDestination.HABITS.route) {
                                    val state by habitsViewModel.uiState.collectAsStateWithLifecycle()
                                    LaunchedEffect(state.hasSyncError, state.hasSaveError) {
                                        if (state.hasSaveError) {
                                            snackbarHostState.showSnackbar(saveErrorText)
                                            habitsViewModel.dismissErrors()
                                        } else if (state.hasSyncError) {
                                            snackbarHostState.showSnackbar(syncErrorText)
                                            habitsViewModel.dismissErrors()
                                        }
                                    }
                                    HabitsScreen(
                                        uiState = state,
                                        onSelectDay = habitsViewModel::selectDay,
                                        onShiftMonth = habitsViewModel::shiftMonth,
                                        onToggleHabit = habitsViewModel::toggleHabit,
                                        onAddHabit = {
                                            editingHabit = null
                                            showHabitSheet = true
                                        },
                                        onEditHabit = { habit ->
                                            editingHabit = habit
                                            showHabitSheet = true
                                        },
                                        onDeleteHabit = { habit -> deletingHabit = habit }
                                    )
                                }

                                composable(DayWiseDestination.EXPENSES.route) {
                                    val state by expensesViewModel.uiState.collectAsStateWithLifecycle()
                                    LaunchedEffect(state.hasSyncError, state.hasSaveError) {
                                        if (state.hasSaveError) {
                                            snackbarHostState.showSnackbar(saveErrorText)
                                            expensesViewModel.dismissErrors()
                                        } else if (state.hasSyncError) {
                                            snackbarHostState.showSnackbar(syncErrorText)
                                            expensesViewModel.dismissErrors()
                                        }
                                    }
                                    ExpensesScreen(
                                        uiState = state,
                                        onShiftMonth = expensesViewModel::shiftMonth,
                                        onAddExpense = {
                                            editingExpense = null
                                            showExpenseSheet = true
                                        },
                                        onEditExpense = { expense ->
                                            editingExpense = expense
                                            showExpenseSheet = true
                                        },
                                        onDeleteExpense = { expense -> deletingExpense = expense },
                                        onEditBudget = { showBudgetDialog = true }
                                    )
                                }

                                composable(DayWiseDestination.STATS.route) {
                                    val state by statsViewModel.uiState.collectAsStateWithLifecycle()
                                    LaunchedEffect(state.hasSyncError) {
                                        if (state.hasSyncError) {
                                            snackbarHostState.showSnackbar(syncErrorText)
                                            statsViewModel.dismissErrors()
                                        }
                                    }
                                    StatsScreen(
                                        uiState = state,
                                        onSelectPeriod = statsViewModel::selectPeriod
                                    )
                                }

                                composable(DayWiseDestination.SETTINGS.route) {
                                    val state by settingsViewModel.uiState.collectAsStateWithLifecycle()
                                    LaunchedEffect(state.hasSyncError, state.hasSaveError) {
                                        if (state.hasSaveError) {
                                            snackbarHostState.showSnackbar(saveErrorText)
                                            settingsViewModel.dismissErrors()
                                        } else if (state.hasSyncError) {
                                            snackbarHostState.showSnackbar(syncErrorText)
                                            settingsViewModel.dismissErrors()
                                        }
                                    }
                                    SettingsScreen(
                                        uiState = state,
                                        userDisplayName = userDisplayName,
                                        userEmail = userEmail,
                                        onSelectTheme = settingsViewModel::setThemeMode,
                                        onSelectLanguage = settingsViewModel::setLanguage,
                                        onSelectCurrency = settingsViewModel::setCurrency,
                                        onEditBudget = { showBudgetDialog = true },
                                        onResetAllData = settingsViewModel::resetAllData,
                                        onSignOut = onSignOut
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Shared Habit Add/Edit Sheet
    if (showHabitSheet) {
        HabitEditorSheet(
            existingHabit = editingHabit,
            onSave = { title, note, iconName, target ->
                habitsViewModel.saveHabit(editingHabit, title, note, iconName, target)
                showHabitSheet = false
                editingHabit = null
            },
            onDismiss = {
                showHabitSheet = false
                editingHabit = null
            }
        )
    }

    // Shared Expense Add/Edit Sheet
    if (showExpenseSheet) {
        ExpenseEditorSheet(
            existingExpense = editingExpense,
            initialDayKey = todayKey,
            currency = currentPreferences.currency,
            languageCode = currentPreferences.language.code,
            onSave = { amount, categoryKey, note, dayKey ->
                expensesViewModel.saveExpense(editingExpense, amount, categoryKey, note, dayKey)
                showExpenseSheet = false
                editingExpense = null
            },
            onDismiss = {
                showExpenseSheet = false
                editingExpense = null
            }
        )
    }

    // Shared Monthly Budget Dialog
    if (showBudgetDialog) {
        BudgetEditDialog(
            currentBudget = currentPreferences.monthlyBudget,
            currency = currentPreferences.currency,
            languageCode = currentPreferences.language.code,
            onSave = { amount ->
                settingsViewModel.setMonthlyBudget(amount)
                showBudgetDialog = false
            },
            onDismiss = { showBudgetDialog = false }
        )
    }

    // Delete Habit Confirmation
    deletingHabit?.let { habit ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.habits_delete_title),
            message = stringResource(R.string.habits_delete_message, habit.title),
            onConfirm = {
                habitsViewModel.deleteHabit(habit)
                deletingHabit = null
            },
            onDismiss = { deletingHabit = null }
        )
    }

    // Delete Expense Confirmation
    deletingExpense?.let { expense ->
        val amountText = remember(expense.amount, currentPreferences.currency, currentPreferences.language.code) {
            FormatUtils.formatAmount(
                expense.amount,
                currentPreferences.currency,
                currentPreferences.language.code
            )
        }
        val desc = expense.note.ifBlank {
            stringResource(ExpenseCategory.fromKey(expense.categoryKey).labelRes)
        }
        ConfirmDeleteDialog(
            title = stringResource(R.string.expenses_delete_title),
            message = stringResource(R.string.expenses_delete_message, desc, amountText),
            onConfirm = {
                expensesViewModel.deleteExpense(expense)
                deletingExpense = null
            },
            onDismiss = { deletingExpense = null }
        )
    }
}
