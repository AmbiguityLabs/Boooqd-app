package com.example.openshelf.auth

import android.app.Activity
import android.util.Base64
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import java.security.MessageDigest
import java.security.SecureRandom

sealed interface GoogleIdResult {
    data class Success(val idToken: String, val rawNonce: String) : GoogleIdResult
    data object Cancelled : GoogleIdResult
    data object NoCredentialsOrUnavailable : GoogleIdResult
    data class Failure(val message: String, val cause: Throwable? = null) : GoogleIdResult
}

/**
 * Native Google Sign-In via Jetpack Credential Manager matching BookvoidBd `src/utils/googleAuth.ts`:
 * - Generates a cryptographic rawNonce + SHA-256 hex digest pair.
 * - Sends hashedNonce to Google Sign-In and returns rawNonce so Supabase `signInWithIdToken`
 *   verifies `sha256(rawNonce) == payload.nonce`.
 */
object NativeGoogleAuthManager {
    private val random = SecureRandom()

    data class NoncePair(
        val rawNonce: String,
        val hashedNonce: String,
    )

    fun createGoogleNoncePair(): NoncePair {
        val bytes = ByteArray(24)
        random.nextBytes(bytes)
        val rawNonce = Base64.encodeToString(
            bytes,
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING,
        )
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(rawNonce.toByteArray(Charsets.UTF_8))
        val hashedNonce = digest.joinToString("") { "%02x".format(it) }
        return NoncePair(rawNonce = rawNonce, hashedNonce = hashedNonce)
    }

    suspend fun requestGoogleIdToken(
        activity: Activity,
        serverClientId: String,
    ): GoogleIdResult {
        val cleanClientId = serverClientId.trim()
        if (cleanClientId.isEmpty()) {
            return GoogleIdResult.NoCredentialsOrUnavailable
        }

        val noncePair = createGoogleNoncePair()
        val googleIdOption = GetSignInWithGoogleOption.Builder(cleanClientId)
            .setNonce(noncePair.hashedNonce)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        return try {
            val manager = CredentialManager.create(activity)
            val response = manager.getCredential(activity, request)
            val credential = response.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
                GoogleIdResult.Success(
                    idToken = googleCred.idToken,
                    rawNonce = noncePair.rawNonce,
                )
            } else {
                GoogleIdResult.Failure("Unexpected credential type")
            }
        } catch (_: GetCredentialCancellationException) {
            GoogleIdResult.Cancelled
        } catch (_: NoCredentialException) {
            GoogleIdResult.NoCredentialsOrUnavailable
        } catch (e: GoogleIdTokenParsingException) {
            GoogleIdResult.Failure(e.message ?: "Invalid Google ID token", e)
        } catch (e: GetCredentialException) {
            val msg = e.message.orEmpty()
            if (msg.contains("provider", ignoreCase = true) ||
                msg.contains("unavailable", ignoreCase = true) ||
                msg.contains("NoCredential", ignoreCase = true)
            ) {
                GoogleIdResult.NoCredentialsOrUnavailable
            } else {
                GoogleIdResult.Failure(msg.ifBlank { "Google Sign-In failed" }, e)
            }
        } catch (t: Throwable) {
            GoogleIdResult.Failure(t.message ?: "Google Sign-In failed", t)
        }
    }
}
