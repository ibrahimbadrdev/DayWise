package com.example.data.repository

import com.example.data.local.CategoryTotalRow
import com.example.data.local.DayCompletionCountRow
import com.example.data.local.DayTotalRow
import com.example.data.local.ExpenseDao
import com.example.data.local.ExpenseEntity
import com.example.data.local.HabitDao
import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import com.example.data.local.PreferencesRepository
import com.example.domain.AppLanguage
import com.example.domain.CurrencyOption
import com.example.domain.ThemeMode
import com.example.domain.UserPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn

class DayWiseRepository(
    private val habitDao: HabitDao,
    private val expenseDao: ExpenseDao,
    private val preferencesRepository: PreferencesRepository,
    private val onDataChanged: (suspend () -> Unit)? = null
) {
    val habits: Flow<List<HabitEntity>> = habitDao.observeAllHabits().flowOn(Dispatchers.IO)
    val habitLogs: Flow<List<HabitLogEntity>> = habitDao.observeAllLogs().flowOn(Dispatchers.IO)
    val expenses: Flow<List<ExpenseEntity>> = expenseDao.observeAllExpenses().flowOn(Dispatchers.IO)
    val userPreferences: Flow<UserPreferences> = preferencesRepository.userPreferences.flowOn(Dispatchers.IO)

    fun observeHabitLogsInRange(startDayKey: String, endDayKey: String): Flow<List<HabitLogEntity>> =
        habitDao.observeLogsInRange(startDayKey, endDayKey).flowOn(Dispatchers.IO)

    fun observeCompletionCountsByDay(
        startDayKey: String,
        endDayKey: String
    ): Flow<List<DayCompletionCountRow>> =
        habitDao.observeCompletionCountsByDay(startDayKey, endDayKey).flowOn(Dispatchers.IO)

    fun observeCompletionCountInRange(startDayKey: String, endDayKey: String): Flow<Int> =
        habitDao.observeCompletionCountInRange(startDayKey, endDayKey).flowOn(Dispatchers.IO)

    fun observeExpensesInRange(startDayKey: String, endDayKey: String): Flow<List<ExpenseEntity>> =
        expenseDao.observeExpensesInRange(startDayKey, endDayKey).flowOn(Dispatchers.IO)

    fun observeExpenseTotalInRange(startDayKey: String, endDayKey: String): Flow<Double> =
        expenseDao.observeTotalInRange(startDayKey, endDayKey).flowOn(Dispatchers.IO)

    fun observeDailyExpenseTotals(startDayKey: String, endDayKey: String): Flow<List<DayTotalRow>> =
        expenseDao.observeDailyTotalsInRange(startDayKey, endDayKey).flowOn(Dispatchers.IO)

    fun observeCategoryExpenseTotals(
        startDayKey: String,
        endDayKey: String
    ): Flow<List<CategoryTotalRow>> =
        expenseDao.observeCategoryTotalsInRange(startDayKey, endDayKey).flowOn(Dispatchers.IO)

    private suspend fun notifyChanged() {
        onDataChanged?.invoke()
    }

    suspend fun saveHabit(
        id: Long?,
        title: String,
        note: String,
        iconName: String,
        targetDaysPerWeek: Int,
        todayKey: String
    ) {
        if (id == null || id == 0L) {
            habitDao.insertHabit(
                HabitEntity(
                    title = title.trim(),
                    note = note.trim(),
                    iconName = iconName,
                    targetDaysPerWeek = targetDaysPerWeek.coerceIn(1, 7),
                    createdAtDayKey = todayKey
                )
            )
        } else {
            habitDao.updateHabit(
                HabitEntity(
                    id = id,
                    title = title.trim(),
                    note = note.trim(),
                    iconName = iconName,
                    targetDaysPerWeek = targetDaysPerWeek.coerceIn(1, 7),
                    createdAtDayKey = todayKey
                )
            )
        }
        notifyChanged()
    }

    suspend fun updateHabitPreservingCreatedDate(
        existing: HabitEntity,
        title: String,
        note: String,
        iconName: String,
        targetDaysPerWeek: Int
    ) {
        habitDao.updateHabit(
            existing.copy(
                title = title.trim(),
                note = note.trim(),
                iconName = iconName,
                targetDaysPerWeek = targetDaysPerWeek.coerceIn(1, 7)
            )
        )
        notifyChanged()
    }

    suspend fun deleteHabit(habit: HabitEntity) {
        habitDao.deleteHabit(habit)
        notifyChanged()
    }

    suspend fun toggleHabitCompletion(habitId: Long, dayKey: String) {
        val exists = habitDao.countLog(habitId, dayKey) > 0
        if (exists) {
            habitDao.deleteLog(habitId, dayKey)
        } else {
            habitDao.insertLog(HabitLogEntity(habitId = habitId, dayKey = dayKey))
        }
        notifyChanged()
    }

    suspend fun saveExpense(
        existing: ExpenseEntity?,
        amount: Double,
        categoryKey: String,
        note: String,
        dayKey: String
    ) {
        if (existing == null) {
            expenseDao.insertExpense(
                ExpenseEntity(
                    amount = amount,
                    categoryKey = categoryKey,
                    note = note.trim(),
                    dayKey = dayKey
                )
            )
        } else {
            expenseDao.updateExpense(
                existing.copy(
                    amount = amount,
                    categoryKey = categoryKey,
                    note = note.trim(),
                    dayKey = dayKey
                )
            )
        }
        notifyChanged()
    }

    suspend fun deleteExpense(expense: ExpenseEntity) {
        expenseDao.deleteExpense(expense)
        notifyChanged()
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        preferencesRepository.setThemeMode(mode)
        notifyChanged()
    }

    suspend fun setCurrency(currency: CurrencyOption) {
        preferencesRepository.setCurrency(currency)
        notifyChanged()
    }

    suspend fun setLanguage(language: AppLanguage) {
        preferencesRepository.setLanguage(language)
        notifyChanged()
    }

    suspend fun setMonthlyBudget(amount: Double) {
        preferencesRepository.setMonthlyBudget(amount)
    }

    suspend fun resetAllData() {
        habitDao.clearAllLogs()
        habitDao.clearAllHabits()
        expenseDao.clearAllExpenses()
        notifyChanged()
    }
}
