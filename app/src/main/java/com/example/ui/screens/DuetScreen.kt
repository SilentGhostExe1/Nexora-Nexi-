package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAddCheck
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.core.BufferConfig
import com.example.core.LocalizedStrings
import com.example.core.ShareUtils
import com.example.data.AgentMode
import com.example.data.CHAT_CHANNEL_GROUP
import com.example.data.CHAT_CHANNEL_MAIN
import com.example.data.ChatMessage
import com.example.data.DevPlatform
import com.example.data.ExternalActionTarget
import com.example.data.GeneratedMediaAsset
import com.example.data.MediaAssetType
import com.example.data.PendingActionDraft
import com.example.data.SpeedProfile
import com.example.data.SubAgent
import com.example.data.TaskPriority
import com.example.data.agentChannelId
import com.example.data.parseMissionSteps
import com.example.ui.AgentStep
import com.example.ui.AiStreamState
import com.example.ui.AppTab
import com.example.ui.DataState
import com.example.ui.LiveChatExecutionState
import com.example.ui.MediaCreationState
import com.example.ui.PendingTaskApproval
import com.example.ui.StreamMetrics
import java.io.File
import com.example.ui.components.ActionDraftApprovalCard
import com.example.ui.components.AgentAuroraOrb
import com.example.ui.components.AgentExecutionTraceBox
import com.example.ui.components.ChooseActionTargetSheet
import com.example.ui.components.CodeBlockCard
import com.example.ui.components.LivePresenceDot
import com.example.ui.components.RichMarkdownContent
import com.example.ui.components.VoiceEqualizerBars
import com.example.ui.components.agentAccentColor
import com.example.ui.components.agentRoleIcon
import com.example.ui.components.rememberLiveElapsedMs
import com.example.ui.components.speedLabel
import com.example.ui.theme.AuroraAmber
import com.example.ui.theme.AuroraMagenta
import com.example.ui.theme.AuroraRose
import com.example.ui.theme.AuroraTeal
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.GlassCardBg
import com.example.ui.theme.RedError
import com.example.ui.theme.TealElectric
import com.example.ui.theme.UserBubbleEnd
import com.example.ui.theme.UserBubbleStart
import java.util.Locale

