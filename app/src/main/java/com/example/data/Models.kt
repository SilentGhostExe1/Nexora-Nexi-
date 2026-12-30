package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ProjectAccent(val key: String) {
    TEAL("teal"),
    INDIGO("indigo"),
    AMBER("amber"),
    ROSE("rose");

    companion object {
        fun fromKey(raw: String?): ProjectAccent =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: TEAL
    }
}

enum class TaskStatus(val raw: String) {
    TODO("TODO"),
    IN_PROGRESS("IN_PROGRESS"),
    DONE("DONE");

    fun next(): TaskStatus = when (this) {
        TODO -> IN_PROGRESS
        IN_PROGRESS -> DONE
        DONE -> TODO
    }

    companion object {
        fun fromRaw(raw: String?): TaskStatus =
            entries.firstOrNull { it.raw.equals(raw, ignoreCase = true) } ?: TODO
    }
}

enum class TaskPriority(val raw: String) {
    LOW("LOW"),
    MEDIUM("MEDIUM"),
    HIGH("HIGH"),
    URGENT("URGENT");

    companion object {
        fun fromRaw(raw: String?): TaskPriority =
            entries.firstOrNull { it.raw.equals(raw, ignoreCase = true) } ?: MEDIUM
    }
}

enum class SnippetLanguage(val label: String) {
    KOTLIN("Kotlin"),
    PYTHON("Python"),
    TYPESCRIPT("TypeScript"),
    SWIFT("Swift"),
    SQL("SQL"),
    JSON("JSON"),
    COMPOSE("Compose"),
    SHELL("Shell");

    companion object {
        fun fromLabel(raw: String?): SnippetLanguage =
            entries.firstOrNull { it.label.equals(raw?.trim(), ignoreCase = true) } ?: KOTLIN
    }
}

enum class MeetingStatus(val raw: String) {
    ACTIVE("ACTIVE"),
    ENDED("ENDED");

