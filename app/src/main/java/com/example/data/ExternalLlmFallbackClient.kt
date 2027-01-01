package com.example.data

import android.util.Log
import com.example.BuildConfig
import com.example.core.AppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

data class LlmChatMessage(
    val role: String, // "system" | "user" | "assistant"
    val content: String,
)

/**
 * Resilient OpenAI-compatible HTTP + SSE fallback client for Groq and OpenRouter.
 * Keys are read exclusively from BuildConfig (populated via Secrets Gradle Plugin / .env)
 * and gracefully ignored when unset or left as *_DEFAULT_VALUE placeholders.
 */
object ExternalLlmFallbackClient {
    private const val TAG = "ExternalLlmFallback"
    private const val GROQ_URL = "https://api.groq.com/openai/v1/chat/completions"
    private const val OPENROUTER_URL = "https://openrouter.ai/api/v1/chat/completions"

    private const val GROQ_PRIMARY_MODEL = "llama-3.3-70b-versatile"
    private const val GROQ_FAST_MODEL = "llama-3.1-8b-instant"
    private const val OPENROUTER_PRIMARY_MODEL = "google/gemini-2.5-flash"
    private const val OPENROUTER_FREE_MODEL = "openrouter/free"

    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    private val FENCE_STRIP_REGEX = Regex("^```(?:json)?\\s*([\\s\\S]*?)\\s*```$")
    private val URL_SANITIZE_REGEX = Regex("https?://\\S+")

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    fun isConfiguredKey(raw: String?): Boolean {
        val value = raw?.trim().orEmpty()
        if (value.isBlank() || value.equals("null", ignoreCase = true)) return false
        if (value.endsWith("_DEFAULT_VALUE", ignoreCase = true)) return false
        if (value.startsWith("SET_", ignoreCase = true)) return false
        return value.length >= 10
    }

    fun hasGroqKey(): Boolean = isConfiguredKey(BuildConfig.GROQ_API_KEY)

    fun hasOpenRouterKey(): Boolean = isConfiguredKey(BuildConfig.OPENROUTER_API_KEY)

    fun hasAnyFallbackProvider(): Boolean = hasGroqKey() || hasOpenRouterKey()

    suspend fun streamWithFallbacks(
        messages: List<LlmChatMessage>,
        onDelta: (String) -> Unit,
    ): String {
        val errors = mutableListOf<String>()

        if (hasGroqKey()) {
            val groqModels = listOf(GROQ_PRIMARY_MODEL, GROQ_FAST_MODEL)
            for (model in groqModels) {
                try {
                    return executeChatCompletions(
                        endpointUrl = GROQ_URL,
                        apiKey = BuildConfig.GROQ_API_KEY.trim(),
                        model = model,
                        messages = messages,
                        jsonMode = false,
                        extraHeaders = emptyMap(),
                        onDelta = onDelta,
                    )
                } catch (e: Exception) {
                    Log.w(TAG, "Groq ($model) failed: ${e.message}")
                    errors.add("Groq: ${e.message ?: "error"}")
                }
            }
        }

        if (hasOpenRouterKey()) {
            val orModels = listOf(OPENROUTER_PRIMARY_MODEL, OPENROUTER_FREE_MODEL)
            for (model in orModels) {
                try {
                    return executeChatCompletions(
                        endpointUrl = OPENROUTER_URL,
                        apiKey = BuildConfig.OPENROUTER_API_KEY.trim(),
                        model = model,
                        messages = messages,
                        jsonMode = false,
                        extraHeaders = mapOf(
                            "HTTP-Referer" to "https://github.com/aithergroup/nexoranexi",
                            "X-Title" to "Nexora Nexi",
                        ),
                        onDelta = onDelta,
                    )
                } catch (e: Exception) {
                    Log.w(TAG, "OpenRouter ($model) failed: ${e.message}")
                    errors.add("OpenRouter: ${e.message ?: "error"}")
                }
            }
        }

        throw IOException(
            if (errors.isEmpty()) "No fallback AI provider configured."
            else errors.last()
        )
    }

