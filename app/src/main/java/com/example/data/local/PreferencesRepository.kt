package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.AppLanguage
import com.example.domain.CurrencyOption
import com.example.domain.ThemeMode
import com.example.domain.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dayWiseDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "daywise_preferences"
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val CURRENCY_CODE = stringPreferencesKey("currency_code")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val MONTHLY_BUDGET = doublePreferencesKey("monthly_budget")
    }

    val userPreferences: Flow<UserPreferences> = context.dayWiseDataStore.data.map { prefs ->
        val themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE])
        val currency = CurrencyOption.fromCode(prefs[Keys.CURRENCY_CODE])
        val language = AppLanguage.fromCode(prefs[Keys.LANGUAGE_CODE])
        val budget = prefs[Keys.MONTHLY_BUDGET] ?: 0.0
        UserPreferences(
            themeMode = themeMode,
            currency = currency,
            language = language,
            monthlyBudget = budget
        )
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
}
