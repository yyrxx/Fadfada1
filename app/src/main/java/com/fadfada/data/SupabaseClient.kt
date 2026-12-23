
package com.fadfada.data

import android.content.SharedPreferences
import android.net.Uri
import com.fadfada.core.AppConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Lightweight Supabase REST / GoTrue / Storage client over OkHttp.
 * Matches every table, view, RPC, and storage policy defined in
 * supabase/migrations/20260101000000_init.sql.
 */
sealed class AuthCallbackResult {
    data class SignedIn(val isRecovery: Boolean) : AuthCallbackResult()
    data class Error(val message: String) : AuthCallbackResult()
    data object Ignored : AuthCallbackResult()
}

object SupabaseClient {
    val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private var prefs: SharedPreferences? = null

    @Volatile
    var url: String = ""
        private set

    @Volatile
    var anonKey: String = ""
        private set

    @Volatile
    var session: AuthSession? = null
        private set

    val isConfigured: Boolean
        get() = url.isNotEmpty() && anonKey.isNotEmpty()

    val currentUserId: String?
        get() = session?.userId

    val currentUserEmail: String?
        get() = session?.email

    fun init(sharedPreferences: SharedPreferences) {
        prefs = sharedPreferences
        val buildUrl = AppConfig.buildSupabaseUrl
        val buildKey = AppConfig.buildSupabaseAnonKey
        val savedUrl = sharedPreferences.getString(AppConfig.PREF_URL, "")?.trim()?.trimEnd('/') ?: ""
        val savedKey = sharedPreferences.getString(AppConfig.PREF_KEY, "")?.trim() ?: ""

        url = buildUrl.ifEmpty { savedUrl }
        anonKey = buildKey.ifEmpty { savedKey }

        val access = sharedPreferences.getString(AppConfig.PREF_ACCESS_TOKEN, null)
        val refresh = sharedPreferences.getString(AppConfig.PREF_REFRESH_TOKEN, null)
        val uid = sharedPreferences.getString(AppConfig.PREF_USER_ID, null)
        val email = sharedPreferences.getString(AppConfig.PREF_USER_EMAIL, null)
        if (!access.isNullOrEmpty() && !refresh.isNullOrEmpty() && !uid.isNullOrEmpty()) {
            session = AuthSession(access, refresh, uid, email)
        }
    }

    fun configure(projectUrl: String, key: String) {
        val cleanUrl = projectUrl.trim().trimEnd('/')
        val cleanKey = key.trim()
        require(cleanUrl.startsWith("http://") || cleanUrl.startsWith("https://")) {
            "Project URL must start with https://"
        }
        require(cleanKey.length >= 20) {
            "Invalid anon key"
        }
        url = cleanUrl
        anonKey = cleanKey
        prefs?.edit()
            ?.putString(AppConfig.PREF_URL, cleanUrl)
            ?.putString(AppConfig.PREF_KEY, cleanKey)
            ?.apply()
    }

    fun saveSession(newSession: AuthSession?) {
        session = newSession
        val editor = prefs?.edit() ?: return
        if (newSession == null) {
            editor.remove(AppConfig.PREF_ACCESS_TOKEN)
                .remove(AppConfig.PREF_REFRESH_TOKEN)
                .remove(AppConfig.PREF_USER_ID)
                .remove(AppConfig.PREF_USER_EMAIL)
        } else {
            editor.putString(AppConfig.PREF_ACCESS_TOKEN, newSession.accessToken)
                .putString(AppConfig.PREF_REFRESH_TOKEN, newSession.refreshToken)
                .putString(AppConfig.PREF_USER_ID, newSession.userId)
                .putString(AppConfig.PREF_USER_EMAIL, newSession.email)
        }
        editor.apply()
    }

    private fun requireConfig() {
        if (!isConfigured) {
            throw SupabaseException("config", message = "Supabase project not configured")
        }
    }

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun buildQueryString(params: List<Pair<String, String>>): String {
        if (params.isEmpty()) return ""
        return params.joinToString("&", prefix = "?") { (k, v) -> "$k=${enc(v)}" }
    }

    private fun parseSession(obj: JsonObject): AuthSession? {
        val target = (obj["session"] as? JsonObject) ?: obj
        val access = target.strOrNull("access_token") ?: return null
        val refresh = target.strOrNull("refresh_token") ?: return null
        val user = (target["user"] as? JsonObject) ?: (obj["user"] as? JsonObject) ?: return null
        val uid = user.strOrNull("id") ?: return null
        val email = user.strOrNull("email")
        return AuthSession(access, refresh, uid, email)
    }

