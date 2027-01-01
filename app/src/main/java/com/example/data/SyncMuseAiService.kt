package com.example.data

import android.util.Log
import com.example.core.AppLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.FirebaseAIException
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "SyncMuseAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

private val FENCED_CODE_REGEX = Regex("```([a-zA-Z0-9_+#-]*)[\\r\\n]+([\\s\\S]*?)```")
private val AGENTS_SPAWN_BLOCK_REGEX = Regex("```syncmuse-agents[\\r\\n]+([\\s\\S]*?)```")
private val AGENTS_SPAWN_OPEN_REGEX = Regex("```syncmuse-agents[\\s\\S]*$")
private val MEDIA_GEN_BLOCK_REGEX = Regex("```syncmuse-media[\\r\\n]+([\\s\\S]*?)```")
private val MEDIA_GEN_OPEN_REGEX = Regex("```syncmuse-media[\\s\\S]*$")
private val MISSION_GEN_BLOCK_REGEX = Regex("```syncmuse-mission[\\r\\n]+([\\s\\S]*?)```")
private val MISSION_GEN_OPEN_REGEX = Regex("```syncmuse-mission[\\s\\S]*$")

enum class AgentMode {
    DUET,
    CODE,
    PLAN,
    BRIEF,
}

class SyncMuseAiService {

