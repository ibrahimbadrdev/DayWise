package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.AppLanguage
import com.example.domain.CurrencyOption
import com.example.domain.DateUtils
import com.example.domain.ThemeMode
import com.example.domain.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dayWiseDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "daywise_preferences"
)

data class WidgetSummaryCache(
    val dayKey: String,
    val completedToday: Int,
    val totalHabits: Int,
    val spentToday: Double
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val CURRENCY_CODE = stringPreferencesKey("currency_code")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val MONTHLY_BUDGET = doublePreferencesKey("monthly_budget")

        // Lightweight widget cache synced from active user's cloud state
        val WIDGET_DAY_KEY = stringPreferencesKey("widget_day_key")
        val WIDGET_COMPLETED_TODAY = intPreferencesKey("widget_completed_today")
        val WIDGET_TOTAL_HABITS = intPreferencesKey("widget_total_habits")
        val WIDGET_SPENT_TODAY = doublePreferencesKey("widget_spent_today")
    }

    val userPreferences: Flow<UserPreferences> = context.dayWiseDataStore.data.map { prefs ->
        UserPreferences(
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
            currency = CurrencyOption.fromCode(prefs[Keys.CURRENCY_CODE]),
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE_CODE]),
            monthlyBudget = prefs[Keys.MONTHLY_BUDGET] ?: 0.0
        )
    }

    suspend fun saveAllPreferences(prefs: UserPreferences) {
        context.dayWiseDataStore.edit {
            it[Keys.THEME_MODE] = prefs.themeMode.key
            it[Keys.CURRENCY_CODE] = prefs.currency.code
            it[Keys.LANGUAGE_CODE] = prefs.language.code
            it[Keys.MONTHLY_BUDGET] = prefs.monthlyBudget.coerceAtLeast(0.0)
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dayWiseDataStore.edit { it[Keys.THEME_MODE] = mode.key }
    }

    suspend fun setCurrency(currency: CurrencyOption) {
        context.dayWiseDataStore.edit { it[Keys.CURRENCY_CODE] = currency.code }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dayWiseDataStore.edit { it[Keys.LANGUAGE_CODE] = language.code }
    }

    suspend fun setMonthlyBudget(amount: Double) {
        context.dayWiseDataStore.edit { it[Keys.MONTHLY_BUDGET] = amount.coerceAtLeast(0.0) }
    }

    suspend fun saveWidgetSummary(
        dayKey: String,
        completedToday: Int,
        totalHabits: Int,
        spentToday: Double
    ) {
        context.dayWiseDataStore.edit {
            it[Keys.WIDGET_DAY_KEY] = dayKey
            it[Keys.WIDGET_COMPLETED_TODAY] = completedToday.coerceAtLeast(0)
            it[Keys.WIDGET_TOTAL_HABITS] = totalHabits.coerceAtLeast(0)
            it[Keys.WIDGET_SPENT_TODAY] = spentToday.coerceAtLeast(0.0)
        }
    }

    suspend fun clearWidgetSummary() {
        saveWidgetSummary(
            dayKey = DateUtils.todayKey(),
            completedToday = 0,
            totalHabits = 0,
            spentToday = 0.0
        )
    }

    suspend fun readWidgetSummary(): WidgetSummaryCache {
        val prefs = context.dayWiseDataStore.data.first()
        val storedDay = prefs[Keys.WIDGET_DAY_KEY].orEmpty()
        val today = DateUtils.todayKey()
        val isToday = storedDay == today
        return WidgetSummaryCache(
            dayKey = today,
            completedToday = if (isToday) prefs[Keys.WIDGET_COMPLETED_TODAY] ?: 0 else 0,
            totalHabits = prefs[Keys.WIDGET_TOTAL_HABITS] ?: 0,
            spentToday = if (isToday) prefs[Keys.WIDGET_SPENT_TODAY] ?: 0.0 else 0.0
        )
    }
}
