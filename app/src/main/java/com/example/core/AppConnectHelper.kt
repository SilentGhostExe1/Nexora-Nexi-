package com.example.core

import android.content.ClipboardManager
import android.content.Context
import com.example.BuildConfig
import com.example.data.DevPlatform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Result of starting GitHub's secret-free OAuth Device Authorization Flow.
 */
data class GitHubDeviceCodeSession(
    val deviceCode: String,
    val userCode: String,
    val verificationUri: String,
    val expiresInSeconds: Int,
    val intervalSeconds: Int,
)

sealed interface GitHubDevicePollResult {
    data class Authorized(val accessToken: String) : GitHubDevicePollResult
    data class Failed(val message: String) : GitHubDevicePollResult
    data object Expired : GitHubDevicePollResult
}

/**
 * Helper powering one-tap external app authorization links, safe return-to-app token
 * detection, and optional secret-free GitHub OAuth Device Flow (when
 * GH_OAUTH_CLIENT_ID is configured via Secrets / BuildConfig).
 */
object AppConnectHelper {
    const val BUFFER_CONNECT_URL = "https://publish.buffer.com/settings/api"
    const val GITHUB_TOKEN_CONNECT_URL =
        "https://github.com/settings/tokens/new?description=Nexora%20Nexi&scopes=repo,read:user"
    const val SUPABASE_TOKEN_CONNECT_URL = "https://supabase.com/dashboard/account/tokens"
    const val VERCEL_TOKEN_CONNECT_URL = "https://vercel.com/account/tokens"
    const val CLOUDFLARE_TOKEN_CONNECT_URL = "https://dash.cloudflare.com/profile/api-tokens"

    private const val GITHUB_DEVICE_CODE_URL = "https://github.com/login/device/code"
    private const val GITHUB_DEVICE_TOKEN_URL = "https://github.com/login/oauth/access_token"

    private val SAFE_TOKEN_CHARS = Regex("^[A-Za-z0-9._\\-]+$")
    private val HEX_OR_ALNUM_36 = Regex("^[A-Za-z0-9_\\-]{32,512}$")

    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    /**
     * Returns the most direct sign-in / authorization URL for creating or authorizing access.
     */
    fun authorizeUrlFor(platform: DevPlatform): String = when (platform) {
        DevPlatform.GITHUB -> GITHUB_TOKEN_CONNECT_URL
        DevPlatform.SUPABASE -> SUPABASE_TOKEN_CONNECT_URL
        DevPlatform.VERCEL -> VERCEL_TOKEN_CONNECT_URL
        DevPlatform.CLOUDFLARE -> CLOUDFLARE_TOKEN_CONNECT_URL
        DevPlatform.FIREBASE -> platform.dashboardUrl
    }

    /**
     * Returns the configured public GitHub OAuth Client ID, or blank when unset/placeholder.
     */
    fun githubOAuthClientId(): String {
        val raw = runCatching { BuildConfig.GH_OAUTH_CLIENT_ID }.getOrDefault("").trim()
        if (raw.isEmpty() || raw.contains("DEFAULT_VALUE", ignoreCase = true)) {
            return ""
        }
        return raw
    }

    fun isGitHubDeviceFlowAvailable(): Boolean = githubOAuthClientId().isNotEmpty()

    /**
     * Validates that a clipboard candidate resembles a real API token for the given platform
     * so normal copied chat text or URLs are never suggested or transmitted.
     */
    fun looksLikeTokenFor(platform: DevPlatform, raw: String): Boolean {
        val token = raw.trim()
        if (!isBaseTokenShape(token)) return false
        return when (platform) {
            DevPlatform.GITHUB ->
                token.startsWith("ghp_") ||
                    token.startsWith("github_pat_") ||
                    token.startsWith("gho_") ||
                    token.startsWith("ghu_") ||
                    token.startsWith("ghs_") ||
                    HEX_OR_ALNUM_36.matches(token)
            DevPlatform.SUPABASE ->
                token.startsWith("sbp_") ||
                    (token.startsWith("eyJ") && token.count { it == '.' } == 2 && token.length >= 60)
            DevPlatform.VERCEL ->
                token.startsWith("vcp_") ||
                    token.startsWith("vercel_") ||
                    (token.length >= 24 && SAFE_TOKEN_CHARS.matches(token))
            DevPlatform.CLOUDFLARE ->
                token.length >= 32 && SAFE_TOKEN_CHARS.matches(token)
            DevPlatform.FIREBASE -> false
        }
    }

    fun looksLikeBufferToken(raw: String): Boolean {
        val token = raw.trim()
        return isBaseTokenShape(token) && token.length >= 24 && SAFE_TOKEN_CHARS.matches(token)
    }