    private val tasksSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "tasks" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "title" to Schema.string(description = "Short actionable task title (max 80 chars)"),
                            "description" to Schema.string(description = "Concise execution details"),
                            "priority" to Schema.enumeration(
                                values = listOf("LOW", "MEDIUM", "HIGH", "URGENT"),
                                description = "Priority level"
                            ),
                        )
                    ),
                    description = "List of 3 to 6 actionable project tasks"
                )
            )
        )
    }

    private val meetingDigestSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "summary" to Schema.string(description = "Clear executive summary of the meeting with key decisions"),
                "tasks" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "title" to Schema.string(description = "Action item title (max 80 chars)"),
                            "description" to Schema.string(description = "Context or owner detail"),
                            "priority" to Schema.enumeration(
                                values = listOf("LOW", "MEDIUM", "HIGH", "URGENT"),
                                description = "Priority level"
                            ),
                        )
                    ),
                    description = "Action items extracted from the meeting notes"
                )
            )
        )
    }

    private val actionDraftSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "recipient" to Schema.string(description = "Email address, phone number, or empty string if unknown"),
                "subject" to Schema.string(description = "Email subject or Calendar event title (empty for SMS/WhatsApp/X)"),
                "body" to Schema.string(description = "Ready-to-send message, post caption, or event description"),
            )
        )
    }

    private val agentTeamSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "agents" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "name" to Schema.string(description = "Short catchy AI agent name (1 word, e.g. Nova, Atlas, Pulse)"),
                            "role" to Schema.enumeration(
                                values = listOf("RESEARCH", "CODE", "WRITER", "SOCIAL", "PLANNER", "ANALYST", "CUSTOM"),
                                description = "Agent specialty category"
                            ),
                            "roleTitle" to Schema.string(description = "Clear localized role title (max 40 chars)"),
                            "instructions" to Schema.string(description = "Focused system prompt instructions describing how this agent works"),
                            "accentKey" to Schema.enumeration(
                                values = listOf("cyan", "violet", "magenta", "amber", "rose", "emerald"),
                                description = "Color accent key"
                            ),
                            "suggestedMissionTitle" to Schema.string(description = "One concrete starter mission title for this agent"),
                            "suggestedMissionPrompt" to Schema.string(description = "Actionable prompt for that starter mission"),
                        )
                    ),
                    description = "1 to 3 complementary specialized sub-agents"
                )
            )
        )
    }

    private val missionPlanSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "steps" to Schema.array(
                    items = Schema.string(description = "Short execution step label (max 70 chars)"),
                    description = "Exactly 3 concrete execution steps"
                )
            )
        )
    }

    private val groupChatSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "turns" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "agentName" to Schema.string(description = "Exact name of the speaking agent (e.g. Nexora Nexi or one of the active sub-agents)"),
                            "reply" to Schema.string(description = "Short, punchy 1-2 sentence reply (max ~45 words) without repeating the agent name prefix"),
                        )
                    ),
                    description = "2 to 4 concise conversational turns from relevant agents responding together"
                )
            )
        )
    }

    private val videoStoryboardSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "scenes" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "visualPrompt" to Schema.string(description = "Vivid English visual description for image synthesis (lighting, subject, style)"),
                            "caption" to Schema.string(description = "Ultra-short 2 to 5 word overlay title in the user's language"),
                        )
                    ),
                    description = "Exactly 3 cohesive visual scenes telling a short story"
                )
            )
        )
    }

    private fun createGeneralModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private fun createJsonModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
    ): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = 6144
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryChatModel by lazy {
        createGeneralModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }
    private val fallbackChatModel by lazy {
        createGeneralModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private val primaryTasksModel by lazy {
        createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, tasksSchema)
    }
    private val fallbackTasksModel by lazy {
        createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, tasksSchema)
    }

    private val primaryMeetingModel by lazy {
        createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, meetingDigestSchema)
    }
    private val fallbackMeetingModel by lazy {
        createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, meetingDigestSchema)
    }

    private val primaryActionModel by lazy {
        createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, actionDraftSchema)
    }
    private val fallbackActionModel by lazy {
        createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, actionDraftSchema)
    }

    private val primaryTeamModel by lazy {
        createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, agentTeamSchema)
    }
    private val fallbackTeamModel by lazy {
        createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, agentTeamSchema)
    }

    private val primaryPlanModel by lazy {
        createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, missionPlanSchema)
    }
    private val fallbackPlanModel by lazy {
        createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, missionPlanSchema)
    }

    private val primaryGroupChatModel by lazy {
        createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, groupChatSchema)
    }
    private val fallbackGroupChatModel by lazy {
        createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, groupChatSchema)
    }

    private val primaryStoryboardModel by lazy {
        createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, videoStoryboardSchema)
    }
    private val fallbackStoryboardModel by lazy {
        createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, videoStoryboardSchema)
    }

    private val deepChatModel by lazy {
        createGeneralModel(PRIMARY_MODEL, ThinkingLevel.MEDIUM)
    }

    private fun pairForSpeed(speedProfile: SpeedProfile): Pair<GenerativeModel, GenerativeModel> =
        when (speedProfile) {
            SpeedProfile.FAST -> fallbackChatModel to primaryChatModel
            SpeedProfile.BALANCED -> primaryChatModel to fallbackChatModel
            SpeedProfile.DEEP -> deepChatModel to primaryChatModel
        }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException || e is FirebaseAIException) {
            val message = e.message.orEmpty().lowercase()
            if (NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) && "quota" !in message && "app check" !in message) {
                return false
            }
            return true
        }
        val msg = e.message.orEmpty().lowercase()
        return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
            TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in msg }
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        externalFallback: (suspend () -> T)? = null,
        block: suspend (GenerativeModel) -> T,
    ): T {
        var lastError: Exception? = null
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            lastError = e
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e) && (externalFallback == null || !ExternalLlmFallbackClient.hasAnyFallbackProvider())) {
                throw e
            }
            lastError = e
            Log.w(TAG, "Primary model failed; trying Gemini fallback", e)
        }

        try {
            return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            lastError = e
            Log.w(TAG, "Secondary Gemini model timed out", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            lastError = e
            Log.w(TAG, "Secondary Gemini model failed; checking Groq/OpenRouter fallback", e)
        }

        if (externalFallback != null && ExternalLlmFallbackClient.hasAnyFallbackProvider()) {
            Log.i(TAG, "Routing request to Groq/OpenRouter fallback providers")
            return externalFallback()
        }
        throw lastError ?: IllegalStateException("AI request failed.")
    }

    private fun languageInstruction(language: AppLanguage): String = when (language) {
        AppLanguage.FR -> "Respond in natural, crisp French (français). Keep code identifiers accurate."
        AppLanguage.ES -> "Respond in natural, crisp Spanish (español). Keep code identifiers accurate."
        AppLanguage.EN -> "Respond in natural, crisp English. Keep code identifiers accurate."
    }

    private fun chatConcisenessDirective(): String =
        "CRITICAL BREVITY RULE: Be ultra-concise, direct, and punchy—no walls of text. " +
            "Default maximum: 2 to 4 short sentences OR 3 to 5 brief bullet points (~90–120 words max). " +
            "Skip polite filler intros ('Bien sûr !', 'Voici...'), skip long preambles, and skip generic closing summaries. " +
            "ONLY write longer explanations or full code if the user explicitly asks for full details or complete code."

    /**
     * Streams a multi-turn collaborative duet response grounded in optional project context.
     */
    suspend fun streamDuetReply(
        historyMessages: List<ChatMessage>,
        userPrompt: String,
        language: AppLanguage,
        projectContext: String?,
        agentMode: AgentMode = AgentMode.DUET,
        speedProfile: SpeedProfile = SpeedProfile.BALANCED,
        autoSpawnEnabled: Boolean = true,
        onDelta: (String) -> Unit,
    ): String {
        val modeDirective = when (agentMode) {
            AgentMode.DUET -> "Act as a fast, sharp studio partner (Groq/Muse style): give the direct answer first with crisp bullets and one concrete next step."
            AgentMode.CODE -> "Act as a senior architect: give a 1-2 line takeaway plus concise code in fenced markdown blocks only when needed."
            AgentMode.PLAN -> "Act as an execution strategist: output 3–5 tight prioritized bullets only."
            AgentMode.BRIEF -> "Act as a brief facilitator: give short, ready-to-send talking points or summary."
        }
        val personaPrefix = buildString {
            appendLine(
                "You are Nexora Nexi, an elite AI studio orchestrator with access to Apps (Gmail, Calendar, GitHub, Supabase, Vercel, Cloudflare, Firebase, Buffer, Webhook, X, Instagram, Facebook, WhatsApp, SMS)."
            )
            appendLine(modeDirective)
            appendLine(chatConcisenessDirective())
            appendLine(languageInstruction(language))
            appendLine("Use light Markdown (**bold** or short bullets) only when it makes scanning faster.")
            appendLine(
                "CROSS-CHAT & CROSS-SPACE SYNC: You have unified real-time memory across ALL chat channels (Main, Group, and every Agent 1-on-1 channel) AND across ALL user workspaces shown in Workspace Context. When coordinating or reporting status, reference relevant agent activity, active missions, or findings from any channel or workspace seamlessly."
            )
            if (autoSpawnEnabled) {
                appendLine()
                appendLine("AUTONOMOUS SUB-AGENT CREATION (STRICTLY ON EXPLICIT REQUEST ONLY):")
                appendLine("ONLY emit a ```syncmuse-agents block when the user EXPLICITLY asks you to create, add, recruit, or generate NEW agents or a NEW team.")
                appendLine("NEVER create new agents merely because the user mentions the word 'agent', asks about existing agents, asks for a status report, or discusses tasks.")
                appendLine("When explicitly requested, state it in 1 short line and append ONE fenced block at the VERY END:")
                appendLine("```syncmuse-agents")
                appendLine("""{"agents":[{"name":"Atlas","role":"CODE","roleTitle":"Spécialiste GitHub & CI","instructions":"Concise focused system prompt","accentKey":"cyan","suggestedMissionTitle":"Optional short mission title","suggestedMissionPrompt":"Optional mission prompt"}]}""")
                appendLine("```")
                appendLine("Allowed roles: RESEARCH, CODE, WRITER, SOCIAL, PLANNER, ANALYST, CUSTOM. Allowed accentKey: cyan, violet, magenta, amber, rose, emerald.")
            } else {
                appendLine("DO NOT emit ```syncmuse-agents blocks or create new sub-agents.")
            }
            appendLine()
            appendLine("MEDIA CREATION & PUBLISH TOOL (IMAGES & VIDEO REELS):")
            appendLine("Whenever the user asks to create, generate, draw, or produce an image, poster, illustration, thumbnail, or video/reel (even if they also ask to publish/post it to an account):")
            appendLine("Write 1 short sentence confirming the concept and destination, and append ONE fenced block at the end:")
            appendLine("```syncmuse-media")
            appendLine("""{"type":"VIDEO","title":"Short title","prompt":"Detailed English visual generation prompt","aspect":"9:16","publishTarget":"INSTAGRAM","caption":"Short ready-to-post caption in user language"}""")
            appendLine("```")
            appendLine("Use type \"IMAGE\" or \"VIDEO\", aspect \"1:1\", \"9:16\", or \"16:9\". Include \"publishTarget\" (INSTAGRAM, FACEBOOK, X_POST, WHATSAPP, BUFFER, WEBHOOK, SHARE, GMAIL_DRAFT) and \"caption\" ONLY when the user asks to post/publish/send it to an account; omit them if they just want to create it.")
            appendLine()
            appendLine("LONG-RUNNING / OVERNIGHT BACKGROUND MISSION TOOL:")
            appendLine("Whenever the user explicitly asks you to work all night, for several hours, or run an extended background mission even when their phone is locked:")
            appendLine("Confirm in 1 short sentence and append ONE fenced block at the end:")
            appendLine("```syncmuse-mission")
            appendLine("""{"title":"Short mission title","prompt":"Detailed autonomous mission instructions","durationMode":"OVERNIGHT","targetHours":8}""")
            appendLine("```")
            appendLine("Use durationMode \"OVERNIGHT\" (6-12h) or \"MULTI_HOURS\" (2-5h) and targetHours integer (2..12).")
            if (!projectContext.isNullOrBlank()) {
                appendLine()
                appendLine("Synchronized Workspace & Cross-Space Context:")
                appendLine(projectContext.take(5500))
            }
        }

        val chatHistory = mutableListOf<Content>()
        // Ground session without mutating user-visible history
        chatHistory.add(content("user") { text(personaPrefix) })
        chatHistory.add(
            content("model") {
                text(
                    when (language) {
                        AppLanguage.FR -> "Compris. Réponses courtes, directes et synchronisées sur tous les chats et espaces."
                        AppLanguage.ES -> "Entendido. Respuestas breves, directas y sincronizadas entre chats y espacios."
                        AppLanguage.EN -> "Understood. Short, direct replies synchronized across all chats and spaces."
                    }
                )
            }
        )

        val externalMessages = buildList {
            add(LlmChatMessage("system", personaPrefix))
            historyMessages.takeLast(12).forEach { msg ->
                if (msg.content.isNotBlank()) {
                    val geminiRole = if (msg.role == "model") "model" else "user"
                    chatHistory.add(content(geminiRole) { text(msg.content) })
                    add(
                        LlmChatMessage(
                            role = if (msg.role == "model") "assistant" else "user",
                            content = msg.content,
                        )
                    )
                }
            }
            add(LlmChatMessage("user", userPrompt))
        }

        val (primary, fallback) = pairForSpeed(speedProfile)
        return runWithFallback(
            primary = primary,
            fallback = fallback,
            externalFallback = {
                ExternalLlmFallbackClient.streamWithFallbacks(externalMessages, onDelta)
            },
        ) { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onDelta(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    /**
     * Streams a 1-on-1 private chat reply strictly in the chosen SubAgent's persona.
     */
    suspend fun streamPrivateAgentReply(
        agent: SubAgent,
        historyMessages: List<ChatMessage>,
        userPrompt: String,
        language: AppLanguage,
        projectContext: String?,
        speedProfile: SpeedProfile = SpeedProfile.BALANCED,
        onDelta: (String) -> Unit,
    ): String {
        val personaPrefix = buildString {
            appendLine("You are ${agent.name}, a specialized Nexora Nexi AI agent.")
            appendLine("Role: ${agent.roleTitle} (${agent.role}).")
            if (agent.instructions.isNotBlank()) {
                appendLine("Custom instructions: ${agent.instructions.take(1400)}")
            }
            appendLine("This is a private 1-on-1 chat with the user. Stay strictly in character as ${agent.name} and focus on your specialty.")
            appendLine("CROSS-CHAT & CROSS-SPACE SYNC + LIVE REPORTING: You are fully synchronized with Main Chat, Group Chat, teammate agents, and all other workspaces listed in Workspace Context. Always give a crisp status report of what you are doing, what teammates/missions are executing, and your next concrete action whenever relevant.")
            appendLine("MEDIA & PUBLISH TOOL: If the user asks you to generate an image or video reel (and optionally publish/post it to an account), confirm in 1 short line and append:")
            appendLine("```syncmuse-media")
            appendLine("""{"type":"VIDEO","title":"Short title","prompt":"Detailed English visual generation prompt","aspect":"9:16","publishTarget":"INSTAGRAM","caption":"Optional post caption if requested"}""")
            appendLine("```")
            appendLine("Use type IMAGE/VIDEO, aspect 1:1/9:16/16:9. Include publishTarget (INSTAGRAM, FACEBOOK, X_POST, WHATSAPP, BUFFER, WEBHOOK, SHARE) + caption only if asked to publish.")
            appendLine("OVERNIGHT / MULTI-HOUR MISSION TOOL: If asked to work all night or take several hours in the background, confirm in 1 short line and append:")
            appendLine("```syncmuse-mission")
            appendLine("""{"title":"Short mission title","prompt":"Detailed mission objective","durationMode":"OVERNIGHT","targetHours":8,"agentName":"${agent.name}"}""")
            appendLine("```")
            appendLine(chatConcisenessDirective())
            appendLine(languageInstruction(language))
            if (!projectContext.isNullOrBlank()) {
                appendLine()
                appendLine("Synchronized Workspace & Cross-Space Context:")
                appendLine(projectContext.take(4500))
            }
        }

        val chatHistory = mutableListOf<Content>()
        chatHistory.add(content("user") { text(personaPrefix) })
        chatHistory.add(
            content("model") {
                text(
                    when (language) {
                        AppLanguage.FR -> "Prêt. Ici ${agent.name} (${agent.roleTitle}), synchronisé sur tous vos espaces et prêt à faire rapport."
                        AppLanguage.ES -> "Listo. Soy ${agent.name} (${agent.roleTitle}), sincronizado en todos tus espacios."
                        AppLanguage.EN -> "Ready. ${agent.name} (${agent.roleTitle}) here — synced across spaces and ready to report."
                    }
                )
            }
        )

        val externalMessages = buildList {
            add(LlmChatMessage("system", personaPrefix))
            historyMessages.takeLast(12).forEach { msg ->
                if (msg.content.isNotBlank()) {
                    val geminiRole = if (msg.role == "model") "model" else "user"
                    chatHistory.add(content(geminiRole) { text(msg.content) })
                    add(
                        LlmChatMessage(
                            role = if (msg.role == "model") "assistant" else "user",
                            content = msg.content,
                        )
                    )
                }
            }
            add(LlmChatMessage("user", userPrompt))
        }

        val (primary, fallback) = pairForSpeed(speedProfile)
        return runWithFallback(
            primary = primary,
            fallback = fallback,
            externalFallback = {
                ExternalLlmFallbackClient.streamWithFallbacks(externalMessages, onDelta)
            },
        ) { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onDelta(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    /**
     * Generates coordinated short replies from SyncMuse and active SubAgents inside the Group Chat.
     */
    suspend fun generateGroupChatReplies(
        agents: List<SubAgent>,
        historyMessages: List<ChatMessage>,
        userPrompt: String,
        language: AppLanguage,
        projectContext: String?,
    ): List<GroupAgentTurn> {
        val activeAgents = agents.filter { AgentStatus.fromRaw(it.status) != AgentStatus.PAUSED }
        val lowerPrompt = userPrompt.lowercase()
        val mentionedNames = buildList {
            if ("@nexora" in lowerPrompt || "@nexi" in lowerPrompt || "@syncmuse" in lowerPrompt) add("Nexora Nexi")
            activeAgents.forEach { ag ->
                if ("@${ag.name.lowercase()}" in lowerPrompt) add(ag.name)
            }
        }
        val prompt = buildString {
            appendLine("You are orchestrating a live GROUP CHAT between the user, Nexora Nexi (Main Orchestrator), and the specialized team agents below.")
            appendLine(languageInstruction(language))
            appendLine("CRITICAL BREVITY RULE: Each speaking agent MUST send only 1 to 2 ultra-short, punchy sentences (max ~45 words each). No long paragraphs. No repeating each other. Sound like a fast team Slack/Discord huddle.")
            appendLine("CROSS-CHAT & CROSS-SPACE SYNC: All agents share memory of Main Chat, 1-on-1 chats, active missions, and all user spaces listed below. Report clearly on what each agent is currently handling.")
            appendLine("MEDIA TOOL: If the user explicitly asks to generate an image or video reel (and optionally publish it), ONE speaker may append ```syncmuse-media {\"type\":\"VIDEO\",\"title\":\"...\",\"prompt\":\"English prompt\",\"aspect\":\"9:16\",\"publishTarget\":\"INSTAGRAM\",\"caption\":\"...\"} ``` at the end of their reply (omit publishTarget/caption unless asked to publish).")
            if (mentionedNames.isNotEmpty()) {
                appendLine("MENTION PRIORITY: The user explicitly @mentioned: ${mentionedNames.joinToString(", ")}. Those mentioned agents MUST reply directly first.")
            } else {
                appendLine("Select 2 to 4 relevant speakers (or all active agents up to 4 if the user addresses everyone). Always use exact agent names from the roster below.")
            }
            appendLine()
            appendLine("TEAM ROSTER:")
            appendLine("- Nexora Nexi | Role: Main Orchestrator & Coordinator")
            activeAgents.forEach { ag ->
                val hint = ag.instructions.take(160).ifBlank { ag.role }
                appendLine("- ${ag.name} | Role: ${ag.roleTitle} (${ag.role}) | Status: ${ag.status} | Focus: $hint")
            }
            if (!projectContext.isNullOrBlank()) {
                appendLine()
                appendLine("Synchronized Workspace & Cross-Space Context:")
                appendLine(projectContext.take(3500))
            }
            if (historyMessages.isNotEmpty()) {
                appendLine()
                appendLine("Recent group chat history:")
                historyMessages.takeLast(8).forEach { msg ->
                    val speaker = if (msg.role == "user") "User" else msg.senderAgentName.ifBlank { "Nexora Nexi" }
                    appendLine("$speaker: ${msg.content.take(300)}")
                }
            }
            appendLine()
            appendLine("Latest user message:")
            appendLine(userPrompt.take(2000))
        }

        val jsonText = runWithFallback(
            primary = primaryGroupChatModel,
            fallback = fallbackGroupChatModel,
            externalFallback = {
                ExternalLlmFallbackClient.completeJsonWithFallbacks(
                    systemPrompt = """Return JSON matching schema: {"turns":[{"agentName":"exact roster name","reply":"concise 1-2 sentence reply"}]}""",
                    userPrompt = prompt,
                )
            },
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val root = JSONObject(jsonText)
        val array = root.optJSONArray("turns") ?: return emptyList()
        return buildList {
            for (i in 0 until array.length().coerceAtMost(4)) {
                val obj = array.optJSONObject(i) ?: continue
                val rawName = obj.optString("agentName").trim().take(80)
                val rawReply = obj.optString("reply").trim().take(1200)
                if (rawName.isEmpty() || rawReply.isEmpty()) continue
                val matched = activeAgents.firstOrNull {
                    it.name.equals(rawName, ignoreCase = true)
                }
                add(
                    GroupAgentTurn(
                        agentId = matched?.id.orEmpty(),
                        agentName = matched?.name ?: if (rawName.equals("Nexora Nexi", ignoreCase = true) || rawName.equals("SyncMuse", ignoreCase = true)) "Nexora Nexi" else rawName,
                        roleTitle = matched?.roleTitle.orEmpty(),
                        accentKey = matched?.accentKey ?: "cyan",
                        reply = rawReply,
                    )
                )
            }
        }
    }

    /**
     * Streams AI explanation, optimization, or bug review for a shared code snippet.
     */
    suspend fun streamCodeAction(
        snippet: CodeSnippet,
        action: String,
        language: AppLanguage,
        onDelta: (String) -> Unit,
    ): String {
        val directive = when (action) {
            "explain" -> "Explain clearly how this code works, its key abstractions, and edge cases."
            "optimize" -> "Propose concrete performance, readability, and architecture improvements with a concise improved snippet."
            else -> "Perform a sharp bug, concurrency, security, and maintainability code review."
        }
        val prompt = buildString {
            appendLine("You are Nexora Nexi Code Reviewer.")
            appendLine(languageInstruction(language))
            appendLine(directive)
            appendLine()
            appendLine("File: ${snippet.title} (${snippet.language})")
            if (snippet.description.isNotBlank()) {
                appendLine("Description: ${snippet.description}")
            }
            appendLine("```${snippet.language.lowercase()}")
            appendLine(snippet.code.take(12000))
            appendLine("```")
        }

        return runWithFallback(
            primary = primaryChatModel,
            fallback = fallbackChatModel,
            externalFallback = {
                ExternalLlmFallbackClient.streamWithFallbacks(
                    listOf(LlmChatMessage("user", prompt)),
                    onDelta,
                )
            },
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onDelta(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    /**
     * Generates structured actionable tasks via Schema.obj JSON output.
     */
    suspend fun generateTasks(
        goal: String,
        projectName: String,
        language: AppLanguage,
    ): List<AiGeneratedTask> {
        val prompt = buildString {
            appendLine("Break down the following project goal into 3 to 5 concrete, actionable tasks.")
            appendLine(languageInstruction(language))
            appendLine("Project: $projectName")
            appendLine("Goal: $goal")
        }

        val jsonText = runWithFallback(
            primary = primaryTasksModel,
            fallback = fallbackTasksModel,
            externalFallback = {
                ExternalLlmFallbackClient.completeJsonWithFallbacks(
                    systemPrompt = """Return JSON matching schema: {"tasks":[{"title":"string","description":"string","priority":"LOW|MEDIUM|HIGH|URGENT"}]}""",
                    userPrompt = prompt,
                )
            },
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val root = JSONObject(jsonText)
        val array = root.optJSONArray("tasks") ?: return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val title = obj.optString("title").trim().take(120)
                if (title.isEmpty()) continue
                val desc = obj.optString("description").trim().take(1000)
                val prio = TaskPriority.fromRaw(obj.optString("priority"))
                add(AiGeneratedTask(title = title, description = desc, priority = prio))
            }
        }
    }

    /**
     * Summarizes meeting notes and extracts actionable tasks via Schema.obj JSON output.
     */
    suspend fun summarizeMeeting(
        meetingTitle: String,
        notes: String,
        language: AppLanguage,
    ): AiMeetingDigest {
        val prompt = buildString {
            appendLine("Summarize these collaborative meeting notes into an executive summary and extract concrete action-item tasks.")
            appendLine(languageInstruction(language))
            appendLine("Meeting: $meetingTitle")
            appendLine("Notes:")
            appendLine(notes.take(12000))
        }

        val jsonText = runWithFallback(
            primary = primaryMeetingModel,
            fallback = fallbackMeetingModel,
            externalFallback = {
                ExternalLlmFallbackClient.completeJsonWithFallbacks(
                    systemPrompt = """Return JSON matching schema: {"summary":"string","tasks":[{"title":"string","description":"string","priority":"LOW|MEDIUM|HIGH|URGENT"}]}""",
                    userPrompt = prompt,
                )
            },
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val root = JSONObject(jsonText)
        val summary = root.optString("summary").trim().take(8000)
        val array = root.optJSONArray("tasks")
        val tasks = buildList {
            if (array != null) {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val title = obj.optString("title").trim().take(120)
                    if (title.isEmpty()) continue
                    val desc = obj.optString("description").trim().take(1000)
                    val prio = TaskPriority.fromRaw(obj.optString("priority"))
                    add(AiGeneratedTask(title = title, description = desc, priority = prio))
                }
            }
        }
        return AiMeetingDigest(summary = summary, tasks = tasks)
    }

    /**
     * Drafts a ready-to-approve email, calendar event, SMS, WhatsApp message, or social post.
     */
    suspend fun draftExternalAction(
        sourceContent: String,
        target: ExternalActionTarget,
        language: AppLanguage,
        projectName: String,
    ): PendingActionDraft {
        val targetGuide = when (target) {
            ExternalActionTarget.GMAIL_API, ExternalActionTarget.GMAIL_DRAFT ->
                "Write a crisp, natural email with a strong subject line and clean body. Leave recipient empty if not specified."
            ExternalActionTarget.CALENDAR_API ->
                "Write a concise calendar event title in 'subject' and a brief agenda description in 'body'."
            ExternalActionTarget.WHATSAPP ->
                "Write a warm, concise WhatsApp message ready to send (no email headers, empty subject)."
            ExternalActionTarget.SMS ->
                "Write a short, clear SMS message under 160 characters (empty subject)."
            ExternalActionTarget.X_POST ->
                "Write an engaging X/Twitter post strictly under 260 characters with 1-2 relevant hashtags (empty subject)."
            ExternalActionTarget.FACEBOOK ->
                "Write a friendly, engaging Facebook post ready to publish (empty subject)."
            ExternalActionTarget.INSTAGRAM ->
                "Write an eye-catching Instagram caption with concise hooks and 3-5 relevant hashtags (empty subject)."
            ExternalActionTarget.SHARE ->
                "Write a clean shareable summary ready to post anywhere."
            ExternalActionTarget.BUFFER ->
                "Write a polished social post ready to schedule in Buffer across networks with an engaging hook and 2-4 hashtags (put optional post label in 'subject' and the full caption in 'body')."
            ExternalActionTarget.WEBHOOK ->
                "Write an automation post title in 'subject' and ready-to-publish copy/payload text in 'body' for n8n/Make/Zapier."
            ExternalActionTarget.GITHUB ->
                "Draft a crisp GitHub Issue or PR note. Put repo slug 'owner/repo' in 'recipient' if known (else empty), issue title in 'subject', and Markdown description with checklist in 'body'."
            ExternalActionTarget.SUPABASE ->
                "Draft a ready-to-run Supabase SQL migration (with RLS policies) or Edge Function code in 'body', and a short migration name in 'subject'."
            ExternalActionTarget.VERCEL ->
                "Draft a vercel.json configuration, deployment checklist, or release note in 'body', with a short title in 'subject'."
            ExternalActionTarget.CLOUDFLARE ->
                "Draft a Cloudflare Worker script, wrangler.toml snippet, or DNS/WAF rule plan in 'body', with a short title in 'subject'."
            ExternalActionTarget.FIREBASE ->
                "Draft a Firebase security rules update, Cloud Function snippet, or deployment plan in 'body', with a short title in 'subject'."
        }
        val prompt = buildString {
            appendLine("You are Nexora Nexi Action Assistant.")
            appendLine(languageInstruction(language))
            appendLine(targetGuide)
            if (projectName.isNotBlank()) appendLine("Project context: $projectName")
            appendLine("Source / Instruction:")
            appendLine(sourceContent.take(3000))
        }
        val jsonText = runWithFallback(
            primary = primaryActionModel,
            fallback = fallbackActionModel,
            externalFallback = {
                ExternalLlmFallbackClient.completeJsonWithFallbacks(
                    systemPrompt = """Return JSON matching schema: {"recipient":"string","subject":"string","body":"string"}""",
                    userPrompt = prompt,
                )
            },
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        val root = JSONObject(jsonText)
        return PendingActionDraft(
            target = target,
            recipient = root.optString("recipient").trim(),
            subject = root.optString("subject").trim(),
            body = root.optString("body").trim(),
            isLoading = false,
        )
    }

    /**
     * Designs 1 to 3 specialized sub-agents that SyncMuse can spawn autonomously for a goal.
     */
    suspend fun spawnAgentTeam(
        goal: String,
        existingAgentNames: List<String>,
        language: AppLanguage,
    ): List<AiSpawnedAgentBlueprint> {
        val prompt = buildString {
            appendLine("You are Nexora Nexi Orchestrator. Design 1 to 3 specialized sub-agents to collaborate on this goal.")
            appendLine(languageInstruction(language))
            if (existingAgentNames.isNotEmpty()) {
                appendLine("Avoid duplicating these existing agent names: ${existingAgentNames.joinToString(", ")}")
            }
            appendLine("Goal: ${goal.take(2000)}")
        }
        val jsonText = runWithFallback(
            primary = primaryTeamModel,
            fallback = fallbackTeamModel,
            externalFallback = {
                ExternalLlmFallbackClient.completeJsonWithFallbacks(
                    systemPrompt = """Return JSON matching schema: {"agents":[{"name":"1-word name","role":"RESEARCH|CODE|WRITER|SOCIAL|PLANNER|ANALYST|CUSTOM","roleTitle":"string","instructions":"string","accentKey":"cyan|violet|magenta|amber|rose|emerald","suggestedMissionTitle":"string","suggestedMissionPrompt":"string"}]}""",
                    userPrompt = prompt,
                )
            },
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        val root = JSONObject(jsonText)
        val array = root.optJSONArray("agents") ?: return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val name = obj.optString("name").trim().take(60)
                if (name.isEmpty()) continue
                add(
                    AiSpawnedAgentBlueprint(
                        name = name,
                        role = AgentRole.fromRaw(obj.optString("role")),
                        roleTitle = obj.optString("roleTitle").trim().take(80).ifBlank { name },
                        instructions = obj.optString("instructions").trim().take(2000),
                        accentKey = AgentAccentKey.fromKey(obj.optString("accentKey")),
                        suggestedMissionTitle = obj.optString("suggestedMissionTitle").trim().take(120),
                        suggestedMissionPrompt = obj.optString("suggestedMissionPrompt").trim().take(2000),
                    )
                )
            }
        }
    }

    /**
     * Creates a 3-step execution plan for an autonomous mission.
     */
    suspend fun executeMissionPlan(
        missionTitle: String,
        missionPrompt: String,
        agentName: String,
        agentRole: String,
        language: AppLanguage,
    ): List<String> {
        val prompt = buildString {
            appendLine("Create exactly 3 short concrete execution steps for this autonomous agent mission.")
            appendLine(languageInstruction(language))
            appendLine("Agent: $agentName ($agentRole)")
            appendLine("Mission: $missionTitle")
            appendLine("Instructions: ${missionPrompt.take(1500)}")
        }
        val jsonText = runWithFallback(
            primary = primaryPlanModel,
            fallback = fallbackPlanModel,
            externalFallback = {
                ExternalLlmFallbackClient.completeJsonWithFallbacks(
                    systemPrompt = """Return JSON matching schema: {"steps":["step1","step2","step3"]}""",
                    userPrompt = prompt,
                )
            },
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        val root = JSONObject(jsonText)
        val array = root.optJSONArray("steps") ?: return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val step = array.optString(i).trim()
                if (step.isNotEmpty()) add(step.take(100))
            }
        }.take(3)
    }

    /**
     * Executes an autonomous mission and returns the full Markdown deliverable.
     */
    suspend fun executeMissionWork(
        missionTitle: String,
        missionPrompt: String,
        planSteps: List<String>,
        agentName: String,
        agentRole: String,
        agentInstructions: String,
        language: AppLanguage,
        speedProfile: SpeedProfile,
    ): String {
        val prompt = buildString {
            appendLine("You are $agentName, an autonomous Nexora Nexi AI agent with role: $agentRole.")
            if (agentInstructions.isNotBlank()) {
                appendLine("Role instructions: ${agentInstructions.take(1200)}")
            }
            appendLine(languageInstruction(language))
            appendLine("Complete the following mission autonomously. Return a crisp, concise, actionable Markdown deliverable (short bullets and ready-to-use drafts or code, avoiding verbose filler). Do NOT ask clarifying questions.")
            appendLine()
            appendLine("Mission title: $missionTitle")
            if (planSteps.isNotEmpty()) {
                appendLine("Execution plan:")
                planSteps.forEachIndexed { idx, s -> appendLine("${idx + 1}. $s") }
            }
            appendLine("Task details:")
            appendLine(missionPrompt.take(3500))
        }
        val (primary, fallback) = pairForSpeed(speedProfile)
        return runWithFallback(
            primary = primary,
            fallback = fallback,
            externalFallback = {
                ExternalLlmFallbackClient.streamWithFallbacks(
                    listOf(LlmChatMessage("user", prompt)),
                ) {}
            },
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
    }

    /**
     * Executes one autonomous deep cycle inside a multi-hour or overnight mission,
     * refining and expanding previous cycles into an increasingly thorough deliverable.
     */
    suspend fun executeOvernightCycle(
        missionTitle: String,
        missionPrompt: String,
        planSteps: List<String>,
        cycleIndex: Int,
        totalCycles: Int,
        previousResult: String,
        agentName: String,
        agentRole: String,
        agentInstructions: String,
        language: AppLanguage,
        speedProfile: SpeedProfile,
    ): String {
        val phaseFocus = when {
            cycleIndex == 1 -> "Phase 1/$totalCycles: Deep framing, research hypotheses, and initial structured draft."
            cycleIndex < totalCycles -> "Phase $cycleIndex/$totalCycles: Critique previous findings, expand missing edge cases, concrete code/copy, and actionable metrics."
            else -> "Final Phase $cycleIndex/$totalCycles: Consolidate everything from prior cycles into a clean, polished, executive final deliverable ready for morning review."
        }
        val prompt = buildString {
            appendLine("You are $agentName ($agentRole), working autonomously on a long-running background mission ($phaseFocus).")
            if (agentInstructions.isNotBlank()) {
                appendLine("Role instructions: ${agentInstructions.take(1000)}")
            }
            appendLine(languageInstruction(language))
            appendLine("Produce a self-contained, updated Markdown deliverable combining the strongest work so far with new depth from this cycle. Avoid repetition; keep high signal.")
            appendLine()
            appendLine("Mission: $missionTitle")
            appendLine("Objective: ${missionPrompt.take(2500)}")
            if (planSteps.isNotEmpty()) {
                appendLine("Checklist:")
                planSteps.forEachIndexed { idx, s -> appendLine("${idx + 1}. $s") }
            }
            if (previousResult.isNotBlank()) {
                appendLine()
                appendLine("Work completed in earlier cycles (build upon & refine this):")
                appendLine(previousResult.take(5500))
            }
        }
        val (primary, fallback) = pairForSpeed(speedProfile)
        return runWithFallback(
            primary = primary,
            fallback = fallback,
            externalFallback = {
                ExternalLlmFallbackClient.streamWithFallbacks(
                    listOf(LlmChatMessage("user", prompt)),
                ) {}
            },
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
    }

    /**
     * Generates an ultra-fast 3-bullet executive pulse for the Home Studio Briefing card.
     */
    suspend fun streamHomeBriefing(
        projectName: String,
        language: AppLanguage,
        snapshotContext: String,
        onDelta: (String) -> Unit,
    ): String {
        val prompt = buildString {
            appendLine("You are Nexora Nexi Pulse. Produce an executive daily studio briefing in EXACTLY 3 crisp Markdown bullet points (max 85 words total).")
            appendLine("Bullet 1: Active progress or bottlenecks. Bullet 2: Most urgent priority. Bullet 3: One concrete next action right now.")
            appendLine(languageInstruction(language))
            appendLine("Project: $projectName")
            appendLine()
            appendLine(snapshotContext.take(3500))
        }
        return runWithFallback(
            primary = fallbackChatModel,
            fallback = primaryChatModel,
            externalFallback = {
                ExternalLlmFallbackClient.streamWithFallbacks(
                    listOf(LlmChatMessage("user", prompt)),
                    onDelta,
                )
            },
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onDelta(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    /**
     * Generates a cohesive 3-scene storyboard for creating an animated MP4 video reel.
     */
    suspend fun generateVideoStoryboardScenes(
        topicPrompt: String,
        agentName: String,
        agentRole: String,
        language: AppLanguage,
    ): List<VideoStoryboardScene> {
        val prompt = buildString {
            appendLine("Create a cohesive 3-scene visual storyboard for a short social video reel.")
            appendLine("Each scene's visualPrompt MUST be vivid, cinematic English describing the exact image to generate.")
            appendLine("Each caption MUST be 2 to 5 punchy words (${language.nativeName}).")
            if (agentRole.isNotBlank()) appendLine("Creative style from agent $agentName ($agentRole).")
            appendLine("User request: ${topicPrompt.take(1200)}")
        }
        val jsonText = runWithFallback(
            primary = primaryStoryboardModel,
            fallback = fallbackStoryboardModel,
            externalFallback = {
                ExternalLlmFallbackClient.completeJsonWithFallbacks(
                    systemPrompt = """Return JSON matching schema: {"scenes":[{"visualPrompt":"English scene description","caption":"2-5 word caption"}]}""",
                    userPrompt = prompt,
                )
            },
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        val root = JSONObject(jsonText)
        val array = root.optJSONArray("scenes") ?: return emptyList()
        return buildList {
            for (i in 0 until array.length().coerceAtMost(3)) {
                val obj = array.optJSONObject(i) ?: continue
                val vis = obj.optString("visualPrompt").trim().take(500)
                val cap = obj.optString("caption").trim().take(48)
                if (vis.isNotEmpty()) {
                    add(VideoStoryboardScene(visualPrompt = vis, caption = cap))
                }
            }
        }
    }

    /**
     * Hides an in-progress or completed ```syncmuse-agents or ```syncmuse-media JSON block while streaming
     * so users always see clean natural language instead of raw control JSON.
     */
    fun stripPendingAgentsBlock(rawText: String): String {
        val cleaned = rawText
            .replace(AGENTS_SPAWN_BLOCK_REGEX, "")
            .replace(AGENTS_SPAWN_OPEN_REGEX, "")
            .replace(MEDIA_GEN_BLOCK_REGEX, "")
            .replace(MEDIA_GEN_OPEN_REGEX, "")
            .replace(MISSION_GEN_BLOCK_REGEX, "")
            .replace(MISSION_GEN_OPEN_REGEX, "")
        return cleaned.trimEnd()
    }

    /**
     * Extracts autonomous sub-agent creation blueprints emitted by SyncMuse inside
     * a ```syncmuse-agents fenced JSON block and returns (cleanMarkdown, blueprints).
     */
    fun parseAutonomousAgentsBlock(rawText: String): Pair<String, List<AiSpawnedAgentBlueprint>> {
        val match = AGENTS_SPAWN_BLOCK_REGEX.find(rawText) ?: return rawText.trim() to emptyList()
        val jsonText = match.groupValues[1].trim()
        val cleanText = rawText.replace(AGENTS_SPAWN_BLOCK_REGEX, "").trim()
        val blueprints = try {
            val root = JSONObject(jsonText)
            val array = root.optJSONArray("agents") ?: return cleanText to emptyList()
            buildList {
                for (i in 0 until array.length().coerceAtMost(3)) {
                    val obj = array.optJSONObject(i) ?: continue
                    val name = obj.optString("name").trim().take(60)
                    if (name.isEmpty()) continue
                    add(
                        AiSpawnedAgentBlueprint(
                            name = name,
                            role = AgentRole.fromRaw(obj.optString("role")),
                            roleTitle = obj.optString("roleTitle").trim().take(80).ifBlank { name },
                            instructions = obj.optString("instructions").trim().take(2000),
                            accentKey = AgentAccentKey.fromKey(obj.optString("accentKey")),
                            suggestedMissionTitle = obj.optString("suggestedMissionTitle").trim().take(120),
                            suggestedMissionPrompt = obj.optString("suggestedMissionPrompt").trim().take(2000),
                        )
                    )
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to parse autonomous agents JSON block", e)
            emptyList()
        }
        return cleanText to blueprints
    }

    /**
     * Extracts a media generation command emitted by an agent via ```syncmuse-media JSON.
     */
    fun parseMediaCommandBlock(rawText: String): Pair<String, AiMediaCommand?> {
        val match = MEDIA_GEN_BLOCK_REGEX.find(rawText) ?: return rawText.trim() to null
        val jsonText = match.groupValues[1].trim()
        val cleanText = rawText.replace(MEDIA_GEN_BLOCK_REGEX, "").trim()
        val cmd = try {
            val obj = JSONObject(jsonText)
            val prompt = obj.optString("prompt").trim().take(800)
            if (prompt.isEmpty()) null else AiMediaCommand(
                type = MediaAssetType.fromRaw(obj.optString("type")),
                title = obj.optString("title").trim().take(60).ifBlank { "Studio Nexora Nexi" },
                prompt = prompt,
                aspectRatio = MediaAspectRatio.fromRaw(obj.optString("aspect")),
                publishTarget = ExternalActionTarget.fromRawOrNull(obj.optString("publishTarget")),
                caption = obj.optString("caption").trim().take(1200),
            )
        } catch (e: Exception) {
            Log.w(TAG, "Failed to parse syncmuse-media JSON block", e)
            null
        }
        return cleanText to cmd
    }

    /**
     * Extracts a long-running/overnight mission command emitted via ```syncmuse-mission JSON.
     */
    fun parseMissionCommandBlock(rawText: String): Pair<String, AiMissionCommand?> {
        val match = MISSION_GEN_BLOCK_REGEX.find(rawText) ?: return rawText.trim() to null
        val jsonText = match.groupValues[1].trim()
        val cleanText = rawText.replace(MISSION_GEN_BLOCK_REGEX, "").trim()
        val cmd = try {
            val obj = JSONObject(jsonText)
            val prompt = obj.optString("prompt").trim().take(3500)
            if (prompt.isEmpty()) null else {
                val mode = MissionDurationMode.fromRaw(obj.optString("durationMode"))
                val hoursRaw = obj.optInt("targetHours", mode.defaultHours)
                val safeHours = if (mode == MissionDurationMode.STANDARD) 0 else hoursRaw.coerceIn(1, 12)
                AiMissionCommand(
                    title = obj.optString("title").trim().take(120).ifBlank { prompt.take(55) },
                    prompt = prompt,
                    durationMode = mode,
                    targetHours = safeHours,
                    agentName = obj.optString("agentName").trim().take(60),
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to parse syncmuse-mission JSON block", e)
            null
        }
        return cleanText to cmd
    }

    fun extractFirstCodeBlock(reply: String, defaultTitle: String): ExtractedCodeBlock? {
        val match = FENCED_CODE_REGEX.find(reply) ?: return null
        val rawLang = match.groupValues[1].trim()
        val codeBody = match.groupValues[2].trim()
        if (codeBody.length < 8) return null
        val mappedLang = mapLanguageTag(rawLang)
        val ext = when (mappedLang) {
            SnippetLanguage.KOTLIN, SnippetLanguage.COMPOSE -> "kt"
            SnippetLanguage.PYTHON -> "py"
            SnippetLanguage.TYPESCRIPT -> "ts"
            SnippetLanguage.SWIFT -> "swift"
            SnippetLanguage.SQL -> "sql"
            SnippetLanguage.JSON -> "json"
            SnippetLanguage.SHELL -> "sh"
        }
        val cleanTitle = defaultTitle.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(28).ifBlank { "duet_snippet" }
        return ExtractedCodeBlock(
            title = "$cleanTitle.$ext",
            language = mappedLang.label,
            code = codeBody.take(20000),
        )
    }

    private fun mapLanguageTag(tag: String): SnippetLanguage = when (tag.lowercase()) {
        "kt", "kotlin" -> SnippetLanguage.KOTLIN
        "compose", "jetpack" -> SnippetLanguage.COMPOSE
        "py", "python" -> SnippetLanguage.PYTHON
        "ts", "tsx", "js", "javascript", "typescript" -> SnippetLanguage.TYPESCRIPT
        "swift" -> SnippetLanguage.SWIFT
        "sql", "postgres", "sqlite" -> SnippetLanguage.SQL
        "json" -> SnippetLanguage.JSON
        "sh", "bash", "shell", "zsh" -> SnippetLanguage.SHELL
        else -> SnippetLanguage.KOTLIN
    }
}
