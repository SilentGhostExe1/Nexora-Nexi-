package com.example.core

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import com.example.R
import com.example.data.DevPlatform
import com.example.data.DevPlatformConnection
import com.example.data.DevResourceItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val TAG = "DevCloudService"
private const val PREFS_DEV_CLOUD = "syncmuse_dev_cloud_secure"
private const val PREFS_AGENT_SETTINGS = "syncmuse_agent_settings"
private const val KEY_AUTO_SPAWN_AGENTS = "auto_spawn_agents_enabled"
private const val KEYSTORE_ALIAS = "syncmuse_dev_cloud_aes_key"
private const val ANDROID_KEYSTORE = "AndroidKeyStore"
private const val GCM_TAG_BITS = 128

private val GITHUB_REPO_SLUG_REGEX = Regex("^[a-zA-Z0-9._-]+/[a-zA-Z0-9._-]+$")

/**
 * Hardware-backed Android Keystore AES-GCM encryption helper for user-supplied
 * developer platform tokens. Tokens stay strictly local on device and are never
 * logged or persisted to Firestore.
 */
private object LocalTokenCipher {
    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEYSTORE_ALIAS, null) as? SecretKey
        if (existing != null) return existing
        val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        keyGen.init(
            KeyGenParameterSpec.Builder(
                KEYSTORE_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return keyGen.generateKey()
    }

    fun encrypt(plainText: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val ct = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))
        val combined = ByteArray(iv.size + ct.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(ct, 0, combined, iv.size, ct.size)
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    fun decrypt(encoded: String): String {
        val combined = Base64.decode(encoded, Base64.NO_WRAP)
        if (combined.size <= 12) return ""
        val iv = combined.copyOfRange(0, 12)
        val ct = combined.copyOfRange(12, combined.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
        return String(cipher.doFinal(ct), StandardCharsets.UTF_8)
    }
}

object AgentPrefs {
    fun isAutoSpawnEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_AGENT_SETTINGS, Context.MODE_PRIVATE)
            .getBoolean(KEY_AUTO_SPAWN_AGENTS, true)

    fun setAutoSpawnEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_AGENT_SETTINGS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_AUTO_SPAWN_AGENTS, enabled)
            .apply()
    }
}

