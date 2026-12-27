package com.example.data.repository

import com.example.domain.AppLanguage
import com.example.domain.CurrencyOption
import com.example.domain.Expense
import com.example.domain.Habit
import com.example.domain.HabitLog
import com.example.domain.ThemeMode
import com.example.domain.UserPreferences
import kotlinx.coroutines.flow.Flow

/**
 * Clean repository contract separating UI/ViewModels from the concrete storage implementation
 * (cloud-synced Firestore with offline cache today, keeping Room available for local-only cache).
 */
interface DayWiseDataRepository {
    fun observeHabits(uid: String): Flow<List<Habit>>
    fun observeHabitLogs(uid: String): Flow<List<HabitLog>>
    fun observeHabitLogsInRange(uid: String, startDayKey: String, endDayKey: String): Flow<List<HabitLog>>
    fun observeExpenses(uid: String): Flow<List<Expense>>
    fun observeExpensesInRange(uid: String, startDayKey: String, endDayKey: String): Flow<List<Expense>>
    fun observePreferences(uid: String): Flow<UserPreferences?>

    suspend fun createHabit(
        title: String,
        note: String,
        iconName: String,
        targetDaysPerWeek: Int,
        todayKey: String
    ): Result<Unit>

    suspend fun updateHabit(
        existing: Habit,
        title: String,
        note: String,
        iconName: String,
        targetDaysPerWeek: Int
    ): Result<Unit>

    suspend fun deleteHabit(habit: Habit): Result<Unit>

    suspend fun toggleHabitCompletion(
        habitId: String,
        dayKey: String,
        currentlyCompleted: Boolean
    ): Result<Unit>

    suspend fun saveExpense(
        existing: Expense?,
        amount: Double,
        categoryKey: String,
        note: String,
        dayKey: String
    ): Result<Unit>

    suspend fun deleteExpense(expense: Expense): Result<Unit>

    suspend fun updatePreferences(
        currentPrefs: UserPreferences,
        themeMode: ThemeMode = currentPrefs.themeMode,
        currency: CurrencyOption = currentPrefs.currency,
        language: AppLanguage = currentPrefs.language,
        monthlyBudget: Double = currentPrefs.monthlyBudget
    ): Result<Unit>

    suspend fun ensureLocalPreferencesMirrored(prefs: UserPreferences)

    suspend fun syncWidgetSummary(
        dayKey: String,
        completedToday: Int,
        totalHabits: Int,
        spentToday: Double
    )

    suspend fun resetAllData(): Result<Unit>
}
