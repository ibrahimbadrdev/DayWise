package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val TAG = "GoogleAuthHelper"

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        trySend(firebaseAuth.currentUser)
    }
    addAuthStateListener(listener)
    trySend(currentUser)
    awaitClose { removeAuthStateListener(listener) }
}

sealed interface GoogleSignInResult {
    data class Success(val user: FirebaseUser) : GoogleSignInResult
    data object Cancelled : GoogleSignInResult
    data class Error(val message: String) : GoogleSignInResult
}

suspend fun attemptAutoSignIn(
    context: Context,
    auth: FirebaseAuth = Firebase.auth
): FirebaseUser? {
    if (auth.currentUser != null) return auth.currentUser
    val activity = context.findActivity() ?: return null
    val webClientId = activity.getString(R.string.default_web_client_id)
    val credentialManager = CredentialManager.create(activity)

    return try {
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(webClientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()
        val result = credentialManager.getCredential(
            request = request,
            context = activity
        )
        exchangeCredentialForFirebaseUser(result.credential, auth)
    } catch (e: CancellationException) {
        throw e
    } catch (_: NoCredentialException) {
        null
    } catch (_: GetCredentialCancellationException) {
        null
    } catch (e: GetCredentialException) {
        Log.d(TAG, "Silent sign-in unavailable: ${e.message}")
        null
    } catch (e: Exception) {
        Log.w(TAG, "Silent sign-in failed", e)
        null
    }
}

suspend fun signInWithGoogle(
    context: Context,
    auth: FirebaseAuth = Firebase.auth
): GoogleSignInResult {
    val activity = context.findActivity()
        ?: return GoogleSignInResult.Error(context.getString(R.string.auth_error_generic))
    val webClientId = activity.getString(R.string.default_web_client_id)
    val credentialManager = CredentialManager.create(activity)

    return try {
        val signInOption = GetSignInWithGoogleOption.Builder(webClientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()
        val result = credentialManager.getCredential(
            request = request,
            context = activity
        )
        val user = exchangeCredentialForFirebaseUser(result.credential, auth)
        if (user != null) {
            GoogleSignInResult.Success(user)
        } else {
            GoogleSignInResult.Error(context.getString(R.string.auth_error_generic))
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: GetCredentialCancellationException) {
        GoogleSignInResult.Cancelled
    } catch (e: GetCredentialException) {
        Log.w(TAG, "Google sign-in credential error", e)
        GoogleSignInResult.Error(context.getString(R.string.auth_error_generic))
    } catch (e: Exception) {
        Log.w(TAG, "Google sign-in failed", e)
        GoogleSignInResult.Error(context.getString(R.string.auth_error_generic))
    }
}

private suspend fun exchangeCredentialForFirebaseUser(
    credential: androidx.credentials.Credential,
    auth: FirebaseAuth
): FirebaseUser? {
    if (credential is CustomCredential &&
        credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
    ) {
        val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
        val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
        return auth.signInWithCredential(firebaseCredential).await().user
    }
    return null
}

suspend fun signOutGoogle(
    context: Context,
    auth: FirebaseAuth = Firebase.auth,
    onBeforeSignOut: (suspend () -> Unit)? = null
) {
    withContext(NonCancellable) {
        try {
            onBeforeSignOut?.invoke()
        } catch (e: Exception) {
            Log.w(TAG, "Cleanup before sign-out failed", e)
        }
        try {
            val credentialManager = CredentialManager.create(context.applicationContext)
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (e: Exception) {
            Log.w(TAG, "Failed to clear credential state", e)
        }
        auth.signOut()
    }
}
