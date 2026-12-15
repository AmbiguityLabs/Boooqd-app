package com.example.openshelf.auth

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.BuildConfig
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import java.security.MessageDigest
import java.security.SecureRandom

data class GoogleSignInPayload(
    val idToken: String,
    val rawNonce: String,
    val email: String,
    val displayName: String,
)

class GoogleSignInCancelledException : Exception("Sign-in cancelled")

class GoogleAuthConfigException(message: String) : Exception(message)

/**
 * Native-only Android Google Sign-In manager built on Jetpack Credential Manager.
 *
 * Uses cryptographically random 32-byte nonces:
 * - Passes `SHA-256(rawNonce)` to Google's `GetSignInWithGoogleOption`
 * - Sends `idToken` + `rawNonce` to Supabase `/auth/v1/token?grant_type=id_token`
 *   so Supabase verifies the signed JWT nonce server-side against replay attacks.
 */
object NativeGoogleAuthManager {

    private val secureRandom = SecureRandom()

    fun isWebClientIdConfigured(clientId: String = BuildConfig.GOOGLE_WEB_CLIENT_ID): Boolean {
        val clean = clientId.trim()
        return clean.isNotEmpty() &&
            !clean.startsWith("YOUR_") &&
            clean.endsWith(".apps.googleusercontent.com")
    }

    fun generateRawNonce(): String {
        val bytes = ByteArray(32)
        secureRandom.nextBytes(bytes)
        return bytesToHex(bytes)
    }

    fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytesToHex(digest)
    }

    private fun bytesToHex(bytes: ByteArray): String {
        val hexChars = CharArray(bytes.size * 2)
        val digits = "0123456789abcdef"
        for (i in bytes.indices) {
            val v = bytes[i].toInt() and 0xFF
            hexChars[i * 2] = digits[v ushr 4]
            hexChars[i * 2 + 1] = digits[v and 0x0F]
        }
        return String(hexChars)
    }

    suspend fun signInWithGoogle(activityContext: Context): GoogleSignInPayload {
        val webClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID.trim()
        if (!isWebClientIdConfigured(webClientId)) {
            throw GoogleAuthConfigException(
                "GOOGLE_WEB_CLIENT_ID is not configured. Add your Google Web OAuth Client ID in AI Studio Secrets."
            )
        }

        val rawNonce = generateRawNonce()
        val hashedNonce = sha256Hex(rawNonce)

        val googleOption = GetSignInWithGoogleOption.Builder(webClientId)
            .setNonce(hashedNonce)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleOption)
            .build()

        val credentialManager = CredentialManager.create(activityContext)
        val result = try {
            credentialManager.getCredential(
                request = request,
                context = activityContext,
            )
        } catch (_: GetCredentialCancellationException) {
            throw GoogleSignInCancelledException()
        } catch (e: NoCredentialException) {
            throw GoogleAuthConfigException(
                "No Google account available on this device or Android OAuth SHA-1 client is not registered in Google Cloud Console."
            )
        } catch (e: GetCredentialException) {
            throw Exception(e.errorMessage?.toString()?.ifBlank { e.message } ?: "Google sign-in failed")
        }

        val credential = result.credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
            return GoogleSignInPayload(
                idToken = googleCred.idToken,
                rawNonce = rawNonce,
                email = googleCred.id,
                displayName = googleCred.displayName.orEmpty(),
            )
        }

        throw Exception("Unexpected credential type returned by Google Sign-In")
    }

    suspend fun clearGoogleCredentialState(context: Context) {
        runCatching {
            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        }
    }
}
