package com.example.core

import android.content.Context
import android.net.Uri
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.InetAddress
import java.net.URI
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val TAG = "WebhookService"
private const val PREFS_WEBHOOK = "syncmuse_webhook_secure"
private const val KEY_WEBHOOK_URL = "enc_webhook_url"
private const val KEY_WEBHOOK_SECRET = "enc_webhook_secret"
private const val KEY_WEBHOOK_LABEL = "webhook_label"
private const val KEYSTORE_ALIAS = "syncmuse_webhook_aes_key"
private const val ANDROID_KEYSTORE = "AndroidKeyStore"
private const val GCM_TAG_BITS = 128
private const val MAX_INLINE_MEDIA_BYTES = 3_500_000

data class WebhookConfig(
    val isConnected: Boolean = false,
    val label: String = "",
    val hostPreview: String = "",
    val hasSecret: Boolean = false,
)

private object WebhookCipher {
    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEYSTORE_ALIAS, null) as? SecretKey
        if (existing != null) return existing
        val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        keyGen.init(
            KeyGenParameterSpec.Builder(
                KEYSTORE_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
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

object WebhookService {
    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_WEBHOOK, Context.MODE_PRIVATE)

    /**
     * Validates that a webhook URL uses strict HTTPS and does not target localhost,
     * link-local, or private network addresses (SSRF protection).
     */
    fun validateWebhookUrl(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return null
        if (!trimmed.startsWith("https://", ignoreCase = true)) return null
        return try {
            val uri = URI(trimmed)
            if (!uri.scheme.equals("https", ignoreCase = true)) return null
            if (uri.userInfo != null) return null
            val host = uri.host?.lowercase()?.trimEnd('.').orEmpty()
            if (host.isBlank() || !host.contains('.') || host.contains("..")) return null
            if (isForbiddenHostName(host)) return null
            uri.toString()
        } catch (_: Exception) {
            null
        }
    }

    private fun isForbiddenHostName(host: String): Boolean {
        if (host == "localhost" ||
            host.endsWith(".localhost") ||
            host.endsWith(".local") ||
            host.endsWith(".internal") ||
            host.endsWith(".arpa") ||
            host == "metadata.google.internal"
        ) {
            return true
        }
        // Reject raw private/loopback IPv4 literals synchronously
        val ipv4Parts = host.split('.')
        if (ipv4Parts.size == 4 && ipv4Parts.all { it.toIntOrNull() in 0..255 }) {
            val b0 = ipv4Parts[0].toInt()
            val b1 = ipv4Parts[1].toInt()
            if (b0 == 0 || b0 == 10 || b0 == 127) return true
            if (b0 == 169 && b1 == 254) return true
            if (b0 == 172 && b1 in 16..31) return true
            if (b0 == 192 && b1 == 168) return true
            if (b0 == 100 && b1 in 64..127) return true
        }
        // Reject bracketed/literal IPv6 loopback/link-local
        val bare = host.trim('[', ']')
        if (bare == "::1" || bare.startsWith("fe80:") || bare.startsWith("fc") || bare.startsWith("fd")) {
            return true
        }
        return false
    }

    private fun verifyResolvedAddressSafe(host: String) {
        val addresses = InetAddress.getAllByName(host)
        if (addresses.isEmpty()) throw IllegalStateException("Host resolution failed")
        for (addr in addresses) {
            if (addr.isAnyLocalAddress ||
                addr.isLoopbackAddress ||
                addr.isLinkLocalAddress ||
                addr.isSiteLocalAddress ||
                addr.isMulticastAddress
            ) {
                throw IllegalArgumentException("Blocked private or local network target")
            }
        }
    }

    fun saveConfig(
        context: Context,
        rawUrl: String,
        secret: String,
        label: String,
    ): Result<WebhookConfig> {
        val validUrl = validateWebhookUrl(rawUrl)
            ?: return Result.failure(IllegalArgumentException("HTTPS public webhook URL required"))
        val cleanSecret = secret.trim().take(512)
        val cleanLabel = label.trim().take(60)
        return runCatching {
            val editor = prefs(context).edit()
            editor.putString(KEY_WEBHOOK_URL, WebhookCipher.encrypt(validUrl))
            if (cleanSecret.isNotEmpty()) {
                editor.putString(KEY_WEBHOOK_SECRET, WebhookCipher.encrypt(cleanSecret))
            } else {
                editor.remove(KEY_WEBHOOK_SECRET)
            }
            if (cleanLabel.isNotEmpty()) {
                editor.putString(KEY_WEBHOOK_LABEL, cleanLabel)
            } else {
                editor.remove(KEY_WEBHOOK_LABEL)
            }
            editor.apply()
            loadConfig(context)
        }
    }

    fun clearConfig(context: Context) {
        prefs(context).edit()
            .remove(KEY_WEBHOOK_URL)
            .remove(KEY_WEBHOOK_SECRET)
            .remove(KEY_WEBHOOK_LABEL)
            .apply()
    }

    fun loadConfig(context: Context): WebhookConfig {
        val encUrl = prefs(context).getString(KEY_WEBHOOK_URL, "").orEmpty()
        if (encUrl.isBlank()) return WebhookConfig()
        val url = runCatching { WebhookCipher.decrypt(encUrl) }.getOrDefault("")
        val valid = validateWebhookUrl(url) ?: return WebhookConfig()
        val host = runCatching { URI(valid).host.orEmpty() }.getOrDefault("")
        val hasSecret = !prefs(context).getString(KEY_WEBHOOK_SECRET, "").isNullOrBlank()
        val label = prefs(context).getString(KEY_WEBHOOK_LABEL, "").orEmpty().ifBlank { "n8n / Make / Zapier" }
        return WebhookConfig(
            isConnected = true,
            label = label,
            hostPreview = host,
            hasSecret = hasSecret,
        )
    }

    private fun loadDecryptedUrlAndSecret(context: Context): Pair<String, String>? {
        val encUrl = prefs(context).getString(KEY_WEBHOOK_URL, "").orEmpty()
        if (encUrl.isBlank()) return null
        val url = runCatching { WebhookCipher.decrypt(encUrl) }.getOrNull() ?: return null
        val safeUrl = validateWebhookUrl(url) ?: return null
        val encSecret = prefs(context).getString(KEY_WEBHOOK_SECRET, "").orEmpty()
        val secret = if (encSecret.isNotBlank()) {
            runCatching { WebhookCipher.decrypt(encSecret) }.getOrDefault("")
        } else ""
        return safeUrl to secret
    }

    suspend fun triggerWebhookPost(
        context: Context,
        targetName: String,
        subject: String,
        body: String,
        agentName: String = "Nexora Nexi",
        mediaUriString: String? = null,
        mediaMime: String? = null,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val (safeUrl, secret) = loadDecryptedUrlAndSecret(context)
                ?: throw IllegalStateException("Configure an HTTPS Webhook URL in Apps first.")
            val host = URI(safeUrl).host ?: throw IllegalStateException("Invalid webhook host.")
            verifyResolvedAddressSafe(host)

            val payload = JSONObject()
                .put("source", "nexora_nexi")
                .put("target", targetName)
                .put("subject", subject.trim())
                .put("body", body.trim())
                .put("agentName", agentName.ifBlank { "Nexora Nexi" })
                .put("timestampMs", System.currentTimeMillis())

            if (!mediaUriString.isNullOrBlank()) {
                val safeMime = mediaMime.orEmpty().ifBlank { "application/octet-stream" }
                payload.put("mediaMime", safeMime)
                val encodedMedia = readMediaBase64IfWithinLimit(context, mediaUriString)
                if (encodedMedia != null) {
                    payload.put("hasMedia", true)
                    payload.put("mediaBase64", encodedMedia)
                } else {
                    payload.put("hasMedia", false)
                }
            }

            val reqBuilder = Request.Builder()
                .url(safeUrl)
                .addHeader("Content-Type", "application/json")
                .addHeader("User-Agent", "NexoraNexi-Android")
                .post(payload.toString().toRequestBody(JSON_MEDIA))

            if (secret.isNotBlank()) {
                reqBuilder.addHeader("Authorization", "Bearer $secret")
                reqBuilder.addHeader("X-SyncMuse-Secret", secret)
            }

            httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Webhook HTTP ${resp.code}")
                }
                "HTTP ${resp.code}"
            }
        }.onFailure { e ->
            Log.w(TAG, "Webhook post failed: ${e.javaClass.simpleName}")
        }
    }

    private fun readMediaBase64IfWithinLimit(context: Context, pathOrUri: String): String? {
        return try {
            val uri = if (pathOrUri.startsWith("content://", ignoreCase = true) ||
                pathOrUri.startsWith("file://", ignoreCase = true)
            ) {
                Uri.parse(pathOrUri)
            } else {
                Uri.fromFile(java.io.File(pathOrUri))
            }
            context.contentResolver.openInputStream(uri)?.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                var total = 0
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_INLINE_MEDIA_BYTES) return null
                    out.write(buf, 0, read)
                }
                Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            }
        } catch (_: Exception) {
            null
        }
    }
}
