# Privacy Policy — DayWise

_Last updated: December 26, 2026_

DayWise respects your privacy. This policy explains what information the app stores and how it is handled.

## Data We Collect
When you sign in with Google, DayWise uses **Firebase Authentication** and stores only the data you create inside your private account space in **Firebase Cloud Firestore**:
- Account identifier (Firebase UID), display name, and email address provided by Google Sign-In.
- Habits you create (title, optional note, icon, weekly target, creation date) and daily completion logs.
- Expenses you log (amount, category, optional note, date).
- App preferences (theme, language, currency, and monthly budget).

## How Your Data Is Used
- Your data is used solely to display your habits, streaks, expenses, charts, and home screen widget summary, and to sync your records across your devices.
- DayWise contains **no ads**, **no ad tracking**, and **does not sell or share** your personal data with third parties.

## Storage & Security
- Cloud records are isolated per user under `/users/{userId}/...` with strict Firestore security rules so only your authenticated account can read or write them.
- Data is also cached locally on your device by Firestore and Jetpack DataStore (for preferences and the home screen widget) so the app remains responsive offline.

## Data Deletion
- You can permanently delete all habits, completion logs, and expenses anytime inside the app via **Settings → Privacy & Data → Reset all data**.
- You can sign out anytime via **Settings → Account → Sign out**.

## Contact
For privacy questions or deletion requests, open an issue at [github.com/ibrahimbadrdev/DayWise/issues](https://github.com/ibrahimbadrdev/DayWise/issues).
