package com.example.ui.viewmodels

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.DayWiseDataRepository
import com.example.domain.CategoryTotal
import com.example.domain.DateUtils
import com.example.domain.DayCompletionPoint
import com.example.domain.ExpenseCategory
import com.example.domain.StatsPeriod
import com.example.domain.UserPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

@Immutable
data class StatsUiState(
    val isReady: Boolean = false,
    val preferences: UserPreferences = UserPreferences(),
    val statsPeriod: StatsPeriod = StatsPeriod.WEEK,
    val todayTotalHabits: Int = 0,
    val activeStreaksCount: Int = 0,
    val habitChartPoints: List<DayCompletionPoint> = emptyList(),
    val avgCompletionRatio: Float = 0f,
    val periodCompletionsCount: Int = 0,
    val categoryTotals: List<CategoryTotal> = emptyList(),
    val periodSpentTotal: Double = 0.0,
    val hasSyncError: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class StatsViewModel(
    private val userId: String,
    private val repository: DayWiseDataRepository,
    initialPreferences: UserPreferences = UserPreferences()
) : ViewModel() {

    private val statsPeriod = MutableStateFlow(StatsPeriod.WEEK)
    private val hasSyncError = MutableStateFlow(false)

    private val habitsFlow = repository.observeHabits(userId)
        .catchSyncError("users/$userId/habits", emptyList(), hasSyncError)

    private val logsFlow = repository.observeHabitLogs(userId)
        .catchSyncError("users/$userId/habit_logs", emptyList(), hasSyncError)

    private val periodExpensesFlow = statsPeriod
        .flatMapLatest { period ->
            val todayKey = DateUtils.todayKey()
            val startKey = DateUtils.shiftDay(todayKey, -(period.days - 1))
            repository.observeExpensesInRange(userId, startKey, todayKey)
                .catchSyncError("users/$userId/expenses", emptyList(), hasSyncError)
        }

    private val prefsFlow = repository.observePreferences(userId)
        .catchSyncError("users/$userId/settings/preferences", null, hasSyncError)

    private val dataFlow = combine(
        habitsFlow,
        logsFlow,
        periodExpensesFlow,
        prefsFlow,
        statsPeriod
    ) { habits, logs, periodExpenses, remotePrefs, period ->
        val prefs = remotePrefs ?: initialPreferences
        val todayKey = DateUtils.todayKey()
        val lang = prefs.language.code

        val validHabitIds = habits.mapTo(mutableSetOf()) { it.id }
        val daysByHabit = logs
            .filter { it.habitId in validHabitIds }
            .groupBy { it.habitId }
            .mapValues { (_, items) -> items.mapTo(mutableSetOf()) { it.dayKey } }

        val activeStreaksCount = habits.count { habit ->
            val days = daysByHabit[habit.id].orEmpty()
            DateUtils.calculateCurrentStreak(days, todayKey) > 0
        }

        val completionsByDay = logs
            .filter { it.habitId in validHabitIds }
            .groupingBy { it.dayKey }
            .eachCount()

        val totalHabits = habits.size
        val periodDays = DateUtils.lastNDays(period.days, todayKey)
        val periodDaysSet = periodDays.toSet()

        val chartPoints = periodDays.mapIndexed { idx, dayKey ->
            val completed = completionsByDay[dayKey] ?: 0
            val ratio = if (totalHabits > 0) (completed.toFloat() / totalHabits).coerceIn(0f, 1f) else 0f
            val label = if (period == StatsPeriod.WEEK) {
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
                totalCount = totalHabits
            )
        }

        val periodCompletionsCount = logs.count { it.habitId in validHabitIds && it.dayKey in periodDaysSet }
        val avgCompletionRatio = if (totalHabits > 0 && chartPoints.isNotEmpty()) {
            chartPoints.map { it.ratio }.average().toFloat()
        } else {
            0f
        }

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

        StatsUiState(
            isReady = true,
            preferences = prefs,
            statsPeriod = period,
            todayTotalHabits = totalHabits,
            activeStreaksCount = activeStreaksCount,
            habitChartPoints = chartPoints,
            avgCompletionRatio = avgCompletionRatio,
            periodCompletionsCount = periodCompletionsCount,
            categoryTotals = categoryTotals,
            periodSpentTotal = periodSpentTotal
        )
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()

    val uiState: StateFlow<StatsUiState> = combine(
        dataFlow,
        hasSyncError
    ) { state, syncErr ->
        state.copy(hasSyncError = syncErr)
    }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = StatsUiState(preferences = initialPreferences)
        )

    fun selectPeriod(period: StatsPeriod) {
        statsPeriod.value = period
    }

    fun dismissErrors() {
        hasSyncError.value = false
    }
}
