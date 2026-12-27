package com.example.ui.viewmodels

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.DayWiseDataRepository
import com.example.domain.CalendarDayCell
import com.example.domain.DateUtils
import com.example.domain.Habit
import com.example.domain.HabitWithStats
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
data class HabitsUiState(
    val isReady: Boolean = false,
    val preferences: UserPreferences = UserPreferences(),
    val todayKey: String = DateUtils.todayKey(),
    val selectedHabitDayKey: String = DateUtils.todayKey(),
    val selectedHabitMonthKey: String = DateUtils.currentMonthKey(),
    val habits: List<HabitWithStats> = emptyList(),
    val doneOnSelectedDayCount: Int = 0,
    val calendarCells: List<CalendarDayCell> = emptyList(),
    val hasSyncError: Boolean = false,
    val hasSaveError: Boolean = false
)

private data class HabitSelection(
    val selectedDayKey: String = DateUtils.todayKey(),
    val selectedMonthKey: String = DateUtils.currentMonthKey()
)

class HabitsViewModel(
    private val userId: String,
    private val repository: DayWiseDataRepository,
    initialPreferences: UserPreferences = UserPreferences()
) : ViewModel() {

    private val selection = MutableStateFlow(HabitSelection())
    private val hasSyncError = MutableStateFlow(false)
    private val hasSaveError = MutableStateFlow(false)

    private val habitsFlow = repository.observeHabits(userId)
        .catchSyncError("users/$userId/habits", emptyList(), hasSyncError)

    private val logsFlow = repository.observeHabitLogs(userId)
        .catchSyncError("users/$userId/habit_logs", emptyList(), hasSyncError)

    private val prefsFlow = repository.observePreferences(userId)
        .catchSyncError("users/$userId/settings/preferences", null, hasSyncError)

    private val dataFlow = combine(
        habitsFlow,
        logsFlow,
        prefsFlow,
        selection
    ) { habits, logs, remotePrefs, sel ->
        val prefs = remotePrefs ?: initialPreferences
        val todayKey = DateUtils.todayKey()
        val lang = prefs.language.code

        val daysByHabit = logs
            .groupBy { it.habitId }
            .mapValues { (_, items) -> items.mapTo(mutableSetOf()) { it.dayKey } }

        val validHabitIds = habits.mapTo(mutableSetOf()) { it.id }
        val completionsByDay = logs
            .filter { it.habitId in validHabitIds }
            .groupingBy { it.dayKey }
            .eachCount()

        val habitsWithStats = habits.map { habit ->
            val completedDays = daysByHabit[habit.id].orEmpty()
            HabitWithStats(
                habit = habit,
                isCompletedOnSelectedDay = sel.selectedDayKey in completedDays,
                isCompletedToday = todayKey in completedDays,
                currentStreak = DateUtils.calculateCurrentStreak(completedDays, todayKey),
                bestStreak = DateUtils.calculateBestStreak(completedDays),
                completedDaysSet = completedDays
            )
        }

        val calendarCells = DateUtils.buildMonthCalendar(
            monthKey = sel.selectedMonthKey,
            todayKey = todayKey,
            languageCode = lang,
            totalHabits = habitsWithStats.size,
            completionsByDay = completionsByDay
        )

        HabitsUiState(
            isReady = true,
            preferences = prefs,
            todayKey = todayKey,
            selectedHabitDayKey = sel.selectedDayKey,
            selectedHabitMonthKey = sel.selectedMonthKey,
            habits = habitsWithStats,
            doneOnSelectedDayCount = habitsWithStats.count { it.isCompletedOnSelectedDay },
            calendarCells = calendarCells
        )
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()

    val uiState: StateFlow<HabitsUiState> = combine(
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
            initialValue = HabitsUiState(preferences = initialPreferences)
        )

    fun selectDay(dayKey: String) {
        selection.value = HabitSelection(
            selectedDayKey = dayKey,
            selectedMonthKey = DateUtils.monthKeyFromDayKey(dayKey)
        )
    }

    fun shiftMonth(offset: Int) {
        val current = selection.value
        selection.value = current.copy(selectedMonthKey = DateUtils.shiftMonth(current.selectedMonthKey, offset))
    }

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

    fun dismissErrors() {
        hasSyncError.value = false
        hasSaveError.value = false
    }
}
