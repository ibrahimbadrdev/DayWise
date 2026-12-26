package com.example.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.ExpenseEntity
import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import com.example.data.repository.DayWiseRepository
import com.example.domain.AppLanguage
import com.example.domain.CalendarDayCell
import com.example.domain.CategoryTotal
import com.example.domain.CurrencyOption
import com.example.domain.DateUtils
import com.example.domain.DayCompletionPoint
import com.example.domain.DayExpenseGroup
import com.example.domain.ExpenseCategory
import com.example.domain.HabitWithStats
import com.example.domain.StatsPeriod
import com.example.domain.ThemeMode
import com.example.domain.UserPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class DayWiseUiState(
    val isReady: Boolean = false,
    val preferences: UserPreferences = UserPreferences(),
    val todayKey: String = DateUtils.todayKey(),
    val selectedHabitDayKey: String = DateUtils.todayKey(),
    val selectedHabitMonthKey: String = DateUtils.currentMonthKey(),
    val selectedExpenseMonthKey: String = DateUtils.currentMonthKey(),
    val statsPeriod: StatsPeriod = StatsPeriod.WEEK,

    // Habits
    val habits: List<HabitWithStats> = emptyList(),
    val todayCompletedCount: Int = 0,
    val todayTotalHabits: Int = 0,
    val todayProgress: Float = 0f,
    val bestOverallStreak: Int = 0,
    val activeStreaksCount: Int = 0,
    val calendarCells: List<CalendarDayCell> = emptyList(),

    // Expenses
    val todayExpenses: List<ExpenseEntity> = emptyList(),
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
    private val repository: DayWiseRepository
) : ViewModel() {

    private val selection = MutableStateFlow(SelectionState())

    val uiState: StateFlow<DayWiseUiState> = combine(
        repository.habits,
        repository.habitLogs,
        repository.expenses,
        repository.userPreferences,
        selection
    ) { habits, logs, expenses, prefs, sel ->
        buildUiState(habits, logs, expenses, prefs, sel)
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = DayWiseUiState(isReady = false)
        )

    private fun buildUiState(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        expenses: List<ExpenseEntity>,
        prefs: UserPreferences,
        sel: SelectionState
    ): DayWiseUiState {
        val todayKey = DateUtils.todayKey()
        val currentMonthKey = DateUtils.currentMonthKey()
        val lang = prefs.language.code

        // Group logs by habitId and by dayKey
        val daysByHabit: Map<Long, Set<String>> = logs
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
        val todayProgress = if (todayTotal > 0) todayDone.toFloat() / todayTotal else 0f
        val bestOverallStreak = habitsWithStats.maxOfOrNull { it.bestStreak } ?: 0
        val activeStreaksCount = habitsWithStats.count { it.currentStreak > 0 }

        val calendarCells = DateUtils.buildMonthCalendar(
            monthKey = sel.selectedHabitMonthKey,
            todayKey = todayKey,
            languageCode = lang,
            totalHabits = todayTotal,
            completionsByDay = completionsByDay
        )

        // Expenses computations
        val todayExpenses = expenses.filter { it.dayKey == todayKey }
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

        // Stats computations
        val periodDays = DateUtils.lastNDays(sel.statsPeriod.days, todayKey)
        val periodDaysSet = periodDays.toSet()

        val habitChartPoints = periodDays.mapIndexed { idx, dayKey ->
            val completed = completionsByDay[dayKey] ?: 0
            val ratio = if (todayTotal > 0) (completed.toFloat() / todayTotal).coerceIn(0f, 1f) else 0f
            val label = if (sel.statsPeriod == StatsPeriod.WEEK) {
                DateUtils.formatDayOfWeekShort(dayKey, lang)
            } else {
                // Show sparse day labels on 30-day chart so axis never crowds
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
            selectedHabitDayKey = sel.selectedHabitDayKey,
            selectedHabitMonthKey = sel.selectedHabitMonthKey,
            selectedExpenseMonthKey = sel.selectedExpenseMonthKey,
            statsPeriod = sel.statsPeriod,
            habits = habitsWithStats,
            todayCompletedCount = todayDone,
            todayTotalHabits = todayTotal,
            todayProgress = todayProgress,
            bestOverallStreak = bestOverallStreak,
            activeStreaksCount = activeStreaksCount,
            calendarCells = calendarCells,
            todayExpenses = todayExpenses,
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
    fun toggleHabit(habitId: Long, dayKey: String) {
        viewModelScope.launch {
            repository.toggleHabitCompletion(habitId, dayKey)
        }
    }

    fun saveHabit(
        existing: HabitEntity?,
        title: String,
        note: String,
        iconName: String,
        targetDaysPerWeek: Int
    ) {
        viewModelScope.launch {
            if (existing == null) {
                repository.saveHabit(
                    id = null,
                    title = title,
                    note = note,
                    iconName = iconName,
                    targetDaysPerWeek = targetDaysPerWeek,
                    todayKey = DateUtils.todayKey()
                )
            } else {
                repository.updateHabitPreservingCreatedDate(
                    existing = existing,
                    title = title,
                    note = note,
                    iconName = iconName,
                    targetDaysPerWeek = targetDaysPerWeek
                )
            }
        }
    }

    fun deleteHabit(habit: HabitEntity) {
        viewModelScope.launch {
            repository.deleteHabit(habit)
        }
    }

    // Expense mutations
    fun saveExpense(
        existing: ExpenseEntity?,
        amount: Double,
        categoryKey: String,
        note: String,
        dayKey: String
    ) {
        viewModelScope.launch {
            repository.saveExpense(
                existing = existing,
                amount = amount,
                categoryKey = categoryKey,
                note = note,
                dayKey = dayKey
            )
            // Jump expense list to the month of the saved expense so the user immediately sees it
            val targetMonth = DateUtils.monthKeyFromDayKey(dayKey)
            if (selection.value.selectedExpenseMonthKey != targetMonth) {
                selection.value = selection.value.copy(selectedExpenseMonthKey = targetMonth)
            }
        }
    }

    fun deleteExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            repository.deleteExpense(expense)
        }
    }

    // Settings mutations
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { repository.setLanguage(language) }
    }

    fun setCurrency(currency: CurrencyOption) {
        viewModelScope.launch { repository.setCurrency(currency) }
    }

    fun setMonthlyBudget(amount: Double) {
        viewModelScope.launch { repository.setMonthlyBudget(amount) }
    }

    fun resetAllData() {
        viewModelScope.launch { repository.resetAllData() }
    }
}

class DayWiseViewModelFactory(
    private val repository: DayWiseRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(DayWiseViewModel::class.java)) {
            return DayWiseViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
