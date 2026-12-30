package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAddCheck
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.AgentNotificationHelper
import com.example.core.LocalizedStrings
import com.example.core.ShareUtils
import com.example.data.AgentMission
import com.example.data.ExternalActionTarget
import com.example.data.MissionDurationMode
import com.example.data.MissionStatus
import com.example.data.SpeedProfile
import com.example.data.SubAgent
import com.example.data.parseMissionSteps
import com.example.ui.DataState
import com.example.ui.components.AgentExecutionTraceBox
import com.example.ui.components.ChooseActionTargetSheet
import com.example.ui.components.LivePresenceDot
import com.example.ui.components.RichMarkdownContent
import com.example.ui.components.agentAccentColor
import com.example.ui.components.missionStatusColor
import com.example.ui.components.missionStatusLabel
import com.example.ui.components.rememberLiveElapsedMs
import com.example.ui.components.speedLabel
import com.example.ui.theme.AuroraMagenta
import com.example.ui.theme.AuroraTeal
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.CodeEditorBg
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RedError

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgentActivityScreen(
    strings: LocalizedStrings,
    missionsState: DataState<List<AgentMission>>,
    agents: List<SubAgent>,
    isWatchEnabled: Boolean,
    defaultSpeed: SpeedProfile,
    preselectedAgentId: String?,
    onClearPreselectedAgent: () -> Unit,
    onToggleWatch: (Boolean) -> Unit,
    onLaunchMission: (
        title: String,
        prompt: String,
        agentId: String,
        agentName: String,
        runInBackground: Boolean,
        speed: SpeedProfile,
        durationMode: MissionDurationMode,
        targetHours: Int,
    ) -> Unit,
    onRunMissionNow: (AgentMission) -> Unit,
    onPauseMission: (AgentMission) -> Unit,
    onDeleteMission: (String) -> Unit,
    onAdvanceMissionCycle: (AgentMission) -> Unit = {},
    isGoogleConnected: Boolean = false,
    onExtractTasksFromMission: (AgentMission) -> Unit = {},
    onSaveCodeFromMission: (AgentMission) -> Unit = {},
    onDraftActionFromMission: (sourceText: String, target: ExternalActionTarget) -> Unit = { _, _ -> },
    onDiscussMissionWithAgent: (AgentMission) -> Unit = {},
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var filter by remember { mutableStateOf("ALL") }
    var actionSheetMissionText by remember { mutableStateOf<String?>(null) }
    var showLaunchSheet by remember(preselectedAgentId) { mutableStateOf(preselectedAgentId != null) }
    var hasNotifPerm by remember { mutableStateOf(AgentNotificationHelper.hasNotificationPermission(context)) }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasNotifPerm = granted
    }

    val missions = (missionsState as? DataState.Success)?.data.orEmpty()
    val filtered = remember(missions, filter) {
        when (filter) {
            "RUNNING" -> missions.filter { MissionStatus.fromRaw(it.status) == MissionStatus.RUNNING }
            "QUEUED" -> missions.filter { MissionStatus.fromRaw(it.status) == MissionStatus.QUEUED }
            "DONE" -> missions.filter { MissionStatus.fromRaw(it.status) == MissionStatus.COMPLETED }
            else -> missions
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Background Execution Control Banner
        item(key = "bg_control_card") {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f),
                border = BorderStroke(
                    1.dp,
                    Brush.linearGradient(listOf(AuroraTeal.copy(alpha = 0.6f), AuroraViolet.copy(alpha = 0.55f))),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(AuroraTeal.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDone,
                                contentDescription = null,
                                tint = AuroraTeal,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.activityBgTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = strings.activityBgSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.activityWatchLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (isWatchEnabled) {
                                Text(
                                    text = strings.activityWatchActive,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldSuccess,
                                )
                            }
                        }
                        Switch(
                            checked = isWatchEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled && !hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                onToggleWatch(enabled)
                            },
                            modifier = Modifier.testTag("autonomous_watch_switch"),
                        )
                    }

                    if (!hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        OutlinedButton(
                            onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("grant_notifications_btn"),
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.activityNotifGrant)
                        }
                    }

                    Button(
                        onClick = { showLaunchSheet = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AuroraTeal,
                            contentColor = Color(0xFF06071A),
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("new_mission_button"),
                    ) {
                        Icon(Icons.Rounded.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.activityNewMission, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Filter chips
        item(key = "mission_filters") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val options = listOf(
                    "ALL" to strings.activityFilterAll,
                    "RUNNING" to strings.activityFilterRunning,
                    "QUEUED" to strings.activityFilterQueued,
                    "DONE" to strings.activityFilterDone,
                )
                options.forEach { (key, label) ->
                    val selected = filter == key
                    Surface(
                        onClick = { filter = key },
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) AuroraViolet.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            1.dp,
                            if (selected) AuroraViolet else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("mission_filter_${key.lowercase()}"),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) AuroraViolet else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item(key = "missions_empty") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = AuroraTeal,
                            modifier = Modifier.size(36.dp),
                        )
                        Text(
                            text = strings.activityEmptyTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = strings.activityEmptySubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { mission ->
                MissionExecutionCard(
                    mission = mission,
                    strings = strings,
                    onRunNow = { onRunMissionNow(mission) },
                    onPause = { onPauseMission(mission) },
                    onAdvanceCycle = { onAdvanceMissionCycle(mission) },
                    onDelete = { onDeleteMission(mission.id) },
                    onCopyResult = {
                        ShareUtils.copyToClipboard(context, mission.title, mission.result)
                        onShowMessage(strings.copied)
                    },
                    onSendToApp = { actionSheetMissionText = mission.result },
                    onExtractTasks = { onExtractTasksFromMission(mission) },
                    onSaveCode = { onSaveCodeFromMission(mission) },
                    onDiscussWithAgent = { onDiscussMissionWithAgent(mission) },
                )
            }
        }
    }

    val pendingMissionAction = actionSheetMissionText
    if (pendingMissionAction != null) {
        ChooseActionTargetSheet(
            strings = strings,
            isGoogleConnected = isGoogleConnected,
            onSelectTarget = { target ->
                onDraftActionFromMission(pendingMissionAction, target)
            },
            onDismiss = { actionSheetMissionText = null },
        )
    }

    if (showLaunchSheet) {
        LaunchMissionSheet(
            strings = strings,
            agents = agents,
            defaultSpeed = defaultSpeed,
            initialAgentId = preselectedAgentId.orEmpty(),
            onLaunch = { title, prompt, agentId, agentName, runBg, speed, durationMode, targetHours ->
                if (runBg && !hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                onLaunchMission(title, prompt, agentId, agentName, runBg, speed, durationMode, targetHours)
                showLaunchSheet = false
                onClearPreselectedAgent()
            },
            onDismiss = {
                showLaunchSheet = false
                onClearPreselectedAgent()
            },
        )
    }
}

@Composable
private fun MissionExecutionCard(
    mission: AgentMission,
    strings: LocalizedStrings,
    onRunNow: () -> Unit,
    onPause: () -> Unit,
    onAdvanceCycle: () -> Unit = {},
    onDelete: () -> Unit,
    onCopyResult: () -> Unit,
    onSendToApp: () -> Unit = {},
    onExtractTasks: () -> Unit = {},
    onSaveCode: () -> Unit = {},
    onDiscussWithAgent: () -> Unit = {},
) {
    val status = MissionStatus.fromRaw(mission.status)
    val accent = missionStatusColor(status)
    var showLogs by remember(mission.id) { mutableStateOf(status == MissionStatus.RUNNING || status == MissionStatus.FAILED) }
    var showResult by remember(mission.id) { mutableStateOf(status == MissionStatus.COMPLETED) }
    val liveElapsedMs = rememberLiveElapsedMs(
        isRunning = status == MissionStatus.RUNNING,
        startedAtMs = mission.startedAtMs,
        finishedAtMs = mission.finishedAtMs,
    )
    val parsedSteps = remember(mission.stepsText) { parseMissionSteps(mission.stepsText) }
    val cycleLabel = remember(mission.cyclesCompleted, mission.totalCycles, status) {
        if (mission.totalCycles > 1) {
            strings.missionCycleBadge(
                mission.cyclesCompleted.coerceAtLeast(if (status == MissionStatus.RUNNING) 1 else 0),
                mission.totalCycles,
            )
        } else null
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mission_card_${mission.id}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LivePresenceDot(color = accent, isPulsing = status == MissionStatus.RUNNING)
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = mission.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val hoursSuffix = if (mission.targetHours > 0) " · ${strings.missionHoursChip(mission.targetHours)}" else ""
                    Text(
                        text = "${mission.agentName} · ${missionStatusLabel(status, strings)}$hoursSuffix" +
                            if (mission.runInBackground) " · ${strings.missionBackgroundBadge}" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_mission_${mission.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = strings.delete,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            // Progress bar
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = mission.currentStep.ifBlank { missionStatusLabel(status, strings) },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${mission.progress}%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                    )
                }
                LinearProgressIndicator(
                    progress = { (mission.progress / 100f).coerceIn(0f, 1f) },
                    color = accent,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp)),
                )
            }

            if (mission.startedAtMs > 0L || parsedSteps.isNotEmpty()) {
                AgentExecutionTraceBox(
                    agentName = mission.agentName.ifBlank { "Nexora Nexi" },
                    isRunning = status == MissionStatus.RUNNING,
                    elapsedMs = liveElapsedMs,
                    thoughtDurationMs = mission.thoughtDurationMs,
                    steps = parsedSteps,
                    strings = strings,
                    accent = accent,
                    cycleLabel = cycleLabel,
                    defaultExpanded = status == MissionStatus.RUNNING,
                )
            }

            // Action row
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                if (status == MissionStatus.RUNNING) {
                    OutlinedButton(
                        onClick = onPause,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Rounded.Pause, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(strings.activityPause)
                    }
                    if (mission.totalCycles > 1 && mission.cyclesCompleted < mission.totalCycles) {
                        OutlinedButton(
                            onClick = onAdvanceCycle,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("advance_cycle_${mission.id}"),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = AuroraTeal, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(strings.missionAdvanceCycleBtn)
                        }
                    }
                } else if (status == MissionStatus.QUEUED || status == MissionStatus.PAUSED || status == MissionStatus.FAILED) {
                    Button(
                        onClick = onRunNow,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = Color(0xFF06071A),
                        ),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Icon(
                            if (status == MissionStatus.FAILED) Icons.Rounded.Refresh else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(if (status == MissionStatus.FAILED) strings.activityRetry else strings.activityRunBg, fontWeight = FontWeight.Bold)
                    }
                }
                if (mission.logs.isNotBlank()) {
                    OutlinedButton(
                        onClick = { showLogs = !showLogs },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Rounded.Terminal, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(strings.activityConsoleTitle)
                        Icon(if (showLogs) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
                if (mission.result.isNotBlank()) {
                    OutlinedButton(
                        onClick = { showResult = !showResult },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(strings.activityResultTitle)
                    }
                    OutlinedButton(
                        onClick = onCopyResult,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(strings.copy)
                    }
                }
            }

            // Expandable terminal log console
            AnimatedVisibility(visible = showLogs && mission.logs.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CodeEditorBg,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = mission.logs,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                        ),
                        color = AuroraTeal.copy(alpha = 0.9f),
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            // Expandable Markdown deliverable + Closed-loop studio actions
            AnimatedVisibility(visible = showResult && mission.result.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.background.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(modifier = Modifier.padding(12.dp)) {
                            RichMarkdownContent(
                                markdown = mission.result,
                                showInlineCodeBlocks = true,
                                onCopyCode = { onCopyResult() },
                                saveCodeLabel = strings.saveSnippetToCode,
                                onSaveCode = { _, _, _ -> onSaveCode() },
                                accentColor = EmeraldSuccess,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onSendToApp,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("mission_send_app_${mission.id}"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, tint = AuroraMagenta, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(strings.appsActionBtnLabel)
                        }
                        OutlinedButton(
                            onClick = onExtractTasks,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("mission_extract_tasks_${mission.id}"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.PlaylistAddCheck, contentDescription = null, tint = AuroraTeal, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(strings.extractTasksAction)
                        }
                        if ("```" in mission.result) {
                            OutlinedButton(
                                onClick = onSaveCode,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("mission_save_code_${mission.id}"),
                            ) {
                                Icon(Icons.Rounded.Code, contentDescription = null, tint = AuroraViolet, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(strings.saveSnippetToCode)
                            }
                        }
                        OutlinedButton(
                            onClick = onDiscussWithAgent,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("mission_discuss_${mission.id}"),
                        ) {
                            Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(strings.missionDiscussAction)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LaunchMissionSheet(
    strings: LocalizedStrings,
    agents: List<SubAgent>,
    defaultSpeed: SpeedProfile,
    initialAgentId: String,
    onLaunch: (String, String, String, String, Boolean, SpeedProfile, MissionDurationMode, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var prompt by remember { mutableStateOf("") }
    var selectedAgentId by remember { mutableStateOf(initialAgentId) }
    var runInBg by remember { mutableStateOf(true) }
    var speed by remember { mutableStateOf(defaultSpeed) }
    var durationMode by remember { mutableStateOf(MissionDurationMode.STANDARD) }
    var targetHours by remember { mutableIntStateOf(8) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val selectedAgent = agents.firstOrNull { it.id == selectedAgentId }
    val assignedName = selectedAgent?.name ?: "Nexora Nexi"

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = strings.missionDialogTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(140) },
                label = { Text(strings.missionTitleLabel) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mission_title_input"),
            )

            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it.take(4000) },
                label = { Text(strings.missionPromptLabel) },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mission_prompt_input"),
            )

            Text(
                text = strings.missionAssignLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    onClick = { selectedAgentId = "" },
                    shape = RoundedCornerShape(999.dp),
                    color = if (selectedAgentId.isBlank()) AuroraTeal.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, if (selectedAgentId.isBlank()) AuroraTeal else MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = strings.mainAgentOption,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selectedAgentId.isBlank()) AuroraTeal else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                agents.forEach { agent ->
                    val chosen = selectedAgentId == agent.id
                    val accent = agentAccentColor(agent.accentKey)
                    Surface(
                        onClick = { selectedAgentId = agent.id },
                        shape = RoundedCornerShape(999.dp),
                        color = if (chosen) accent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, if (chosen) accent else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = agent.name,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (chosen) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SpeedProfile.entries.forEach { p ->
                    val chosen = p == speed
                    val c = if (p == SpeedProfile.FAST) AuroraTeal else if (p == SpeedProfile.BALANCED) AuroraViolet else AuroraMagenta
                    Surface(
                        onClick = { speed = p },
                        shape = RoundedCornerShape(999.dp),
                        color = if (chosen) c.copy(alpha = 0.2f) else Color.Transparent,
                        border = BorderStroke(1.dp, if (chosen) c else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = speedLabel(p, strings),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (chosen) c else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Text(
                text = strings.missionDurationLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MissionDurationMode.entries.forEach { mode ->
                    val chosen = mode == durationMode
                    val modeColor = when (mode) {
                        MissionDurationMode.STANDARD -> AuroraTeal
                        MissionDurationMode.MULTI_HOURS -> AuroraViolet
                        MissionDurationMode.OVERNIGHT -> AuroraMagenta
                    }
                    val modeLabel = when (mode) {
                        MissionDurationMode.STANDARD -> strings.durationModeStandard
                        MissionDurationMode.MULTI_HOURS -> strings.durationModeHours
                        MissionDurationMode.OVERNIGHT -> strings.durationModeOvernight
                    }
                    Surface(
                        onClick = {
                            durationMode = mode
                            if (mode != MissionDurationMode.STANDARD) {
                                targetHours = mode.defaultHours
                                runInBg = true
                            }
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = if (chosen) modeColor.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, if (chosen) modeColor else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("duration_mode_${mode.raw.lowercase()}"),
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = modeLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium,
                                color = if (chosen) modeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (durationMode != MissionDurationMode.STANDARD) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(2, 4, 6, 8, 10, 12).forEach { hours ->
                        val chosen = targetHours == hours
                        Surface(
                            onClick = { targetHours = hours },
                            shape = RoundedCornerShape(999.dp),
                            color = if (chosen) AuroraMagenta.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, if (chosen) AuroraMagenta else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = strings.missionHoursChip(hours),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium,
                                    color = if (chosen) AuroraMagenta else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                Text(
                    text = strings.missionOvernightHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = strings.missionBgSwitch,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = runInBg || durationMode != MissionDurationMode.STANDARD,
                    onCheckedChange = {
                        if (durationMode == MissionDurationMode.STANDARD) runInBg = it
                    },
                    modifier = Modifier.testTag("mission_bg_switch"),
                )
            }

            Button(
                onClick = {
                    val cleanTitle = title.trim().ifBlank { prompt.trim().take(50) }
                    onLaunch(
                        cleanTitle,
                        prompt.trim(),
                        selectedAgentId,
                        assignedName,
                        runInBg || durationMode != MissionDurationMode.STANDARD,
                        speed,
                        durationMode,
                        if (durationMode == MissionDurationMode.STANDARD) 0 else targetHours,
                    )
                },
                enabled = prompt.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AuroraTeal,
                    contentColor = Color(0xFF06071A),
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("launch_mission_confirm_btn"),
            ) {
                Icon(Icons.Rounded.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(strings.missionLaunchNow, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
