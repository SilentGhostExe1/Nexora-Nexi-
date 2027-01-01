package com.example.core

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class AppReleaseInfo(
    val tagName: String,
    val versionName: String,
    val releaseNotes: String,
    val downloadUrl: String,
    val releasePageUrl: String,
    val assetName: String,
    val assetSizeBytes: Long,
)

sealed interface UpdateCheckOutcome {
    data class Available(val release: AppReleaseInfo) : UpdateCheckOutcome
    data object UpToDate : UpdateCheckOutcome
    data object RepoNotConfigured : UpdateCheckOutcome
    data class Error(val message: String) : UpdateCheckOutcome
}

object AppUpdateService {
    private const val TAG = "AppUpdateService"
    private const val PREFS_NAME = "nexora_update_prefs"
    private const val KEY_NOTIFS_ENABLED = "update_notifications_enabled"
    private const val KEY_SKIPPED_VERSION = "skipped_version"
    private const val KEY_LAST_NOTIFIED_VERSION = "last_notified_version"
    private const val KEY_CUSTOM_REPO = "custom_github_repo"

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isUpdateNotificationsEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_NOTIFS_ENABLED, true)

    fun setUpdateNotificationsEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_NOTIFS_ENABLED, enabled).apply()
    }

    fun getSkippedVersion(context: Context): String =
        prefs(context).getString(KEY_SKIPPED_VERSION, "").orEmpty()

    fun setSkippedVersion(context: Context, version: String) {
        prefs(context).edit().putString(KEY_SKIPPED_VERSION, normalizeVersion(version)).apply()
    }

    fun getLastNotifiedVersion(context: Context): String =
        prefs(context).getString(KEY_LAST_NOTIFIED_VERSION, "").orEmpty()

    fun setLastNotifiedVersion(context: Context, version: String) {
        prefs(context).edit().putString(KEY_LAST_NOTIFIED_VERSION, normalizeVersion(version)).apply()
    }

    fun getConfiguredRepo(context: Context): String {
        val custom = prefs(context).getString(KEY_CUSTOM_REPO, "").orEmpty().trim()
        if (isValidRepoSlug(custom)) return custom
        val buildRepo = BuildConfig.GITHUB_REPO.trim()
        return if (isValidRepoSlug(buildRepo)) buildRepo else ""
    }

    fun setConfiguredRepo(context: Context, rawSlug: String) {
        val cleaned = rawSlug.trim()
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .trim('/')
        prefs(context).edit().putString(KEY_CUSTOM_REPO, cleaned).apply()
    }

    fun isValidRepoSlug(slug: String): Boolean =
        slug.matches(Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$"))

    suspend fun checkForLatestRelease(
        context: Context,
        ignoreSkipped: Boolean,
    ): UpdateCheckOutcome = withContext(Dispatchers.IO) {
        val repoSlug = getConfiguredRepo(context)
        if (!isValidRepoSlug(repoSlug)) {
            return@withContext UpdateCheckOutcome.RepoNotConfigured
        }

        val url = "https://api.github.com/repos/$repoSlug/releases/latest"
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "NexoraNexi-Android/${BuildConfig.VERSION_NAME}")
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    if (response.code == 404) {
                        return@withContext UpdateCheckOutcome.UpToDate
                    }
                    return@withContext UpdateCheckOutcome.Error("HTTP ${response.code}")
                }
                val bodyStr = response.body?.string().orEmpty()
                if (bodyStr.isBlank()) {
                    return@withContext UpdateCheckOutcome.Error("Empty response")
                }

                val json = JSONObject(bodyStr)
                if (json.optBoolean("draft", false)) {
                    return@withContext UpdateCheckOutcome.UpToDate
                }

                val tagName = json.optString("tag_name").trim()
                val versionName = normalizeVersion(tagName.ifBlank { json.optString("name") })
                if (versionName.isBlank()) {
                    return@withContext UpdateCheckOutcome.UpToDate
                }

                val currentVersion = normalizeVersion(BuildConfig.VERSION_NAME)
                if (!isNewerVersion(remote = versionName, current = currentVersion)) {
                    return@withContext UpdateCheckOutcome.UpToDate
                }

                val skipped = getSkippedVersion(context)
                if (!ignoreSkipped && skipped.isNotBlank() && skipped == versionName) {
                    return@withContext UpdateCheckOutcome.UpToDate
                }

                val htmlUrl = json.optString("html_url").trim()
                val notes = json.optString("body").trim()
                var apkUrl = ""
                var apkName = ""
                var apkSize = 0L

                val assets = json.optJSONArray("assets")
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.optJSONObject(i) ?: continue
                        val name = asset.optString("name").trim()
                        val dl = asset.optString("browser_download_url").trim()
                        if (name.endsWith(".apk", ignoreCase = true) && dl.startsWith("https://")) {
                            val isPreferredRelease = name.contains("release", ignoreCase = true)
                            if (apkUrl.isBlank() || isPreferredRelease) {
                                apkUrl = dl
                                apkName = name
                                apkSize = asset.optLong("size", 0L)
                                if (isPreferredRelease) break
                            }
                        }
                    }
                }

                val targetUrl = apkUrl.ifBlank { htmlUrl }
                if (!targetUrl.startsWith("https://")) {
                    return@withContext UpdateCheckOutcome.UpToDate
                }

                UpdateCheckOutcome.Available(
                    AppReleaseInfo(
                        tagName = tagName.ifBlank { "v$versionName" },
                        versionName = versionName,
                        releaseNotes = notes,
                        downloadUrl = targetUrl,
                        releasePageUrl = htmlUrl.ifBlank { targetUrl },
                        assetName = apkName,
                        assetSizeBytes = apkSize,
                    )
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "Update check failed: ${e.message}")
            UpdateCheckOutcome.Error(e.localizedMessage ?: "Network error")
        }
    }

    fun normalizeVersion(raw: String): String =
        raw.trim().removePrefix("v").removePrefix("V").trim()

    fun isNewerVersion(remote: String, current: String): Boolean {
        val remoteParts = normalizeVersion(remote)
            .split(".", "-", "_")
            .mapNotNull { it.filter(Char::isDigit).toIntOrNull() }
        val currentParts = normalizeVersion(current)
            .split(".", "-", "_")
            .mapNotNull { it.filter(Char::isDigit).toIntOrNull() }

        if (remoteParts.isEmpty()) return false
        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }
}
