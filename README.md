# DayWise

![Platform](https://img.shields.io/badge/Platform-Android%20(API%2024%2B)-0F766E?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white)
![Backend](https://img.shields.io/badge/Firebase-Cloud%20Firestore-FFCA28?logo=firebase&logoColor=black)
![Languages](https://img.shields.io/badge/i18n-EN%20%7C%20AR%20(RTL)-0F766E)
![License](https://img.shields.io/badge/License-MIT-blue.svg)
[![Live Website](https://img.shields.io/badge/Website-Live%20Demo-0F766E?logo=githubpages&logoColor=white)](https://ibrahimbadrdev.github.io/DayWise/)

**Track daily habits and expenses in one calm, modern Android app.**

[View Live Landing Page](https://ibrahimbadrdev.github.io/DayWise/) · [Source on GitHub](https://github.com/ibrahimbadrdev/DayWise)

DayWise is a native Android application built with **Kotlin**, **Jetpack Compose**, and **Material Design 3**. It combines daily habit tracking, streak motivation, quick expense logging, monthly budget alerts, and visual analytics — backed by **Firebase Cloud Firestore** with offline caching and **Google Sign-In**.

---

## Features

### 5 Core Screens
- **Home**: Today's habit progress ring, tap-to-complete daily checklist, today's spending summary, and quick actions.
- **Habits**: Add, edit, and delete habits with custom icons and weekly targets, view current/best streaks, and browse a monthly completion calendar.
- **Expenses**: Quick add (amount, category, note, date), grouped daily history, and a monthly budget tracker with **80% warning** and exceeded-budget alerts.
- **Stats**: Animated charts for 7-day and 30-day habit completion trends plus spending breakdowns by category.
- **Settings**: Google account info & sign-out, System / Light / Dark theme, **7 currencies (default: EGP)**, and **English / Arabic** with full **RTL** layout support.

### Home Screen Widget
- Built with **Jetpack Glance**, displaying today's habit completion progress ring, spending summary, and a **`+ Expense`** quick-add shortcut directly from the Android home screen.

### Cloud Sync & Offline Access
- **Google Sign-In** via Jetpack **Credential Manager** (with silent startup sign-in for returning users).
- **Cloud Firestore** real-time sync with built-in offline cache so habits and expenses stay responsive without a connection.
- Strict per-user **Firestore security rules** isolating every user's data under `/users/{userId}/...`.

### Design & Polish
- Material 3 expressive surfaces with rounded cards and a single calm **teal accent** (`#0F766E` light / `#2DD4BF` dark).
- Bundled **Plus Jakarta Sans** and **IBM Plex Sans Arabic** typography.
- Smooth animated transitions, haptic feedback, input validation (including Arabic-Indic digit support), and delete confirmation dialogs.

---

## Tech Stack

| Layer | Technology |
| --- | --- |
| Language | Kotlin |
| UI | Jetpack Compose, Material 3, Navigation Compose |
| Architecture | MVVM (`ViewModel`, `StateFlow`, `collectAsStateWithLifecycle`) |
| Widget | Jetpack Glance (`glance-appwidget`, `glance-material3`) |
| Backend | Firebase Authentication + Cloud Firestore |
| Auth Flow | Jetpack Credential Manager (`GetSignInWithGoogleOption`) |
| Local Prefs & Widget Cache | Jetpack DataStore Preferences |
| Async | Kotlin Coroutines & Flow |

---

## Firestore Data Model

All user data is stored in a dedicated named Firestore database (`firestore_database_id` in `app/src/main/res/values/firebase_applet_config.xml`) under each authenticated user's UID:

```text
users/{userId}/
├── habits/{habitId}               # title, note, iconName, targetDaysPerWeek, createdAtDayKey, timestamps
├── habit_logs/{habitId_dayKey}    # userId, habitId, dayKey (yyyy-MM-dd), createdAt
├── expenses/{expenseId}           # amount, categoryKey, note, dayKey, timestamps
└── settings/preferences           # themeMode, currencyCode, languageCode, monthlyBudget, timestamps
```

- Security rules are defined in [`firestore.rules`](firestore.rules) and documented in [`firebase-blueprint.json`](firebase-blueprint.json).
- Rules unit tests live in [`firestore.test.js`](firestore.test.js).

---

## Project Structure

```text
.
├── app/
│   ├── src/main/java/com/example/
│   │   ├── MainActivity.kt              # Auth gate, theme/RTL wrapper, ViewModel wiring
│   │   ├── data/
│   │   │   ├── local/                   # DataStore preferences & lightweight widget cache
│   │   │   └── remote/                  # Firestore DTOs, repository & structured error logger
│   │   ├── domain/                      # Immutable models, DateUtils, FormatUtils
│   │   ├── ui/
│   │   │   ├── auth/                    # Credential Manager Google Sign-In helper
│   │   │   ├── components/              # Shared cards, editor sheets, dialogs
│   │   │   ├── screens/                 # Auth, Home, Habits, Expenses, Stats, Settings
│   │   │   ├── theme/                   # Material 3 colors, typography, RTL theme
│   │   │   ├── DayWiseApp.kt            # NavigationBar / NavigationRail + NavHost
│   │   │   └── DayWiseViewModel.kt      # Reactive Firestore state & widget sync
│   │   └── widget/                      # Jetpack Glance widget & Bitmap ring renderer
│   └── src/main/res/                    # Strings (EN + AR), fonts, icons, widget metadata
├── docs/
│   └── index.html                       # Static landing website (GitHub Pages ready)
├── firebase.json                        # Single-database Firestore emulator configuration
├── firebase-blueprint.json              # Firestore entity schema
├── firestore.rules                      # Zero-trust per-user security rules
└── firestore.test.js                    # Rules test suite (@firebase/rules-unit-testing)
```

---

## Getting Started

### Prerequisites
- Android Studio (latest stable)
- JDK 11+
- A Firebase project with **Google Sign-In** and **Cloud Firestore** enabled

### Build & Run
1. Clone the repository and open it in Android Studio.
2. Add your Firebase project's `google-services.json` inside `app/` and ensure `app/src/main/res/values/firebase_applet_config.xml` contains your `firestore_database_id`.
3. Register your debug keystore **SHA-1** and **SHA-256** fingerprints in the Firebase Console so Credential Manager Google Sign-In works.
4. Sync Gradle and run the `app` configuration on a device or emulator (API 24+).

### Testing Firestore Security Rules Locally
Start the local Firestore emulator (port `8085`) and run the test suite:

```bash
firebase emulators:start --only firestore --project demo-no-project
# In a second terminal:
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
```

---

## Website (GitHub Pages)

- **Live Landing Page:** [https://ibrahimbadrdev.github.io/DayWise/](https://ibrahimbadrdev.github.io/DayWise/)
- **Source:** [`docs/index.html`](docs/index.html) (auto-deployed via [`.github/workflows/pages.yml`](.github/workflows/pages.yml))

A bilingual (English & Arabic RTL), light/dark responsive landing page with an interactive habit progress ring and 80% budget alert preview.

---

## Project Documentation

- [Architecture Guide](docs/ARCHITECTURE.md)
- [Firebase Setup Guide](docs/FIREBASE_SETUP.md)
- [Privacy Policy](docs/PRIVACY_POLICY.md)
- [Changelog](CHANGELOG.md)
- [Support](SUPPORT.md)
- [Contributing Guide](CONTRIBUTING.md)
- [Code of Conduct](CODE_OF_CONDUCT.md)
- [Security Policy](SECURITY.md)
- [Citation Metadata](CITATION.cff)

## License

Released under the [MIT License](LICENSE).
