package com.yousufjamil.myjquran.data

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.tasks.await

suspend fun getGoogleIdToken(context: Context, webClientId: String): Result<String> {
    return try {
        val credentialManager = CredentialManager.create(context)
        val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(webClientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInWithGoogleOption)
            .build()

        val result = credentialManager.getCredential(context = context, request = request)
        val credential = result.credential

        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            // 1. Raw Google ID token (aud = 32014107631-....apps.googleusercontent.com)
            val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken

            // 2. Exchange with Firebase Auth to get a Firebase ID token (aud = "myj-world")
            val firebaseCredential = GoogleAuthProvider.getCredential(googleIdToken, null)
            val authResult = FirebaseAuth.getInstance()
                .signInWithCredential(firebaseCredential)
                .await()

            val firebaseIdToken = authResult.user?.getIdToken(true)?.await()?.token
                ?: return Result.failure(Exception("Failed to retrieve Firebase ID token"))

            Result.success(firebaseIdToken)
        } else {
            Result.failure(Exception("Unexpected credential type returned"))
        }
    } catch (_: GetCredentialCancellationException) {
        Result.failure(Exception("Google sign-in cancelled"))
    } catch (e: Exception) {
        Result.failure(e)
    }
}

suspend fun clearGoogleCredentialState(context: Context) {
    runCatching {
        CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
    }
}