    companion object {
        fun fromRaw(raw: String?): MeetingStatus =
            entries.firstOrNull { it.raw.equals(raw, ignoreCase = true) } ?: ACTIVE
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val language: String = "fr",
    val themeMode: String = "dark",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Project(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val description: String = "",
    val accentKey: String = "teal",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ProjectTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val title: String = "",
    val description: String = "",
    val status: String = "TODO",
    val priority: String = "MEDIUM",
    val assignee: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CodeSnippet(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val title: String = "",
    val language: String = "Kotlin",
    val code: String = "",
    val description: String = "",
    val aiReview: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

const val CHAT_CHANNEL_MAIN = "main"
const val CHAT_CHANNEL_GROUP = "group"
fun agentChannelId(agentId: String): String = "agent_$agentId"

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val role: String = "user",
    val content: String = "",
    val channelId: String = CHAT_CHANNEL_MAIN,
    val senderAgentId: String = "",
    val senderAgentName: String = "Nexora Nexi",
    val senderAccentKey: String = "cyan",
    val suggestedCodeTitle: String? = null,
    val suggestedCodeLang: String? = null,
    val suggestedCode: String? = null,
    val durationMs: Long = 0L,
    val thoughtDurationMs: Long = 0L,
    val traceSteps: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

data class GroupAgentTurn(
    val agentId: String,
    val agentName: String,
    val roleTitle: String,
    val accentKey: String,
    val reply: String,
)

@Keep
@IgnoreExtraProperties
data class MeetingSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val title: String = "",
    val roomCode: String = "",
    val notes: String = "",
    val aiSummary: String = "",
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class AiGeneratedTask(
    val title: String,
    val description: String,
    val priority: TaskPriority,
)

data class AiMeetingDigest(
    val summary: String,
    val tasks: List<AiGeneratedTask>,
)

data class ExtractedCodeBlock(
    val title: String,
    val language: String,
    val code: String,
)

enum class ExternalActionTarget {
    GMAIL_API,
    CALENDAR_API,
    GMAIL_DRAFT,
    WHATSAPP,
    SMS,
    X_POST,
    FACEBOOK,
    INSTAGRAM,
    SHARE,
    BUFFER,
    WEBHOOK,
    GITHUB,
    SUPABASE,
    VERCEL,
    CLOUDFLARE,
    FIREBASE;

    companion object {
        fun fromRawOrNull(raw: String?): ExternalActionTarget? = when (
            raw?.trim()?.uppercase()?.replace('-', '_')?.replace(' ', '_')
        ) {
            "INSTAGRAM", "IG" -> INSTAGRAM
            "FACEBOOK", "FB" -> FACEBOOK
            "X", "X_POST", "TWITTER" -> X_POST
            "WHATSAPP", "WA" -> WHATSAPP
            "BUFFER" -> BUFFER
            "WEBHOOK", "N8N", "MAKE", "ZAPIER" -> WEBHOOK
            "SHARE", "PARTAGER" -> SHARE
            "GMAIL", "GMAIL_DRAFT", "EMAIL", "MAIL" -> GMAIL_DRAFT
            "GMAIL_API" -> GMAIL_API
            "SMS" -> SMS
            null, "" -> null
            else -> entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) }
        }
    }
}

enum class MediaAssetType(val raw: String) {
    IMAGE("IMAGE"),
    VIDEO("VIDEO");

    companion object {
        fun fromRaw(raw: String?): MediaAssetType =
            entries.firstOrNull { it.raw.equals(raw, ignoreCase = true) } ?: IMAGE
    }
}

enum class MediaAspectRatio(
    val raw: String,
    val label: String,
    val videoWidth: Int,
    val videoHeight: Int,
    val promptCue: String,
) {
    SQUARE("1:1", "1:1", 512, 512, "square 1:1 composition"),
    PORTRAIT("9:16", "9:16 Reel", 512, 896, "vertical 9:16 mobile reel framing"),
    LANDSCAPE("16:9", "16:9 HD", 896, 512, "widescreen 16:9 cinematic framing");

    companion object {
        fun fromRaw(raw: String?): MediaAspectRatio = when (raw?.trim()) {
            "9:16", "PORTRAIT" -> PORTRAIT
            "16:9", "LANDSCAPE" -> LANDSCAPE
            else -> SQUARE
        }
    }
}

data class GeneratedMediaAsset(
    val id: String,
    val type: MediaAssetType,
    val title: String,
    val prompt: String,
    val filePath: String,
    val mimeType: String,
    val aspectRatio: MediaAspectRatio = MediaAspectRatio.SQUARE,
    val agentName: String = "Nexora Nexi",
    val durationSec: Int = 0,
    val sceneCount: Int = 1,
    val createdAtMs: Long = System.currentTimeMillis(),
)

data class AiMediaCommand(
    val type: MediaAssetType,
    val title: String,
    val prompt: String,
    val aspectRatio: MediaAspectRatio = MediaAspectRatio.SQUARE,
    val publishTarget: ExternalActionTarget? = null,
    val caption: String = "",
)

data class VideoStoryboardScene(
    val visualPrompt: String,
    val caption: String,
)

enum class DevPlatform(val raw: String, val displayName: String, val dashboardUrl: String, val tokenLabel: String) {
    GITHUB("github", "GitHub", "https://github.com", "Personal Access Token (repo)"),
    SUPABASE("supabase", "Supabase", "https://supabase.com/dashboard", "Management Token / Project URL"),
    VERCEL("vercel", "Vercel", "https://vercel.com/dashboard", "Vercel Access Token"),
    CLOUDFLARE("cloudflare", "Cloudflare", "https://dash.cloudflare.com", "API Token (Zone:Read)"),
    FIREBASE("firebase", "Firebase", "https://console.firebase.google.com", "Projet actif intégré");

    companion object {
        fun fromRaw(raw: String?): DevPlatform =
            entries.firstOrNull { it.raw.equals(raw, ignoreCase = true) } ?: GITHUB
    }
}

data class DevPlatformConnection(
    val platform: DevPlatform,
    val isConnected: Boolean = false,
    val isBuiltIn: Boolean = false,
    val secondaryValue: String = "",
    val statusNote: String = "",
    val items: List<DevResourceItem> = emptyList(),
)

data class DevResourceItem(
    val title: String,
    val subtitle: String,
    val badge: String = "",
    val url: String = "",
)

data class PendingActionDraft(
    val target: ExternalActionTarget,
    val recipient: String = "",
    val subject: String = "",
    val body: String = "",
    val startOffsetHours: Int = 1,
    val durationMinutes: Int = 60,
    val isLoading: Boolean = false,
    val attachmentUri: String? = null,
    val attachmentMime: String? = null,
    val attachmentLabel: String = "",
)

data class WorkspaceEmail(
    val id: String,
    val from: String,
    val subject: String,
    val snippet: String,
    val date: String,
)

data class WorkspaceEvent(
    val id: String,
    val summary: String,
    val startText: String,
    val location: String,
)

enum class SpeedProfile(val raw: String) {
    FAST("FAST"),
    BALANCED("BALANCED"),
    DEEP("DEEP");

    companion object {
        fun fromRaw(raw: String?): SpeedProfile =
            entries.firstOrNull { it.raw.equals(raw, ignoreCase = true) } ?: BALANCED
    }
}

enum class AgentRole(val raw: String) {
    RESEARCH("RESEARCH"),
    CODE("CODE"),
    WRITER("WRITER"),
    SOCIAL("SOCIAL"),
    PLANNER("PLANNER"),
    ANALYST("ANALYST"),
    CUSTOM("CUSTOM");

    companion object {
        fun fromRaw(raw: String?): AgentRole =
            entries.firstOrNull { it.raw.equals(raw, ignoreCase = true) } ?: CUSTOM
    }
}

enum class AgentAccentKey(val key: String) {
    CYAN("cyan"),
    VIOLET("violet"),
    MAGENTA("magenta"),
    AMBER("amber"),
    ROSE("rose"),
    EMERALD("emerald");

    companion object {
        fun fromKey(raw: String?): AgentAccentKey =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: CYAN
    }
}

enum class AgentStatus(val raw: String) {
    IDLE("IDLE"),
    WORKING("WORKING"),
    PAUSED("PAUSED"),
    COMPLETED("COMPLETED");

    companion object {
        fun fromRaw(raw: String?): AgentStatus =
            entries.firstOrNull { it.raw.equals(raw, ignoreCase = true) } ?: IDLE
    }
}

enum class MissionStatus(val raw: String) {
    QUEUED("QUEUED"),
    RUNNING("RUNNING"),
    COMPLETED("COMPLETED"),
    FAILED("FAILED"),
    PAUSED("PAUSED");

    companion object {
        fun fromRaw(raw: String?): MissionStatus =
            entries.firstOrNull { it.raw.equals(raw, ignoreCase = true) } ?: QUEUED
    }
}

@Keep
@IgnoreExtraProperties
data class SubAgent(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val name: String = "",
    val role: String = "CUSTOM",
    val roleTitle: String = "",
    val instructions: String = "",
    val accentKey: String = "cyan",
    val status: String = "IDLE",
    val currentTask: String = "",
    val completedCount: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

enum class MissionDurationMode(
    val raw: String,
    val defaultHours: Int,
    val defaultCycles: Int,
) {
    STANDARD("STANDARD", 0, 1),
    MULTI_HOURS("MULTI_HOURS", 3, 4),
    OVERNIGHT("OVERNIGHT", 8, 6);

    companion object {
        fun fromRaw(raw: String?): MissionDurationMode =
            entries.firstOrNull { it.raw.equals(raw, ignoreCase = true) } ?: STANDARD
    }
}

enum class MissionStepState(val raw: String) {
    PENDING("PENDING"),
    RUNNING("RUNNING"),
    DONE("DONE"),
    FAILED("FAILED");

    companion object {
        fun fromRaw(raw: String?): MissionStepState =
            entries.firstOrNull { it.raw.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

data class MissionStepEntry(
    val state: MissionStepState,
    val label: String,
    val durationSec: Long = 0L,
)

fun encodeMissionSteps(steps: List<MissionStepEntry>): String =
    steps.joinToString("\n") { step ->
        val safeLabel = step.label.replace("|", "/").replace("\n", " ").trim().take(120)
        "${step.state.raw}|$safeLabel|${step.durationSec}"
    }

fun parseMissionSteps(raw: String): List<MissionStepEntry> {
    if (raw.isBlank()) return emptyList()
    return raw.lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .map { line ->
            val parts = line.split("|")
            when {
                parts.size >= 3 -> MissionStepEntry(
                    state = MissionStepState.fromRaw(parts[0]),
                    label = parts[1].trim(),
                    durationSec = parts[2].toLongOrNull() ?: 0L,
                )
                parts.size == 2 -> MissionStepEntry(
                    state = MissionStepState.fromRaw(parts[0]),
                    label = parts[1].trim(),
                )
                else -> MissionStepEntry(
                    state = MissionStepState.DONE,
                    label = line,
                )
            }
        }
        .toList()
}

data class AiMissionCommand(
    val title: String,
    val prompt: String,
    val durationMode: MissionDurationMode = MissionDurationMode.OVERNIGHT,
    val targetHours: Int = 8,
    val agentName: String = "",
)

@Keep
@IgnoreExtraProperties
data class AgentMission(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val agentId: String = "",
    val agentName: String = "Nexora Nexi",
    val title: String = "",
    val prompt: String = "",
    val status: String = "QUEUED",
    val progress: Int = 0,
    val currentStep: String = "",
    val logs: String = "",
    val result: String = "",
    val runInBackground: Boolean = true,
    val speedProfile: String = "BALANCED",
    val durationMode: String = "STANDARD",
    val targetHours: Int = 0,
    val startedAtMs: Long = 0L,
    val finishedAtMs: Long = 0L,
    val thoughtDurationMs: Long = 0L,
    val cyclesCompleted: Int = 0,
    val totalCycles: Int = 1,
    val stepsText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class AiSpawnedAgentBlueprint(
    val name: String,
    val role: AgentRole,
    val roleTitle: String,
    val instructions: String,
    val accentKey: AgentAccentKey,
    val suggestedMissionTitle: String = "",
    val suggestedMissionPrompt: String = "",
)
