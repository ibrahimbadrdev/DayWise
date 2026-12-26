# DayWise Architecture

DayWise follows a clean **MVVM (Model–View–ViewModel)** architecture with unidirectional data flow using **Kotlin Coroutines**, **Flow**, and **Jetpack Compose**.

## High-Level Layers

```text
UI (Jetpack Compose & Glance Widget)
  │  observes StateFlow<DayWiseUiState>
  ▼
DayWiseViewModel (keyed per authenticated UID)
  │  combines real-time Firestore Flows off the main thread (Dispatchers.Default)
  ▼
DayWiseFirestoreRepository & PreferencesRepository
  │  validates inputs, handles errors as Result<Unit>, syncs widget cache
  ▼
Firebase Auth / Cloud Firestore (offline cache) + DataStore Preferences
```

## Key Design Decisions

### 1. Auth-Gated Navigation & Per-User Scoping
- `MainActivity` observes `FirebaseAuth.authStateFlow()`.
- When signed out, `AuthScreen` renders with a language switcher (English / Arabic) and a **Continue with Google** button powered by Jetpack **Credential Manager** (`GetSignInWithGoogleOption`).
- On app launch, silent auto sign-in (`GetGoogleIdOption`) checks for previously authorized accounts.
- When signed in, the authenticated app tree is wrapped in `key(uid)` and `DayWiseViewModel` is scoped via `viewModel(key = uid, factory = ...)`, ensuring clean listener disposal on account switch or sign-out (`withContext(NonCancellable)`).

### 2. Reactive State Pipeline
- Real-time `snapshots()` streams emit `Habit`, `HabitLog`, `Expense`, and `UserPreferences` from Firestore with `ServerTimestampBehavior.ESTIMATE`.
- Errors are caught with two-tier `CancellationException` unwrapping so pure coroutine cancellation propagates cleanly while Firestore errors surface via a Snackbar without crashing Compose.
- Derived statistics (streaks, monthly calendar grid, daily expense groupings, 7/30-day charts, category percentages, and budget ratios) are computed on `Dispatchers.Default` and deduplicated with `distinctUntilChanged()`.

### 3. Localization, RTL & Theming
- `DayWiseTheme` applies the user's selected `ThemeMode` (`SYSTEM`, `LIGHT`, `DARK`) and wraps `LocalContext` / `LocalLayoutDirection` dynamically for **English (LTR)** and **Arabic (RTL)**.
- Bundled local fonts: **Plus Jakarta Sans** and **IBM Plex Sans Arabic**.
- Because `createConfigurationContext` wraps the `Activity`, Credential Manager unwraps the real `Activity` via `tailrec fun Context?.findActivity()`.

### 4. Jetpack Glance Home Screen Widget
- `DayWiseViewModel` mirrors a lightweight daily summary (`dayKey`, `completedToday`, `totalHabits`, `spentToday`) into DataStore and triggers a debounced update via `DayWiseWidgetUpdater`.
- `DayWiseGlanceWidget` reads only DataStore, pre-renders the progress ring to a `Bitmap` (`DayWiseWidgetRenderer`), and works instantaneously without opening Firestore or blocking on auth.
- Tapping `+ Expense` launches `MainActivity` (`singleTop`) directly to the Expenses screen with the quick-add sheet open.