    private fun authHeaders(useSessionToken: Boolean = true): Map<String, String> {
        val token = if (useSessionToken) session?.accessToken ?: anonKey else anonKey
        return mapOf(
            "apikey" to anonKey,
            "Authorization" to "Bearer $token",
        )
    }

    private fun throwHttpError(kind: String, status: Int, body: String): Nothing {
        var errCode: String? = null
        var errMsg = body.ifBlank { "HTTP $status" }
        try {
            val parsed = json.parseToJsonElement(body).asObjectOrNull()
            if (parsed != null) {
                errCode = parsed.strOrNull("code") ?: parsed.strOrNull("error_code")
                errMsg = parsed.strOrNull("message")
                    ?: parsed.strOrNull("error_description")
                    ?: parsed.strOrNull("msg")
                    ?: parsed.strOrNull("error")
                    ?: errMsg
            }
        } catch (_: Throwable) {
        }
        throw SupabaseException(kind = kind, code = errCode, message = errMsg, statusCode = status)
    }

    private suspend fun executeRaw(
        request: Request,
        kind: String,
        allowRefresh: Boolean = true,
    ): Pair<Int, String> = withContext(Dispatchers.IO) {
        try {
            http.newCall(request).execute().use { resp ->
                val body = resp.body?.string() ?: ""
                if (resp.code == 401 && allowRefresh && session != null && !request.url.encodedPath.contains("/auth/v1/token")) {
                    val refreshed = refreshSessionInternal()
                    if (refreshed) {
                        val retried = request.newBuilder()
                            .header("Authorization", "Bearer ${session!!.accessToken}")
                            .build()
                        return@withContext executeRaw(retried, kind, allowRefresh = false)
                    }
                }
                if (!resp.isSuccessful) {
                    throwHttpError(kind, resp.code, body)
                }
                resp.code to body
            }
        } catch (e: SupabaseException) {
            throw e
        } catch (e: IOException) {
            throw SupabaseException("network", message = e.message ?: "Network error")
        }
    }

