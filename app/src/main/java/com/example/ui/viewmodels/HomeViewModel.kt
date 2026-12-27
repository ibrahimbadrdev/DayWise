package com.example.ui.viewmodels

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.DayWiseDataRepository
import com.example.domain.DateUtils
import com.example.domain.Expense
import com.example.domain.HabitWithStats
import com.example.domain.UserPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class HomeUiState(
    val isReady: Boolean = false,
    val preferences: UserPreferences = UserPreferences(),
    val todayKey: String = DateUtils.todayKey(),
    val habits: List<HabitWithStats> = emptyList(),
    val todayCompletedCount: Int = 0,
    val todayTotalHabits: Int = 0,
    val todayProgress: Float = 0f,
    val bestOverallStreak: Int = 0,
    val todayExpensesPreview: List<Expense> = emptyList(),
    val todaySpent: Double = 0.0,
    val budgetRatio: Float = 0f,
    val hasSyncError: Boolean = false,
    val hasSaveError: Boolean = false
)

private data class WidgetSummaryKey(
    val dayKey: String,
    val completedToday: Int,
    val totalHabits: Int,
    val spentToday: Double
)

class HomeViewModel(
    private val userId: String,
    private val repository: DayWiseDataRepository,
    initialPreferences: UserPreferences = UserPreferences()
) : ViewModel() {

    private val hasSyncError = MutableStateFlow(false)
    private val hasSaveError = MutableStateFlow(false)
    private var lastSyncedWidgetSummary: WidgetSummaryKey? = null

    private val todayKey = DateUtils.todayKey()
    private val currentMonthBounds = DateUtils.monthBounds(DateUtils.monthKeyFromDayKey(todayKey))

    private val habitsFlow = repository.observeHabits(userId)
        .catchSyncError("users/$userId/habits", emptyList(), hasSyncError)

    private val logsFlow = repository.observeHabitLogs(userId)
        .catchSyncError("users/$userId/habit_logs", emptyList(), hasSyncError)

    // Home only needs expenses from the current month (for today's spending preview and monthly budget warning)
    private val currentMonthExpensesFlow = repository.observeExpensesInRange(
        uid = userId,
        startDayKey = currentMonthBounds.first,
        endDayKey = currentMonthBounds.second
    ).catchSyncError("users/$userId/expenses", emptyList(), hasSyncError)

    private val prefsFlow = repository.observePreferences(userId)
        .catchSyncError("users/$userId/settings/preferences", null, hasSyncError)

    private val dataFlow = combine(
        habitsFlow,
        logsFlow,
        currentMonthExpensesFlow,
        prefsFlow
    ) { habits, logs, monthExpenses, remotePrefs ->
        val prefs = remotePrefs ?: initialPreferences
        val daysByHabit = logs
            .groupBy { it.habitId }
            .mapValues { (_, items) -> items.mapTo(mutableSetOf()) { it.dayKey } }

        val habitsWithStats = habits.map { habit ->
            val completedDays = daysByHabit[habit.id].orEmpty()
            HabitWithStats(
                habit = habit,
                isCompletedOnSelectedDay = todayKey in completedDays,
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

        val todayExpenses = monthExpenses.filter { it.dayKey == todayKey }
        val todaySpent = todayExpenses.sumOf { it.amount }
        val currentMonthSpent = monthExpenses.sumOf { it.amount }
        val budgetRatio = if (prefs.monthlyBudget > 0.0) {
            (currentMonthSpent / prefs.monthlyBudget).toFloat()
        } else {
            0f
        }

        HomeUiState(
            isReady = true,
            preferences = prefs,
            todayKey = todayKey,
            habits = habitsWithStats,
            todayCompletedCount = todayDone,
            todayTotalHabits = todayTotal,
            todayProgress = todayProgress,
            bestOverallStreak = bestOverallStreak,
            todayExpensesPreview = todayExpenses.take(5),
            todaySpent = todaySpent,
            budgetRatio = budgetRatio
        )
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

    val uiState: StateFlow<HomeUiState> = combine(
        dataFlow,
        hasSyncError,
        hasSaveError
    ) { state, syncErr, saveErr ->
        state.copy(hasSyncError = syncErr, hasSaveError = saveErr)
    }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HomeUiState(preferences = initialPreferences)
        )

    fun toggleHabit(habitId: String) {
        val currentlyCompleted = uiState.value.habits
            .find { it.habit.id == habitId }
            ?.isCompletedToday == true
        viewModelScope.launch {
            val result = repository.toggleHabitCompletion(habitId, todayKey, currentlyCompleted)
            if (result.isFailure) hasSaveError.value = true
        }
    }

    fun dismissErrors() {
        hasSyncError.value = false
        hasSaveError.value = false
    }
}
