package com.example.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.remote.DayWiseFirestoreRepository
import com.example.data.remote.OperationType
import com.example.data.remote.logFirestoreError
import com.example.domain.AppLanguage
import com.example.domain.CalendarDayCell
import com.example.domain.CategoryTotal
import com.example.domain.CurrencyOption
import com.example.domain.DateUtils
import com.example.domain.DayCompletionPoint
import com.example.domain.DayExpenseGroup
import com.example.domain.Expense
import com.example.domain.ExpenseCategory
import com.example.domain.Habit
import com.example.domain.HabitLog
import com.example.domain.HabitWithStats
import com.example.domain.StatsPeriod
import com.example.domain.ThemeMode
import com.example.domain.UserPreferences
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class DayWiseUiState(
    val isReady: Boolean = false,
    val preferences: UserPreferences = UserPreferences(),
    val todayKey: String = DateUtils.todayKey(),
    val yesterdayKey: String = DateUtils.shiftDay(DateUtils.todayKey(), -1),
    val selectedHabitDayKey: String = DateUtils.todayKey(),
    val selectedHabitMonthKey: String = DateUtils.currentMonthKey(),
    val selectedExpenseMonthKey: String = DateUtils.currentMonthKey(),
    val statsPeriod: StatsPeriod = StatsPeriod.WEEK,

    // Sync & error state
    val hasSyncError: Boolean = false,
    val hasSaveError: Boolean = false,

    // Habits
    val habits: List<HabitWithStats> = emptyList(),
    val todayCompletedCount: Int = 0,
    val doneOnSelectedDayCount: Int = 0,
    val todayTotalHabits: Int = 0,
    val todayProgress: Float = 0f,
    val bestOverallStreak: Int = 0,
    val activeStreaksCount: Int = 0,
    val calendarCells: List<CalendarDayCell> = emptyList(),

    // Expenses
    val todayExpenses: List<Expense> = emptyList(),
    val todayExpensesPreview: List<Expense> = emptyList(),
    val todaySpent: Double = 0.0,
    val monthExpensesGrouped: List<DayExpenseGroup> = emptyList(),
    val currentMonthSpent: Double = 0.0,
    val selectedMonthSpent: Double = 0.0,
    val budgetRatio: Float = 0f,

    // Stats
    val habitChartPoints: List<DayCompletionPoint> = emptyList(),
    val avgCompletionRatio: Float = 0f,
    val periodCompletionsCount: Int = 0,
    val categoryTotals: List<CategoryTotal> = emptyList(),
    val periodSpentTotal: Double = 0.0
)

private data class SelectionState(
    val selectedHabitDayKey: String = DateUtils.todayKey(),
    val selectedHabitMonthKey: String = DateUtils.currentMonthKey(),
    val selectedExpenseMonthKey: String = DateUtils.currentMonthKey(),
    val statsPeriod: StatsPeriod = StatsPeriod.WEEK
)