object DevCloudService {

    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_DEV_CLOUD, Context.MODE_PRIVATE)

    fun saveCredentials(context: Context, platform: DevPlatform, token: String, secondary: String = "") {
        val editor = prefs(context).edit()
        val cleanToken = token.trim()
        val cleanSecondary = secondary.trim()
        if (cleanToken.isNotEmpty()) {
            try {
                editor.putString("tok_${platform.raw}", LocalTokenCipher.encrypt(cleanToken))
            } catch (e: Exception) {
                Log.w(TAG, "Keystore encryption unavailable; storing session-only token skipped", e)
            }
        }
        if (cleanSecondary.isNotEmpty()) {
            editor.putString("sec_${platform.raw}", cleanSecondary.take(200))
        } else {
            editor.remove("sec_${platform.raw}")
        }
        editor.apply()
    }

    fun clearCredentials(context: Context, platform: DevPlatform) {
        prefs(context).edit()
            .remove("tok_${platform.raw}")
            .remove("sec_${platform.raw}")
            .apply()
    }

    fun loadToken(context: Context, platform: DevPlatform): String {
        val enc = prefs(context).getString("tok_${platform.raw}", "").orEmpty()
        if (enc.isBlank()) return ""
        return try {
            LocalTokenCipher.decrypt(enc)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to decrypt stored token for ${platform.raw}", e)
            ""
        }
    }

    fun loadSecondary(context: Context, platform: DevPlatform): String =
        prefs(context).getString("sec_${platform.raw}", "").orEmpty()

    /**
     * Builds initial connection states for all 5 Dev Cloud platforms (Firebase is
     * natively connected to the active SyncMuse app project).
     */
    fun loadInitialConnections(context: Context, activeUserEmail: String): Map<DevPlatform, DevPlatformConnection> {
        val firebaseProjectId = runCatching { context.getString(R.string.project_id) }.getOrDefault("")
            .ifBlank { "syncmuse-firebase" }
        val firestoreDbId = runCatching { context.getString(R.string.firestore_database_id) }.getOrDefault("(default)")

        return DevPlatform.entries.associateWith { platform ->
            if (platform == DevPlatform.FIREBASE) {
                DevPlatformConnection(
                    platform = DevPlatform.FIREBASE,
                    isConnected = true,
                    isBuiltIn = true,
                    secondaryValue = firebaseProjectId,
                    statusNote = "Firestore & AI Logic actifs",
                    items = listOf(
                        DevResourceItem(
                            title = firebaseProjectId,
                            subtitle = "Base Firestore : ${firestoreDbId.take(36)}",
                            badge = "Actif",
                            url = "https://console.firebase.google.com/project/$firebaseProjectId/overview",
                        ),
                        DevResourceItem(
                            title = "Firebase Auth & App Check",
                            subtitle = activeUserEmail.ifBlank { "Google Sign-In actif" },
                            badge = "Sécurisé",
                            url = "https://console.firebase.google.com/project/$firebaseProjectId/authentication",
                        ),
                    ),
                )
            } else {
                val hasToken = loadToken(context, platform).isNotBlank()
                val secondary = loadSecondary(context, platform)
                DevPlatformConnection(
                    platform = platform,
                    isConnected = hasToken,
                    secondaryValue = secondary,
                    statusNote = if (hasToken) "Jeton enregistré (chiffré)" else "",
                )
            }
        }
    }

    /**
     * Validates a Supabase project URL strictly against HTTPS *.supabase.co to prevent
     * sending tokens to arbitrary/private hosts.
     */
    fun validateSupabaseProjectUrl(rawUrl: String): String? {
        val trimmed = rawUrl.trim().trimEnd('/')
        if (trimmed.isEmpty()) return null
        val candidate = if (trimmed.startsWith("https://", ignoreCase = true)) trimmed else "https://$trimmed"
        return try {
            val uri = URI(candidate)
            val host = uri.host?.lowercase().orEmpty()
            if (uri.scheme.equals("https", ignoreCase = true) &&
                host.endsWith(".supabase.co") &&
                !host.contains("..") &&
                uri.userInfo == null
            ) {
                "https://$host"
            } else null
        } catch (_: Exception) {
            null
        }
    }

    suspend fun refreshPlatform(
        context: Context,
        platform: DevPlatform,
        activeUserEmail: String = "",
    ): Result<DevPlatformConnection> = withContext(Dispatchers.IO) {
        if (platform == DevPlatform.FIREBASE) {
            return@withContext Result.success(
                loadInitialConnections(context, activeUserEmail).getValue(DevPlatform.FIREBASE)
            )
        }
        val token = loadToken(context, platform)
        val secondary = loadSecondary(context, platform)
        if (token.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Aucun jeton configuré pour ${platform.displayName}."))
        }
        runCatching {
            when (platform) {
                DevPlatform.GITHUB -> fetchGitHubRepos(token, secondary)
                DevPlatform.SUPABASE -> fetchSupabaseProjects(token, secondary)
                DevPlatform.VERCEL -> fetchVercelProjects(token, secondary)
                DevPlatform.CLOUDFLARE -> fetchCloudflareZones(token, secondary)
                DevPlatform.FIREBASE -> loadInitialConnections(context, activeUserEmail).getValue(DevPlatform.FIREBASE)
            }
        }
    }

    private fun fetchGitHubRepos(token: String, defaultRepo: String): DevPlatformConnection {
        val req = Request.Builder()
            .url("https://api.github.com/user/repos?sort=updated&per_page=8")
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Accept", "application/vnd.github+json")
            .addHeader("User-Agent", "NexoraNexi-Android")
            .get()
            .build()

        httpClient.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("GitHub API ${resp.code}: ${extractError(body)}")
            }
            val arr = JSONArray(body)
            val items = buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val fullName = obj.optString("full_name").ifBlank { obj.optString("name") }
                    val lang = obj.optString("language").ifBlank { "Repo" }
                    val isPrivate = obj.optBoolean("private", false)
                    val htmlUrl = obj.optString("html_url")
                    add(
                        DevResourceItem(
                            title = fullName,
                            subtitle = obj.optString("description").ifBlank { if (isPrivate) "Privé" else "Public" }.take(90),
                            badge = lang,
                            url = htmlUrl,
                        )
                    )
                }
            }
            return DevPlatformConnection(
                platform = DevPlatform.GITHUB,
                isConnected = true,
                secondaryValue = defaultRepo.ifBlank { items.firstOrNull()?.title.orEmpty() },
                statusNote = "${items.size} dépôts synchronisés",
                items = items,
            )
        }
    }

    suspend fun createGitHubIssue(
        context: Context,
        repoSlug: String,
        title: String,
        bodyText: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val token = loadToken(context, DevPlatform.GITHUB)
            require(token.isNotBlank()) { "Connectez d'abord GitHub dans l'onglet Apps." }
            val cleanSlug = repoSlug.trim().removePrefix("https://github.com/").trimEnd('/')
            require(GITHUB_REPO_SLUG_REGEX.matches(cleanSlug)) {
                "Format du dépôt attendu : owner/repo"
            }
            val cleanTitle = title.trim().ifBlank { "Tâche Nexora Nexi" }.take(180)
            val payload = JSONObject()
                .put("title", cleanTitle)
                .put("body", bodyText.trim())
                .toString()

            val req = Request.Builder()
                .url("https://api.github.com/repos/$cleanSlug/issues")
                .addHeader("Authorization", "Bearer $token")
                .addHeader("Accept", "application/vnd.github+json")
                .addHeader("User-Agent", "NexoraNexi-Android")
                .post(payload.toRequestBody(JSON_MEDIA))
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val respBody = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("GitHub Issue ${resp.code}: ${extractError(respBody)}")
                }
                JSONObject(respBody).optString("html_url").ifBlank { "https://github.com/$cleanSlug/issues" }
            }
        }
    }

    private fun fetchSupabaseProjects(token: String, projectUrl: String): DevPlatformConnection {
        // First try the Supabase Management API (sbp_... PAT)
        val mgmtReq = Request.Builder()
            .url("https://api.supabase.com/v1/projects")
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Accept", "application/json")
            .get()
            .build()

        httpClient.newCall(mgmtReq).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (resp.isSuccessful) {
                val arr = JSONArray(body)
                val items = buildList {
                    for (i in 0 until arr.length().coerceAtMost(8)) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val name = obj.optString("name").ifBlank { obj.optString("id") }
                        val ref = obj.optString("id")
                        val region = obj.optString("region")
                        val status = obj.optString("status").ifBlank { "ACTIVE" }
                        add(
                            DevResourceItem(
                                title = name,
                                subtitle = listOfNotNull(ref.takeIf { it.isNotBlank() }, region.takeIf { it.isNotBlank() }).joinToString(" · "),
                                badge = status,
                                url = if (ref.isNotBlank()) "https://supabase.com/dashboard/project/$ref" else "https://supabase.com/dashboard",
                            )
                        )
                    }
                }
                return DevPlatformConnection(
                    platform = DevPlatform.SUPABASE,
                    isConnected = true,
                    secondaryValue = projectUrl,
                    statusNote = "${items.size} projets Supabase",
                    items = items,
                )
            }
            // Fallback: if user provided a strict *.supabase.co Project URL + anon/service key
            val safeBase = validateSupabaseProjectUrl(projectUrl)
                ?: throw IllegalStateException("Supabase API ${resp.code}: ${extractError(body)}")
            val restReq = Request.Builder()
                .url("$safeBase/rest/v1/")
                .addHeader("apikey", token)
                .addHeader("Authorization", "Bearer $token")
                .get()
                .build()
            httpClient.newCall(restReq).execute().use { restResp ->
                if (!restResp.isSuccessful) {
                    throw IllegalStateException("Supabase REST ${restResp.code}")
                }
                return DevPlatformConnection(
                    platform = DevPlatform.SUPABASE,
                    isConnected = true,
                    secondaryValue = safeBase,
                    statusNote = "Endpoint REST connecté",
                    items = listOf(
                        DevResourceItem(
                            title = URI(safeBase).host ?: safeBase,
                            subtitle = "API PostgREST accessible en HTTPS",
                            badge = "OK",
                            url = "https://supabase.com/dashboard",
                        )
                    ),
                )
            }
        }
    }

    private fun fetchVercelProjects(token: String, teamId: String): DevPlatformConnection {
        val teamParam = if (teamId.isNotBlank() && teamId.all { it.isLetterOrDigit() || it == '_' || it == '-' }) {
            "&teamId=$teamId"
        } else ""
        val req = Request.Builder()
            .url("https://api.vercel.com/v9/projects?limit=8$teamParam")
            .addHeader("Authorization", "Bearer $token")
            .get()
            .build()

        httpClient.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("Vercel API ${resp.code}: ${extractError(body)}")
            }
            val arr = JSONObject(body).optJSONArray("projects") ?: JSONArray()
            val items = buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val name = obj.optString("name")
                    val framework = obj.optString("framework").ifBlank { "Web" }
                    val latestArr = obj.optJSONArray("latestDeployments")
                    val latest = latestArr?.optJSONObject(0)
                    val state = latest?.optString("readyState")?.ifBlank { "READY" } ?: "LINKED"
                    val deployUrl = latest?.optString("url").orEmpty()
                    add(
                        DevResourceItem(
                            title = name,
                            subtitle = deployUrl.ifBlank { "Projet Vercel" },
                            badge = state,
                            url = if (deployUrl.isNotBlank()) "https://$deployUrl" else "https://vercel.com/dashboard",
                        )
                    )
                }
            }
            return DevPlatformConnection(
                platform = DevPlatform.VERCEL,
                isConnected = true,
                secondaryValue = teamId,
                statusNote = "${items.size} projets Vercel",
                items = items,
            )
        }
    }

    private fun fetchCloudflareZones(token: String, accountNote: String): DevPlatformConnection {
        val req = Request.Builder()
            .url("https://api.cloudflare.com/client/v4/zones?per_page=8")
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Accept", "application/json")
            .get()
            .build()

        httpClient.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("Cloudflare API ${resp.code}: ${extractError(body)}")
            }
            val root = JSONObject(body)
            val arr = root.optJSONArray("result") ?: JSONArray()
            val items = buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val domain = obj.optString("name")
                    val status = obj.optString("status").uppercase()
                    val plan = obj.optJSONObject("plan")?.optString("name").orEmpty()
                    add(
                        DevResourceItem(
                            title = domain,
                            subtitle = plan.ifBlank { "Zone DNS Cloudflare" },
                            badge = status.ifBlank { "ACTIVE" },
                            url = "https://dash.cloudflare.com",
                        )
                    )
                }
            }
            return DevPlatformConnection(
                platform = DevPlatform.CLOUDFLARE,
                isConnected = true,
                secondaryValue = accountNote,
                statusNote = "${items.size} zones DNS",
                items = items,
            )
        }
    }

    private fun extractError(body: String): String {
        return try {
            val obj = JSONObject(body)
            val msg = obj.optString("message")
                .ifBlank { obj.optJSONObject("error")?.optString("message").orEmpty() }
                .ifBlank {
                    obj.optJSONArray("errors")?.optJSONObject(0)?.optString("message").orEmpty()
                }
            msg.ifBlank { body.take(120) }
        } catch (_: Exception) {
            body.take(120)
        }
    }
}