    suspend fun completeJsonWithFallbacks(
        systemPrompt: String,
        userPrompt: String,
    ): String {
        val messages = buildList {
            if (systemPrompt.isNotBlank()) {
                add(LlmChatMessage("system", systemPrompt))
            }
            add(LlmChatMessage("user", "$userPrompt\n\nReturn strictly valid JSON only without markdown fences."))
        }

        val errors = mutableListOf<String>()

        if (hasGroqKey()) {
            for (model in listOf(GROQ_PRIMARY_MODEL, GROQ_FAST_MODEL)) {
                try {
                    val raw = executeChatCompletions(
                        endpointUrl = GROQ_URL,
                        apiKey = BuildConfig.GROQ_API_KEY.trim(),
                        model = model,
                        messages = messages,
                        jsonMode = true,
                        extraHeaders = emptyMap(),
                        onDelta = null,
                    )
                    return extractJsonObject(raw)
                } catch (e: Exception) {
                    Log.w(TAG, "Groq JSON ($model) failed: ${e.message}")
                    errors.add("Groq: ${e.message ?: "error"}")
                }
            }
        }

        if (hasOpenRouterKey()) {
            for (model in listOf(OPENROUTER_PRIMARY_MODEL, OPENROUTER_FREE_MODEL)) {
                try {
                    val raw = executeChatCompletions(
                        endpointUrl = OPENROUTER_URL,
                        apiKey = BuildConfig.OPENROUTER_API_KEY.trim(),
                        model = model,
                        messages = messages,
                        jsonMode = true,
                        extraHeaders = mapOf(
                            "HTTP-Referer" to "https://github.com/aithergroup/nexoranexi",
                            "X-Title" to "Nexora Nexi",
                        ),
                        onDelta = null,
                    )
                    return extractJsonObject(raw)
                } catch (e: Exception) {
                    Log.w(TAG, "OpenRouter JSON ($model) failed: ${e.message}")
                    errors.add("OpenRouter: ${e.message ?: "error"}")
                }
            }
        }

        throw IOException(
            if (errors.isEmpty()) "No fallback AI provider configured."
            else errors.last()
        )
    }