    private fun refreshSessionInternal(): Boolean {
        val current = session ?: return false
        val bodyObj = buildJsonObject {
            put("refresh_token", current.refreshToken)
        }
        val req = Request.Builder()
            .url("$url/auth/v1/token?grant_type=refresh_token")
            .header("apikey", anonKey)
            .header("Authorization", "Bearer $anonKey")
            .post(bodyObj.toString().toRequestBody(jsonMediaType))
            .build()
        return try {
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    if (resp.code == 400 || resp.code == 401) {
                        saveSession(null)
                    }
                    return false
                }
                val parsed = json.parseToJsonElement(resp.body?.string() ?: "").asObjectOrNull()
                    ?: return false
                val next = parseSession(parsed) ?: return false
                saveSession(next)
                true
            }
        } catch (_: Throwable) {
            false
        }
    }

    // -----------------------------------------------------------------------
    // Auth endpoints
    // -----------------------------------------------------------------------

    suspend fun signIn(email: String, password: String): AuthSession {
        requireConfig()
        val payload = buildJsonObject {
            put("email", email.trim())
            put("password", password)
        }
        val req = Request.Builder()
            .url("$url/auth/v1/token?grant_type=password")
            .apply { authHeaders(false).forEach { (k, v) -> header(k, v) } }
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        val (_, body) = executeRaw(req, "auth", allowRefresh = false)
        val parsed = json.parseToJsonElement(body).asObjectOrNull()
            ?: throw SupabaseException("auth", message = "Invalid auth response")
        val sess = parseSession(parsed)
            ?: throw SupabaseException("auth", message = "Missing session in auth response")
        saveSession(sess)
        return sess
    }

    /** Returns AuthSession if immediately signed in, or null if email confirmation is required. */
    suspend fun signUp(
        email: String,
        password: String,
        username: String,
        displayName: String,
        locale: String = "ar",
    ): AuthSession? {
        requireConfig()
        val payload = buildJsonObject {
            put("email", email.trim().lowercase())
            put("password", password)
            put(
                "data",
                buildJsonObject {
                    put("username", username.trim())
                    put("display_name", displayName.trim())
                    put("locale", locale)
                },
            )
        }
        val req = Request.Builder()
            .url("$url/auth/v1/signup?redirect_to=${enc(AppConfig.AUTH_REDIRECT_URL)}")
            .apply { authHeaders(false).forEach { (k, v) -> header(k, v) } }
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        val (_, body) = executeRaw(req, "auth", allowRefresh = false)
        val parsed = json.parseToJsonElement(body).asObjectOrNull()
            ?: return null
        val sess = parseSession(parsed)
        if (sess != null) saveSession(sess)
        return sess
    }

    suspend fun signOut() {
        if (isConfigured && session != null) {
            try {
                val req = Request.Builder()
                    .url("$url/auth/v1/logout")
                    .apply { authHeaders(true).forEach { (k, v) -> header(k, v) } }
                    .post("{}".toRequestBody(jsonMediaType))
                    .build()
                executeRaw(req, "auth", allowRefresh = false)
            } catch (_: Throwable) {
            }
        }
        saveSession(null)
    }

    suspend fun recoverPassword(email: String) {
        requireConfig()
        val payload = buildJsonObject {
            put("email", email.trim())
        }
        val req = Request.Builder()
            .url("$url/auth/v1/recover?redirect_to=${enc(AppConfig.AUTH_REDIRECT_URL)}")
            .apply { authHeaders(false).forEach { (k, v) -> header(k, v) } }
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        executeRaw(req, "auth", allowRefresh = false)
    }

    /**
     * Sends an email OTP for account deletion confirmation.
     *
     * The OTP is verified by the delete-account Edge Function.
     * This method does not create or replace the current app session.
     */
    suspend fun requestAccountDeletionOtp(email: String) {
        requireConfig()

        val currentEmail = currentUserEmail?.trim()?.lowercase()
        val requestedEmail = email.trim().lowercase()

        if (currentUserId.isNullOrBlank()) {
            throw SupabaseException("auth", message = "You must be signed in")
        }

        if (currentEmail.isNullOrBlank() || requestedEmail != currentEmail) {
            throw SupabaseException(
                "auth",
                message = "The email does not match the signed-in account",
            )
        }

        val payload = buildJsonObject {
            put("email", requestedEmail)
            put("create_user", false)
        }

        val req = Request.Builder()
            .url("$url/auth/v1/otp")
            .apply {
                authHeaders(false).forEach { (k, v) -> header(k, v) }
            }
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        executeRaw(req, "auth", allowRefresh = false)
    }

    /**
     * Verifies the deletion OTP on the server and requests permanent deletion.
     *
     * The Edge Function must:
     * - Validate the current user's access token.
     * - Verify the supplied email OTP using Supabase Auth.
     * - Confirm that the verified user ID matches the caller's user ID.
     * - Delete the user's data and Auth account using its server-side service role.
     *
     * The app session is cleared only after the Edge Function succeeds.
     */
    suspend fun deleteAccount(email: String, otp: String) {
        requireConfig()

        val currentSession = session
            ?: throw SupabaseException("auth", message = "You must be signed in")

        val requestedEmail = email.trim().lowercase()
        val currentEmail = currentSession.email?.trim()?.lowercase()

        if (currentEmail.isNullOrBlank() || requestedEmail != currentEmail) {
            throw SupabaseException(
                "auth",
                message = "The email does not match the signed-in account",
            )
        }

        val cleanOtp = otp.trim()
        if (cleanOtp.isBlank()) {
            throw SupabaseException("auth", message = "Verification code is required")
        }

        val payload = buildJsonObject {
            put("email", requestedEmail)
            put("token", cleanOtp)
        }

        val req = Request.Builder()
            .url("$url/functions/v1/delete-account")
            .apply {
                authHeaders(true).forEach { (k, v) -> header(k, v) }
                header("Content-Type", "application/json")
            }
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        executeRaw(req, "account_deletion", allowRefresh = false)

        // Clear the local session only after the server confirms deletion.
        saveSession(null)
    }

    /**
     * Handles Supabase Auth redirect deep links (fadfada://auth/callback)
     * supporting both implicit token fragments (#access_token=...&refresh_token=...)
     * and OTP token hashes (?token_hash=...&type=...).
     */
    suspend fun handleAuthCallback(uri: Uri): AuthCallbackResult {
        if (!isConfigured) return AuthCallbackResult.Ignored
        val scheme = uri.scheme?.lowercase() ?: return AuthCallbackResult.Ignored
        if (scheme != "fadfada" || uri.host?.lowercase() != "auth") {
            return AuthCallbackResult.Ignored
        }

        val params = mutableMapOf<String, String>()
        uri.queryParameterNames.forEach { key ->
            uri.getQueryParameter(key)?.let { params[key] = it }
        }
        uri.fragment?.split("&")?.forEach { pair ->
            val eq = pair.indexOf('=')
            if (eq > 0) {
                val k = java.net.URLDecoder.decode(pair.substring(0, eq), "UTF-8")
                val v = java.net.URLDecoder.decode(pair.substring(eq + 1), "UTF-8")
                params[k] = v
            }
        }

        val err = params["error_description"] ?: params["error"]
        if (!err.isNullOrBlank()) {
            return AuthCallbackResult.Error(err)
        }

        val type = params["type"]?.lowercase().orEmpty()
        val isRecovery = type == "recovery"

        val accessToken = params["access_token"]
        val refreshToken = params["refresh_token"]
        if (!accessToken.isNullOrBlank() && !refreshToken.isNullOrBlank()) {
            return try {
                val userReq = Request.Builder()
                    .url("$url/auth/v1/user")
                    .header("apikey", anonKey)
                    .header("Authorization", "Bearer $accessToken")
                    .get()
                    .build()
                val (_, body) = executeRaw(userReq, "auth", allowRefresh = false)
                val obj = json.parseToJsonElement(body).asObjectOrNull()
                    ?: return AuthCallbackResult.Error("Invalid user response")
                val uid = obj.strOrNull("id")
                    ?: return AuthCallbackResult.Error("Missing user id")
                val email = obj.strOrNull("email")
                saveSession(AuthSession(accessToken, refreshToken, uid, email))
                AuthCallbackResult.SignedIn(isRecovery = isRecovery)
            } catch (e: Throwable) {
                AuthCallbackResult.Error(e.message ?: "Auth error")
            }
        }

        val tokenHash = params["token_hash"] ?: params["token"]
        if (!tokenHash.isNullOrBlank()) {
            return try {
                val verifyType = when (type) {
                    "signup" -> "signup"
                    "recovery" -> "recovery"
                    "email_change" -> "email_change"
                    "magiclink" -> "magiclink"
                    "email" -> "email"
                    else -> "email"
                }
                val payload = buildJsonObject {
                    put("token_hash", tokenHash)
                    put("type", verifyType)
                }
                val req = Request.Builder()
                    .url("$url/auth/v1/verify")
                    .apply { authHeaders(false).forEach { (k, v) -> header(k, v) } }
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()
                val (_, body) = executeRaw(req, "auth", allowRefresh = false)
                val parsed = json.parseToJsonElement(body).asObjectOrNull()
                    ?: return AuthCallbackResult.Error("Invalid verification response")
                val sess = parseSession(parsed)
                    ?: return AuthCallbackResult.Error("Missing session after verification")
                saveSession(sess)
                AuthCallbackResult.SignedIn(isRecovery = isRecovery)
            } catch (e: Throwable) {
                AuthCallbackResult.Error(e.message ?: "Verification failed")
            }
        }

        return AuthCallbackResult.Ignored
    }

    suspend fun updatePassword(password: String) {
        requireConfig()
        val payload = buildJsonObject {
            put("password", password)
        }
        val req = Request.Builder()
            .url("$url/auth/v1/user")
            .apply { authHeaders(true).forEach { (k, v) -> header(k, v) } }
            .put(payload.toString().toRequestBody(jsonMediaType))
            .build()
        executeRaw(req, "auth")
    }

    // -----------------------------------------------------------------------
    // PostgREST endpoints
    // -----------------------------------------------------------------------

    suspend fun select(
        table: String,
        columns: String = "*",
        filters: List<Pair<String, String>> = emptyList(),
        order: String? = null,
        limit: Int? = null,
        offset: Int? = null,
    ): List<JsonObject> {
        requireConfig()
        val params = mutableListOf("select" to columns)
        params.addAll(filters)
        if (order != null) params.add("order" to order)
        val req = Request.Builder()
            .url("$url/rest/v1/$table${buildQueryString(params)}")
            .apply {
                authHeaders(true).forEach { (k, v) -> header(k, v) }
                if (limit != null && offset != null) {
                    header("Range-Unit", "items")
                    header("Range", "$offset-${offset + limit - 1}")
                } else if (limit != null) {
                    header("Range-Unit", "items")
                    header("Range", "0-${(limit - 1).coerceAtLeast(0)}")
                }
            }
            .get()
            .build()
        val (_, body) = executeRaw(req, "postgrest")
        if (body.isBlank()) return emptyList()
        return json.parseToJsonElement(body).asObjectList()
    }

    suspend fun selectSingleOrNull(
        table: String,
        columns: String = "*",
        filters: List<Pair<String, String>> = emptyList(),
    ): JsonObject? {
        return select(table, columns, filters, limit = 1).firstOrNull()
    }

    suspend fun insert(
        table: String,
        body: JsonObject,
        upsert: Boolean = false,
        ignoreDuplicates: Boolean = false,
        returning: Boolean = false,
        selectColumns: String = "*",
    ): List<JsonObject> {
        requireConfig()
        val qs = if (returning) "?select=${enc(selectColumns)}" else ""
        val preferParts = mutableListOf<String>()
        if (returning) preferParts.add("return=representation") else preferParts.add("return=minimal")
        if (ignoreDuplicates) {
            preferParts.add("resolution=ignore-duplicates")
        } else if (upsert) {
            preferParts.add("resolution=merge-duplicates")
        }

        val req = Request.Builder()
            .url("$url/rest/v1/$table$qs")
            .apply {
                authHeaders(true).forEach { (k, v) -> header(k, v) }
                header("Prefer", preferParts.joinToString(","))
            }
            .post(body.toString().toRequestBody(jsonMediaType))
            .build()
        val (_, respBody) = executeRaw(req, "postgrest")
        if (!returning || respBody.isBlank()) return emptyList()
        return json.parseToJsonElement(respBody).asObjectList()
    }

    suspend fun update(
        table: String,
        body: JsonObject,
        filters: List<Pair<String, String>>,
    ) {
        requireConfig()
        val req = Request.Builder()
            .url("$url/rest/v1/$table${buildQueryString(filters)}")
            .apply {
                authHeaders(true).forEach { (k, v) -> header(k, v) }
                header("Prefer", "return=minimal")
            }
            .patch(body.toString().toRequestBody(jsonMediaType))
            .build()
        executeRaw(req, "postgrest")
    }

    /**
     * Deletes a post through the secure Supabase Edge Function.
     *
     * The Edge Function validates the current user's access token,
     * checks post ownership/permissions, removes its media from Storage,
     * then deletes the post record.
     *
     * Never place the service-role key inside the Android application.
     */
    suspend fun deletePost(postId: String) {
        requireConfig()

        val currentSession = session
            ?: throw SupabaseException("auth", message = "You must be signed in")

        val cleanPostId = postId.trim()
        if (cleanPostId.isBlank()) {
            throw SupabaseException("post_deletion", message = "Post ID is required")
        }

        val payload = buildJsonObject {
            put("post_id", cleanPostId)
        }

        val req = Request.Builder()
            .url("$url/functions/v1/delete-post")
            .apply {
                authHeaders(true).forEach { (k, v) -> header(k, v) }
                header("Content-Type", "application/json")
            }
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        val (_, body) = executeRaw(
            request = req,
            kind = "post_deletion",
            allowRefresh = true,
        )

        val response = try {
            json.parseToJsonElement(body).asObjectOrNull()
        } catch (_: Throwable) {
            null
        }

        if (response?.get("success")?.toString() != "true") {
            val message = response?.strOrNull("message")
                ?: "The server did not confirm post deletion"

            throw SupabaseException(
                kind = "post_deletion",
                message = message,
            )
        }
    }

    /**
     * Generic PostgREST delete.
     *
     * Keep this for other tables. For posts, call deletePost()
     * so the associated media is also removed from Storage.
     */
    suspend fun delete(
        table: String,
        filters: List<Pair<String, String>>,
    ) {
        requireConfig()
        val req = Request.Builder()
            .url("$url/rest/v1/$table${buildQueryString(filters)}")
            .apply {
                authHeaders(true).forEach { (k, v) -> header(k, v) }
                header("Prefer", "return=minimal")
            }
            .delete()
            .build()
        executeRaw(req, "postgrest")
    }

    suspend fun rpc(
        function: String,
        params: JsonObject = buildJsonObject {},
    ): JsonElement {
        requireConfig()
        val req = Request.Builder()
            .url("$url/rest/v1/rpc/$function")
            .apply { authHeaders(true).forEach { (k, v) -> header(k, v) } }
            .post(params.toString().toRequestBody(jsonMediaType))
            .build()
        val (_, body) = executeRaw(req, "postgrest")
        if (body.isBlank()) return JsonNull
        return json.parseToJsonElement(body)
    }

    // -----------------------------------------------------------------------
    // Storage endpoints
    // -----------------------------------------------------------------------

    suspend fun uploadBinary(
        bucket: String,
        path: String,
        bytes: ByteArray,
        contentType: String,
    ): String {
        requireConfig()
        val mediaType = contentType.toMediaType()
        val req = Request.Builder()
            .url("$url/storage/v1/object/$bucket/$path")
            .apply {
                authHeaders(true).forEach { (k, v) -> header(k, v) }
                header("x-upsert", "false")
            }
            .post(bytes.toRequestBody(mediaType))
            .build()
        executeRaw(req, "storage")
        return "$url/storage/v1/object/public/$bucket/$path"
    }
}
