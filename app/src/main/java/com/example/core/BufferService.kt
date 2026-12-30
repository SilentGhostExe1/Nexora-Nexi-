package com.example.core

import android.content.Context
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
import org.json.JSONArray
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val TAG = "BufferService"
private const val BUFFER_GRAPHQL_URL = "https://api.buffer.com"
private const val PREFS_BUFFER = "syncmuse_buffer_secure"
private const val KEY_BUFFER_TOKEN = "enc_buffer_token"
private const val KEY_BUFFER_CHANNELS = "buffer_channels_json"
private const val KEYSTORE_ALIAS = "syncmuse_buffer_aes_key"
private const val ANDROID_KEYSTORE = "AndroidKeyStore"
private const val GCM_TAG_BITS = 128

data class BufferChannel(
    val id: String,
    val name: String,
    val displayName: String,
    val service: String,
    val isQueuePaused: Boolean = false,
)

data class BufferConfig(
    val isConnected: Boolean = false,
    val channels: List<BufferChannel> = emptyList(),
)

private object BufferTokenCipher {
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

object BufferService {
    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_BUFFER, Context.MODE_PRIVATE)

    fun loadConfig(context: Context): BufferConfig {
        val enc = prefs(context).getString(KEY_BUFFER_TOKEN, "").orEmpty()
        if (enc.isBlank()) return BufferConfig()
        val rawChannels = prefs(context).getString(KEY_BUFFER_CHANNELS, "[]").orEmpty()
        val channels = parseChannelsJson(rawChannels)
        return BufferConfig(isConnected = true, channels = channels)
    }

    private fun loadToken(context: Context): String {
        val enc = prefs(context).getString(KEY_BUFFER_TOKEN, "").orEmpty()
        if (enc.isBlank()) return ""
        return try {
            BufferTokenCipher.decrypt(enc)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to decrypt Buffer token", e)
            ""
        }
    }

    fun disconnect(context: Context) {
        prefs(context).edit()
            .remove(KEY_BUFFER_TOKEN)
            .remove(KEY_BUFFER_CHANNELS)
            .apply()
    }

    suspend fun connectAndSyncChannels(context: Context, rawToken: String): Result<BufferConfig> =
        withContext(Dispatchers.IO) {
            val cleanToken = rawToken.trim()
            if (cleanToken.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Buffer API key required"))
            }
            runCatching {
                val channels = fetchAllChannels(cleanToken)
                prefs(context).edit()
                    .putString(KEY_BUFFER_TOKEN, BufferTokenCipher.encrypt(cleanToken))
                    .putString(KEY_BUFFER_CHANNELS, serializeChannels(channels))
                    .apply()
                BufferConfig(isConnected = true, channels = channels)
            }
        }

    suspend fun refreshChannels(context: Context): Result<BufferConfig> =
        withContext(Dispatchers.IO) {
            val token = loadToken(context)
            if (token.isBlank()) {
                return@withContext Result.failure(IllegalStateException("Buffer not connected"))
            }
            runCatching {
                val channels = fetchAllChannels(token)
                prefs(context).edit()
                    .putString(KEY_BUFFER_CHANNELS, serializeChannels(channels))
                    .apply()
                BufferConfig(isConnected = true, channels = channels)
            }
        }

