package com.example

import android.content.Context
import com.example.data.local.DayWiseDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.remote.DayWiseFirestoreRepository
import com.example.data.repository.DayWiseDataRepository
import com.example.widget.DayWiseWidgetUpdater
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Lazy application-scoped dependency container so cold startup does zero blocking
 * database, Firestore, or repository creation on the main thread before the first frame.
 */
class DayWiseAppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: DayWiseDatabase by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        DayWiseDatabase.getInstance(appContext)
    }

    val prefsRepository: PreferencesRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        PreferencesRepository(appContext)
    }

    val auth: FirebaseAuth by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        Firebase.auth
    }

    val firestore: FirebaseFirestore by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        val dbId = appContext.getString(R.string.firestore_database_id)
        FirebaseFirestore.getInstance(dbId)
    }

    val repository: DayWiseDataRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        DayWiseFirestoreRepository(
            db = firestore,
            auth = auth,
            localPrefs = prefsRepository,
            onDataChanged = { DayWiseWidgetUpdater.scheduleUpdate(appContext) }
        )
    }
}
