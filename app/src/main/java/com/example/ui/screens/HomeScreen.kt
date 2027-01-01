package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Videocam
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.LocalizedStrings
import com.example.data.AgentMission
import com.example.data.AgentStatus
import com.example.data.MissionStatus
import com.example.data.SpeedProfile
import com.example.data.SubAgent
import com.example.ui.AiStreamState
import com.example.ui.AppTab
import com.example.ui.components.LivePresenceDot
import com.example.ui.components.RichMarkdownContent
import com.example.ui.components.agentAccentColor
import com.example.ui.components.agentRoleIcon
import com.example.ui.components.formatDurationExact
import com.example.ui.components.missionStatusColor
import com.example.ui.components.missionStatusLabel
import com.example.ui.components.rememberLiveElapsedMs
import com.example.ui.components.speedLabel
import com.example.ui.theme.AuroraAmber
import com.example.ui.theme.AuroraMagenta
import com.example.ui.theme.AuroraRose
import com.example.ui.theme.AuroraTeal
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.EmeraldSuccess

@Composable
fun HomeScreen(
    strings: LocalizedStrings,
    userName: String,
    activeSpaceName: String,
    agents: List<SubAgent>,
    missions: List<AgentMission>,
    tasksCount: Int,
    snippetsCount: Int,
    meetingsCount: Int,
    mediaAssetsCount: Int = 0,
    isGoogleConnected: Boolean,
    isWatchEnabled: Boolean,
    speedProfile: SpeedProfile,
    onSpeedChange: (SpeedProfile) -> Unit,
    onQuickAskChat: (String) -> Unit,
    onQuickLaunchMission: (title: String, prompt: String) -> Unit,
    onNavigateTab: (AppTab) -> Unit,
    onOpenNewAgent: () -> Unit,
    onOpenMainChat: () -> Unit = {},
    onChatWithAgent: (SubAgent) -> Unit = {},
    onOpenGroupChat: () -> Unit = {},
    briefingState: AiStreamState = AiStreamState.Idle,
    onGenerateBriefing: () -> Unit = {},
    onDismissBriefing: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var quickInput by remember { mutableStateOf("") }
    val runningMissions = remember(missions) {
        missions.filter {
            val s = MissionStatus.fromRaw(it.status)
            s == MissionStatus.RUNNING || s == MissionStatus.QUEUED
        }
    }
    val completedMissionsCount = remember(missions) {
        missions.count { MissionStatus.fromRaw(it.status) == MissionStatus.COMPLETED }
    }
    val workingAgentsCount = remember(agents) {
        agents.count { AgentStatus.fromRaw(it.status) == AgentStatus.WORKING }
    }

    val mascotPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_syncmuse_mascot_1798649109121)
    } else null

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Cosmic Command Hero Card
        item(key = "home_hero") {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.9f),
                border = BorderStroke(
                    1.2.dp,
                    Brush.linearGradient(listOf(AuroraTeal.copy(alpha = 0.65f), AuroraViolet.copy(alpha = 0.6f))),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    AuroraViolet.copy(alpha = 0.16f),
                                    AuroraTeal.copy(alpha = 0.08f),
                                    Color.Transparent,
                                )
                            )
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AsyncImage(
                            model = R.drawable.img_syncmuse_mascot_1798649109121,
                            contentDescription = "Nexora Nexi",
                            placeholder = mascotPreview,
                            error = mascotPreview,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .border(
                                    2.dp,
                                    Brush.linearGradient(listOf(AuroraTeal, AuroraViolet, AuroraMagenta)),
                                    CircleShape,
                                ),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${strings.greetingPrefix}, ${userName.substringBefore(" ")}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                LivePresenceDot(
                                    color = if (runningMissions.isNotEmpty() || isWatchEnabled) EmeraldSuccess else AuroraTeal,
                                    isPulsing = runningMissions.isNotEmpty(),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isWatchEnabled) {
                                        "${strings.activityWatchLabel} · $activeSpaceName"
                                    } else {
                                        "${strings.onlineShort} · $activeSpaceName"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AuroraTeal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    // Groq/Muse quick command input pill
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.background.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BasicTextField(
                                value = quickInput,
                                onValueChange = { quickInput = it.take(1000) },
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                ),
                                cursorBrush = SolidColor(AuroraTeal),
                                singleLine = true,
                                decorationBox = { inner ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp),
                                        contentAlignment = Alignment.CenterStart,
                                    ) {
                                        if (quickInput.isEmpty()) {
                                            Text(
                                                text = strings.homeQuickPromptHint,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        inner()
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_quick_input"),
                            )
                            // Launch as autonomous background mission
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable(enabled = quickInput.isNotBlank()) {
                                        val txt = quickInput.trim()
                                        quickInput = ""
                                        onQuickLaunchMission(txt.take(60), txt)
                                    }
                                    .testTag("home_quick_mission_btn"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RocketLaunch,
                                    contentDescription = strings.homeLaunchMissionCta,
                                    tint = if (quickInput.isNotBlank()) AuroraMagenta else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            // Send to Duet chat
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            if (quickInput.isNotBlank()) listOf(AuroraTeal, AuroraViolet)
                                            else listOf(AuroraViolet.copy(alpha = 0.25f), AuroraTeal.copy(alpha = 0.2f))
                                        )
                                    )
                                    .clickable(enabled = quickInput.isNotBlank()) {
                                        val txt = quickInput.trim()
                                        quickInput = ""
                                        onQuickAskChat(txt)
                                    }
                                    .testTag("home_quick_chat_btn"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = strings.navDuet,
                                    tint = if (quickInput.isNotBlank()) Color(0xFF06071A) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                    }

                    // Groq-style reasoning speed toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = strings.homeSpeedLabel,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        SpeedProfile.entries.forEach { profile ->
                            val selected = profile == speedProfile
                            val accent = when (profile) {
                                SpeedProfile.FAST -> AuroraTeal
                                SpeedProfile.BALANCED -> AuroraViolet
                                SpeedProfile.DEEP -> AuroraMagenta
                            }
                            Surface(
                                onClick = { onSpeedChange(profile) },
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) accent.copy(alpha = 0.2f) else Color.Transparent,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) accent.copy(alpha = 0.8f) else MaterialTheme.colorScheme.outlineVariant,
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("home_speed_${profile.raw.lowercase()}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(
                                        imageVector = when (profile) {
                                            SpeedProfile.FAST -> Icons.Rounded.Bolt
                                            SpeedProfile.BALANCED -> Icons.Rounded.AutoAwesome
                                            SpeedProfile.DEEP -> Icons.Rounded.Psychology
                                        },
                                        contentDescription = null,
                                        tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = speedLabel(profile, strings),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Instant AI Studio Pulse Briefing Card
        item(key = "home_ai_briefing") {
            HomeAiBriefingCard(
                strings = strings,
                briefingState = briefingState,
                onGenerate = onGenerateBriefing,
                onDismiss = onDismissBriefing,
            )
        }

        // 2x2 KPI Grid
        item(key = "home_kpis") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HomeKpiCard(
                        icon = Icons.Rounded.PlayArrow,
                        value = runningMissions.size.toString(),
                        label = strings.homeKpiActive,
                        accent = AuroraTeal,
                        onClick = { onNavigateTab(AppTab.ACTIVITY) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_kpi_active"),
                    )
                    HomeKpiCard(
                        icon = Icons.Rounded.Groups,
                        value = "${agents.size + 1}" + if (workingAgentsCount > 0) " · $workingAgentsCount ${strings.agentStatusWorking.lowercase()}" else "",
                        label = strings.homeKpiAgents,
                        accent = AuroraViolet,
                        onClick = { onNavigateTab(AppTab.AGENTS) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_kpi_agents"),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HomeKpiCard(
                        icon = Icons.Rounded.CheckCircle,
                        value = tasksCount.toString(),
                        label = strings.homeKpiTasks,
                        accent = AuroraAmber,
                        onClick = { onNavigateTab(AppTab.TASKS) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_kpi_tasks"),
                    )
                    HomeKpiCard(
                        icon = Icons.Rounded.TaskAlt,
                        value = completedMissionsCount.toString(),
                        label = strings.homeKpiDone,
                        accent = EmeraldSuccess,
                        onClick = { onNavigateTab(AppTab.ACTIVITY) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_kpi_done"),
                    )
                }
            }
        }

        // Running right now section
        item(key = "home_running_section") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = strings.homeRunningNow,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    TextButton(
                        onClick = { onNavigateTab(AppTab.ACTIVITY) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(strings.homeSeeAll, color = AuroraTeal)
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = AuroraTeal,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                if (runningMissions.isEmpty()) {
                    Surface(
                        onClick = { onNavigateTab(AppTab.ACTIVITY) },
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_empty_missions_cta"),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(AuroraTeal.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RocketLaunch,
                                    contentDescription = null,
                                    tint = AuroraTeal,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.homeNoActiveMissions,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = strings.homeLaunchMissionCta,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AuroraTeal,
                                )
                            }
                        }
                    }
                } else {
                    runningMissions.take(3).forEach { mission ->
                        val status = MissionStatus.fromRaw(mission.status)
                        val accent = missionStatusColor(status)
                        val elapsedMs = rememberLiveElapsedMs(
                            isRunning = status == MissionStatus.RUNNING,
                            startedAtMs = mission.startedAtMs,
                            finishedAtMs = mission.finishedAtMs,
                        )
                        val cycleBadge = if (mission.totalCycles > 1) {
                            " · ${strings.missionCycleBadge(mission.cyclesCompleted.coerceAtLeast(if (status == MissionStatus.RUNNING) 1 else 0), mission.totalCycles)}"
                        } else ""
                        Surface(
                            onClick = { onNavigateTab(AppTab.ACTIVITY) },
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    LivePresenceDot(color = accent, isPulsing = status == MissionStatus.RUNNING)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = mission.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (mission.startedAtMs > 0L) {
                                        Text(
                                            text = formatDurationExact(elapsedMs),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Spacer(Modifier.width(8.dp))
                                    }
                                    Text(
                                        text = "${mission.progress}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = accent,
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { (mission.progress / 100f).coerceIn(0f, 1f) },
                                    color = accent,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    strokeCap = StrokeCap.Round,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "${mission.agentName} · ${mission.currentStep.ifBlank { missionStatusLabel(status, strings) }}$cycleBadge",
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
        }

        // Sub-Agent Team Horizontal Strip
        item(key = "home_team_strip") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = strings.homeYourTeam,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    TextButton(
                        onClick = { onNavigateTab(AppTab.AGENTS) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(strings.homeSeeAll, color = AuroraViolet)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Add sub-agent tile
                    Surface(
                        onClick = onOpenNewAgent,
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, AuroraViolet.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .width(116.dp)
                            .heightIn(min = 112.dp)
                            .testTag("home_add_agent_tile"),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(AuroraViolet.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = strings.agentsAddManual,
                                    tint = AuroraViolet,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = strings.homeAddAgent,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = AuroraViolet,
                                maxLines = 1,
                            )
                        }
                    }

                    // Main Orchestrator card
                    HomeAgentTile(
                        name = "Nexora Nexi",
                        role = strings.mainAgentOption,
                        icon = Icons.Rounded.AutoAwesome,
                        accent = AuroraTeal,
                        isWorking = runningMissions.any { it.agentId.isBlank() },
                        onClick = onOpenMainChat,
                    )

                    // Group Chat tile
                    HomeAgentTile(
                        name = strings.chatGroupChannel,
                        role = strings.chatGroupMembersCount(agents.size + 1),
                        icon = Icons.Rounded.Groups,
                        accent = AuroraMagenta,
                        isWorking = runningMissions.isNotEmpty(),
                        onClick = onOpenGroupChat,
                    )

                    agents.forEach { agent ->
                        HomeAgentTile(
                            name = agent.name,
                            role = agent.roleTitle,
                            icon = agentRoleIcon(agent.role),
                            accent = agentAccentColor(agent.accentKey),
                            isWorking = AgentStatus.fromRaw(agent.status) == AgentStatus.WORKING,
                            onClick = { onChatWithAgent(agent) },
                        )
                    }
                }
            }
        }

        // Studio Tools 2x2 Quick Grid
        item(key = "home_studio_tools") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = strings.homeStudioSection,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 1.sp,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HomeToolCard(
                        icon = Icons.Rounded.CheckCircle,
                        title = strings.navTasks,
                        meta = strings.pulseTasks(tasksCount),
                        accent = AuroraAmber,
                        onClick = { onNavigateTab(AppTab.TASKS) },
                        modifier = Modifier.weight(1f),
                    )
                    HomeToolCard(
                        icon = Icons.Rounded.Code,
                        title = strings.navCode,
                        meta = strings.pulseCode(snippetsCount),
                        accent = AuroraViolet,
                        onClick = { onNavigateTab(AppTab.CODE) },
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HomeToolCard(
                        icon = Icons.Rounded.Videocam,
                        title = strings.navVisio,
                        meta = strings.pulseVisio(meetingsCount),
                        accent = AuroraTeal,
                        onClick = { onNavigateTab(AppTab.VISIO) },
                        modifier = Modifier.weight(1f),
                    )
                    HomeToolCard(
                        icon = Icons.Rounded.Hub,
                        title = strings.navApps,
                        meta = if (isGoogleConnected) strings.appsConnected else strings.appsNotConnected,
                        accent = AuroraRose,
                        onClick = { onNavigateTab(AppTab.APPS) },
                        modifier = Modifier.weight(1f),
                    )
                }
                HomeToolCard(
                    icon = Icons.Rounded.AutoFixHigh,
                    title = strings.navMedia,
                    meta = "$mediaAssetsCount · ${strings.mediaTypeImage} & MP4",
                    accent = AuroraMagenta,
                    onClick = { onNavigateTab(AppTab.MEDIA) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_tool_media"),
                )
            }
        }

        // Recent completed runs
        val recent = missions.take(3)
        if (recent.isNotEmpty()) {
            item(key = "home_recent_runs") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.homeRecentRuns,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 1.sp,
                    )
                    recent.forEach { mission ->
                        val status = MissionStatus.fromRaw(mission.status)
                        val accent = missionStatusColor(status)
                        Surface(
                            onClick = { onNavigateTab(AppTab.ACTIVITY) },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.78f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(accent),
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = mission.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${mission.agentName} · ${missionStatusLabel(status, strings)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = "${mission.progress}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = accent,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeKpiCard(
    icon: ImageVector,
    value: String,
    label: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier.heightIn(min = 82.dp),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun HomeAgentTile(
    name: String,
    role: String,
    icon: ImageVector,
    accent: Color,
    isWorking: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, if (isWorking) accent else accent.copy(alpha = 0.35f)),
        modifier = Modifier
            .widthIn(min = 126.dp, max = 152.dp)
            .heightIn(min = 112.dp),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(contentAlignment = Alignment.TopEnd) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.2f))
                        .border(1.dp, accent.copy(alpha = 0.7f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = name, tint = accent, modifier = Modifier.size(20.dp))
                }
                if (isWorking) {
                    LivePresenceDot(color = EmeraldSuccess, isPulsing = true)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = name,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = role,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun HomeToolCard(
    icon: ImageVector,
    title: String,
    meta: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.heightIn(min = 68.dp),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun HomeAiBriefingCard(
    strings: LocalizedStrings,
    briefingState: AiStreamState,
    onGenerate: () -> Unit,
    onDismiss: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.88f),
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(listOf(AuroraTeal.copy(alpha = 0.5f), AuroraMagenta.copy(alpha = 0.45f))),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_ai_briefing_card"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(AuroraTeal.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = AuroraTeal,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.homeBriefingTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (briefingState == AiStreamState.Idle) {
                        Text(
                            text = strings.homeBriefingSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (briefingState is AiStreamState.Streaming || briefingState is AiStreamState.Error) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = strings.close,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                OutlinedButton(
                    onClick = onGenerate,
                    enabled = briefingState !is AiStreamState.Thinking,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("home_briefing_refresh_btn"),
                ) {
                    Icon(
                        imageVector = if (briefingState == AiStreamState.Idle) Icons.Rounded.Bolt else Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = AuroraTeal,
                        modifier = Modifier.size(16.dp),
                    )
                    if (briefingState == AiStreamState.Idle) {
                        Spacer(Modifier.width(5.dp))
                        Text(strings.homeBriefingGenerate, color = AuroraTeal, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            when (briefingState) {
                is AiStreamState.Thinking -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(
                            color = AuroraTeal,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = strings.stepThinking,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                is AiStreamState.Streaming -> {
                    RichMarkdownContent(
                        markdown = briefingState.text,
                        showInlineCodeBlocks = false,
                        onCopyCode = {},
                        saveCodeLabel = strings.copy,
                        onSaveCode = { _, _, _ -> },
                        accentColor = AuroraTeal,
                    )
                }

                is AiStreamState.Error -> {
                    Text(
                        text = briefingState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                AiStreamState.Idle -> Unit
            }
        }
    }
}
