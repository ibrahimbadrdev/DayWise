package com.example.ui.viewmodels

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.DayWiseDataRepository
import com.example.domain.DateUtils
import com.example.domain.DayExpenseGroup
import com.example.domain.Expense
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
import kotlinx.coroutines.launch

@Immutable
data class ExpensesUiState(
    val isReady: Boolean = false,
    val preferences: UserPreferences = UserPreferences(),
    val todayKey: String = DateUtils.todayKey(),
    val yesterdayKey: String = DateUtils.shiftDay(DateUtils.todayKey(), -1),
    val selectedExpenseMonthKey: String = DateUtils.currentMonthKey(),
    val monthExpensesGrouped: List<DayExpenseGroup> = emptyList(),
    val currentMonthSpent: Double = 0.0,
    val selectedMonthSpent: Double = 0.0,
    val budgetRatio: Float = 0f,
    val hasSyncError: Boolean = false,
    val hasSaveError: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class ExpensesViewModel(
    private val userId: String,
    private val repository: DayWiseDataRepository,
    initialPreferences: UserPreferences = UserPreferences()
) : ViewModel() {

    private val selectedMonthKey = MutableStateFlow(DateUtils.currentMonthKey())
    private val hasSyncError = MutableStateFlow(false)
    private val hasSaveError = MutableStateFlow(false)

    private val currentMonthKey = DateUtils.currentMonthKey()
    private val currentMonthBounds = DateUtils.monthBounds(currentMonthKey)

    private val currentMonthExpensesFlow = repository.observeExpensesInRange(
        uid = userId,
        startDayKey = currentMonthBounds.first,
        endDayKey = currentMonthBounds.second
    ).catchSyncError("users/$userId/expenses", emptyList(), hasSyncError)

    // Load only the visible month when browsing expense history
    private val selectedMonthExpensesFlow = selectedMonthKey
        .flatMapLatest { monthKey ->
            if (monthKey == currentMonthKey) {
                currentMonthExpensesFlow
            } else {
                val bounds = DateUtils.monthBounds(monthKey)
                repository.observeExpensesInRange(userId, bounds.first, bounds.second)
                    .catchSyncError("users/$userId/expenses", emptyList(), hasSyncError)
            }
        }

    private val prefsFlow = repository.observePreferences(userId)
        .catchSyncError("users/$userId/settings/preferences", null, hasSyncError)

    private val dataFlow = combine(
        selectedMonthExpensesFlow,
        currentMonthExpensesFlow,
        prefsFlow,
        selectedMonthKey
    ) { selectedExpenses, currentMonthExpenses, remotePrefs, monthKey ->
        val prefs = remotePrefs ?: initialPreferences
        val todayKey = DateUtils.todayKey()
        val yesterdayKey = DateUtils.shiftDay(todayKey, -1)

        val currentMonthSpent = currentMonthExpenses.sumOf { it.amount }
        val selectedMonthSpent = selectedExpenses.sumOf { it.amount }
        val grouped = selectedExpenses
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

        ExpensesUiState(
            isReady = true,
            preferences = prefs,
            todayKey = todayKey,
            yesterdayKey = yesterdayKey,
            selectedExpenseMonthKey = monthKey,
            monthExpensesGrouped = grouped,
            currentMonthSpent = currentMonthSpent,
            selectedMonthSpent = selectedMonthSpent,
            budgetRatio = budgetRatio
        )
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()

    val uiState: StateFlow<ExpensesUiState> = combine(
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
            initialValue = ExpensesUiState(preferences = initialPreferences)
        )

    fun shiftMonth(offset: Int) {
        selectedMonthKey.value = DateUtils.shiftMonth(selectedMonthKey.value, offset)
    }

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
                if (selectedMonthKey.value != targetMonth) {
                    selectedMonthKey.value = targetMonth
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

    fun dismissErrors() {
        hasSyncError.value = false
        hasSaveError.value = false
    }
}