class DayWiseViewModel(
    private val userId: String,
    private val repository: DayWiseFirestoreRepository,
    initialPreferences: UserPreferences = UserPreferences()
) : ViewModel() {

    private val selection = MutableStateFlow(SelectionState())
    private val hasSyncError = MutableStateFlow(false)
    private val hasSaveError = MutableStateFlow(false)

    private fun <T> FlowWithErrorHandling(
        path: String,
        flow: kotlinx.coroutines.flow.Flow<T>,
        fallback: T
    ): kotlinx.coroutines.flow.Flow<T> = flow
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError != null) {
                logFirestoreError(firestoreError, OperationType.LIST, path)
                hasSyncError.value = true
                emit(fallback)
            } else if (error is CancellationException) {
                throw error
            } else {
                logFirestoreError(error, OperationType.LIST, path)
                hasSyncError.value = true
                emit(fallback)
            }
        }

    private val habitsFlow = FlowWithErrorHandling(
        path = "users/$userId/habits",
        flow = repository.observeHabits(userId),
        fallback = emptyList()
    )

    private val habitLogsFlow = FlowWithErrorHandling(
        path = "users/$userId/habit_logs",
        flow = repository.observeHabitLogs(userId),
        fallback = emptyList()
    )

    private val expensesFlow = FlowWithErrorHandling(
        path = "users/$userId/expenses",
        flow = repository.observeExpenses(userId),
        fallback = emptyList()
    )

    private val cloudPrefsFlow = FlowWithErrorHandling<UserPreferences?>(
        path = "users/$userId/settings/preferences",
        flow = repository.observePreferences(userId),
        fallback = null
    )
        .onEach { remotePrefs ->
            if (remotePrefs != null) {
                repository.ensureLocalPreferencesMirrored(remotePrefs)
            }
        }

    private data class WidgetSummaryKey(
        val dayKey: String,
        val completedToday: Int,
        val totalHabits: Int,
        val spentToday: Double
    )

    private var lastSyncedWidgetSummary: WidgetSummaryKey? = null

    private val dataFlow = combine(
        habitsFlow,
        habitLogsFlow,
        expensesFlow,
        cloudPrefsFlow,
        selection
    ) { habits, logs, expenses, remotePrefs, sel ->
        val prefs = remotePrefs ?: initialPreferences
        buildUiState(habits, logs, expenses, prefs, sel)
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .onEach { state ->
            val key = WidgetSummaryKey(
                dayKey = state.todayKey,
                completedToday = state.todayCompletedCount,
                totalHabits = state.todayTotalHabits,
                spentToday = state.todaySpent
            )
            if (key != lastSyncedWidgetSummary) {
                lastSyncedWidgetSummary = key
                repository.syncWidgetSummary(
                    dayKey = key.dayKey,
                    completedToday = key.completedToday,
                    totalHabits = key.totalHabits,
                    spentToday = key.spentToday
                )
            }
        }

    val uiState: StateFlow<DayWiseUiState> = combine(
        dataFlow,
        hasSyncError,
        hasSaveError
    ) { state, syncErr, saveErr ->
        state.copy(
            hasSyncError = syncErr,
            hasSaveError = saveErr
        )
    }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = DayWiseUiState(
                isReady = false,
                preferences = initialPreferences
            )
        )

    private fun buildUiState(
        habits: List<Habit>,
        logs: List<HabitLog>,
        expenses: List<Expense>,
        prefs: UserPreferences,
        sel: SelectionState
    ): DayWiseUiState {
        val todayKey = DateUtils.todayKey()
        val currentMonthKey = DateUtils.currentMonthKey()
        val lang = prefs.language.code

        val daysByHabit: Map<String, Set<String>> = logs
            .groupBy { it.habitId }
            .mapValues { (_, items) -> items.mapTo(mutableSetOf()) { it.dayKey } }

        val validHabitIds = habits.mapTo(mutableSetOf()) { it.id }
        val completionsByDay: Map<String, Int> = logs
            .filter { it.habitId in validHabitIds }
            .groupingBy { it.dayKey }
            .eachCount()

        val habitsWithStats = habits.map { habit ->
            val completedDays = daysByHabit[habit.id].orEmpty()
            HabitWithStats(
                habit = habit,
                isCompletedOnSelectedDay = sel.selectedHabitDayKey in completedDays,
                isCompletedToday = todayKey in completedDays,
                currentStreak = DateUtils.calculateCurrentStreak(completedDays, todayKey),
                bestStreak = DateUtils.calculateBestStreak(completedDays),
                completedDaysSet = completedDays
            )
        }

        val todayTotal = habitsWithStats.size
        val todayDone = habitsWithStats.count { it.isCompletedToday }
        val doneOnSelectedDay = habitsWithStats.count { it.isCompletedOnSelectedDay }
        val todayProgress = if (todayTotal > 0) todayDone.toFloat() / todayTotal else 0f
        val bestOverallStreak = habitsWithStats.maxOfOrNull { it.bestStreak } ?: 0
        val activeStreaksCount = habitsWithStats.count { it.currentStreak > 0 }
        val yesterdayKey = DateUtils.shiftDay(todayKey, -1)

        val calendarCells = DateUtils.buildMonthCalendar(
            monthKey = sel.selectedHabitMonthKey,
            todayKey = todayKey,
            languageCode = lang,
            totalHabits = todayTotal,
            completionsByDay = completionsByDay
        )

        val todayExpenses = expenses.filter { it.dayKey == todayKey }
        val todayExpensesPreview = todayExpenses.take(5)
        val todaySpent = todayExpenses.sumOf { it.amount }

        val currentMonthSpent = expenses
            .filter { DateUtils.monthKeyFromDayKey(it.dayKey) == currentMonthKey }
            .sumOf { it.amount }

        val selectedMonthExpenses = expenses
            .filter { DateUtils.monthKeyFromDayKey(it.dayKey) == sel.selectedExpenseMonthKey }
        val selectedMonthSpent = selectedMonthExpenses.sumOf { it.amount }

        val monthExpensesGrouped = selectedMonthExpenses
            .groupBy { it.dayKey }
            .toSortedMap(compareByDescending { it })
            .map { (dayKey, items) ->
                DayExpenseGroup(
                    dayKey = dayKey,
                    totalAmount = items.sumOf { it.amount },
                    expenses = items.sortedByDescending { it.timestampMillis }
                )
            }

        val budgetRatio = if (prefs.monthlyBudget > 0.0) {
            (currentMonthSpent / prefs.monthlyBudget).toFloat()
        } else {
            0f
        }

        val periodDays = DateUtils.lastNDays(sel.statsPeriod.days, todayKey)
        val periodDaysSet = periodDays.toSet()

        val habitChartPoints = periodDays.mapIndexed { idx, dayKey ->
            val completed = completionsByDay[dayKey] ?: 0
            val ratio = if (todayTotal > 0) (completed.toFloat() / todayTotal).coerceIn(0f, 1f) else 0f
            val label = if (sel.statsPeriod == StatsPeriod.WEEK) {
                DateUtils.formatDayOfWeekShort(dayKey, lang)
            } else {
                if (idx % 5 == 0 || idx == periodDays.lastIndex) {
                    dayKey.substring(8, 10).toIntOrNull()?.toString().orEmpty()
                } else {
                    ""
                }
            }
            DayCompletionPoint(
                dayKey = dayKey,
                label = label,
                ratio = ratio,
                completedCount = completed,
                totalCount = todayTotal
            )
        }

        val periodCompletionsCount = logs.count { it.habitId in validHabitIds && it.dayKey in periodDaysSet }
        val avgCompletionRatio = if (todayTotal > 0 && habitChartPoints.isNotEmpty()) {
            habitChartPoints.map { it.ratio }.average().toFloat()
        } else {
            0f
        }

        val periodExpenses = expenses.filter { it.dayKey in periodDaysSet }
        val periodSpentTotal = periodExpenses.sumOf { it.amount }
        val categoryTotals = periodExpenses
            .groupBy { ExpenseCategory.fromKey(it.categoryKey) }
            .map { (cat, items) ->
                val sum = items.sumOf { it.amount }
                CategoryTotal(
                    category = cat,
                    amount = sum,
                    percentage = if (periodSpentTotal > 0.0) (sum / periodSpentTotal).toFloat() else 0f
                )
            }
            .sortedByDescending { it.amount }

        return DayWiseUiState(
            isReady = true,
            preferences = prefs,
            todayKey = todayKey,
            yesterdayKey = yesterdayKey,
            selectedHabitDayKey = sel.selectedHabitDayKey,
            selectedHabitMonthKey = sel.selectedHabitMonthKey,
            selectedExpenseMonthKey = sel.selectedExpenseMonthKey,
            statsPeriod = sel.statsPeriod,
            habits = habitsWithStats,
            todayCompletedCount = todayDone,
            doneOnSelectedDayCount = doneOnSelectedDay,
            todayTotalHabits = todayTotal,
            todayProgress = todayProgress,
            bestOverallStreak = bestOverallStreak,
            activeStreaksCount = activeStreaksCount,
            calendarCells = calendarCells,
            todayExpenses = todayExpenses,
            todayExpensesPreview = todayExpensesPreview,
            todaySpent = todaySpent,
            monthExpensesGrouped = monthExpensesGrouped,
            currentMonthSpent = currentMonthSpent,
            selectedMonthSpent = selectedMonthSpent,
            budgetRatio = budgetRatio,
            habitChartPoints = habitChartPoints,
            avgCompletionRatio = avgCompletionRatio,
            periodCompletionsCount = periodCompletionsCount,
            categoryTotals = categoryTotals,
            periodSpentTotal = periodSpentTotal
        )
    }

    fun dismissErrors() {
        hasSyncError.value = false
        hasSaveError.value = false
    }

    // Selection actions
    fun selectHabitDay(dayKey: String) {
        val monthKey = DateUtils.monthKeyFromDayKey(dayKey)
        selection.value = selection.value.copy(
            selectedHabitDayKey = dayKey,
            selectedHabitMonthKey = monthKey
        )
    }

    fun shiftHabitMonth(offset: Int) {
        val nextMonth = DateUtils.shiftMonth(selection.value.selectedHabitMonthKey, offset)
        selection.value = selection.value.copy(selectedHabitMonthKey = nextMonth)
    }

    fun shiftExpenseMonth(offset: Int) {
        val nextMonth = DateUtils.shiftMonth(selection.value.selectedExpenseMonthKey, offset)
        selection.value = selection.value.copy(selectedExpenseMonthKey = nextMonth)
    }

    fun selectStatsPeriod(period: StatsPeriod) {
        selection.value = selection.value.copy(statsPeriod = period)
    }

    // Habit mutations
    fun toggleHabit(habitId: String, dayKey: String) {
        val currentlyCompleted = uiState.value.habits
            .find { it.habit.id == habitId }
            ?.completedDaysSet
            ?.contains(dayKey) == true
        viewModelScope.launch {
            val result = repository.toggleHabitCompletion(habitId, dayKey, currentlyCompleted)
            if (result.isFailure) hasSaveError.value = true
        }
    }

    fun saveHabit(
        existing: Habit?,
        title: String,
        note: String,
        iconName: String,
        targetDaysPerWeek: Int
    ) {
        viewModelScope.launch {
            val result = if (existing == null) {
                repository.createHabit(
                    title = title,
                    note = note,
                    iconName = iconName,
                    targetDaysPerWeek = targetDaysPerWeek,
                    todayKey = DateUtils.todayKey()
                )
            } else {
                repository.updateHabit(
                    existing = existing,
                    title = title,
                    note = note,
                    iconName = iconName,
                    targetDaysPerWeek = targetDaysPerWeek
                )
            }
            if (result.isFailure) hasSaveError.value = true
        }
    }

    fun deleteHabit(habit: Habit) {
        viewModelScope.launch {
            val result = repository.deleteHabit(habit)
            if (result.isFailure) hasSaveError.value = true
        }
    }

    // Expense mutations
    fun saveExpense(
        existing: Expense?,
        amount: Double,
        categoryKey: String,
        note: String,
        dayKey: String
    ) {
        viewModelScope.launch {
            val result = repository.saveExpense(
                existing = existing,
                amount = amount,
                categoryKey = categoryKey,
                note = note,
                dayKey = dayKey
            )
            if (result.isFailure) {
                hasSaveError.value = true
            } else {
                val targetMonth = DateUtils.monthKeyFromDayKey(dayKey)
                if (selection.value.selectedExpenseMonthKey != targetMonth) {
                    selection.value = selection.value.copy(selectedExpenseMonthKey = targetMonth)
                }
            }
        }
    }

    fun deleteExpense(expense: Expense) {
        viewModelScope.launch {
            val result = repository.deleteExpense(expense)
            if (result.isFailure) hasSaveError.value = true
        }
    }

    // Settings mutations
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            val result = repository.updatePreferences(uiState.value.preferences, themeMode = mode)
            if (result.isFailure) hasSaveError.value = true
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            val result = repository.updatePreferences(uiState.value.preferences, language = language)
            if (result.isFailure) hasSaveError.value = true
        }
    }

    fun setCurrency(currency: CurrencyOption) {
        viewModelScope.launch {
            val result = repository.updatePreferences(uiState.value.preferences, currency = currency)
            if (result.isFailure) hasSaveError.value = true
        }
    }

    fun setMonthlyBudget(amount: Double) {
        viewModelScope.launch {
            val result = repository.updatePreferences(uiState.value.preferences, monthlyBudget = amount)
            if (result.isFailure) hasSaveError.value = true
        }
    }

    fun resetAllData() {
        viewModelScope.launch {
            val result = repository.resetAllData()
            if (result.isFailure) hasSaveError.value = true
        }
    }
}

class DayWiseViewModelFactory(
    private val userId: String,
    private val repository: DayWiseFirestoreRepository,
    private val initialPreferences: UserPreferences
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(DayWiseViewModel::class.java)) {
            return DayWiseViewModel(userId, repository, initialPreferences) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
