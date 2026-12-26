# Changelog

All notable changes to DayWise are documented in this file.

## [1.0.0] - 2026-12-26

### Added
- **5 Core Screens**: Home (progress ring + daily checklist + spending summary), Habits (CRUD, streaks, monthly calendar), Expenses (quick add, grouped daily list, monthly budget with 80% warning), Stats (7-day & 30-day completion and spending charts), and Settings (theme, language, currency, account).
- **Bilingual Support**: Full English and Arabic localization with RTL layout mirroring and Arabic-Indic digit parsing.
- **Currency Options**: Support for 7 currencies defaulting to **EGP**.
- **Home Screen Widget**: Jetpack Glance widget showing today's habit completion ring and a quick `+ Expense` shortcut.
- **Firebase Cloud Sync**: Google Sign-In via Jetpack Credential Manager and real-time Cloud Firestore persistence with offline caching and zero-trust per-user security rules.
- **GitHub Pages Website**: Responsive bilingual light/dark landing page in `docs/index.html` with interactive progress ring and budget alert demos.
- **Performance & Polish**: Off-main-thread UI state computation, `ThreadLocal` date formatting, debounced widget updates, smooth navigation transitions, animated charts, and haptic feedback.