    private fun isBaseTokenShape(token: String): Boolean {
        if (token.length !in 16..512) return false
        if (token.any { it.isWhitespace() }) return false
        if (token.startsWith("http://", ignoreCase = true) ||
            token.startsWith("https://", ignoreCase = true)
        ) {
            return false
        }
        return SAFE_TOKEN_CHARS.matches(token)
    }

    /**
     * Safely reads the primary clipboard item only when it matches the expected token shape.
     * Should only be invoked in response to an explicit user-initiated connect flow returning
     * to the foreground.
     */
    fun readClipboardTokenIfMatching(
        context: Context,
        matcher: (String) -> Boolean,
    ): String? {
        return try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                ?: return null
            val clip = clipboard.primaryClip ?: return null
            if (clip.itemCount <= 0) return null
            val text = clip.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty()
            if (text.isNotEmpty() && matcher(text)) text else null
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Starts GitHub's official OAuth Device Authorization Flow (no client secret required).
     */
    suspend fun startGitHubDeviceFlow(): Result<GitHubDeviceCodeSession> =
        withContext(Dispatchers.IO) {
            val clientId = githubOAuthClientId()
            if (clientId.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("GitHub OAuth Client ID missing"))
            }
            runCatching {
                val body = FormBody.Builder()
                    .add("client_id", clientId)
                    .add("scope", "repo read:user")
                    .build()
                val req = Request.Builder()
                    .url(GITHUB_DEVICE_CODE_URL)
                    .addHeader("Accept", "application/json")
                    .post(body)
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("GitHub Device Flow HTTP ${resp.code}")
                    }
                    val json = JSONObject(raw)
                    val deviceCode = json.optString("device_code").trim()
                    val userCode = json.optString("user_code").trim()
                    val rawUri = json.optString("verification_uri").trim()
                    val safeUri = if (rawUri.startsWith("https://github.com/")) {
                        rawUri
                    } else {
                        "https://github.com/login/device"
                    }
                    if (deviceCode.isEmpty() || userCode.isEmpty()) {
                        throw IllegalStateException("Invalid GitHub device authorization response")
                    }
                    GitHubDeviceCodeSession(
                        deviceCode = deviceCode,
                        userCode = userCode,
                        verificationUri = safeUri,
                        expiresInSeconds = json.optInt("expires_in", 900).coerceIn(60, 1200),
                        intervalSeconds = json.optInt("interval", 5).coerceIn(5, 20),
                    )
                }
            }
        }

    /**
     * Polls GitHub until the user approves the device code in the browser or it expires.
     */
    suspend fun pollGitHubDeviceToken(session: GitHubDeviceCodeSession): GitHubDevicePollResult =
        withContext(Dispatchers.IO) {
            val clientId = githubOAuthClientId()
            if (clientId.isEmpty()) {
                return@withContext GitHubDevicePollResult.Failed("GitHub OAuth Client ID missing")
            }
            val deadlineMs = System.currentTimeMillis() + session.expiresInSeconds * 1000L
            var intervalMs = session.intervalSeconds * 1000L

            while (System.currentTimeMillis() < deadlineMs) {
                delay(intervalMs)
                val body = FormBody.Builder()
                    .add("client_id", clientId)
                    .add("device_code", session.deviceCode)
                    .add("grant_type", "urn:ietf:params:oauth:grant-type:device_code")
                    .build()
                val req = Request.Builder()
                    .url(GITHUB_DEVICE_TOKEN_URL)
                    .addHeader("Accept", "application/json")
                    .post(body)
                    .build()
                try {
                    val outcome: GitHubDevicePollResult? = httpClient.newCall(req).execute().use { resp ->
                        val raw = resp.body?.string().orEmpty()
                        val json = JSONObject(raw)
                        val accessToken = json.optString("access_token").trim()
                        if (accessToken.isNotEmpty()) {
                            return@use GitHubDevicePollResult.Authorized(accessToken)
                        }
                        when (json.optString("error").trim()) {
                            "authorization_pending" -> null
                            "slow_down" -> {
                                intervalMs = (intervalMs + 5000L).coerceAtMost(25_000L)
                                null
                            }
                            "expired_token" -> GitHubDevicePollResult.Expired
                            "access_denied" -> GitHubDevicePollResult.Failed("Authorization denied")
                            else -> GitHubDevicePollResult.Failed(
                                json.optString("error_description").ifBlank { "GitHub auth failed" }
                            )
                        }
                    }
                    if (outcome != null) return@withContext outcome
                } catch (e: Exception) {
                    return@withContext GitHubDevicePollResult.Failed(
                        e.localizedMessage ?: "Network error while checking GitHub authorization"
                    )
                }
            }
            GitHubDevicePollResult.Expired
        }
}
