package com.example.openshelf.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.BuildConfig
import com.example.openshelf.data.OpenShelfConfig
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom

data class GoogleSignInPayload(
    val idToken: String,
    val rawNonce: String,
    val email: String,
    val displayName: String,
)

data class AuthDiagnosticInfo(
    val packageName: String,
    val sha1Fingerprint: String,
    val webClientId: String,
    val redirectUri: String = OpenShelfConfig.OAUTH_REDIRECT_URI,
)

class GoogleSignInCancelledException : Exception("Sign-in cancelled")

class GoogleAuthConfigException(message: String) : Exception(message)

class GoogleSha1MismatchException(
    val diagnostic: AuthDiagnosticInfo,
    message: String,
) : Exception(message)

/**
 * Process-scoped event bus for catching `com.boooqd.app://auth-callback` redirects
 * received by [com.example.MainActivity] in `onCreate` or `onNewIntent`.
 */
object OAuthRedirectBus {
    private val _pendingUri = MutableStateFlow<Uri?>(null)
    val pendingUri: StateFlow<Uri?> = _pendingUri.asStateFlow()

    fun emit(uri: Uri?) {
        if (uri != null &&
            uri.scheme.equals(OpenShelfConfig.OAUTH_REDIRECT_SCHEME, ignoreCase = true) &&
            uri.host.equals(OpenShelfConfig.OAUTH_REDIRECT_HOST, ignoreCase = true)
        ) {
            _pendingUri.value = uri
        }
    }

    fun clear() {
        _pendingUri.value = null
    }
}

/**
 * Native Android Google Sign-In manager built on Jetpack Credential Manager +
 * automatic public Web Client ID resolution + Supabase Google OAuth PKCE browser fallback.
 *
 * Google OAuth Web Client IDs are public client identifiers (not secrets) resolved automatically
 * from:
 * 1. Optional build-time override (`BuildConfig.GOOGLE_WEB_CLIENT_ID_OVERRIDE`)
 * 2. Live backend / Supabase configuration (`fetchPublicGoogleClientId()`)
 * 3. `OpenShelfConfig.DEFAULT_GOOGLE_WEB_CLIENT_ID`
 */
object NativeGoogleAuthManager {

    private val secureRandom = SecureRandom()

    fun isWebClientIdConfigured(clientId: String? = resolveWebClientId()): Boolean {
        val clean = clientId?.trim().orEmpty()
        return clean.isNotEmpty() &&
            !clean.startsWith("YOUR_") &&
            clean.endsWith(".apps.googleusercontent.com")
    }

    fun validateEmailPassword(email: String, password: String, isBn: Boolean): String? {
        val cleanEmail = email.trim()
        if (cleanEmail.isEmpty() || !cleanEmail.contains("@") || !cleanEmail.substringAfter("@").contains(".")) {
            return if (isBn) "সঠিক ইমেইল ঠিকানা লিখুন।" else "Please enter a valid email address."
        }
        if (password.length < 6) {
            return if (isBn) "পাসওয়ার্ড কমপক্ষে ৬ অক্ষরের হতে হবে।" else "Password must be at least 6 characters."
        }
        return null
    }

