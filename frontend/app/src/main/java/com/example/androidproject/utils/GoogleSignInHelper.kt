package com.example.androidproject.utils

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException

/** A Google belépés beállítása. */
object GoogleAuthConfig {
    /**
     * A Google Cloud Console-ban létrehozott OAuth Web application kliens azonosítója.
     * Ugyanennek kell lennie, mint amit a backend (GOOGLE_WEB_CLIENT_ID) a Google token ellenőrzéséhez használ.
     */
    const val WEB_CLIENT_ID = "8948592189-fha0sbfv3pcg1nqe7sqa7dvb8rr1qigl.apps.googleusercontent.com"
}

/** A Google fiókválasztó (Credential Manager) használata egy helyen. */
object GoogleSignInHelper {

    /**
     * Megnyitja a Google fiókválasztót (Credential Manager), és visszaadja a Google ID tokent.
     * A backend ezt a tokent ellenőrzi az /auth/google végponton.
     * A [context]-nek Activity kontextusnak kell lennie. Ha a felhasználó bezárja a választót,
     * az eredmény GetCredentialCancellationException hiba.
     */
    suspend fun getIdToken(context: Context): Result<String> {
        if (GoogleAuthConfig.WEB_CLIENT_ID.startsWith("YOUR_")) {
            return Result.failure(
                IllegalStateException("Set GoogleAuthConfig.WEB_CLIENT_ID before using Google sign-in")
            )
        }

        val option = GetSignInWithGoogleOption.Builder(GoogleAuthConfig.WEB_CLIENT_ID).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()

        return try {
            val credential = CredentialManager.create(context)
                .getCredential(context, request)
                .credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                Result.success(GoogleIdTokenCredential.createFrom(credential.data).idToken)
            } else {
                Result.failure(IllegalStateException("Unexpected credential type"))
            }
        } catch (e: GetCredentialCancellationException) {
            Result.failure(e)
        } catch (e: GetCredentialException) {
            Result.failure(IllegalStateException("Google sign-in failed: ${e.message ?: e.type}", e))
        } catch (e: GoogleIdTokenParsingException) {
            Result.failure(IllegalStateException("Invalid Google token", e))
        }
    }
}