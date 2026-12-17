package com.example.openshelf.data

import android.net.Uri
import android.util.Base64
import com.example.openshelf.model.UserProfile
import com.example.openshelf.model.UserSession
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID

data class CreatorFollowState(
    val followerCount: Int = 0,
    val iFollow: Boolean = false,
)

/**
 * Supabase Auth + Profile + Creator Follow repository matching BookvoidBd:
 * - `src/context/AuthContext.tsx`
 * - `src/api/supabase.ts` (`getProfile`, `updateProfilePreferences`, `getPublicProfile`, `toggleCreatorFollow`, `deleteMyAccount`)
 */
class SupabaseAuthRepository(
    private val http: BoooqdHttpClient,
    private val store: LocalShelfStore,
    private val cache: BoooqdCache,
) {
    private val refreshMutex = Mutex()
    private val random = SecureRandom()

    @Volatile
    private var pendingPkceVerifier: String? = null

    @Volatile
    private var publicProfileRpcSupported: Boolean? = null

    @Volatile
    private var publicProfilesViewSupported: Boolean? = null

    @Volatile
    private var creatorFollowsSupported: Boolean? = null

    suspend fun getValidSession(): UserSession? {
        val current = store.getPrefs().session ?: return null
        val nowSec = System.currentTimeMillis() / 1000L
        val needsRefresh = current.refreshToken.isNotBlank() &&
            (current.expiresAtEpochSec <= 0L || nowSec + 60L >= current.expiresAtEpochSec)
        if (!needsRefresh) return current
        return refreshSessionLocked(current)
    }

    suspend fun getValidAccessToken(): String? = getValidSession()?.accessToken

    suspend fun forceRefreshSession(): UserSession? {
        val current = store.getPrefs().session ?: return null
        return refreshSessionLocked(current, force = true)
    }

    private suspend fun refreshSessionLocked(stale: UserSession, force: Boolean = false): UserSession? = refreshMutex.withLock {
        val latest = store.getPrefs().session ?: return null
        val nowSec = System.currentTimeMillis() / 1000L
        if (!force && latest.expiresAtEpochSec > 0L && nowSec + 60L < latest.expiresAtEpochSec) {
            return latest
        }
        if (latest.refreshToken.isBlank()) return latest

        val payload = JSONObject().put("refresh_token", latest.refreshToken)
        val req = Request.Builder()
            .url("${OpenShelfConfig.SUPABASE_URL}/auth/v1/token?grant_type=refresh_token")
            .post(BoooqdHttpClient.jsonBody(payload))
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .header("Content-Type", "application/json")
            .build()

        val res = runCatching { http.executeText(req) }.getOrNull() ?: return latest
        if (res.statusCode in 200..299) {
            val parsed = parseAuthSessionResponse(res.body, fallback = latest)
            if (parsed != null) {
                store.saveSession(parsed)
                cache.setAuthCacheScope(parsed.userId)
                return parsed
            }
        } else if (res.statusCode == 400 || res.statusCode == 401) {
            // Invalid / revoked refresh token -> clear local session cleanly
            store.saveSession(null)
            cache.setAuthCacheScope(null)
            cache.invalidateUserCaches()
            return null
        }
        return latest
    }

    suspend fun continueWithEmail(email: String, password: String): UserSession {
        val cleanEmail = email.trim()
        if (cleanEmail.isEmpty() || !cleanEmail.contains("@")) {
            throw AppApiException(400, "invalid_email", "Invalid email format")
        }
        if (password.length < 6) {
            throw AppApiException(400, "weak_password", "Password should be at least 6 characters")
        }

        val signInRes = requestPasswordGrant(cleanEmail, password)
        if (signInRes.statusCode in 200..299) {
            val session = parseAuthSessionResponse(signInRes.body)
                ?: throw AppApiException(500, "session_parse", "Could not parse session")
            store.saveSession(session)
            cache.setAuthCacheScope(session.userId)
            return session
        }

        val signInErr = http.parseApiException(signInRes.statusCode, signInRes.body)
        val rawLower = "${signInErr.code} ${signInErr.detail} ${signInErr.message}".lowercase()
        val looksLikeMissingOrWrong =
            rawLower.contains("invalid login credentials") ||
                rawLower.contains("invalid_credentials") ||
                rawLower.contains("user not found")

        if (!looksLikeMissingOrWrong) {
            throw signInErr
        }

        // Try sign-up for brand new accounts; if already registered, surface original wrong-credential error
        val fallbackName = cleanEmail.substringBefore("@").ifBlank { "Reader" }
        val signUpPayload = JSONObject()
            .put("email", cleanEmail)
            .put("password", password)
            .put("data", JSONObject().put("full_name", fallbackName).put("name", fallbackName))

        val signUpReq = Request.Builder()
            .url("${OpenShelfConfig.SUPABASE_URL}/auth/v1/signup")
            .post(BoooqdHttpClient.jsonBody(signUpPayload))
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .header("Content-Type", "application/json")
            .build()

        val signUpRes = http.executeText(signUpReq)
        if (signUpRes.statusCode in 200..299) {
            val session = parseAuthSessionResponse(signUpRes.body)
            if (session != null) {
                store.saveSession(session)
                cache.setAuthCacheScope(session.userId)
                return session
            }
            throw AppApiException(400, "email_not_confirmed", "email not confirmed")
        }

        val signUpErr = http.parseApiException(signUpRes.statusCode, signUpRes.body)
        val suLower = "${signUpErr.code} ${signUpErr.detail} ${signUpErr.message}".lowercase()
        if (suLower.contains("already registered") || suLower.contains("already exists")) {
            throw signInErr
        }
        throw signUpErr
    }

    private suspend fun requestPasswordGrant(email: String, password: String): HttpTextResponse {
        val payload = JSONObject()
            .put("email", email)
            .put("password", password)
        val req = Request.Builder()
            .url("${OpenShelfConfig.SUPABASE_URL}/auth/v1/token?grant_type=password")
            .post(BoooqdHttpClient.jsonBody(payload))
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .header("Content-Type", "application/json")
            .build()
        return http.executeText(req)
    }

    suspend fun signInWithGoogleIdToken(idToken: String, rawNonce: String): UserSession {
        val payload = JSONObject()
            .put("provider", "google")
            .put("id_token", idToken)
            .put("nonce", rawNonce)

        val req = Request.Builder()
            .url("${OpenShelfConfig.SUPABASE_URL}/auth/v1/token?grant_type=id_token")
            .post(BoooqdHttpClient.jsonBody(payload))
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .header("Content-Type", "application/json")
            .build()

        val res = http.executeJsonChecked(req)
        val session = parseAuthSessionResponse(res.body)
            ?: throw AppApiException(500, "session_parse", "Google session parse failed")
        store.saveSession(session)
        cache.setAuthCacheScope(session.userId)
        return session
    }

    fun createGooglePkceAuthorizeUrl(): String {
        val bytes = ByteArray(32)
        random.nextBytes(bytes)
        val verifier = Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        pendingPkceVerifier = verifier
        val digest = MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.UTF_8))
        val challenge = Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        val redirect = URLEncoder.encode(OpenShelfConfig.OAUTH_REDIRECT_URI, "UTF-8")
        return "${OpenShelfConfig.SUPABASE_URL}/auth/v1/authorize" +
            "?provider=google" +
            "&redirect_to=$redirect" +
            "&code_challenge=$challenge" +
            "&code_challenge_method=s256" +
            "&prompt=select_account"
    }

    suspend fun handleOAuthCallbackUri(uri: Uri): UserSession? {
        val errorDesc = uri.getQueryParameter("error_description") ?: uri.getQueryParameter("error")
        if (!errorDesc.isNullOrBlank()) {
            throw AppApiException(400, "oauth_error", errorDesc)
        }

        val code = uri.getQueryParameter("code")
        if (!code.isNullOrBlank()) {
            val verifier = pendingPkceVerifier.orEmpty()
            pendingPkceVerifier = null
            if (verifier.isEmpty()) {
                throw AppApiException(400, "oauth_pkce_missing", "OAuth session verifier missing")
            }
            val payload = JSONObject()
                .put("auth_code", code)
                .put("code_verifier", verifier)
            val req = Request.Builder()
                .url("${OpenShelfConfig.SUPABASE_URL}/auth/v1/token?grant_type=pkce")
                .post(BoooqdHttpClient.jsonBody(payload))
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Content-Type", "application/json")
                .build()
            val res = http.executeJsonChecked(req)
            val session = parseAuthSessionResponse(res.body)
                ?: throw AppApiException(500, "session_parse", "OAuth session parse failed")
            store.saveSession(session)
            cache.setAuthCacheScope(session.userId)
            return session
        }

        // Implicit fragment fallback (#access_token=...&refresh_token=...)
        val fragment = uri.fragment.orEmpty()
        if (fragment.contains("access_token=")) {
            val params = fragment.split("&").mapNotNull { part ->
                val idx = part.indexOf('=')
                if (idx <= 0) null
                else Uri.decode(part.substring(0, idx)) to Uri.decode(part.substring(idx + 1))
            }.toMap()
            val access = params["access_token"].orEmpty()
            val refresh = params["refresh_token"].orEmpty()
            val expiresIn = params["expires_in"]?.toLongOrNull() ?: 3600L
            if (access.isNotEmpty()) {
                val userObj = fetchAuthUser(access)
                val uid = userObj?.optCleanString("id").orEmpty()
                if (uid.isNotEmpty()) {
                    val session = UserSession(
                        accessToken = access,
                        userId = uid,
                        email = userObj?.optCleanString("email").orEmpty(),
                        displayName = extractUserDisplayName(userObj),
                        refreshToken = refresh,
                        expiresAtEpochSec = (System.currentTimeMillis() / 1000L) + expiresIn,
                    )
                    store.saveSession(session)
                    cache.setAuthCacheScope(session.userId)
                    return session
                }
            }
        }
        return null
    }

    suspend fun signOut() {
        val token = store.getPrefs().session?.accessToken
        if (!token.isNullOrBlank()) {
            val req = Request.Builder()
                .url("${OpenShelfConfig.SUPABASE_URL}/auth/v1/logout")
                .post("".toRequestBody(BoooqdHttpClient.JSON_MEDIA_TYPE))
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $token")
                .build()
            runCatching { http.executeText(req) }
        }
        store.saveSession(null)
        cache.setAuthCacheScope(null)
        cache.invalidateUserCaches()
    }

    suspend fun getOrCreateProfile(session: UserSession, forceRefresh: Boolean = false): UserProfile? {
        val activeSession = getValidSession() ?: session
        val cacheKey = cache.userCacheKey(activeSession.userId, "profile")
        if (forceRefresh) cache.invalidate(cacheKey)

        val existing = fetchOwnProfile(activeSession, forceRefresh = forceRefresh)
        if (existing != null) return existing

        // 1. Try security-definer RPC self-heal if available in Supabase
        val rpcReq = Request.Builder()
            .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/rpc/ensure_my_profile")
            .post(BoooqdHttpClient.jsonBody(JSONObject()))
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .header("Authorization", "Bearer ${activeSession.accessToken}")
            .header("Content-Type", "application/json")
            .build()
        val rpcRes = runCatching { http.executeText(rpcReq) }.getOrNull()
        if (rpcRes != null && rpcRes.statusCode in 200..299) {
            cache.invalidate(cacheKey)
            fetchOwnProfile(activeSession, forceRefresh = true)?.let { return it }
        }

        // 2. Fallback: direct insert (succeeds if profiles_insert_own policy exists)
        val baseUsername = activeSession.email
            .substringBefore("@")
            .lowercase()
            .replace(Regex("[^a-z0-9_]"), "")
            .ifBlank { "user" }
        val uniqueSuffix = activeSession.userId.replace("-", "").lowercase().takeLast(6)
        val safeUsername = "${baseUsername.take(22)}_$uniqueSuffix".take(30)
        val payload = JSONObject()
            .put("id", activeSession.userId)
            .put("display_name", activeSession.displayName.ifBlank { activeSession.email.substringBefore("@").ifBlank { "Reader" } }.take(60))
            .put("username", safeUsername)

        val insertReq = Request.Builder()
            .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/profiles")
            .post(BoooqdHttpClient.jsonBody(payload))
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .header("Authorization", "Bearer ${activeSession.accessToken}")
            .header("Content-Type", "application/json")
            .header("Prefer", "resolution=ignore-duplicates,return=representation")
            .build()

        runCatching { http.executeText(insertReq) }
        cache.invalidate(cacheKey)
        return fetchOwnProfile(activeSession, forceRefresh = true) ?: UserProfile(
            id = activeSession.userId,
            displayName = activeSession.displayName.ifBlank { activeSession.email.substringBefore("@") },
            email = activeSession.email,
            role = "user",
        )
    }

    private suspend fun fetchOwnProfile(session: UserSession, forceRefresh: Boolean = false): UserProfile? {
        val cacheKey = cache.userCacheKey(session.userId, "profile")
        if (forceRefresh) cache.invalidate(cacheKey)
        val encodedId = URLEncoder.encode(session.userId, "UTF-8")
        val req = Request.Builder()
            .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/profiles?id=eq.$encodedId&select=*&limit=1")
            .get()
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .header("Authorization", "Bearer ${session.accessToken}")
            .build()
        val res = http.executeJsonChecked(req)
        val arr = JSONArray(res.body.ifBlank { "[]" })
        val obj = arr.optJSONObject(0) ?: return null
        val parsed = parseUserProfile(obj, fallbackEmail = session.email)
        cache.primeCache(cacheKey, parsed)
        return parsed
    }

    suspend fun updateProfileDetails(
        session: UserSession,
        displayName: String,
        bio: String?,
    ): UserProfile {
        val cleanName = displayName.trim().ifEmpty { session.displayName }
        val payload = JSONObject()
            .put("display_name", cleanName)
            .put("bio", bio?.trim()?.ifBlank { JSONObject.NULL } ?: JSONObject.NULL)
        val encodedId = URLEncoder.encode(session.userId, "UTF-8")
        val req = Request.Builder()
            .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/profiles?id=eq.$encodedId")
            .patch(BoooqdHttpClient.jsonBody(payload))
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .header("Authorization", "Bearer ${session.accessToken}")
            .header("Content-Type", "application/json")
            .header("Prefer", "return=representation")
            .build()

        val res = http.executeJsonChecked(req)
        cache.invalidate("profile:")
        cache.invalidate(cache.userCacheKey(session.userId, "profile"))
        cache.invalidate("collections:owner:")

        val updated = JSONArray(res.body.ifBlank { "[]" }).optJSONObject(0)
        return if (updated != null) {
            parseUserProfile(updated, fallbackEmail = session.email)
        } else {
            fetchOwnProfile(session) ?: UserProfile(
                id = session.userId,
                displayName = cleanName,
                bio = bio?.trim(),
                email = session.email,
            )
        }
    }

    suspend fun updateProfilePreferences(
        session: UserSession,
        preferences: JSONObject,
    ) {
        val payload = JSONObject().put("preferences", preferences)
        val encodedId = URLEncoder.encode(session.userId, "UTF-8")
        val req = Request.Builder()
            .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/profiles?id=eq.$encodedId")
            .patch(BoooqdHttpClient.jsonBody(payload))
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .header("Authorization", "Bearer ${session.accessToken}")
            .header("Content-Type", "application/json")
            .build()
        runCatching { http.executeJsonChecked(req) }
        cache.invalidate(cache.userCacheKey(session.userId, "profile"))
        cache.invalidate("profile:")
    }

    suspend fun getPublicProfile(idOrUsername: String, accessToken: String?): UserProfile? {
        val cleanKey = idOrUsername.trim().removePrefix("@")
        if (cleanKey.isEmpty()) return null
        val isUuid = UUID_RE.matches(cleanKey)
        val bearer = accessToken ?: OpenShelfConfig.SUPABASE_ANON_KEY

        return cache.cachedSWR(
            key = "profile:${cache.activeAuthScope}:${cleanKey.lowercase()}",
            freshTtlMs = 120_000L,
            staleTtlMs = 480_000L,
        ) {
            if (publicProfileRpcSupported != false) {
                val rpcReq = Request.Builder()
                    .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/rpc/get_public_profile")
                    .post(BoooqdHttpClient.jsonBody(JSONObject().put("p_id_or_username", cleanKey)))
                    .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                    .header("Authorization", "Bearer $bearer")
                    .header("Content-Type", "application/json")
                    .build()
                val res = http.executeText(rpcReq)
                if (res.statusCode in 200..299 && res.body.trim().startsWith("{")) {
                    publicProfileRpcSupported = true
                    return@cachedSWR parseUserProfile(JSONObject(res.body))
                }
                if (isMissingCapability(res.statusCode, res.body)) {
                    publicProfileRpcSupported = false
                }
            }

            if (publicProfilesViewSupported != false) {
                val filter = if (isUuid) "id=eq.${urlEncode(cleanKey)}" else "username=ilike.${urlEncode(cleanKey)}"
                val req = Request.Builder()
                    .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/public_profiles?$filter&select=*&limit=1")
                    .get()
                    .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                    .header("Authorization", "Bearer $bearer")
                    .build()
                val res = http.executeText(req)
                if (res.statusCode in 200..299) {
                    publicProfilesViewSupported = true
                    val obj = JSONArray(res.body.ifBlank { "[]" }).optJSONObject(0)
                    if (obj != null) return@cachedSWR parseUserProfile(obj)
                } else if (isMissingCapability(res.statusCode, res.body)) {
                    publicProfilesViewSupported = false
                }
            }

            val filter = if (isUuid) "id=eq.${urlEncode(cleanKey)}" else "username=ilike.${urlEncode(cleanKey)}"
            val req = Request.Builder()
                .url(
                    "${OpenShelfConfig.SUPABASE_URL}/rest/v1/profiles?$filter" +
                        "&select=id,display_name,username,avatar_url,banner_url,bio,role,created_at&limit=1",
                )
                .get()
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $bearer")
                .build()
            val res = http.executeText(req)
            if (res.statusCode in 200..299) {
                val obj = JSONArray(res.body.ifBlank { "[]" }).optJSONObject(0) ?: return@cachedSWR null
                return@cachedSWR parseUserProfile(obj)
            }
            null
        }
    }

    suspend fun getCreatorFollowState(
        creatorId: String,
        viewerId: String?,
        accessToken: String?,
    ): CreatorFollowState {
        if (creatorId.isBlank() || creatorFollowsSupported == false) return CreatorFollowState()
        val bearer = accessToken ?: OpenShelfConfig.SUPABASE_ANON_KEY

        val rpcReq = Request.Builder()
            .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/rpc/get_creator_follow_state")
            .post(BoooqdHttpClient.jsonBody(JSONObject().put("p_creator_id", creatorId)))
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .header("Authorization", "Bearer $bearer")
            .header("Content-Type", "application/json")
            .build()
        val rpcRes = http.executeText(rpcReq)
        if (rpcRes.statusCode in 200..299 && rpcRes.body.trim().startsWith("{")) {
            creatorFollowsSupported = true
            val obj = JSONObject(rpcRes.body)
            return CreatorFollowState(
                followerCount = obj.optIntNullable("follower_count") ?: 0,
                iFollow = obj.optBooleanOrFalse("i_follow"),
            )
        }
        if (isMissingCapability(rpcRes.statusCode, rpcRes.body)) {
            creatorFollowsSupported = false
        }

        if (!viewerId.isNullOrBlank()) {
            val req = Request.Builder()
                .url(
                    "${OpenShelfConfig.SUPABASE_URL}/rest/v1/creator_follows" +
                        "?creator_id=eq.${urlEncode(creatorId)}&follower_id=eq.${urlEncode(viewerId)}&select=follower_id&limit=1",
                )
                .get()
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $bearer")
                .build()
            val res = http.executeText(req)
            if (res.statusCode in 200..299) {
                val hasRow = JSONArray(res.body.ifBlank { "[]" }).length() > 0
                return CreatorFollowState(followerCount = if (hasRow) 1 else 0, iFollow = hasRow)
            }
        }
        return CreatorFollowState()
    }

    suspend fun toggleCreatorFollow(
        creatorId: String,
        viewerId: String,
        currentlyFollowing: Boolean,
        accessToken: String,
    ): CreatorFollowState {
        if (creatorId.isBlank() || creatorId == viewerId) {
            return CreatorFollowState(followerCount = 0, iFollow = false)
        }
        if (currentlyFollowing) {
            val delReq = Request.Builder()
                .url(
                    "${OpenShelfConfig.SUPABASE_URL}/rest/v1/creator_follows" +
                        "?creator_id=eq.${urlEncode(creatorId)}&follower_id=eq.${urlEncode(viewerId)}",
                )
                .delete()
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $accessToken")
                .build()
            http.executeJsonChecked(delReq)
        } else {
            val addReq = Request.Builder()
                .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/creator_follows")
                .post(
                    BoooqdHttpClient.jsonBody(
                        JSONObject()
                            .put("creator_id", creatorId)
                            .put("follower_id", viewerId),
                    ),
                )
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $accessToken")
                .header("Content-Type", "application/json")
                .header("Prefer", "resolution=ignore-duplicates")
                .build()
            http.executeJsonChecked(addReq)
        }
        return getCreatorFollowState(creatorId, viewerId, accessToken)
    }

    suspend fun deleteMyAccount(session: UserSession) {
        val req = Request.Builder()
            .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/rpc/delete_my_account")
            .post(BoooqdHttpClient.jsonBody(JSONObject()))
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .header("Authorization", "Bearer ${session.accessToken}")
            .header("Content-Type", "application/json")
            .build()
        http.executeJsonChecked(req)
        signOut()
    }

    private suspend fun fetchAuthUser(accessToken: String): JSONObject? {
        val req = Request.Builder()
            .url("${OpenShelfConfig.SUPABASE_URL}/auth/v1/user")
            .get()
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .header("Authorization", "Bearer $accessToken")
            .build()
        val res = runCatching { http.executeText(req) }.getOrNull() ?: return null
        if (res.statusCode !in 200..299) return null
        return runCatching { JSONObject(res.body) }.getOrNull()
    }

    private fun parseAuthSessionResponse(raw: String, fallback: UserSession? = null): UserSession? {
        return runCatching {
            val obj = JSONObject(raw)
            val access = obj.optCleanString("access_token")
            if (access.isEmpty()) return null
            val refresh = obj.optCleanString("refresh_token", fallback?.refreshToken.orEmpty())
            val expiresIn = obj.optLongOrZero("expires_in").takeIf { it > 0L } ?: 3600L
            val expiresAt = obj.optLongOrZero("expires_at")
                .takeIf { it > 0L }
                ?: ((System.currentTimeMillis() / 1000L) + expiresIn)
            val user = obj.optJSONObject("user")
            val uid = user?.optCleanString("id") ?: fallback?.userId.orEmpty()
            if (uid.isEmpty()) return null
            val email = user?.optCleanString("email") ?: fallback?.email.orEmpty()
            val displayName = extractUserDisplayName(user).ifBlank {
                fallback?.displayName.orEmpty().ifBlank { email.substringBefore("@") }
            }
            UserSession(
                accessToken = access,
                userId = uid,
                email = email,
                displayName = displayName,
                refreshToken = refresh,
                expiresAtEpochSec = expiresAt,
            )
        }.getOrNull()
    }

    private fun extractUserDisplayName(user: JSONObject?): String {
        val meta = user?.optJSONObject("user_metadata")
        return meta?.optNullableString("full_name")
            ?: meta?.optNullableString("name")
            ?: meta?.optNullableString("display_name")
            ?: user?.optNullableString("email")?.substringBefore("@")
            ?: "Reader"
    }

    private fun parseUserProfile(obj: JSONObject, fallbackEmail: String? = null): UserProfile {
        val prefsObj = obj.optJSONObject("preferences")
        val avatar = OpenShelfConfig.normalizeWorkerCoverUrl(obj.optNullableString("avatar_url"))
            ?: prefsObj?.optNullableString("avatar_url")
        val banner = obj.optNullableString("banner_url")
            ?: prefsObj?.optNullableString("banner_url")
        return UserProfile(
            id = obj.optCleanString("id", UUID.randomUUID().toString()),
            displayName = obj.optCleanString("display_name", obj.optCleanString("username", "Reader")),
            username = obj.optNullableString("username"),
            bio = obj.optNullableString("bio"),
            avatarUrl = avatar,
            role = obj.optCleanString("role", "reader"),
            banned = obj.optBooleanOrFalse("banned"),
            bannedReason = obj.optNullableString("banned_reason"),
            followerCount = obj.optIntNullable("follower_count") ?: 0,
            iFollow = obj.optBooleanOrFalse("i_follow"),
            createdAt = obj.optCleanString("created_at"),
            email = obj.optNullableString("email") ?: fallbackEmail,
            bannerUrl = banner,
        )
    }

    private fun isMissingCapability(statusCode: Int, body: String): Boolean {
        if (statusCode == 404) return true
        val lower = body.lowercase()
        return lower.contains("pgrst202") ||
            lower.contains("42883") ||
            lower.contains("42p01") ||
            lower.contains("does not exist") ||
            lower.contains("schema cache")
    }

    private fun urlEncode(value: String): String = URLEncoder.encode(value, "UTF-8")

    companion object {
        private val UUID_RE = Regex("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$", RegexOption.IGNORE_CASE)
    }
}
