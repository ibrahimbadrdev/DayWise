# Firebase Setup Guide

DayWise uses **Firebase Authentication** (Google Sign-In via Credential Manager) and **Cloud Firestore** (dedicated named database with offline persistence).

## 1. Create or Select a Firebase Project
1. Open the [Firebase Console](https://console.firebase.google.com/).
2. Create a project (or select your existing one).
3. Register an Android app matching the `applicationId` in `app/build.gradle.kts`.

## 2. Add SHA-1 & SHA-256 Fingerprints
Google Sign-In via Credential Manager requires your signing certificate fingerprints:
1. Inspect your debug keystore:
   ```bash
   keytool -list -v -keystore debug.keystore -alias androiddebugkey -storepass android -keypass android
   ```
2. Add both **SHA-1** and **SHA-256** under **Project Settings → General → Your apps → Android app**.
3. Download the updated `google-services.json` and place it at `app/google-services.json`.

## 3. Enable Authentication & Firestore
1. Go to **Build → Authentication → Sign-in method** and enable **Google**.
2. Go to **Build → Firestore Database** and create a database (matching the ID stored in `app/src/main/res/values/firebase_applet_config.xml` under `firestore_database_id`).
3. Deploy the security rules from `firestore.rules`.

## 4. Data Structure
All user records are isolated under `/users/{userId}`:

- `/users/{userId}/habits/{habitId}`
- `/users/{userId}/habit_logs/{habitId}_{yyyy-MM-dd}`
- `/users/{userId}/expenses/{expenseId}`
- `/users/{userId}/settings/preferences`

Every read/write rule verifies `request.auth != null && request.auth.uid == userId`, validates string lengths/enums/numeric bounds, enforces immutable `userId` and `createdAt`, and denies unexpected fields.

## 5. Testing Rules Locally
Start the single-database Firestore emulator on port `8085`:

```bash
firebase emulators:start --only firestore --project demo-no-project
```

In a second terminal, run the test suite:

```bash
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
```

> **Note:** Never commit `.env` files, personal API keys, or release signing keystores to a public repository.