    suspend fun publishToBuffer(
        context: Context,
        channelIds: List<String>,
        text: String,
        shareNow: Boolean = false,
    ): Result<Int> = withContext(Dispatchers.IO) {
        val token = loadToken(context)
        if (token.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Buffer not connected"))
        }
        val cleanText = text.trim()
        if (cleanText.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Post text cannot be empty"))
        }
        val targetChannels = channelIds.distinct().filter { it.isNotBlank() }
        if (targetChannels.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Select at least one Buffer channel"))
        }
        runCatching {
            val mutation = """
                mutation CreateThePost(${'$'}input: CreatePostInput!) {
                  createPost(input: ${'$'}input) {
                    ... on PostActionSuccess {
                      post {
                        id
                        dueAt
                      }
                    }
                    ... on MutationError {
                      message
                    }
                  }
                }
            """.trimIndent()
            var createdCount = 0
            val modeValue = if (shareNow) "shareNow" else "addToQueue"
            for (channelId in targetChannels) {
                val inputObj = JSONObject()
                    .put("text", cleanText)
                    .put("channelId", channelId)
                    .put("schedulingType", "automatic")
                    .put("mode", modeValue)
                val variables = JSONObject().put("input", inputObj)
                val data = executeGraphQl(token, mutation, variables)
                val createPost = data.optJSONObject("createPost")
                    ?: throw IllegalStateException("Unexpected Buffer response")
                val errMsg = createPost.optString("message").trim()
                if (errMsg.isNotEmpty()) {
                    throw IllegalStateException(errMsg)
                }
                createdCount++
            }
            createdCount
        }
    }

    private fun fetchAllChannels(token: String): List<BufferChannel> {
        val orgQuery = """
            query GetOrganizations {
              account {
                organizations {
                  id
                  name
                }
              }
            }
        """.trimIndent()
        val orgData = executeGraphQl(token, orgQuery, null)
        val orgs = orgData.optJSONObject("account")?.optJSONArray("organizations") ?: JSONArray()
        val channels = mutableListOf<BufferChannel>()
        val channelQuery = """
            query GetChannels(${'$'}orgId: OrganizationId!) {
              channels(input: { organizationId: ${'$'}orgId }) {
                id
                name
                displayName
                service
                isQueuePaused
              }
            }
        """.trimIndent()

        for (i in 0 until minOf(orgs.length(), 4)) {
            val org = orgs.optJSONObject(i) ?: continue
            val orgId = org.optString("id").trim()
            if (orgId.isEmpty()) continue
            val data = executeGraphQl(token, channelQuery, JSONObject().put("orgId", orgId))
            val arr = data.optJSONArray("channels") ?: continue
            for (j in 0 until arr.length()) {
                val obj = arr.optJSONObject(j) ?: continue
                val id = obj.optString("id").trim()
                if (id.isEmpty()) continue
                channels += BufferChannel(
                    id = id,
                    name = obj.optString("name").trim(),
                    displayName = obj.optString("displayName").trim(),
                    service = obj.optString("service").trim(),
                    isQueuePaused = obj.optBoolean("isQueuePaused", false),
                )
            }
        }
        return channels
    }

    private fun executeGraphQl(
        token: String,
        query: String,
        variables: JSONObject?,
    ): JSONObject {
        val payload = JSONObject().put("query", query)
        if (variables != null) {
            payload.put("variables", variables)
        }
        val request = Request.Builder()
            .url(BUFFER_GRAPHQL_URL)
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(JSON_MEDIA))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("Buffer HTTP ${response.code}")
            }
            val json = JSONObject(raw)
            val errors = json.optJSONArray("errors")
            if (errors != null && errors.length() > 0) {
                val msg = errors.optJSONObject(0)?.optString("message").orEmpty()
                throw IllegalStateException(msg.ifBlank { "Buffer API error" })
            }
            return json.optJSONObject("data") ?: JSONObject()
        }
    }

    private fun serializeChannels(channels: List<BufferChannel>): String {
        val arr = JSONArray()
        channels.forEach { ch ->
            arr.put(
                JSONObject()
                    .put("id", ch.id)
                    .put("name", ch.name)
                    .put("displayName", ch.displayName)
                    .put("service", ch.service)
                    .put("isQueuePaused", ch.isQueuePaused)
            )
        }
        return arr.toString()
    }

    private fun parseChannelsJson(raw: String): List<BufferChannel> = try {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                if (id.isEmpty()) continue
                add(
                    BufferChannel(
                        id = id,
                        name = obj.optString("name"),
                        displayName = obj.optString("displayName"),
                        service = obj.optString("service"),
                        isQueuePaused = obj.optBoolean("isQueuePaused", false),
                    )
                )
            }
        }
    } catch (_: Exception) {
        emptyList()
    }
}