    fun resolveWebClientId(
        overrideClientId: String? = BuildConfig.GOOGLE_WEB_CLIENT_ID_OVERRIDE,
        remoteClientId: String? = null,
    ): String {
        val candidates = listOf(
            overrideClientId,
            remoteClientId,
            OpenShelfConfig.DEFAULT_GOOGLE_WEB_CLIENT_ID,
        )
        for (candidate in candidates) {
            val clean = candidate?.trim().orEmpty()
            if (isWebClientIdConfigured(clean)) {
                return clean
            }
        }
        return OpenShelfConfig.DEFAULT_GOOGLE_WEB_CLIENT_ID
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

    fun generatePkceVerifier(): String {
        val bytes = ByteArray(48)
        secureRandom.nextBytes(bytes)
        return base64UrlNoPadding(bytes)
    }

    fun pkceCodeChallengeS256(verifier: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII))
        return base64UrlNoPadding(digest)
    }

    fun buildSupabaseGoogleOAuthUrl(
        codeChallenge: String,
        redirectUri: String = OpenShelfConfig.OAUTH_REDIRECT_URI,
    ): String {
        val encodedRedirect = URLEncoder.encode(redirectUri, "UTF-8")
        val encodedChallenge = URLEncoder.encode(codeChallenge, "UTF-8")
        return "${OpenShelfConfig.SUPABASE_URL}/auth/v1/authorize" +
            "?provider=google" +
            "&redirect_to=$encodedRedirect" +
            "&code_challenge=$encodedChallenge" +
            "&code_challenge_method=s256" +
            "&prompt=select_account"
    }

    fun launchBrowserOAuth(context: Context, url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        context.startActivity(intent)
    }

    @Suppress("DEPRECATION")
    fun getApkSha1Fingerprint(context: Context): String {
        return runCatching {
            val pm = context.packageManager
            val pkg = context.packageName
            val certBytes: ByteArray? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES)
                val signingInfo = info.signingInfo
                val sigs = if (signingInfo?.hasMultipleSigners() == true) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo?.signingCertificateHistory
                }
                sigs?.firstOrNull()?.toByteArray()
            } else {
                val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNATURES)
                info.signatures?.firstOrNull()?.toByteArray()
            }
            if (certBytes == null) return@runCatching "Unavailable"
            val sha1 = MessageDigest.getInstance("SHA-1").digest(certBytes)
            sha1.joinToString(":") { "%02X".format(it) }
        }.getOrDefault("Unavailable")
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

    suspend fun signInWithGoogle(
        activityContext: Context,
        remoteClientId: String? = null,
    ): GoogleSignInPayload {
        val hostContext = activityContext.findActivity() ?: activityContext
        val webClientId = resolveWebClientId(remoteClientId = remoteClientId)
        val rawNonce = generateRawNonce()
        val hashedNonce = sha256Hex(rawNonce)

        val credentialManager = CredentialManager.create(hostContext)
        val buttonOption = GetSignInWithGoogleOption.Builder(webClientId)
            .setNonce(hashedNonce)
            .build()
        val buttonRequest = GetCredentialRequest.Builder()
            .addCredentialOption(buttonOption)
            .build()

        val result: GetCredentialResponse = try {
            credentialManager.getCredential(
                request = buttonRequest,
                context = hostContext,
            )
        } catch (_: GetCredentialCancellationException) {
            throw GoogleSignInCancelledException()
        } catch (_: NoCredentialException) {
            val oneTapOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(false)
                .setNonce(hashedNonce)
                .build()
            val oneTapRequest = GetCredentialRequest.Builder()
                .addCredentialOption(oneTapOption)
                .build()
            try {
                credentialManager.getCredential(
                    request = oneTapRequest,
                    context = hostContext,
                )
            } catch (_: GetCredentialCancellationException) {
                throw GoogleSignInCancelledException()
            } catch (_: NoCredentialException) {
                val sha1 = getApkSha1Fingerprint(hostContext)
                throw GoogleSha1MismatchException(
                    diagnostic = AuthDiagnosticInfo(
                        packageName = hostContext.packageName,
                        sha1Fingerprint = sha1,
                        webClientId = webClientId,
                    ),
                    message = "Google Sign-In isn't available on this device right now. You can sign in with email instead.",
                )
            } catch (e: GetCredentialException) {
                throw Exception(e.errorMessage?.toString()?.ifBlank { null } ?: "Couldn't complete Google Sign-In. Please try again.")
            }
        } catch (e: GetCredentialException) {
            throw Exception(e.errorMessage?.toString()?.ifBlank { null } ?: "Couldn't complete Google Sign-In. Please try again.")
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

        throw Exception("Couldn't complete Google Sign-In. Please try again or use your email.")
    }

    suspend fun clearGoogleCredentialState(context: Context) {
        runCatching {
            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        }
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

    private fun base64UrlNoPadding(bytes: ByteArray): String {
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"
        val out = StringBuilder((bytes.size * 4 + 2) / 3)
        var i = 0
        while (i < bytes.size) {
            val b0 = bytes[i++].toInt() and 0xFF
            val hasB1 = i < bytes.size
            val b1 = if (hasB1) bytes[i++].toInt() and 0xFF else 0
            val hasB2 = i < bytes.size
            val b2 = if (hasB2) bytes[i++].toInt() and 0xFF else 0

            out.append(alphabet[b0 ushr 2])
            out.append(alphabet[((b0 and 0x03) shl 4) or (b1 ushr 4)])
            if (hasB1) {
                out.append(alphabet[((b1 and 0x0F) shl 2) or (b2 ushr 6)])
            }
            if (hasB2) {
                out.append(alphabet[b2 and 0x3F])
            }
        }
        return out.toString()
    }
}
