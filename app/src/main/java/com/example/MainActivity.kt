package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.DayWiseDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.repository.DayWiseRepository
import com.example.domain.ThemeMode
import com.example.ui.DayWiseApp
import com.example.ui.DayWiseViewModel
import com.example.ui.DayWiseViewModelFactory
import com.example.ui.theme.DayWiseTheme
import com.example.widget.DayWiseGlanceWidget
import com.example.widget.DayWiseWidgetUpdater
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {

    private val openQuickAddExpense = MutableStateFlow(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleWidgetIntent(intent)

        val database = DayWiseDatabase.getInstance(applicationContext)
        val prefsRepository = PreferencesRepository(applicationContext)
        val repository = DayWiseRepository(
            habitDao = database.habitDao(),
            expenseDao = database.expenseDao(),
            preferencesRepository = prefsRepository,
            onDataChanged = { DayWiseWidgetUpdater.scheduleUpdate(applicationContext) }
        )
        val viewModel = ViewModelProvider(
            this,
            DayWiseViewModelFactory(repository)
        )[DayWiseViewModel::class.java]

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val quickAddRequested by openQuickAddExpense.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (uiState.preferences.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            DayWiseTheme(
                darkTheme = darkTheme,
                languageCode = uiState.preferences.language.code
            ) {
                androidx.compose.material3.Surface(
                    modifier = androidx.compose.ui.Modifier.fillMaxSize(),
                    color = androidx.compose.material3.MaterialTheme.colorScheme.background
                ) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = uiState.isReady,
                        enter = androidx.compose.animation.fadeIn(
                            animationSpec = androidx.compose.animation.core.tween(220)
                        )
                    ) {
                        DayWiseApp(
                            uiState = uiState,
                            viewModel = viewModel,
                            openQuickAddExpense = quickAddRequested,
                            onConsumeQuickAddExpense = { openQuickAddExpense.value = false }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleWidgetIntent(intent)
    }

    private fun handleWidgetIntent(intent: Intent?) {
        if (intent?.action == DayWiseGlanceWidget.ACTION_QUICK_ADD_EXPENSE ||
            intent?.getBooleanExtra(DayWiseGlanceWidget.EXTRA_OPEN_EXPENSE_SHEET, false) == true
        ) {
            openQuickAddExpense.value = true
            intent.removeExtra(DayWiseGlanceWidget.EXTRA_OPEN_EXPENSE_SHEET)
            intent.action = Intent.ACTION_MAIN
        }
    }
}
