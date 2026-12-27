package com.example.ui.viewmodels

import com.example.data.remote.OperationType
import com.example.data.remote.logFirestoreError
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch

internal fun <T> Flow<T>.catchSyncError(
    path: String,
    fallback: T,
    errorFlag: MutableStateFlow<Boolean>
): Flow<T> = catch { error ->
    if (error is CancellationException) throw error
    val firestoreError = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
    logFirestoreError(firestoreError ?: error, OperationType.LIST, path)
    errorFlag.value = true
    emit(fallback)
}
