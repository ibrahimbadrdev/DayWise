package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.PreferencesRepository
import com.example.data.remote.DayWiseFirestoreRepository
import com.example.domain.ThemeMode
import com.example.domain.UserPreferences
import com.example.ui.DayWiseApp
import com.example.ui.DayWiseViewModel
import com.example.ui.DayWiseViewModelFactory
import com.example.ui.auth.GoogleSignInResult
import com.example.ui.auth.attemptAutoSignIn
import com.example.ui.auth.authStateFlow
import com.example.ui.auth.signInWithGoogle
import com.example.ui.auth.signOutGoogle
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.DayWiseTheme
import com.example.widget.DayWiseGlanceWidget
import com.example.widget.DayWiseWidgetUpdater
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val openQuickAddExpense = MutableStateFlow(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleWidgetIntent(intent)

        val prefsRepository = PreferencesRepository(applicationContext)
        val firestoreDatabaseId = getString(R.string.firestore_database_id)
        val firestoreDb = FirebaseFirestore.getInstance(firestoreDatabaseId)
        val auth = Firebase.auth
        val repository = DayWiseFirestoreRepository(
            db = firestoreDb,
            auth = auth,
            localPrefs = prefsRepository,
            onDataChanged = { DayWiseWidgetUpdater.scheduleUpdate(applicationContext) }
        )

        setContent {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val localPrefs by prefsRepository.userPreferences
                .collectAsStateWithLifecycle(initialValue = UserPreferences())
            val authUser by remember(auth) { auth.authStateFlow() }
                .collectAsStateWithLifecycle(initialValue = auth.currentUser)
            val quickAddRequested by openQuickAddExpense.collectAsStateWithLifecycle()

            var isSigningIn by remember { mutableStateOf(false) }
            var authError by remember { mutableStateOf<String?>(null) }

            // Attempt silent Credential Manager sign-in once on launch when signed out
            LaunchedEffect(Unit) {
                if (auth.currentUser == null) {
                    attemptAutoSignIn(context, auth)
                }
            }

            val currentUser = authUser
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (localPrefs.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            DayWiseTheme(
                darkTheme = darkTheme,
                languageCode = localPrefs.language.code
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    if (currentUser == null) {
                        AuthScreen(
                            isLoading = isSigningIn,
                            errorMessage = authError,
                            selectedLanguage = localPrefs.language,
                            onSelectLanguage = { lang ->
                                scope.launch {
                                    prefsRepository.setLanguage(lang)
                                    DayWiseWidgetUpdater.scheduleUpdate(applicationContext)
                                }
                            },
                            onSignInClick = {
                                if (!isSigningIn) {
                                    isSigningIn = true
                                    authError = null
                                    scope.launch {
                                        when (val result = signInWithGoogle(context, auth)) {
                                            is GoogleSignInResult.Success -> {
                                                authError = null
                                            }
                                            GoogleSignInResult.Cancelled -> {
                                                authError = null
                                            }
                                            is GoogleSignInResult.Error -> {
                                                authError = result.message
                                            }
                                        }
                                        isSigningIn = false
                                    }
                                }
                            }
                        )
                    } else {
                        val uid = currentUser.uid
                        key(uid) {
                            val viewModel: DayWiseViewModel = viewModel(
                                key = uid,
                                factory = DayWiseViewModelFactory(
                                    userId = uid,
                                    repository = repository,
                                    initialPreferences = localPrefs
                                )
                            )
                            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                            AnimatedVisibility(
                                visible = uiState.isReady,
                                enter = fadeIn(animationSpec = tween(220))
                            ) {
                                DayWiseApp(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    userDisplayName = currentUser.displayName,
                                    userEmail = currentUser.email,
                                    onSignOut = {
                                        scope.launch {
                                            signOutGoogle(
                                                context = context,
                                                auth = auth,
                                                onBeforeSignOut = {
                                                    prefsRepository.clearWidgetSummary()
                                                    DayWiseWidgetUpdater.scheduleUpdate(applicationContext)
                                                }
                                            )
                                        }
                                    },
                                    openQuickAddExpense = quickAddRequested,
                                    onConsumeQuickAddExpense = { openQuickAddExpense.value = false }
                                )
                            }
                        }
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