@Composable
fun DuetScreen(
    strings: LocalizedStrings,
    messagesState: DataState<List<ChatMessage>>,
    aiState: AiStreamState,
    agentMode: AgentMode,
    contextEnabled: Boolean,
    tasksCount: Int,
    snippetsCount: Int,
    meetingsCount: Int,
    activeSpaceName: String,
    lastStreamMetrics: StreamMetrics?,
    liveChatExecution: LiveChatExecutionState? = null,
    pendingTaskApproval: PendingTaskApproval?,
    pendingActionDraft: PendingActionDraft?,
    isGoogleConnected: Boolean,
    isGitHubConnected: Boolean = false,
    isWebhookConnected: Boolean = false,
    bufferConfig: BufferConfig = BufferConfig(),
    isWorkspaceBusy: Boolean,
    mediaCreationState: MediaCreationState = MediaCreationState.Idle,
    lastCreatedMedia: GeneratedMediaAsset? = null,
    autoSpawnEnabled: Boolean = true,
    recentlySpawnedAgents: List<SubAgent> = emptyList(),
    agents: List<SubAgent> = emptyList(),
    activeChannelId: String = CHAT_CHANNEL_MAIN,
    speedProfile: SpeedProfile = SpeedProfile.BALANCED,
    onCycleSpeed: () -> Unit = {},
    onSelectChannel: (String) -> Unit = {},
    onToggleAutoSpawn: (Boolean) -> Unit = {},
    onDismissSpawnedAgentsBanner: () -> Unit = {},
    onSelectMode: (AgentMode) -> Unit,
    onToggleContext: () -> Unit,
    onNavigateTab: (AppTab) -> Unit,
    onOpenSpaces: () -> Unit,
    onSendMessage: (String) -> Unit,
    onStopGeneration: () -> Unit,
    onRegenerateLast: () -> Unit,
    onSaveCodeSnippet: (title: String, language: String, code: String) -> Unit,
    onRequestTaskApproval: (String) -> Unit,
    onApprovePendingTasks: (Set<Int>) -> Unit,
    onDismissPendingTasks: () -> Unit,
    onDraftActionFromReply: (sourceText: String, target: ExternalActionTarget) -> Unit,
    onSpawnAgentsFromReply: (sourceText: String) -> Unit = {},
    onExecuteActionApi: (target: ExternalActionTarget, recipient: String, subject: String, body: String, offsetHours: Int) -> Unit,
    onExecuteBufferApi: (channelIds: List<String>, text: String, shareNow: Boolean) -> Unit = { _, _, _ -> },
    onAttachDraftMedia: (uri: String?, mime: String?, label: String) -> Unit = { _, _, _ -> },
    onGenerateDraftImage: (prompt: String) -> Unit = {},
    onDismissMediaError: () -> Unit = {},
    onDismissCreatedMedia: () -> Unit = {},
    onDismissActionDraft: () -> Unit,
    onDismissAiError: () -> Unit = {},
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var input by remember { mutableStateOf("") }
    var actionSheetSourceText by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()
    val allMessages = (messagesState as? DataState.Success)?.data.orEmpty()
    val messages = remember(allMessages, activeChannelId) {
        allMessages.filter { it.channelId.ifBlank { CHAT_CHANNEL_MAIN } == activeChannelId }
    }
    val privateAgent = remember(agents, activeChannelId) {
        if (activeChannelId.startsWith("agent_")) {
            val id = activeChannelId.removePrefix("agent_")
            agents.firstOrNull { it.id == id }
        } else null
    }
    val isGroupChannel = activeChannelId == CHAT_CHANNEL_GROUP
    val lastModelIndex = remember(messages) { messages.indexOfLast { it.role == "model" } }

    val isBusy = aiState is AiStreamState.Thinking || aiState is AiStreamState.Streaming
    val modeAccent by animateColorAsState(
        targetValue = when {
            privateAgent != null -> agentAccentColor(privateAgent.accentKey)
            isGroupChannel -> AuroraMagenta
            else -> modeColor(agentMode)
        },
        animationSpec = spring(),
        label = "agent_mode_accent",
    )

    // Voice dictation into the composer
    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val audioPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted
    }
    var isListening by remember { mutableStateOf(false) }
    var activeRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }
    DisposableEffect(Unit) {
        onDispose {
            try {
                activeRecognizer?.destroy()
            } catch (_: Throwable) {}
            activeRecognizer = null
        }
    }

    fun toggleVoiceInput() {
        if (!hasAudioPermission) {
            audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        if (isListening) {
            try {
                activeRecognizer?.stopListening()
            } catch (_: Throwable) {}
            isListening = false
            return
        }
        val recognizer = activeRecognizer ?: try {
            if (SpeechRecognizer.isRecognitionAvailable(context)) {
                SpeechRecognizer.createSpeechRecognizer(context).also { activeRecognizer = it }
            } else null
        } catch (t: Throwable) {
            Log.w("DuetScreen", "SpeechRecognizer unavailable", t)
            null
        }
        if (recognizer == null) {
            onShowMessage(strings.speechUnavailable)
            return
        }
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { isListening = true }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { isListening = false }
            override fun onError(error: Int) { isListening = false }
            override fun onResults(results: Bundle?) {
                isListening = false
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                if (!spoken.isNullOrEmpty()) {
                    input = if (input.isBlank()) spoken else "$input $spoken"
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, strings.language.speechLocale)
        }
        try {
            recognizer.startListening(intent)
        } catch (e: Exception) {
            Log.w("DuetScreen", "Speech start error", e)
            isListening = false
            onShowMessage(strings.speechUnavailable)
        }
    }

    LaunchedEffect(messages.size, aiState, pendingTaskApproval, pendingActionDraft) {
        val total = messages.size +
            (if (aiState != AiStreamState.Idle) 1 else 0) +
            (if (pendingTaskApproval != null) 1 else 0) +
            (if (pendingActionDraft != null) 1 else 0)
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        // Channel selector strip: Main SyncMuse + Group Chat + Private 1-on-1 Agent Chats
        ChatChannelSwitcherStrip(
            strings = strings,
            agents = agents,
            activeChannelId = activeChannelId,
            onSelectChannel = { ch ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSelectChannel(ch)
            },
            onAddAgent = { onNavigateTab(AppTab.AGENTS) },
        )

        // Cosmic main chat canvas
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            if (messagesState is DataState.Loading) {
                item(key = "loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 80.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = AuroraTeal)
                    }
                }
            } else if (messages.isEmpty() && aiState == AiStreamState.Idle && pendingTaskApproval == null && pendingActionDraft == null) {
                if (privateAgent != null) {
                    item(key = "private_agent_empty_hub") {
                        PrivateAgentEmptyHub(
                            agent = privateAgent,
                            strings = strings,
                            onSendStarter = { starter -> onSendMessage(starter) },
                        )
                    }
                } else if (isGroupChannel) {
                    item(key = "group_chat_empty_hub") {
                        GroupChatEmptyHub(
                            agents = agents,
                            strings = strings,
                            onSendStarter = { starter -> onSendMessage(starter) },
                            onOpenAgentsTab = { onNavigateTab(AppTab.AGENTS) },
                        )
                    }
                } else {
                    item(key = "cosmic_mascot_hub") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, bottom = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            // Hero 3D Mascot surrounded by real glowing connected tool orbs
                            MascotConnectedHub(
                                strings = strings,
                                tasksCount = tasksCount,
                                snippetsCount = snippetsCount,
                                meetingsCount = meetingsCount,
                                isGoogleConnected = isGoogleConnected,
                                onNavigateTab = onNavigateTab,
                            )

                            Spacer(Modifier.height(10.dp))

                            // 3-step visual flow badge inspired by reference (Écoute • Réfléchit • Agit)
                            AgentThreeStepBar(
                                strings = strings,
                                activeIndex = -1,
                            )

                            Spacer(Modifier.height(14.dp))

                            Text(
                                text = strings.chatEmptyHeadline,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center,
                            )

                            Spacer(Modifier.height(12.dp))

                            // 4 neon-glass quick starter cards
                            val cardModes = listOf(AgentMode.PLAN, AgentMode.CODE, AgentMode.BRIEF, AgentMode.DUET)
                            val cardIcons = listOf(
                                Icons.AutoMirrored.Rounded.PlaylistAddCheck,
                                Icons.Rounded.Code,
                                Icons.Rounded.Videocam,
                                Icons.Rounded.Explore,
                            )
                            val promptIndices = listOf(1, 2, 3, 0)

                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                for (rowIdx in 0..1) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        for (colIdx in 0..1) {
                                            val idx = rowIdx * 2 + colIdx
                                            val targetMode = cardModes[idx]
                                            val accent = modeColor(targetMode)
                                            QuickStarterCard(
                                                icon = cardIcons[idx],
                                                title = strings.quickActionLabels.getOrElse(idx) { "" },
                                                subtitle = strings.quickActionSubtitles.getOrElse(idx) { "" },
                                                accent = accent,
                                                onClick = {
                                                    onSelectMode(targetMode)
                                                    val p = strings.duetStarterPrompts.getOrNull(promptIndices[idx])
                                                    if (!p.isNullOrBlank()) onSendMessage(p)
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("starter_prompt_$idx"),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                itemsIndexed(
                    items = messages,
                    key = { index, msg -> msg.id.ifBlank { "msg_${index}_${msg.role}" } },
                ) { index, message ->
                    val isLatestModel = index == lastModelIndex && aiState == AiStreamState.Idle
                    EditorialMessageItem(
                        message = message,
                        strings = strings,
                        accentColor = modeAccent,
                        isLatestModel = isLatestModel,
                        streamMetrics = if (isLatestModel) lastStreamMetrics else null,
                        isApprovalBusy = pendingTaskApproval?.isLoading == true,
                        onCopyText = {
                            ShareUtils.copyToClipboard(context, "Nexora Nexi", message.content)
                            onShowMessage(strings.copied)
                        },
                        onCopyCode = { code ->
                            ShareUtils.copyToClipboard(context, "Nexora Nexi Code", code)
                            onShowMessage(strings.copied)
                        },
                        onSaveCode = { title, lang, code ->
                            onSaveCodeSnippet(title, lang, code)
                        },
                        onExtractTasks = {
                            onRequestTaskApproval(message.content)
                        },
                        onSendToApp = {
                            actionSheetSourceText = message.content
                        },
                        onSpawnAgents = {
                            onSpawnAgentsFromReply(message.content)
                        },
                        onRegenerate = onRegenerateLast,
                    )
                }
            }

            if (aiState != AiStreamState.Idle) {
                item(key = "streaming_item") {
                    when (aiState) {
                        is AiStreamState.Thinking -> {
                            val activeStepIdx = when (aiState.step) {
                                AgentStep.READING_CONTEXT -> 0
                                AgentStep.THINKING -> 1
                                AgentStep.WRITING -> 2
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                AgentThreeStepBar(
                                    strings = strings,
                                    activeIndex = activeStepIdx,
                                )
                                val exec = liveChatExecution
                                if (exec != null) {
                                    val liveElapsed = rememberLiveElapsedMs(
                                        isRunning = true,
                                        startedAtMs = exec.startedAtMs,
                                        finishedAtMs = 0L,
                                    )
                                    val liveThought = if (exec.thoughtDurationMs > 0L) exec.thoughtDurationMs else liveElapsed
                                    AgentExecutionTraceBox(
                                        agentName = exec.agentName,
                                        isRunning = true,
                                        elapsedMs = liveElapsed,
                                        thoughtDurationMs = liveThought,
                                        steps = exec.steps,
                                        strings = strings,
                                        accent = modeAccent,
                                        defaultExpanded = true,
                                    )
                                } else {
                                    LiveStepIndicator(
                                        stepText = when (aiState.step) {
                                            AgentStep.READING_CONTEXT -> strings.stepReadingContext
                                            AgentStep.THINKING -> strings.stepThinking
                                            AgentStep.WRITING -> strings.stepWriting
                                        },
                                        accent = modeAccent,
                                    )
                                }
                            }
                        }

                        is AiStreamState.Streaming -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                val exec = liveChatExecution
                                if (exec != null) {
                                    val liveElapsed = rememberLiveElapsedMs(
                                        isRunning = true,
                                        startedAtMs = exec.startedAtMs,
                                        finishedAtMs = 0L,
                                    )
                                    val liveThought = if (exec.thoughtDurationMs > 0L) exec.thoughtDurationMs else liveElapsed
                                    AgentExecutionTraceBox(
                                        agentName = exec.agentName,
                                        isRunning = true,
                                        elapsedMs = liveElapsed,
                                        thoughtDurationMs = liveThought,
                                        steps = exec.steps,
                                        strings = strings,
                                        accent = modeAccent,
                                        defaultExpanded = true,
                                    )
                                }
                                EditorialMessageItem(
                                    message = ChatMessage(
                                        role = "model",
                                        content = aiState.text,
                                        channelId = activeChannelId,
                                        senderAgentId = privateAgent?.id.orEmpty(),
                                        senderAgentName = privateAgent?.name ?: "Nexora Nexi",
                                        senderAccentKey = privateAgent?.accentKey ?: "cyan",
                                    ),
                                    strings = strings,
                                    accentColor = modeAccent,
                                    isStreaming = true,
                                    isLatestModel = false,
                                    streamMetrics = null,
                                    isApprovalBusy = false,
                                    onCopyText = {},
                                    onCopyCode = {},
                                    onSaveCode = { _, _, _ -> },
                                    onExtractTasks = {},
                                    onSendToApp = {},
                                    onSpawnAgents = {},
                                    onRegenerate = {},
                                )
                            }
                        }

                        is AiStreamState.Error -> {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = aiState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(
                                        onClick = onDismissAiError,
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    ) {
                                        Text(strings.close, color = MaterialTheme.colorScheme.onErrorContainer)
                                    }
                                }
                            }
                        }

                        AiStreamState.Idle -> Unit
                    }
                }
            }

            // Muse Human-in-the-Loop Approval Card (neon checklist glass style)
            if (pendingTaskApproval != null) {
                item(key = "task_approval_card") {
                    TaskApprovalCard(
                        approval = pendingTaskApproval,
                        strings = strings,
                        accent = AuroraTeal,
                        onApprove = onApprovePendingTasks,
                        onDismiss = onDismissPendingTasks,
                    )
                }
            }

            // Autonomous Sub-Agents Created Banner
            if (recentlySpawnedAgents.isNotEmpty()) {
                item(key = "recently_spawned_agents_banner") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f),
                        border = BorderStroke(
                            1.2.dp,
                            Brush.linearGradient(listOf(AuroraViolet.copy(alpha = 0.75f), AuroraTeal.copy(alpha = 0.65f))),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auto_spawned_agents_banner"),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = AuroraTeal,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(7.dp))
                                    Text(
                                        text = strings.autoSpawnBannerTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                TextButton(
                                    onClick = onDismissSpawnedAgentsBanner,
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Text(strings.close)
                                }
                            }
                            recentlySpawnedAgents.forEach { agent ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(AuroraTeal),
                                    )
                                    Text(
                                        text = "${agent.name} — ${agent.roleTitle}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                            TextButton(
                                onClick = {
                                    onDismissSpawnedAgentsBanner()
                                    onNavigateTab(AppTab.AGENTS)
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("view_spawned_agents_btn"),
                            ) {
                                Text(strings.autoSpawnOpenTeam, color = AuroraTeal, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // AI Media Creation Status / Result Banner
            if (mediaCreationState !is MediaCreationState.Idle) {
                item(key = "chat_media_creation_status") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (mediaCreationState is MediaCreationState.Error) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.95f)
                        },
                        border = BorderStroke(1.dp, AuroraMagenta.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        when (mediaCreationState) {
                            is MediaCreationState.Generating -> {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = mediaCreationState.stepText,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = AuroraMagenta,
                                        )
                                        Text(
                                            text = "${(mediaCreationState.progress * 100).toInt()}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { mediaCreationState.progress.coerceIn(0f, 1f) },
                                        color = AuroraMagenta,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                        strokeCap = StrokeCap.Round,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(999.dp)),
                                    )
                                }
                            }
                            is MediaCreationState.Error -> {
                                Row(
                                    modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = mediaCreationState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(
                                        onClick = onDismissMediaError,
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    ) {
                                        Text(strings.close, color = MaterialTheme.colorScheme.onErrorContainer)
                                    }
                                }
                            }
                            MediaCreationState.Idle -> Unit
                        }
                    }
                }
            }

            if (lastCreatedMedia != null) {
                item(key = "chat_last_created_media") {
                    val isVideo = lastCreatedMedia.type == MediaAssetType.VIDEO
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.96f),
                        border = BorderStroke(
                            1.2.dp,
                            Brush.linearGradient(listOf(AuroraTeal.copy(alpha = 0.7f), AuroraMagenta.copy(alpha = 0.7f))),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chat_created_media_banner"),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (isVideo) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(AuroraMagenta.copy(alpha = 0.22f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MovieCreation,
                                            contentDescription = null,
                                            tint = AuroraMagenta,
                                        )
                                    }
                                } else {
                                    AsyncImage(
                                        model = File(lastCreatedMedia.filePath),
                                        contentDescription = lastCreatedMedia.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(12.dp)),
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${strings.mediaReadyBanner} · ${lastCreatedMedia.title}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = if (isVideo) {
                                            "MP4 ${lastCreatedMedia.durationSec}s · ${lastCreatedMedia.agentName}"
                                        } else {
                                            "${lastCreatedMedia.aspectRatio.label} · ${lastCreatedMedia.agentName}"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AuroraTeal,
                                    )
                                }
                                IconButton(onClick = onDismissCreatedMedia) {
                                    Icon(Icons.Rounded.Close, contentDescription = strings.close)
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val shareUri = ShareUtils.resolveShareableUri(context, lastCreatedMedia.filePath)
                                        if (shareUri != null) {
                                            ShareUtils.shareMediaWithApp(
                                                context = context,
                                                packageName = null,
                                                mimeType = lastCreatedMedia.mimeType,
                                                mediaUri = shareUri,
                                                captionText = "${lastCreatedMedia.title}\n\n${lastCreatedMedia.prompt}",
                                                chooserTitle = lastCreatedMedia.title,
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp),
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.share, maxLines = 1)
                                }
                                Button(
                                    onClick = {
                                        onDismissCreatedMedia()
                                        onNavigateTab(AppTab.MEDIA)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AuroraTeal,
                                        contentColor = Color(0xFF06071A),
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp),
                                ) {
                                    Text(strings.mediaOpenStudio, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            // External Action Approval Card (Gmail/Calendar/GitHub/Webhook + Dev Cloud + Social + Media)
            if (pendingActionDraft != null) {
                item(key = "action_approval_card") {
                    ActionDraftApprovalCard(
                        draft = pendingActionDraft,
                        strings = strings,
                        isGoogleConnected = isGoogleConnected,
                        isGitHubConnected = isGitHubConnected,
                        isWebhookConnected = isWebhookConnected,
                        bufferConfig = bufferConfig,
                        isMediaBusy = mediaCreationState is MediaCreationState.Generating,
                        isBusy = isWorkspaceBusy,
                        onExecuteApi = onExecuteActionApi,
                        onExecuteBufferApi = onExecuteBufferApi,
                        onAttachMedia = onAttachDraftMedia,
                        onGenerateInlineImage = onGenerateDraftImage,
                        onOpenIntent = { target, recipient, subject, body, attachUri, attachMime ->
                            val mediaUri = attachUri?.let { ShareUtils.resolveShareableUri(context, it) }
                            if (mediaUri != null) {
                                val caption = listOf(subject, body).filter { it.isNotBlank() }.joinToString("\n\n")
                                val pkg = when (target) {
                                    ExternalActionTarget.WHATSAPP -> "com.whatsapp"
                                    ExternalActionTarget.FACEBOOK -> "com.facebook.katana"
                                    ExternalActionTarget.INSTAGRAM -> "com.instagram.android"
                                    ExternalActionTarget.X_POST -> "com.twitter.android"
                                    ExternalActionTarget.BUFFER -> "org.buffer.android"
                                    else -> null
                                }
                                ShareUtils.shareMediaWithApp(
                                    context = context,
                                    packageName = pkg,
                                    mimeType = attachMime ?: "image/*",
                                    mediaUri = mediaUri,
                                    captionText = caption,
                                    chooserTitle = subject.ifBlank { "Nexora Nexi" },
                                )
                            } else {
                                when (target) {
                                    ExternalActionTarget.GMAIL_API, ExternalActionTarget.GMAIL_DRAFT ->
                                        ShareUtils.openEmailDraft(context, recipient, subject, body)
                                    ExternalActionTarget.SMS ->
                                        ShareUtils.openSmsDraft(context, recipient, body)
                                    ExternalActionTarget.WHATSAPP ->
                                        ShareUtils.openWhatsAppDraft(context, body)
                                    ExternalActionTarget.X_POST ->
                                        ShareUtils.openXPostDraft(context, body)
                                    ExternalActionTarget.FACEBOOK -> {
                                        ShareUtils.openFacebookShare(context, body)
                                        onShowMessage(strings.appsCopiedPasteNote("Facebook"))
                                    }
                                    ExternalActionTarget.INSTAGRAM -> {
                                        ShareUtils.openInstagramShare(context, body)
                                        onShowMessage(strings.appsCopiedPasteNote("Instagram"))
                                    }
                                    ExternalActionTarget.BUFFER -> {
                                        ShareUtils.openBufferPublish(context, listOf(subject, body).filter { it.isNotBlank() }.joinToString("\n\n"))
                                        onShowMessage(strings.appsCopiedPasteNote("Buffer"))
                                    }
                                    ExternalActionTarget.WEBHOOK -> {
                                        ShareUtils.copyToClipboard(context, "Webhook", "$subject\n\n$body".trim())
                                        onShowMessage(strings.webhookSubtitle)
                                    }
                                    ExternalActionTarget.GITHUB -> {
                                        ShareUtils.copyToClipboard(context, "GitHub", "$subject\n\n$body".trim())
                                        ShareUtils.openSafeUrl(context, DevPlatform.GITHUB.dashboardUrl)
                                        onShowMessage(strings.appsCopiedPasteNote("GitHub"))
                                    }
                                    ExternalActionTarget.SUPABASE -> {
                                        ShareUtils.copyToClipboard(context, "Supabase", body)
                                        ShareUtils.openSafeUrl(context, DevPlatform.SUPABASE.dashboardUrl)
                                        onShowMessage(strings.appsCopiedPasteNote("Supabase"))
                                    }
                                    ExternalActionTarget.VERCEL -> {
                                        ShareUtils.copyToClipboard(context, "Vercel", body)
                                        ShareUtils.openSafeUrl(context, DevPlatform.VERCEL.dashboardUrl)
                                        onShowMessage(strings.appsCopiedPasteNote("Vercel"))
                                    }
                                    ExternalActionTarget.CLOUDFLARE -> {
                                        ShareUtils.copyToClipboard(context, "Cloudflare", body)
                                        ShareUtils.openSafeUrl(context, DevPlatform.CLOUDFLARE.dashboardUrl)
                                        onShowMessage(strings.appsCopiedPasteNote("Cloudflare"))
                                    }
                                    ExternalActionTarget.FIREBASE -> {
                                        ShareUtils.copyToClipboard(context, "Firebase", body)
                                        ShareUtils.openSafeUrl(context, DevPlatform.FIREBASE.dashboardUrl)
                                        onShowMessage(strings.appsCopiedPasteNote("Firebase"))
                                    }
                                    ExternalActionTarget.CALENDAR_API ->
                                        ShareUtils.openCalendarEventDraft(context, subject, body, 1, 60)
                                    ExternalActionTarget.SHARE ->
                                        ShareUtils.shareText(context, subject.ifBlank { "Nexora Nexi" }, body)
                                }
                            }
                            onDismissActionDraft()
                        },
                        onDismiss = onDismissActionDraft,
                    )
                }
            }
        }

        // Neon-glass composer bar with quick mode pills & @mention autocomplete
        val activeMentionQuery = remember(input) {
            val idx = input.lastIndexOf('@')
            if (idx >= 0 && (idx == 0 || input[idx - 1].isWhitespace())) {
                val tail = input.substring(idx + 1)
                if (!tail.contains(' ') && !tail.contains('\n')) tail else null
            } else null
        }
        val mentionCandidates = remember(activeMentionQuery, agents) {
            val q = activeMentionQuery ?: return@remember emptyList()
            buildList {
                if ("nexora nexi".startsWith(q, ignoreCase = true) || "nexi".startsWith(q, ignoreCase = true) || q.isEmpty()) {
                    add(Triple("Nexora Nexi", AuroraTeal, "Orchestrator"))
                }
                agents.forEach { ag ->
                    if (ag.name.contains(q, ignoreCase = true) || q.isEmpty()) {
                        add(Triple(ag.name, agentAccentColor(ag.accentKey), ag.roleTitle))
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AnimatedVisibility(visible = mentionCandidates.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    mentionCandidates.forEach { (name, color, roleTitle) ->
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                val atIdx = input.lastIndexOf('@')
                                if (atIdx >= 0) {
                                    input = input.substring(0, atIdx) + "@$name "
                                }
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = color.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, color.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("mention_chip_${name.lowercase()}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "@$name",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = color,
                                )
                                Text(
                                    text = roleTitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            // Quick glowing mode chips + Speed pill + Auto-agents + Space context toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AgentMode.entries.forEach { mode ->
                    val selected = mode == agentMode
                    val color = modeColor(mode)
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectMode(mode)
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) color.copy(alpha = 0.2f)
                        else MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f),
                        border = BorderStroke(
                            1.dp,
                            if (selected) color.copy(alpha = 0.75f)
                            else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("agent_mode_${mode.name.lowercase()}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) color else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f))
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = modeLabel(mode, strings),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) color else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // 1-tap Groq Speed pill
                val speedColor = when (speedProfile) {
                    SpeedProfile.FAST -> AuroraTeal
                    SpeedProfile.BALANCED -> AuroraViolet
                    SpeedProfile.DEEP -> AuroraMagenta
                }
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCycleSpeed()
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = speedColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, speedColor.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("duet_speed_chip"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = strings.homeSpeedLabel,
                            tint = speedColor,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = speedLabel(speedProfile, strings),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = speedColor,
                        )
                    }
                }

                // Autonomous agent creation toggle chip
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleAutoSpawn(!autoSpawnEnabled)
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = if (autoSpawnEnabled) AuroraViolet.copy(alpha = 0.2f)
                    else MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.55f),
                    border = BorderStroke(
                        1.dp,
                        if (autoSpawnEnabled) AuroraViolet.copy(alpha = 0.7f)
                        else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("duet_auto_spawn_chip"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = if (autoSpawnEnabled) AuroraViolet else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = strings.autoSpawnChip,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (autoSpawnEnabled) FontWeight.Bold else FontWeight.Medium,
                            color = if (autoSpawnEnabled) AuroraViolet else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleContext()
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = if (contextEnabled) AuroraTeal.copy(alpha = 0.16f)
                    else MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.55f),
                    border = BorderStroke(
                        1.dp,
                        if (contextEnabled) AuroraTeal.copy(alpha = 0.65f)
                        else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("duet_context_chip"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (contextEnabled) Icons.Rounded.Link else Icons.Rounded.LinkOff,
                            contentDescription = if (contextEnabled) strings.duetContextOn else strings.duetContextOff,
                            tint = if (contextEnabled) AuroraTeal else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = strings.contextChipShort,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = if (contextEnabled) AuroraTeal else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Rounded cosmic glass input pill with gradient border glow
            val composerBorderBrush = when {
                isListening -> Brush.linearGradient(listOf(RedError, AuroraRose))
                else -> Brush.linearGradient(
                    listOf(
                        AuroraViolet.copy(alpha = if (isBusy) 0.85f else 0.55f),
                        AuroraTeal.copy(alpha = if (isBusy) 0.85f else 0.55f),
                    )
                )
            }
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f),
                border = BorderStroke(1.2.dp, composerBorderBrush),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    BasicTextField(
                        value = input,
                        onValueChange = { input = it.take(4000) },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 20.sp,
                        ),
                        cursorBrush = SolidColor(AuroraTeal),
                        maxLines = 4,
                        decorationBox = { innerTextField ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp, max = 120.dp)
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                if (input.isEmpty()) {
                                    Text(
                                        text = when {
                                            isListening -> strings.listeningStatus
                                            isGroupChannel -> strings.chatGroupPlaceholder
                                            privateAgent != null -> strings.chatPrivatePlaceholder(privateAgent.name)
                                            else -> strings.duetPlaceholder
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isListening) RedError else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                innerTextField()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("duet_message_input"),
                    )

                    // Voice button with animated equalizer bars when active
                    IconButton(
                        onClick = { toggleVoiceInput() },
                        modifier = Modifier.testTag("duet_voice_button"),
                    ) {
                        if (isListening) {
                            VoiceEqualizerBars(color = AuroraTeal)
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = strings.voicePromptTooltip,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }

                    // Dynamic Send ↔ Stop glowing circle button
                    val canSend = input.isNotBlank() && !isBusy
                    val buttonBg = when {
                        isBusy -> Brush.linearGradient(listOf(RedError, AuroraRose))
                        canSend -> Brush.linearGradient(listOf(AuroraTeal, AuroraViolet))
                        else -> Brush.linearGradient(
                            listOf(
                                AuroraViolet.copy(alpha = 0.28f),
                                AuroraTeal.copy(alpha = 0.24f),
                            )
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(buttonBg)
                            .clickable(enabled = isBusy || canSend) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (isBusy) {
                                    onStopGeneration()
                                } else {
                                    val prompt = input.trim()
                                    input = ""
                                    onSendMessage(prompt)
                                }
                            }
                            .testTag(if (isBusy) "duet_stop_button" else "duet_send_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isBusy) {
                            Icon(
                                imageVector = Icons.Rounded.Stop,
                                contentDescription = strings.stopGeneration,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = stringResource(R.string.cd_send),
                                tint = if (canSend) Color(0xFF04101C) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    val pendingSheetText = actionSheetSourceText
    if (pendingSheetText != null) {
        ChooseActionTargetSheet(
            strings = strings,
            isGoogleConnected = isGoogleConnected,
            isWebhookConnected = isWebhookConnected,
            isBufferConnected = bufferConfig.isConnected,
            onSelectTarget = { target ->
                onDraftActionFromReply(pendingSheetText, target)
            },
            onDismiss = { actionSheetSourceText = null },
        )
    }
}

/**
 * Interactive cosmic hub featuring the 3D SyncMuse mascot wired with glowing neural threads
 * to 4 real SyncMuse tool orbs (Tasks, Code, Visio, Apps).
 */
@Composable
private fun MascotConnectedHub(
    strings: LocalizedStrings,
    tasksCount: Int,
    snippetsCount: Int,
    meetingsCount: Int,
    isGoogleConnected: Boolean,
    onNavigateTab: (AppTab) -> Unit,
) {
    val mascotPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_syncmuse_mascot_1798649109121)
    } else null

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(216.dp)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val cx = w / 2f
                val cy = h / 2f
                val auraRadius = (h * 0.58f).coerceAtLeast(1f)
                val auraBrush = Brush.radialGradient(
                    colors = listOf(
                        AuroraViolet.copy(alpha = 0.28f),
                        AuroraTeal.copy(alpha = 0.14f),
                        Color.Transparent,
                    ),
                    center = Offset(cx, cy),
                    radius = auraRadius,
                )
                val threadData = listOf(
                    Triple(Offset(w * 0.16f, h * 0.26f), AuroraAmber, AuroraTeal),
                    Triple(Offset(w * 0.84f, h * 0.26f), AuroraViolet, AuroraMagenta),
                    Triple(Offset(w * 0.16f, h * 0.74f), AuroraTeal, AuroraViolet),
                    Triple(Offset(w * 0.84f, h * 0.74f), AuroraMagenta, AuroraTeal),
                ).map { (target, c1, c2) ->
                    val path = Path().apply {
                        moveTo(cx, cy)
                        val ctrlX = (cx + target.x) / 2f
                        val ctrlY = if (target.y < cy) cy - h * 0.16f else cy + h * 0.16f
                        quadraticTo(ctrlX, ctrlY, target.x, target.y)
                    }
                    val brush = Brush.linearGradient(
                        colors = listOf(c2.copy(alpha = 0.55f), c1.copy(alpha = 0.85f)),
                        start = Offset(cx, cy),
                        end = target,
                    )
                    path to brush
                }
                val threadStroke = Stroke(width = 3.5f)
                onDrawBehind {
                    drawCircle(
                        brush = auraBrush,
                        radius = h * 0.62f,
                        center = Offset(cx, cy),
                    )
                    threadData.forEach { (path, brush) ->
                        drawPath(
                            path = path,
                            brush = brush,
                            style = threadStroke,
                        )
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        // Left column tool orbs (Tasks & Visio)
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 6.dp),
            verticalArrangement = Arrangement.spacedBy(38.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ConnectedToolOrb(
                icon = Icons.Rounded.CheckCircle,
                label = strings.navTasks,
                badge = if (tasksCount > 0) tasksCount.toString() else null,
                accent = AuroraAmber,
                onClick = { onNavigateTab(AppTab.TASKS) },
                modifier = Modifier.testTag("mascot_orb_tasks"),
            )
            ConnectedToolOrb(
                icon = Icons.Rounded.Videocam,
                label = strings.navVisio,
                badge = if (meetingsCount > 0) meetingsCount.toString() else null,
                accent = AuroraTeal,
                onClick = { onNavigateTab(AppTab.VISIO) },
                modifier = Modifier.testTag("mascot_orb_visio"),
            )
        }

        // Center 3D SyncMuse Mascot with cached glowing halo ring
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(144.dp)
                .drawWithCache {
                    val haloBrush = Brush.radialGradient(
                        colors = listOf(
                            AuroraTeal.copy(alpha = 0.34f),
                            AuroraViolet.copy(alpha = 0.2f),
                            Color.Transparent,
                        ),
                    )
                    onDrawBehind {
                        drawCircle(brush = haloBrush)
                    }
                },
        ) {
            AsyncImage(
                model = R.drawable.img_syncmuse_mascot_1798649109121,
                contentDescription = stringResource(R.string.cd_agent_avatar),
                placeholder = mascotPreview,
                error = mascotPreview,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(116.dp)
                    .clip(CircleShape)
                    .border(
                        width = 2.dp,
                        brush = Brush.linearGradient(listOf(AuroraTeal, AuroraViolet, AuroraMagenta)),
                        shape = CircleShape,
                    ),
            )
        }

        // Right column tool orbs (Code & Spaces)
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 6.dp),
            verticalArrangement = Arrangement.spacedBy(38.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ConnectedToolOrb(
                icon = Icons.Rounded.Code,
                label = strings.navCode,
                badge = if (snippetsCount > 0) snippetsCount.toString() else null,
                accent = AuroraViolet,
                onClick = { onNavigateTab(AppTab.CODE) },
                modifier = Modifier.testTag("mascot_orb_code"),
            )
            ConnectedToolOrb(
                icon = Icons.Rounded.Hub,
                label = strings.navApps,
                badge = if (isGoogleConnected) "✓" else null,
                accent = AuroraMagenta,
                onClick = { onNavigateTab(AppTab.APPS) },
                modifier = Modifier.testTag("mascot_orb_apps"),
            )
        }
    }
}

@Composable
private fun ConnectedToolOrb(
    icon: ImageVector,
    label: String,
    badge: String?,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .widthIn(min = 66.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    1.5.dp,
                    Brush.linearGradient(listOf(accent.copy(alpha = 0.9f), accent.copy(alpha = 0.35f))),
                ),
                modifier = Modifier.size(48.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                listOf(accent.copy(alpha = 0.25f), Color.Transparent)
                            )
                        ),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = accent,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            if (!badge.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .offset(x = 2.dp, y = (-2).dp)
                        .clip(CircleShape)
                        .background(accent)
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF06071A),
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AgentThreeStepBar(
    strings: LocalizedStrings,
    activeIndex: Int,
) {
    val steps = listOf(
        Triple(Icons.Rounded.GraphicEq, strings.stepBadgeListen, AuroraTeal),
        Triple(Icons.Rounded.Psychology, strings.stepBadgeThink, AuroraViolet),
        Triple(Icons.Rounded.Bolt, strings.stepBadgeAct, AuroraMagenta),
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.horizontalScroll(rememberScrollState()),
    ) {
        steps.forEachIndexed { idx, (icon, label, color) ->
            val isActive = idx == activeIndex
            val borderColor = if (isActive) color.copy(alpha = 0.9f) else color.copy(alpha = 0.28f)
            val bg = if (isActive) color.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f)
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = bg,
                border = BorderStroke(1.dp, borderColor),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                        color = if (isActive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveStepIndicator(
    stepText: String,
    accent: Color,
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = GlassCardBg.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, Brush.linearGradient(listOf(accent.copy(alpha = 0.7f), AuroraViolet.copy(alpha = 0.55f)))),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(22.dp),
            ) {
                AgentAuroraOrb(
                    primaryColor = accent,
                    secondaryColor = AuroraViolet,
                    isActive = true,
                    size = 22.dp,
                )
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(12.dp),
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = stepText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun QuickStarterCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.9f),
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(listOf(accent.copy(alpha = 0.45f), MaterialTheme.colorScheme.outlineVariant)),
        ),
        modifier = modifier.heightIn(min = 90.dp),
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.linearGradient(listOf(accent.copy(alpha = 0.12f), Color.Transparent))
                )
                .padding(13.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(17.dp),
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TaskApprovalCard(
    approval: PendingTaskApproval,
    strings: LocalizedStrings,
    accent: Color,
    onApprove: (Set<Int>) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedIndices by remember(approval.tasks) {
        mutableStateOf(approval.tasks.indices.toSet())
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.95f),
        border = BorderStroke(
            1.2.dp,
            Brush.linearGradient(listOf(AuroraTeal.copy(alpha = 0.7f), AuroraViolet.copy(alpha = 0.65f))),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("task_approval_card"),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Brush.linearGradient(listOf(AuroraTeal.copy(alpha = 0.28f), AuroraViolet.copy(alpha = 0.28f)))),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TaskAlt,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.approvalCardTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (approval.isLoading) strings.approvalPreparing else strings.approvalCardSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (approval.isLoading) {
                Spacer(Modifier.height(14.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CircularProgressIndicator(
                        color = accent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = strings.loading,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                Spacer(Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    approval.tasks.forEachIndexed { idx, task ->
                        val checked = idx in selectedIndices
                        val prioColor = when (task.priority) {
                            TaskPriority.URGENT -> RedError
                            TaskPriority.HIGH -> AuroraAmber
                            TaskPriority.MEDIUM -> AuroraTeal
                            TaskPriority.LOW -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Surface(
                            onClick = {
                                selectedIndices = if (checked) selectedIndices - idx else selectedIndices + idx
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (checked) AuroraTeal.copy(alpha = 0.09f) else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (checked) AuroraTeal.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("approval_task_item_$idx"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(20.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (checked) accent else Color.Transparent)
                                        .border(
                                            1.5.dp,
                                            if (checked) accent else MaterialTheme.colorScheme.outline,
                                            RoundedCornerShape(6.dp),
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (checked) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = Color(0xFF06071A),
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    if (task.description.isNotBlank()) {
                                        Text(
                                            text = task.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                Spacer(Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .padding(top = 6.dp)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(prioColor)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("approval_dismiss_button"),
                    ) {
                        Text(strings.approvalDismiss)
                    }
                    Button(
                        onClick = { onApprove(selectedIndices) },
                        enabled = selectedIndices.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AuroraTeal,
                            contentColor = Color(0xFF06071A),
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("approval_confirm_button"),
                    ) {
                        Text(
                            text = strings.approvalApprove(selectedIndices.size),
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorialMessageItem(
    message: ChatMessage,
    strings: LocalizedStrings,
    accentColor: Color,
    isStreaming: Boolean = false,
    isLatestModel: Boolean = false,
    streamMetrics: StreamMetrics? = null,
    isApprovalBusy: Boolean = false,
    onCopyText: () -> Unit,
    onCopyCode: (String) -> Unit,
    onSaveCode: (title: String, language: String, code: String) -> Unit,
    onExtractTasks: () -> Unit,
    onSendToApp: () -> Unit,
    onSpawnAgents: () -> Unit = {},
    onRegenerate: () -> Unit,
) {
    val isUser = message.role == "user"
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_syncmuse_mascot_1798649109121)
    } else null

    if (isUser) {
        // Luminous cyan-indigo gradient user bubble matching reference mockups
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 300.dp)
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 6.dp, bottomStart = 20.dp, bottomEnd = 20.dp))
                    .background(Brush.linearGradient(listOf(UserBubbleStart, UserBubbleEnd)))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                )
            }
        }
    } else {
        // Cosmic translucent glass card paired with agent-specific avatar
        val senderName = message.senderAgentName.ifBlank { "Nexora Nexi" }
        val isMainSyncMuse = message.senderAgentId.isBlank() &&
            (senderName.equals("Nexora Nexi", ignoreCase = true) || senderName.equals("SyncMuse", ignoreCase = true))
        val senderAccent = if (isMainSyncMuse) AuroraTeal else agentAccentColor(message.senderAccentKey)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            if (isMainSyncMuse) {
                AsyncImage(
                    model = R.drawable.img_syncmuse_mascot_1798649109121,
                    contentDescription = stringResource(R.string.cd_agent_avatar),
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(34.dp)
                        .clip(CircleShape)
                        .border(
                            1.5.dp,
                            Brush.linearGradient(listOf(AuroraTeal, AuroraViolet)),
                            CircleShape,
                        ),
                )
            } else {
                Box(
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(senderAccent.copy(alpha = 0.22f))
                        .border(1.5.dp, senderAccent, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = senderName.firstOrNull()?.uppercase() ?: "A",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = senderAccent,
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Surface(
                    shape = RoundedCornerShape(topStart = 6.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.88f),
                    border = BorderStroke(
                        1.dp,
                        Brush.linearGradient(
                            listOf(
                                senderAccent.copy(alpha = 0.45f),
                                AuroraViolet.copy(alpha = 0.32f),
                            )
                        ),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(bottom = 8.dp),
                        ) {
                            Text(
                                text = senderName,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (isMainSyncMuse) MaterialTheme.colorScheme.onSurface else senderAccent,
                            )
                            if (!message.suggestedCode.isNullOrBlank()) {
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = AuroraTeal.copy(alpha = 0.16f),
                                ) {
                                    Text(
                                        text = strings.duetArtifactBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AuroraTeal,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            AnimatedVisibility(visible = isStreaming) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Spacer(Modifier.width(8.dp))
                                    LivePresenceDot(color = AuroraTeal, isPulsing = true)
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = strings.stepWriting,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AuroraTeal,
                                    )
                                }
                            }
                        }

                        val savedSteps = remember(message.traceSteps) { parseMissionSteps(message.traceSteps) }
                        if (!isStreaming && (message.durationMs > 0L || savedSteps.isNotEmpty())) {
                            AgentExecutionTraceBox(
                                agentName = senderName,
                                isRunning = false,
                                elapsedMs = message.durationMs,
                                thoughtDurationMs = message.thoughtDurationMs,
                                steps = savedSteps,
                                strings = strings,
                                accent = senderAccent,
                                defaultExpanded = false,
                                modifier = Modifier.padding(bottom = 8.dp),
                            )
                        }

                        RichMarkdownContent(
                            markdown = message.content,
                            showInlineCodeBlocks = message.suggestedCode.isNullOrBlank(),
                            onCopyCode = onCopyCode,
                            saveCodeLabel = strings.saveSnippetToCode,
                            onSaveCode = onSaveCode,
                            accentColor = accentColor,
                        )

                        if (!message.suggestedCode.isNullOrBlank()) {
                            Spacer(Modifier.height(10.dp))
                            CodeBlockCard(
                                title = message.suggestedCodeTitle ?: "snippet",
                                language = message.suggestedCodeLang ?: "Kotlin",
                                code = message.suggestedCode,
                                onCopy = { onCopyCode(message.suggestedCode) },
                                saveLabel = strings.saveSnippetToCode,
                                onSave = {
                                    onSaveCode(
                                        message.suggestedCodeTitle ?: "snippet",
                                        message.suggestedCodeLang ?: "Kotlin",
                                        message.suggestedCode,
                                    )
                                },
                                maxLinesVisible = 16,
                            )
                        }
                    }
                }

                if (!isStreaming) {
                    Spacer(Modifier.height(7.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                    ) {
                        if (streamMetrics != null) {
                            val elapsedSec = String.format(Locale.US, "%.1fs", streamMetrics.elapsedMs / 1000.0)
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, AuroraTeal.copy(alpha = 0.4f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bolt,
                                        contentDescription = null,
                                        tint = AuroraTeal,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = "$elapsedSec · ${streamMetrics.tokensPerSec} tok/s",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                        color = AuroraTeal,
                                    )
                                }
                            }
                        }

                        ActionPill(
                            icon = Icons.AutoMirrored.Rounded.Send,
                            label = strings.appsActionBtnLabel,
                            accent = AuroraMagenta,
                            enabled = !isApprovalBusy,
                            onClick = onSendToApp,
                            modifier = Modifier.testTag("send_reply_to_app_button"),
                        )
                        ActionPill(
                            icon = Icons.AutoMirrored.Rounded.PlaylistAddCheck,
                            label = strings.extractTasksAction,
                            accent = TealElectric,
                            enabled = !isApprovalBusy,
                            onClick = onExtractTasks,
                            modifier = Modifier.testTag("extract_tasks_from_reply_button"),
                        )
                        ActionPill(
                            icon = Icons.Rounded.AutoAwesome,
                            label = strings.spawnFromReplyAction,
                            accent = AuroraViolet,
                            enabled = !isApprovalBusy,
                            onClick = onSpawnAgents,
                            modifier = Modifier.testTag("spawn_agents_from_reply_button"),
                        )
                        ActionPill(
                            icon = Icons.Rounded.ContentCopy,
                            label = strings.copy,
                            accent = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = onCopyText,
                            modifier = Modifier.testTag("copy_reply_button"),
                        )
                        if (isLatestModel) {
                            ActionPill(
                                icon = Icons.Rounded.Refresh,
                                label = strings.regenerateAction,
                                accent = MaterialTheme.colorScheme.onSurfaceVariant,
                                onClick = onRegenerate,
                                modifier = Modifier.testTag("regenerate_reply_button"),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionPill(
    icon: ImageVector,
    label: String,
    accent: Color,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.heightIn(min = 48.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

private fun modeColor(mode: AgentMode): Color = when (mode) {
    AgentMode.DUET -> AuroraTeal
    AgentMode.CODE -> AuroraViolet
    AgentMode.PLAN -> AuroraAmber
    AgentMode.BRIEF -> AuroraRose
}

private fun modeLabel(mode: AgentMode, strings: LocalizedStrings): String = when (mode) {
    AgentMode.DUET -> strings.modeDuet
    AgentMode.CODE -> strings.modeCode
    AgentMode.PLAN -> strings.modePlan
    AgentMode.BRIEF -> strings.modeBrief
}

@Composable
private fun ChatChannelSwitcherStrip(
    strings: LocalizedStrings,
    agents: List<SubAgent>,
    activeChannelId: String,
    onSelectChannel: (String) -> Unit,
    onAddAgent: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Main Nexora Nexi channel pill
        ChannelPill(
            label = "Nexora Nexi",
            icon = Icons.Rounded.AutoAwesome,
            accent = AuroraTeal,
            selected = activeChannelId == CHAT_CHANNEL_MAIN,
            onClick = { onSelectChannel(CHAT_CHANNEL_MAIN) },
            modifier = Modifier.testTag("chat_channel_main"),
        )

        // All-Agents Group Chat pill
        ChannelPill(
            label = "${strings.chatGroupChannel} (${agents.size + 1})",
            icon = Icons.Rounded.Groups,
            accent = AuroraMagenta,
            selected = activeChannelId == CHAT_CHANNEL_GROUP,
            onClick = { onSelectChannel(CHAT_CHANNEL_GROUP) },
            modifier = Modifier.testTag("chat_channel_group"),
        )

        // Individual Private 1-on-1 SubAgent pills
        agents.forEach { agent ->
            val cid = agentChannelId(agent.id)
            val accent = agentAccentColor(agent.accentKey)
            ChannelPill(
                label = agent.name,
                icon = agentRoleIcon(agent.role),
                accent = accent,
                selected = activeChannelId == cid,
                onClick = { onSelectChannel(cid) },
                modifier = Modifier.testTag("chat_channel_${agent.id}"),
            )
        }

        // Quick + Agent pill linking to Agents manager
        Surface(
            onClick = onAddAgent,
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("chat_channel_add_agent"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = strings.agentsAddManual,
                    tint = AuroraViolet,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = strings.chatNewAgentPill,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = AuroraViolet,
                )
            }
        }
    }
}

@Composable
private fun ChannelPill(
    label: String,
    icon: ImageVector,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) accent.copy(alpha = 0.22f)
        else MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f),
        border = BorderStroke(
            width = if (selected) 1.4.dp else 1.dp,
            color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = modifier.heightIn(min = 48.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PrivateAgentEmptyHub(
    agent: SubAgent,
    strings: LocalizedStrings,
    onSendStarter: (String) -> Unit,
) {
    val accent = agentAccentColor(agent.accentKey)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.2f))
                .border(2.dp, accent, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = agentRoleIcon(agent.role),
                contentDescription = agent.name,
                tint = accent,
                modifier = Modifier.size(34.dp),
            )
        }

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = accent.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        ) {
            Text(
                text = strings.chatPrivateBadge,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = accent,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }

        Text(
            text = agent.name,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = agent.roleTitle,
            style = MaterialTheme.typography.titleSmall,
            color = accent,
            fontWeight = FontWeight.SemiBold,
        )
        if (agent.instructions.isNotBlank()) {
            Text(
                text = agent.instructions,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        Spacer(Modifier.height(4.dp))
        val starters = remember(agent.id, strings.language) {
            listOf(
                strings.chatPrivatePlaceholder(agent.name).removeSuffix("…"),
                "${agent.roleTitle} : priorité n°1 ?",
            )
        }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            starters.forEachIndexed { idx, prompt ->
                OutlinedButton(
                    onClick = { onSendStarter(prompt) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("private_starter_$idx"),
                ) {
                    Text(prompt, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun GroupChatEmptyHub(
    agents: List<SubAgent>,
    strings: LocalizedStrings,
    onSendStarter: (String) -> Unit,
    onOpenAgentsTab: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 20.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(AuroraMagenta.copy(alpha = 0.25f), AuroraViolet.copy(alpha = 0.25f))
                    )
                )
                .border(2.dp, Brush.linearGradient(listOf(AuroraMagenta, AuroraTeal)), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Groups,
                contentDescription = strings.chatGroupChannel,
                tint = AuroraMagenta,
                modifier = Modifier.size(34.dp),
            )
        }

        Text(
            text = strings.chatGroupEmptyTitle,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Text(
            text = if (agents.isEmpty()) strings.chatGroupEmptyNoAgents else strings.chatGroupSubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp),
        )

        // Roster chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = AuroraTeal.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, AuroraTeal.copy(alpha = 0.55f)),
            ) {
                Text(
                    text = "Nexora Nexi",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = AuroraTeal,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
            agents.forEach { ag ->
                val accent = agentAccentColor(ag.accentKey)
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = accent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                ) {
                    Text(
                        text = "${ag.name} · ${ag.roleTitle}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
        }

        if (agents.isEmpty()) {
            OutlinedButton(
                onClick = onOpenAgentsTab,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("group_empty_create_agent_btn"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.agentsAddManual)
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            strings.chatGroupStarterPrompts.forEachIndexed { idx, prompt ->
                Surface(
                    onClick = { onSendStarter(prompt) },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, AuroraMagenta.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("group_starter_$idx"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = null,
                            tint = AuroraMagenta,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = prompt,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

