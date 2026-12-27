package com.example.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.data.repository.DayWiseDataRepository
import com.example.domain.UserPreferences

class ScreenViewModelFactory(
    private val userId: String,
    private val repository: DayWiseDataRepository,
    private val initialPreferences: UserPreferences
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
        modelClass.isAssignableFrom(HomeViewModel::class.java) ->
            HomeViewModel(userId, repository, initialPreferences) as T
        modelClass.isAssignableFrom(HabitsViewModel::class.java) ->
            HabitsViewModel(userId, repository, initialPreferences) as T
        modelClass.isAssignableFrom(ExpensesViewModel::class.java) ->
            ExpensesViewModel(userId, repository, initialPreferences) as T
        modelClass.isAssignableFrom(StatsViewModel::class.java) ->
            StatsViewModel(userId, repository, initialPreferences) as T
        modelClass.isAssignableFrom(SettingsViewModel::class.java) ->
            SettingsViewModel(userId, repository, initialPreferences) as T
        else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