    private suspend fun executeChatCompletions(
        endpointUrl: String,
        apiKey: String,
        model: String,
        messages: List<LlmChatMessage>,
        jsonMode: Boolean,
        extraHeaders: Map<String, String>,
        onDelta: ((String) -> Unit)?,
    ): String = withContext(Dispatchers.IO) {
        val stream = onDelta != null
        val payload = JSONObject().apply {
            put("model", model)
            put("temperature", if (jsonMode) 0.2 else 0.5)
            put("stream", stream)
            if (jsonMode) {
                put("response_format", JSONObject().put("type", "json_object"))
            }
            val arr = JSONArray()
            messages.forEach { m ->
                arr.put(
                    JSONObject()
                        .put("role", m.role)
                        .put("content", m.content)
                )
            }
            put("messages", arr)
        }

        val reqBuilder = Request.Builder()
            .url(endpointUrl)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))

        extraHeaders.forEach { (k, v) -> reqBuilder.addHeader(k, v) }

        httpClient.newCall(reqBuilder.build()).execute().use { resp ->
            if (!resp.isSuccessful) {
                val errBody = runCatching { resp.body?.string() }.getOrNull().orEmpty()
                val parsedMsg = runCatching {
                    JSONObject(errBody).optJSONObject("error")?.optString("message")
                }.getOrNull().orEmpty()
                throw IOException("HTTP ${resp.code}: ${parsedMsg.ifBlank { resp.message }}")
            }

            if (stream) {
                val source = resp.body?.source() ?: throw IOException("Empty stream body")
                val buffer = StringBuilder()
                while (!source.exhausted()) {
                    val line = source.readUtf8Line() ?: break
                    if (!line.startsWith("data:")) continue
                    val data = line.removePrefix("data:").trim()
                    if (data == "[DONE]") break
                    if (data.isEmpty()) continue
                    val delta = runCatching {
                        val obj = JSONObject(data)
                        val choices = obj.optJSONArray("choices") ?: return@runCatching ""
                        if (choices.length() == 0) "" else {
                            choices.optJSONObject(0)
                                ?.optJSONObject("delta")
                                ?.optString("content")
                                .orEmpty()
                        }
                    }.getOrDefault("")
                    if (delta.isNotEmpty()) {
                        buffer.append(delta)
                        onDelta?.invoke(buffer.toString())
                    }
                }
                val text = buffer.toString().trim()
                if (text.isEmpty()) throw IOException("Empty response from $model")
                text
            } else {
                val raw = resp.body?.string().orEmpty()
                val obj = JSONObject(raw)
                val content = obj.optJSONArray("choices")
                    ?.optJSONObject(0)
                    ?.optJSONObject("message")
                    ?.optString("content")
                    ?.trim()
                    .orEmpty()
                if (content.isEmpty()) throw IOException("Empty completion from $model")
                content
            }
        }
    }

    private fun extractJsonObject(raw: String): String {
        val trimmed = raw.trim()
        val unfenced = FENCE_STRIP_REGEX.find(trimmed)?.groupValues?.get(1)?.trim() ?: trimmed
        val firstBrace = unfenced.indexOf('{')
        val lastBrace = unfenced.lastIndexOf('}')
        return if (firstBrace in 0 until lastBrace) {
            unfenced.substring(firstBrace, lastBrace + 1)
        } else {
            unfenced
        }
    }

    fun sanitizeErrorSummary(error: Throwable, language: AppLanguage): String {
        val raw = error.message.orEmpty().lowercase()
        val isQuotaOrRate = "quota" in raw || "429" in raw || "rate limit" in raw || "resource_exhausted" in raw
        val isTimeout = "timeout" in raw || "timed out" in raw || "deadline" in raw
        val isNetwork = "unable to resolve" in raw || "network" in raw || "connect" in raw

        return when {
            isQuotaOrRate -> when (language) {
                AppLanguage.FR -> if (hasAnyFallbackProvider()) {
                    "Quota Gemini atteint, secours Groq/OpenRouter également saturé. Réessayez dans un instant."
                } else {
                    "Quota Gemini atteint (niveau gratuit). Ajoutez GROQ_API_KEY ou OPENROUTER_API_KEY en secours."
                }
                AppLanguage.ES -> if (hasAnyFallbackProvider()) {
                    "Cuota de Gemini alcanzada y respaldo Groq/OpenRouter saturado. Reintenta pronto."
                } else {
                    "Cuota de Gemini alcanzada. Configura GROQ_API_KEY u OPENROUTER_API_KEY como respaldo."
                }
                AppLanguage.EN -> if (hasAnyFallbackProvider()) {
                    "Gemini quota reached and Groq/OpenRouter fallbacks are busy. Retry shortly."
                } else {
                    "Gemini free-tier quota reached. Add GROQ_API_KEY or OPENROUTER_API_KEY as fallback."
                }
            }
            isTimeout -> when (language) {
                AppLanguage.FR -> "Délai dépassé auprès du fournisseur IA. Nouvel essai conseillé."
                AppLanguage.ES -> "Tiempo de espera agotado con el proveedor IA."
                AppLanguage.EN -> "AI provider request timed out. Please retry."
            }
            isNetwork -> when (language) {
                AppLanguage.FR -> "Connexion réseau instable avec le serveur IA."
                AppLanguage.ES -> "Conexión de red inestable con el servidor IA."
                AppLanguage.EN -> "Unstable network connection to AI service."
            }
            else -> {
                val cleaned = URL_SANITIZE_REGEX.replace(error.localizedMessage ?: "", "").trim()
                    .replace(Regex("\\s+"), " ")
                    .take(120)
                cleaned.ifBlank {
                    when (language) {
                        AppLanguage.FR -> "Erreur temporaire du service IA."
                        AppLanguage.ES -> "Error temporal del servicio IA."
                        AppLanguage.EN -> "Temporary AI service error."
                    }
                }
            }
        }
    }
}
