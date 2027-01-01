package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.R
import com.example.core.AppLanguage
import com.example.core.AppReleaseInfo
import com.example.core.LocalizedStrings
import com.example.core.ShareUtils
import com.example.core.performSignOut
import com.example.core.stringsFor
import com.example.data.AgentMission
import com.example.data.AgentMode
import com.example.data.CHAT_CHANNEL_GROUP
import com.example.data.CHAT_CHANNEL_MAIN
import com.example.data.ChatMessage
import com.example.data.CodeSnippet
import com.example.data.DevPlatform
import com.example.data.ExternalActionTarget
import com.example.data.MediaAspectRatio
import com.example.data.MediaAssetType
import com.example.data.MeetingSession
import com.example.data.MissionStatus
import com.example.data.Project
import com.example.data.ProjectTask
import com.example.data.SubAgent
import com.example.data.agentChannelId
import com.example.ui.components.EmptyWorkspaceIllustration
import com.example.ui.components.LivePresenceDot
import com.example.ui.components.ProjectAvatarBadge
import com.example.ui.components.agentAccentColor
import com.example.ui.components.agentRoleIcon
import com.example.ui.components.missionStatusColor
import com.example.ui.screens.AccountSettingsSheet
import com.example.ui.screens.AgentActivityScreen
import com.example.ui.screens.AgentsScreen
import com.example.ui.screens.AppsScreen
import com.example.ui.screens.CodeScreen
import com.example.ui.screens.DuetScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MediaStudioScreen
import com.example.ui.screens.ProjectSwitcherSheet
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.screens.VisioScreen
import com.example.ui.theme.AuroraAmber
import com.example.ui.theme.AuroraMagenta
import com.example.ui.theme.AuroraTeal
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.EmeraldSuccess
import kotlinx.coroutines.launch

@Composable
fun SyncMuseApp(
    viewModel: SyncMuseViewModel,
    userName: String,
    userEmail: String,
    openUpdateDialogFromNotif: Boolean = false,
    onConsumeUpdateNotif: () -> Unit = {},
    onLanguageSynced: (AppLanguage) -> Unit,
    onThemeSynced: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()
    val isDarkTheme by viewModel.isDarkTheme.collectAsStateWithLifecycle()
    val projectsState by viewModel.projectsState.collectAsStateWithLifecycle()
    val selectedProjectId by viewModel.selectedProjectId.collectAsStateWithLifecycle()
    val tasksState by viewModel.tasksState.collectAsStateWithLifecycle()
    val snippetsState by viewModel.snippetsState.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val meetingsState by viewModel.meetingsState.collectAsStateWithLifecycle()
    val duetContextEnabled by viewModel.duetContextEnabled.collectAsStateWithLifecycle()
    val agentMode by viewModel.agentMode.collectAsStateWithLifecycle()
    val activeChatChannel by viewModel.activeChatChannel.collectAsStateWithLifecycle()
    val duetAiState by viewModel.duetAiState.collectAsStateWithLifecycle()
    val codeAiState by viewModel.codeAiState.collectAsStateWithLifecycle()
    val isGeneratingTasks by viewModel.isGeneratingTasks.collectAsStateWithLifecycle()
    val isSummarizingMeeting by viewModel.isSummarizingMeeting.collectAsStateWithLifecycle()
    val lastStreamMetrics by viewModel.lastStreamMetrics.collectAsStateWithLifecycle()
    val liveChatExecution by viewModel.liveChatExecution.collectAsStateWithLifecycle()
    val pendingTaskApproval by viewModel.pendingTaskApproval.collectAsStateWithLifecycle()
    val pendingActionDraft by viewModel.pendingActionDraft.collectAsStateWithLifecycle()
    val isWorkspaceBusy by viewModel.isWorkspaceBusy.collectAsStateWithLifecycle()
    val agentsState by viewModel.agentsState.collectAsStateWithLifecycle()
    val missionsState by viewModel.missionsState.collectAsStateWithLifecycle()
    val speedProfile by viewModel.speedProfile.collectAsStateWithLifecycle()
    val isWatchEnabled by viewModel.isWatchEnabled.collectAsStateWithLifecycle()
    val isSpawningAgents by viewModel.isSpawningAgents.collectAsStateWithLifecycle()
    val preselectedMissionAgentId by viewModel.preselectedMissionAgentId.collectAsStateWithLifecycle()
    val openCreateAgentInitially by viewModel.openCreateAgentInitially.collectAsStateWithLifecycle()
    val autoSpawnAgentsEnabled by viewModel.autoSpawnAgentsEnabled.collectAsStateWithLifecycle()
    val recentlySpawnedAgents by viewModel.recentlySpawnedAgents.collectAsStateWithLifecycle()
    val devConnections by viewModel.devConnections.collectAsStateWithLifecycle()
    val busyDevPlatform by viewModel.busyDevPlatform.collectAsStateWithLifecycle()
    val homeBriefing by viewModel.homeBriefing.collectAsStateWithLifecycle()
    val mediaAssets by viewModel.mediaAssets.collectAsStateWithLifecycle()
    val mediaCreationState by viewModel.mediaCreationState.collectAsStateWithLifecycle()
    val lastCreatedMedia by viewModel.lastCreatedMedia.collectAsStateWithLifecycle()
    val webhookConfig by viewModel.webhookConfig.collectAsStateWithLifecycle()
    val isWebhookBusy by viewModel.isWebhookBusy.collectAsStateWithLifecycle()
    val bufferConfig by viewModel.bufferConfig.collectAsStateWithLifecycle()
    val isBufferBusy by viewModel.isBufferBusy.collectAsStateWithLifecycle()
    val availableUpdate by viewModel.availableUpdate.collectAsStateWithLifecycle()
    val showUpdateDialog by viewModel.showUpdateDialog.collectAsStateWithLifecycle()
    val isCheckingUpdates by viewModel.isCheckingUpdates.collectAsStateWithLifecycle()
    val updateNotificationsEnabled by viewModel.updateNotificationsEnabled.collectAsStateWithLifecycle()
    val updateStatusMessage by viewModel.updateStatusMessage.collectAsStateWithLifecycle()
    val configuredUpdateRepo by viewModel.configuredUpdateRepo.collectAsStateWithLifecycle()
    val isDeletingAccount by viewModel.isDeletingAccount.collectAsStateWithLifecycle()
    val isGitHubConnected = devConnections[DevPlatform.GITHUB]?.isConnected == true
    val isGoogleConnected = isGitHubConnected ||
        webhookConfig.isConnected ||
        bufferConfig.isConnected ||
        devConnections.values.any { it.isConnected }

    LaunchedEffect(userEmail) { viewModel.hydrateDevConnections(userEmail) }
    LaunchedEffect(language) { onLanguageSynced(language) }
    LaunchedEffect(isDarkTheme) { onThemeSynced(isDarkTheme) }
    LaunchedEffect(openUpdateDialogFromNotif) {
        if (openUpdateDialogFromNotif) {
            viewModel.openUpdateDialogIfAvailable()
            onConsumeUpdateNotif()
        }
    }

    val strings = stringsFor(language)
    val haptic = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(DrawerValue.Closed)

    LaunchedEffect(viewModel) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    var showProjectSheet by remember { mutableStateOf(false) }
    var showAccountSheet by remember { mutableStateOf(false) }
    var showSearchSheet by remember { mutableStateOf(false) }

    BackHandler(enabled = drawerState.isOpen || activeTab != AppTab.HOME) {
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else {
            viewModel.setTab(AppTab.HOME)
        }
    }

    val projects = (projectsState as? DataState.Success)?.data.orEmpty()
    val activeProject = projects.firstOrNull { it.id == selectedProjectId } ?: projects.firstOrNull()
    val allMessages = (messagesState as? DataState.Success)?.data.orEmpty()
    val messagesCount = allMessages.count {
        it.channelId.ifBlank { CHAT_CHANNEL_MAIN } == activeChatChannel
    }
    val tasksCount = (tasksState as? DataState.Success)?.data?.size ?: 0
    val snippetsCount = (snippetsState as? DataState.Success)?.data?.size ?: 0
    val meetingsCount = (meetingsState as? DataState.Success)?.data?.size ?: 0
    val agents = (agentsState as? DataState.Success)?.data.orEmpty()
    val missions = (missionsState as? DataState.Success)?.data.orEmpty()
    val runningMissionsCount = missions.count {
        val s = MissionStatus.fromRaw(it.status)
        s == MissionStatus.RUNNING || s == MissionStatus.QUEUED
    }

    val ambientBg = MaterialTheme.colorScheme.background

    val drawerBody: @Composable (Boolean) -> Unit = { isModal ->
        SyncMuseDrawerContent(
            strings = strings,
            activeTab = activeTab,
            projects = projects,
            activeProjectId = activeProject?.id,
            agentsCount = agents.size,
            runningMissionsCount = runningMissionsCount,
            tasksCount = tasksCount,
            snippetsCount = snippetsCount,
            meetingsCount = meetingsCount,
            language = language,
            isDarkTheme = isDarkTheme,
            userName = userName,
            userEmail = userEmail,
            onNewChat = {
                viewModel.selectChatChannel(CHAT_CHANNEL_MAIN)
                viewModel.setTab(AppTab.DUET)
                viewModel.clearChatHistory(CHAT_CHANNEL_MAIN)
                if (isModal) scope.launch { drawerState.close() }
            },
            onSelectTab = { tab ->
                viewModel.setTab(tab)
                if (isModal) scope.launch { drawerState.close() }
            },
            onSelectProject = { projectId ->
                viewModel.selectProject(projectId)
                if (isModal) scope.launch { drawerState.close() }
            },
            onCreateSpace = {
                showProjectSheet = true
                if (isModal) scope.launch { drawerState.close() }
            },
            onLanguageChange = viewModel::setLanguage,
            onToggleTheme = viewModel::toggleTheme,
            onOpenAccount = {
                showAccountSheet = true
                if (isModal) scope.launch { drawerState.close() }
            },
        )
    }

    val mainContent: @Composable (Boolean) -> Unit = { showMenuButton ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ambientBg)
                .drawWithCache {
                    val violetCenter = Offset(size.width * 0.5f, size.height * 0.16f)
                    val violetRadius = size.width * 0.85f
                    val violetBrush = Brush.radialGradient(
                        colors = listOf(AuroraViolet.copy(alpha = 0.22f), Color.Transparent),
                        center = violetCenter,
                        radius = violetRadius.coerceAtLeast(1f),
                    )
                    val tealCenter = Offset(size.width * 0.15f, size.height * 0.08f)
                    val tealRadius = size.width * 0.72f
                    val tealBrush = Brush.radialGradient(
                        colors = listOf(AuroraTeal.copy(alpha = 0.16f), Color.Transparent),
                        center = tealCenter,
                        radius = tealRadius.coerceAtLeast(1f),
                    )
                    val magentaCenter = Offset(size.width * 0.88f, size.height * 0.88f)
                    val magentaRadius = size.width * 0.7f
                    val magentaBrush = Brush.radialGradient(
                        colors = listOf(AuroraMagenta.copy(alpha = 0.12f), Color.Transparent),
                        center = magentaCenter,
                        radius = magentaRadius.coerceAtLeast(1f),
                    )
                    onDrawBehind {
                        if (isDarkTheme) {
                            drawCircle(brush = violetBrush, center = violetCenter, radius = violetRadius)
                            drawCircle(brush = tealBrush, center = tealCenter, radius = tealRadius)
                            drawCircle(brush = magentaBrush, center = magentaCenter, radius = magentaRadius)
                        }
                    }
                },
        ) {
            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                containerColor = Color.Transparent,
                topBar = {
                    SyncMuseMinimalTopBar(
                        title = when (activeTab) {
                            AppTab.HOME -> strings.navHome
                            AppTab.ACTIVITY -> strings.activityTitle
                            AppTab.AGENTS -> strings.agentsTitle
                            AppTab.DUET -> strings.duetTitle
                            AppTab.MEDIA -> strings.navMedia
                            AppTab.TASKS -> strings.navTasks
                            AppTab.CODE -> strings.navCode
                            AppTab.VISIO -> strings.navVisio
                            AppTab.APPS -> strings.navApps
                            AppTab.SETTINGS -> strings.settingsTitle
                        },
                        spaceName = activeProject?.name ?: strings.defaultWorkspaceName,
                        showMenuButton = showMenuButton,
                        showNewChatButton = activeTab == AppTab.DUET && messagesCount > 0,
                        isSettingsActive = activeTab == AppTab.SETTINGS,
                        strings = strings,
                        onOpenMenu = { scope.launch { drawerState.open() } },
                        onOpenSpaces = { showProjectSheet = true },
                        onOpenSearch = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showSearchSheet = true
                        },
                        onOpenSettings = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.setTab(AppTab.SETTINGS)
                        },
                        onNewChat = { viewModel.clearChatHistory() },
                    )
                },
                bottomBar = {
                    if (showMenuButton) {
                        SyncMuseCompactBottomBar(
                            activeTab = activeTab,
                            runningMissionsCount = runningMissionsCount,
                            strings = strings,
                            onSelectTab = { tab ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.setTab(tab)
                            },
                        )
                    }
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    when {
                        projectsState is DataState.Loading -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            }
                        }

                        projectsState is DataState.Error -> {
                            val msg = (projectsState as DataState.Error).message
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.errorContainer,
                                ) {
                                    Column(
                                        modifier = Modifier.padding(18.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text(
                                            text = msg,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                        )
                                        Spacer(Modifier.height(12.dp))
                                        Button(
                                            onClick = { showProjectSheet = true },
                                            modifier = Modifier.heightIn(min = 48.dp),
                                        ) {
                                            Text(strings.createFirstProject)
                                        }
                                    }
                                }
                            }
                        }

                        activeProject == null -> {
                            // Auto-workspace creation is in progress right after first sign-in.
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                EmptyWorkspaceIllustration(
                                    title = strings.noProjectsTitle,
                                    subtitle = strings.noProjectsSubtitle,
                                    actionLabel = strings.createFirstProject,
                                    onAction = { showProjectSheet = true },
                                )
                            }
                        }

                        else -> {
                            AnimatedContent(
                                targetState = activeTab,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "tab_transition",
                            ) { tab ->
                                when (tab) {
                                    AppTab.HOME -> HomeScreen(
                                        strings = strings,
                                        userName = userName,
                                        activeSpaceName = activeProject.name,
                                        agents = agents,
                                        missions = missions,
                                        tasksCount = tasksCount,
                                        snippetsCount = snippetsCount,
                                        meetingsCount = meetingsCount,
                                        mediaAssetsCount = mediaAssets.size,
                                        isGoogleConnected = isGoogleConnected,
                                        isWatchEnabled = isWatchEnabled,
                                        speedProfile = speedProfile,
                                        onSpeedChange = viewModel::setSpeedProfile,
                                        onQuickAskChat = { prompt ->
                                            viewModel.askDuetWithContext(prompt, AgentMode.DUET)
                                        },
                                        onQuickLaunchMission = { title, prompt ->
                                            viewModel.launchMission(
                                                title = title,
                                                prompt = prompt,
                                                agentId = "",
                                                agentName = "Nexora Nexi",
                                                runInBackground = true,
                                                speedProfile = speedProfile,
                                                switchToActivity = true,
                                            )
                                        },
                                        onNavigateTab = viewModel::setTab,
                                        onOpenNewAgent = viewModel::openAgentCreatorFromHome,
                                        onOpenMainChat = {
                                            viewModel.selectChatChannel(CHAT_CHANNEL_MAIN)
                                            viewModel.setTab(AppTab.DUET)
                                        },
                                        onChatWithAgent = viewModel::chatWithSubAgent,
                                        onOpenGroupChat = viewModel::openGroupChat,
                                        briefingState = homeBriefing,
                                        onGenerateBriefing = viewModel::generateHomeBriefing,
                                        onDismissBriefing = viewModel::dismissHomeBriefing,
                                    )

                                    AppTab.ACTIVITY -> AgentActivityScreen(
                                        strings = strings,
                                        missionsState = missionsState,
                                        agents = agents,
                                        isWatchEnabled = isWatchEnabled,
                                        defaultSpeed = speedProfile,
                                        preselectedAgentId = preselectedMissionAgentId,
                                        onClearPreselectedAgent = viewModel::clearPreselectedMissionAgent,
                                        onToggleWatch = viewModel::toggleAutonomousWatch,
                                        onLaunchMission = { title, prompt, agentId, agentName, runBg, speed, durationMode, targetHours ->
                                            viewModel.launchMission(
                                                title = title,
                                                prompt = prompt,
                                                agentId = agentId,
                                                agentName = agentName,
                                                runInBackground = runBg,
                                                speedProfile = speed,
                                                switchToActivity = false,
                                                durationMode = durationMode,
                                                targetHours = targetHours,
                                            )
                                        },
                                        onRunMissionNow = viewModel::runMissionInBackground,
                                        onPauseMission = viewModel::pauseMission,
                                        onDeleteMission = viewModel::deleteMission,
                                        onAdvanceMissionCycle = viewModel::advanceMissionCycleNow,
                                        isGoogleConnected = isGoogleConnected,
                                        onExtractTasksFromMission = viewModel::extractTasksFromMission,
                                        onSaveCodeFromMission = { mission ->
                                            viewModel.saveMissionCode(mission, strings.snippetSaved)
                                        },
                                        onDraftActionFromMission = { text, target ->
                                            viewModel.draftExternalAction(text, target, switchToChat = true)
                                        },
                                        onDiscussMissionWithAgent = viewModel::discussMissionWithAgent,
                                        onShowMessage = { msg ->
                                            scope.launch { snackbarHostState.showSnackbar(msg) }
                                        },
                                    )

                                    AppTab.AGENTS -> AgentsScreen(
                                        strings = strings,
                                        agentsState = agentsState,
                                        isSpawningAgents = isSpawningAgents,
                                        openCreateInitially = openCreateAgentInitially,
                                        autoSpawnEnabled = autoSpawnAgentsEnabled,
                                        onToggleAutoSpawn = viewModel::toggleAutoSpawnAgents,
                                        onClearOpenCreate = viewModel::clearOpenCreateAgent,
                                        onCreateAgent = viewModel::createAgent,
                                        onUpdateAgent = viewModel::updateAgent,
                                        onToggleAgentPause = viewModel::toggleAgentPause,
                                        onDeleteAgent = viewModel::deleteAgent,
                                        onSpawnTeamWithAi = { goal ->
                                            viewModel.spawnTeamWithAi(goal, autoSwitchToAgents = false)
                                        },
                                        onAssignMissionToAgent = { agent ->
                                            viewModel.openMissionLauncherForAgent(agent.id)
                                        },
                                        onChatWithAgent = viewModel::chatWithSubAgent,
                                        onOpenGroupChat = viewModel::openGroupChat,
                                    )

                                    AppTab.DUET -> DuetScreen(
                                        strings = strings,
                                        messagesState = messagesState,
                                        aiState = duetAiState,
                                        agentMode = agentMode,
                                        contextEnabled = duetContextEnabled,
                                        tasksCount = tasksCount,
                                        snippetsCount = snippetsCount,
                                        meetingsCount = meetingsCount,
                                        activeSpaceName = activeProject.name,
                                        lastStreamMetrics = lastStreamMetrics,
                                        liveChatExecution = liveChatExecution,
                                        pendingTaskApproval = pendingTaskApproval,
                                        pendingActionDraft = pendingActionDraft,
                                        isGoogleConnected = isGoogleConnected,
                                        isGitHubConnected = isGitHubConnected,
                                        isWebhookConnected = webhookConfig.isConnected,
                                        bufferConfig = bufferConfig,
                                        isWorkspaceBusy = isWorkspaceBusy,
                                        mediaCreationState = mediaCreationState,
                                        lastCreatedMedia = lastCreatedMedia,
                                        autoSpawnEnabled = autoSpawnAgentsEnabled,
                                        recentlySpawnedAgents = recentlySpawnedAgents,
                                        agents = agents,
                                        activeChannelId = activeChatChannel,
                                        speedProfile = speedProfile,
                                        onCycleSpeed = viewModel::cycleSpeedProfile,
                                        onSelectChannel = viewModel::selectChatChannel,
                                        onToggleAutoSpawn = viewModel::toggleAutoSpawnAgents,
                                        onDismissSpawnedAgentsBanner = viewModel::dismissRecentlySpawnedAgents,
                                        onSelectMode = viewModel::setAgentMode,
                                        onToggleContext = viewModel::toggleDuetContext,
                                        onNavigateTab = viewModel::setTab,
                                        onOpenSpaces = { showProjectSheet = true },
                                        onSendMessage = { prompt -> viewModel.sendDuetMessage(prompt) },
                                        onStopGeneration = { viewModel.stopDuetGeneration() },
                                        onRegenerateLast = viewModel::regenerateLastReply,
                                        onSaveCodeSnippet = { title, lang, code ->
                                            viewModel.saveSuggestedCode(title, lang, code, strings.snippetSaved)
                                        },
                                        onRequestTaskApproval = viewModel::requestTaskApproval,
                                        onApprovePendingTasks = { selected ->
                                            viewModel.approvePendingTasks(selected, strings.tasksGeneratedMsg)
                                        },
                                        onDismissPendingTasks = viewModel::dismissPendingTasks,
                                        onDraftActionFromReply = { text, target ->
                                            viewModel.draftExternalAction(text, target, switchToChat = false)
                                        },
                                        onSpawnAgentsFromReply = { text ->
                                            viewModel.spawnTeamWithAi(text, autoSwitchToAgents = true)
                                        },
                                        onExecuteActionApi = { target, recipient, subject, body, offsetHours ->
                                            when (target) {
                                                ExternalActionTarget.GMAIL_API -> {
                                                    ShareUtils.openEmailDraft(context, recipient, subject, body)
                                                    viewModel.dismissPendingActionDraft()
                                                    scope.launch { snackbarHostState.showSnackbar(strings.appsEmailSent) }
                                                }
                                                ExternalActionTarget.CALENDAR_API -> {
                                                    ShareUtils.openCalendarEventDraft(context, subject, body, offsetHours, 60)
                                                    viewModel.dismissPendingActionDraft()
                                                    scope.launch { snackbarHostState.showSnackbar(strings.appsEventCreated) }
                                                }
                                                ExternalActionTarget.GITHUB ->
                                                    viewModel.createApprovedGitHubIssue(recipient, subject, body)
                                                ExternalActionTarget.WEBHOOK ->
                                                    viewModel.sendApprovedWebhook(
                                                        subject = subject,
                                                        body = body,
                                                        attachmentUri = pendingActionDraft?.attachmentUri,
                                                        attachmentMime = pendingActionDraft?.attachmentMime,
                                                    )
                                                else -> Unit
                                            }
                                        },
                                        onExecuteBufferApi = viewModel::sendApprovedBuffer,
                                        onAttachDraftMedia = viewModel::attachUriToPendingDraft,
                                        onGenerateDraftImage = { imgPrompt ->
                                            viewModel.generateMediaAsset(
                                                type = MediaAssetType.IMAGE,
                                                title = pendingActionDraft?.subject?.ifBlank { "Nexora Nexi Visual" } ?: "Nexora Nexi Visual",
                                                prompt = imgPrompt,
                                                aspectRatio = MediaAspectRatio.SQUARE,
                                                agentId = "",
                                                referenceUri = null,
                                                attachToPendingDraft = true,
                                            )
                                        },
                                        onDismissMediaError = viewModel::dismissMediaCreationError,
                                        onDismissCreatedMedia = viewModel::dismissLastCreatedMediaBanner,
                                        onDismissActionDraft = viewModel::dismissPendingActionDraft,
                                        onDismissAiError = viewModel::clearDuetAiState,
                                        onShowMessage = { msg ->
                                            scope.launch { snackbarHostState.showSnackbar(msg) }
                                        },
                                    )

                                    AppTab.MEDIA -> MediaStudioScreen(
                                        strings = strings,
                                        assets = mediaAssets,
                                        creationState = mediaCreationState,
                                        agents = agents,
                                        isGoogleConnected = isGoogleConnected,
                                        isWebhookConnected = webhookConfig.isConnected,
                                        isBufferConnected = bufferConfig.isConnected,
                                        onGenerateMedia = { type, title, prompt, ratio, agentId, refUri ->
                                            viewModel.generateMediaAsset(
                                                type = type,
                                                title = title,
                                                prompt = prompt,
                                                aspectRatio = ratio,
                                                agentId = agentId,
                                                referenceUri = refUri,
                                            )
                                        },
                                        onDeleteAsset = viewModel::deleteMediaAsset,
                                        onPublishAsset = viewModel::draftExternalActionWithMedia,
                                        onDismissError = viewModel::dismissMediaCreationError,
                                        onShowMessage = { msg ->
                                            scope.launch { snackbarHostState.showSnackbar(msg) }
                                        },
                                    )

                                    AppTab.TASKS -> TasksScreen(
                                        strings = strings,
                                        tasksState = tasksState,
                                        isGeneratingTasks = isGeneratingTasks,
                                        onCreateTask = viewModel::createTask,
                                        onUpdateTask = viewModel::updateTask,
                                        onCycleStatus = viewModel::cycleTaskStatus,
                                        onDeleteTask = viewModel::deleteTask,
                                        onGenerateWithAi = { goal ->
                                            viewModel.generateTasksWithAi(goal, strings.tasksGeneratedMsg)
                                        },
                                        onAskDuet = { prompt ->
                                            viewModel.askDuetWithContext(prompt, AgentMode.PLAN)
                                        },
                                    )

                                    AppTab.CODE -> CodeScreen(
                                        strings = strings,
                                        snippetsState = snippetsState,
                                        codeAiState = codeAiState,
                                        onCreateSnippet = viewModel::createSnippet,
                                        onUpdateSnippet = viewModel::updateSnippet,
                                        onDeleteSnippet = viewModel::deleteSnippet,
                                        onRunAiAction = viewModel::runCodeAiAction,
                                        onClearAiState = viewModel::clearCodeAiState,
                                        onAskDuet = { prompt ->
                                            viewModel.askDuetWithContext(prompt, AgentMode.CODE)
                                        },
                                        onShowMessage = { msg ->
                                            scope.launch { snackbarHostState.showSnackbar(msg) }
                                        },
                                    )

                                    AppTab.VISIO -> VisioScreen(
                                        strings = strings,
                                        meetingsState = meetingsState,
                                        isSummarizing = isSummarizingMeeting,
                                        onCreateMeeting = viewModel::createMeeting,
                                        onSaveNotes = { id, notes ->
                                            viewModel.saveMeetingNotes(id, notes, strings.notesSaved)
                                        },
                                        onSummarizeAndExtract = { session, notes ->
                                            viewModel.summarizeMeetingAndExtractTasks(
                                                session,
                                                notes,
                                                strings.meetingTasksCreatedMsg,
                                            )
                                        },
                                        onEndMeeting = viewModel::endMeeting,
                                        onDeleteMeeting = viewModel::deleteMeeting,
                                        onAskDuet = { prompt ->
                                            viewModel.askDuetWithContext(prompt, AgentMode.BRIEF)
                                        },
                                        onShowMessage = { msg ->
                                            scope.launch { snackbarHostState.showSnackbar(msg) }
                                        },
                                    )

                                    AppTab.APPS -> AppsScreen(
                                        strings = strings,
                                        devConnections = devConnections,
                                        busyDevPlatform = busyDevPlatform,
                                        webhookConfig = webhookConfig,
                                        isWebhookBusy = isWebhookBusy,
                                        bufferConfig = bufferConfig,
                                        isBufferBusy = isBufferBusy,
                                        onConnectDevPlatform = { platform, token, secondary ->
                                            viewModel.connectDevPlatform(platform, token, secondary, userEmail)
                                        },
                                        onRefreshDevPlatform = { platform ->
                                            viewModel.refreshDevPlatform(platform, userEmail)
                                        },
                                        onDisconnectDevPlatform = viewModel::disconnectDevPlatform,
                                        onSummarizeDevPlatform = viewModel::summarizeDevPlatformInChat,
                                        onSaveWebhook = viewModel::saveWebhookConfig,
                                        onTestWebhook = viewModel::testWebhookConnection,
                                        onDisconnectWebhook = viewModel::clearWebhookConfig,
                                        onConnectBuffer = viewModel::connectBuffer,
                                        onRefreshBuffer = viewModel::refreshBufferChannels,
                                        onDisconnectBuffer = viewModel::disconnectBuffer,
                                        onOpenMediaStudio = { viewModel.setTab(AppTab.MEDIA) },
                                        onAskBotAboutApps = viewModel::summarizeAllConnectedAppsInChat,
                                        onDraftActionForTarget = { prompt, target ->
                                            viewModel.draftExternalAction(prompt, target, switchToChat = true)
                                        },
                                        onShowMessage = { msg ->
                                            scope.launch { snackbarHostState.showSnackbar(msg) }
                                        },
                                    )

                                    AppTab.SETTINGS -> SettingsScreen(
                                        strings = strings,
                                        userName = userName,
                                        userEmail = userEmail,
                                        activeSpaceName = activeProject.name,
                                        language = language,
                                        isDarkTheme = isDarkTheme,
                                        speedProfile = speedProfile,
                                        autoSpawnEnabled = autoSpawnAgentsEnabled,
                                        isWatchEnabled = isWatchEnabled,
                                        updateNotificationsEnabled = updateNotificationsEnabled,
                                        isCheckingUpdates = isCheckingUpdates,
                                        updateStatusMessage = updateStatusMessage,
                                        configuredUpdateRepo = configuredUpdateRepo,
                                        hasAvailableUpdate = availableUpdate != null,
                                        onLanguageChange = viewModel::setLanguage,
                                        onToggleTheme = viewModel::toggleTheme,
                                        onSpeedChange = viewModel::setSpeedProfile,
                                        onToggleAutoSpawn = viewModel::toggleAutoSpawnAgents,
                                        onToggleWatch = viewModel::toggleAutonomousWatch,
                                        onToggleUpdateNotifications = viewModel::setUpdateNotificationsEnabled,
                                        onCheckForUpdates = { viewModel.checkForUpdates(manual = true) },
                                        onOpenUpdateDialog = viewModel::openUpdateDialogIfAvailable,
                                        onSaveUpdateRepo = viewModel::saveUpdateRepoSlug,
                                        onOpenSpaces = { showProjectSheet = true },
                                        onOpenApps = { viewModel.setTab(AppTab.APPS) },
                                        onSignOut = {
                                            performSignOut(
                                                credentialManager = CredentialManager.create(context),
                                                scope = scope,
                                            )
                                        },
                                        isDeletingAccount = isDeletingAccount,
                                        onDeleteAccount = {
                                            viewModel.deleteAccountAndData {
                                                performSignOut(
                                                    credentialManager = CredentialManager.create(context),
                                                    scope = scope,
                                                )
                                            }
                                        },
                                        onOpenLegalUrl = { url ->
                                            ShareUtils.openSafeUrl(context, url)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val permanentDrawer = maxWidth >= 840.dp
        if (permanentDrawer) {
            PermanentNavigationDrawer(
                drawerContent = {
                    PermanentDrawerSheet(
                        drawerContainerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.width(292.dp),
                    ) {
                        drawerBody(false)
                    }
                },
            ) {
                mainContent(false)
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                scrimColor = Color.Black.copy(alpha = 0.56f),
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = MaterialTheme.colorScheme.surface,
                        drawerShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
                        modifier = Modifier.width(300.dp),
                    ) {
                        drawerBody(true)
                    }
                },
            ) {
                mainContent(true)
            }
        }
    }

    if (showProjectSheet) {
        ProjectSwitcherSheet(
            strings = strings,
            projects = projects,
            selectedProjectId = activeProject?.id,
            onSelectProject = viewModel::selectProject,
            onCreateProject = viewModel::createProject,
            onDeleteProject = viewModel::deleteProject,
            onDismiss = { showProjectSheet = false },
        )
    }

    if (showAccountSheet) {
        AccountSettingsSheet(
            strings = strings,
            userName = userName,
            userEmail = userEmail,
            language = language,
            isDarkTheme = isDarkTheme,
            onLanguageChange = viewModel::setLanguage,
            onToggleTheme = viewModel::toggleTheme,
            onSignOut = {
                performSignOut(
                    credentialManager = CredentialManager.create(context),
                    scope = scope,
                )
            },
            onDismiss = { showAccountSheet = false },
        )
    }

    if (showSearchSheet) {
        GlobalSpotlightSearchSheet(
            strings = strings,
            agents = agents,
            missions = missions,
            tasks = (tasksState as? DataState.Success)?.data.orEmpty(),
            snippets = (snippetsState as? DataState.Success)?.data.orEmpty(),
            meetings = (meetingsState as? DataState.Success)?.data.orEmpty(),
            messages = allMessages,
            onNavigate = { tab, channelId ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                showSearchSheet = false
                viewModel.openSearchDestination(tab, channelId)
            },
            onOpenNewAgent = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                showSearchSheet = false
                viewModel.openAgentCreatorFromHome()
            },
            onDismiss = { showSearchSheet = false },
        )
    }

    val releaseToPrompt = availableUpdate
    if (showUpdateDialog && releaseToPrompt != null) {
        UpdateAvailableDialog(
            strings = strings,
            release = releaseToPrompt,
            onInstall = {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(releaseToPrompt.downloadUrl)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching { context.startActivity(intent) }
                viewModel.dismissUpdateDialog()
            },
            onLater = viewModel::dismissUpdateDialog,
            onSkip = viewModel::skipAvailableUpdate,
        )
    }
}

@Composable
private fun UpdateAvailableDialog(
    strings: LocalizedStrings,
    release: AppReleaseInfo,
    onInstall: () -> Unit,
    onLater: () -> Unit,
    onSkip: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onLater,
        icon = {
            Icon(
                imageVector = Icons.Rounded.SystemUpdate,
                contentDescription = null,
                tint = AuroraTeal,
                modifier = Modifier.size(30.dp),
            )
        },
        title = {
            Text(
                text = strings.updateAvailableTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = strings.updateNewVersionLabel(release.tagName),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = AuroraTeal,
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Text(
                        text = strings.updateCurrentVsLatest(BuildConfig.VERSION_NAME, release.tagName),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
                Text(
                    text = strings.updateChoicePrompt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (release.releaseNotes.isNotBlank()) {
                    Text(
                        text = release.releaseNotes.take(360),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                        maxLines = 5,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onInstall,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("update_dialog_install_btn"),
            ) {
                Text(strings.updateInstallNowBtn)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = onSkip,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("update_dialog_skip_btn"),
                ) {
                    Text(strings.updateSkipVersionBtn)
                }
                OutlinedButton(
                    onClick = onLater,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("update_dialog_later_btn"),
                ) {
                    Text(strings.updateLaterBtn)
                }
            }
        },
    )
}

@Composable
private fun SyncMuseMinimalTopBar(
    title: String,
    spaceName: String,
    showMenuButton: Boolean,
    showNewChatButton: Boolean,
    isSettingsActive: Boolean,
    strings: LocalizedStrings,
    onOpenMenu: () -> Unit,
    onOpenSpaces: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onNewChat: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.background.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(
                WindowInsets.statusBars.union(
                    WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
                )
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showMenuButton) {
            IconButton(
                onClick = onOpenMenu,
                modifier = Modifier.testTag("drawer_menu_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Menu,
                    contentDescription = strings.drawerOpenMenu,
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        } else {
            Spacer(Modifier.width(12.dp))
        }

        Surface(
            onClick = onOpenSpaces,
            shape = RoundedCornerShape(14.dp),
            color = Color.Transparent,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("project_switcher_button"),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalAlignment = if (showMenuButton) Alignment.CenterHorizontally else Alignment.Start,
                verticalArrangement = Arrangement.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val topMascotPreview = if (LocalInspectionMode.current) {
                        painterResource(R.drawable.img_syncmuse_mascot_1798649109121)
                    } else null
                    AsyncImage(
                        model = R.drawable.img_syncmuse_mascot_1798649109121,
                        contentDescription = null,
                        placeholder = topMascotPreview,
                        error = topMascotPreview,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .border(1.dp, Brush.linearGradient(listOf(AuroraTeal, AuroraViolet)), CircleShape),
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LivePresenceDot(color = EmeraldSuccess, isPulsing = false)
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "${strings.onlineShort} · $spaceName",
                        style = MaterialTheme.typography.labelSmall,
                        color = AuroraTeal.copy(alpha = 0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onOpenSearch,
                modifier = Modifier.testTag("topbar_search_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = strings.globalSearchTitle,
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
            if (showNewChatButton) {
                IconButton(
                    onClick = onNewChat,
                    modifier = Modifier.testTag("topbar_new_chat_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EditNote,
                        contentDescription = strings.drawerNewChat,
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            } else {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("topbar_settings_button"),
                ) {
                    Icon(
                        imageVector = if (isSettingsActive) Icons.Rounded.Settings else Icons.Outlined.Settings,
                        contentDescription = strings.navSettings,
                        tint = if (isSettingsActive) AuroraTeal else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
    }
}

@Composable
private fun SyncMuseCompactBottomBar(
    activeTab: AppTab,
    runningMissionsCount: Int,
    strings: LocalizedStrings,
    onSelectTab: (AppTab) -> Unit,
) {
    val items = listOf(
        Triple(AppTab.HOME, strings.navHome, Pair(Icons.Rounded.Home, Icons.Outlined.Home)),
        Triple(AppTab.ACTIVITY, strings.navActivity, Pair(Icons.Rounded.RocketLaunch, Icons.Outlined.RocketLaunch)),
        Triple(AppTab.AGENTS, strings.navAgents, Pair(Icons.Rounded.Groups, Icons.Outlined.Groups)),
        Triple(AppTab.DUET, strings.navDuet, Pair(Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline)),
    )
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEach { (tab, label, icons) ->
                val selected = activeTab == tab
                val accent = when (tab) {
                    AppTab.HOME -> AuroraTeal
                    AppTab.ACTIVITY -> AuroraAmber
                    AppTab.AGENTS -> AuroraViolet
                    else -> AuroraMagenta
                }
                Surface(
                    onClick = { onSelectTab(tab) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) accent.copy(alpha = 0.16f) else Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .testTag("bottom_tab_${tab.name.lowercase()}"),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(vertical = 4.dp),
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            Icon(
                                imageVector = if (selected) icons.first else icons.second,
                                contentDescription = label,
                                tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(21.dp),
                            )
                            if (tab == AppTab.ACTIVITY && runningMissionsCount > 0) {
                                LivePresenceDot(color = EmeraldSuccess, isPulsing = true)
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SyncMuseDrawerContent(
    strings: LocalizedStrings,
    activeTab: AppTab,
    projects: List<Project>,
    activeProjectId: String?,
    agentsCount: Int,
    runningMissionsCount: Int,
    tasksCount: Int,
    snippetsCount: Int,
    meetingsCount: Int,
    language: AppLanguage,
    isDarkTheme: Boolean,
    userName: String,
    userEmail: String,
    onNewChat: () -> Unit,
    onSelectTab: (AppTab) -> Unit,
    onSelectProject: (String) -> Unit,
    onCreateSpace: () -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onToggleTheme: () -> Unit,
    onOpenAccount: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        // Brand row with glowing 3D mascot badge
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
        ) {
            val drawerMascotPreview = if (LocalInspectionMode.current) {
                painterResource(R.drawable.img_syncmuse_mascot_1798649109121)
            } else null
            AsyncImage(
                model = R.drawable.img_syncmuse_mascot_1798649109121,
                contentDescription = null,
                placeholder = drawerMascotPreview,
                error = drawerMascotPreview,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, Brush.linearGradient(listOf(AuroraTeal, AuroraViolet)), CircleShape),
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = "Nexora Nexi",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LivePresenceDot(color = EmeraldSuccess, isPulsing = false)
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = strings.onlineShort,
                        style = MaterialTheme.typography.labelSmall,
                        color = AuroraTeal,
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Groq / Muse prominent New Chat button
        Surface(
            onClick = onNewChat,
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, AuroraTeal.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("drawer_new_chat_button"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.EditNote,
                    contentDescription = null,
                    tint = AuroraTeal,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = strings.drawerNewChat,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // Scrollable middle: Tools + Spaces
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            DrawerSectionHeader(strings.drawerToolsSection)
            Spacer(Modifier.height(6.dp))

            DrawerNavRow(
                icon = if (activeTab == AppTab.HOME) Icons.Rounded.Home else Icons.Outlined.Home,
                label = strings.navHome,
                selected = activeTab == AppTab.HOME,
                accent = AuroraTeal,
                badgeCount = null,
                onClick = { onSelectTab(AppTab.HOME) },
                modifier = Modifier.testTag("nav_tab_home"),
            )
            DrawerNavRow(
                icon = if (activeTab == AppTab.ACTIVITY) Icons.Rounded.RocketLaunch else Icons.Outlined.RocketLaunch,
                label = strings.navActivity,
                selected = activeTab == AppTab.ACTIVITY,
                accent = AuroraAmber,
                badgeCount = runningMissionsCount,
                onClick = { onSelectTab(AppTab.ACTIVITY) },
                modifier = Modifier.testTag("nav_tab_activity"),
            )
            DrawerNavRow(
                icon = if (activeTab == AppTab.AGENTS) Icons.Rounded.Groups else Icons.Outlined.Groups,
                label = strings.navAgents,
                selected = activeTab == AppTab.AGENTS,
                accent = AuroraViolet,
                badgeCount = agentsCount,
                onClick = { onSelectTab(AppTab.AGENTS) },
                modifier = Modifier.testTag("nav_tab_agents"),
            )
            DrawerNavRow(
                icon = if (activeTab == AppTab.DUET) Icons.Rounded.ChatBubble else Icons.Outlined.ChatBubbleOutline,
                label = strings.navDuet,
                selected = activeTab == AppTab.DUET,
                accent = AuroraMagenta,
                badgeCount = null,
                onClick = { onSelectTab(AppTab.DUET) },
                modifier = Modifier.testTag("nav_tab_duet"),
            )
            DrawerNavRow(
                icon = if (activeTab == AppTab.MEDIA) Icons.Rounded.AutoFixHigh else Icons.Outlined.AutoFixHigh,
                label = strings.navMedia,
                selected = activeTab == AppTab.MEDIA,
                accent = AuroraTeal,
                badgeCount = null,
                onClick = { onSelectTab(AppTab.MEDIA) },
                modifier = Modifier.testTag("nav_tab_media"),
            )
            DrawerNavRow(
                icon = if (activeTab == AppTab.TASKS) Icons.Rounded.CheckCircle else Icons.Outlined.CheckCircle,
                label = strings.navTasks,
                selected = activeTab == AppTab.TASKS,
                accent = AuroraAmber,
                badgeCount = tasksCount,
                onClick = { onSelectTab(AppTab.TASKS) },
                modifier = Modifier.testTag("nav_tab_tasks"),
            )
            DrawerNavRow(
                icon = if (activeTab == AppTab.CODE) Icons.Rounded.Code else Icons.Outlined.Code,
                label = strings.navCode,
                selected = activeTab == AppTab.CODE,
                accent = AuroraViolet,
                badgeCount = snippetsCount,
                onClick = { onSelectTab(AppTab.CODE) },
                modifier = Modifier.testTag("nav_tab_code"),
            )
            DrawerNavRow(
                icon = if (activeTab == AppTab.VISIO) Icons.Rounded.Videocam else Icons.Outlined.Videocam,
                label = strings.navVisio,
                selected = activeTab == AppTab.VISIO,
                accent = AuroraTeal,
                badgeCount = meetingsCount,
                onClick = { onSelectTab(AppTab.VISIO) },
                modifier = Modifier.testTag("nav_tab_visio"),
            )
            DrawerNavRow(
                icon = if (activeTab == AppTab.APPS) Icons.Rounded.Hub else Icons.Outlined.Hub,
                label = strings.navApps,
                selected = activeTab == AppTab.APPS,
                accent = AuroraMagenta,
                badgeCount = null,
                onClick = { onSelectTab(AppTab.APPS) },
                modifier = Modifier.testTag("nav_tab_apps"),
            )
            DrawerNavRow(
                icon = if (activeTab == AppTab.SETTINGS) Icons.Rounded.Settings else Icons.Outlined.Settings,
                label = strings.navSettings,
                selected = activeTab == AppTab.SETTINGS,
                accent = AuroraTeal,
                badgeCount = null,
                onClick = { onSelectTab(AppTab.SETTINGS) },
                modifier = Modifier.testTag("nav_tab_settings"),
            )

            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                DrawerSectionHeader(strings.drawerSpacesSection)
                IconButton(
                    onClick = onCreateSpace,
                    modifier = Modifier.testTag("drawer_add_space_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = strings.drawerNewSpace,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            projects.forEach { project ->
                val isSelected = project.id == activeProjectId
                Surface(
                    onClick = { onSelectProject(project.id) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("drawer_space_${project.id}"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ProjectAvatarBadge(name = project.name, accentKey = project.accentKey, sizeDp = 26)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = project.name,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        Spacer(Modifier.height(10.dp))

        // Language & theme quick bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                AppLanguage.entries.forEach { lang ->
                    val selected = lang == language
                    Surface(
                        onClick = { onLanguageChange(lang) },
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) AuroraTeal.copy(alpha = 0.18f) else Color.Transparent,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("drawer_lang_${lang.code}"),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = lang.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) AuroraTeal else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            IconButton(
                onClick = onToggleTheme,
                modifier = Modifier.testTag("drawer_theme_toggle"),
            ) {
                Icon(
                    imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = if (isDarkTheme) strings.lightMode else strings.darkMode,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        // Account footer
        Surface(
            onClick = onOpenAccount,
            shape = RoundedCornerShape(14.dp),
            color = Color.Transparent,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("account_button"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(AuroraTeal.copy(alpha = 0.35f), AuroraViolet.copy(alpha = 0.35f))
                            )
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = userName.firstOrNull()?.uppercaseChar()?.toString() ?: "U",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = userName,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (userEmail.isNotBlank()) {
                        Text(
                            text = userEmail,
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

@Composable
private fun DrawerSectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
        modifier = Modifier.padding(horizontal = 8.dp),
    )
}

@Composable
private fun DrawerNavRow(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    accent: Color,
    badgeCount: Int?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) accent.copy(alpha = 0.14f) else Color.Transparent,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(vertical = 1.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            if (badgeCount != null && badgeCount > 0) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (selected) accent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Text(
                        text = badgeCount.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GlobalSpotlightSearchSheet(
    strings: LocalizedStrings,
    agents: List<SubAgent>,
    missions: List<AgentMission>,
    tasks: List<ProjectTask>,
    snippets: List<CodeSnippet>,
    meetings: List<MeetingSession>,
    messages: List<ChatMessage>,
    onNavigate: (tab: AppTab, channelId: String?) -> Unit,
    onOpenNewAgent: () -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val q = query.trim()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val matchingAgents = remember(q, agents) {
        if (q.isEmpty()) agents.take(3)
        else agents.filter {
            it.name.contains(q, ignoreCase = true) ||
                it.roleTitle.contains(q, ignoreCase = true) ||
                it.instructions.contains(q, ignoreCase = true)
        }.take(5)
    }
    val matchingMissions = remember(q, missions) {
        if (q.isEmpty()) missions.take(3)
        else missions.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.agentName.contains(q, ignoreCase = true) ||
                it.result.contains(q, ignoreCase = true)
        }.take(5)
    }
    val matchingTasks = remember(q, tasks) {
        if (q.isEmpty()) tasks.take(3)
        else tasks.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.description.contains(q, ignoreCase = true)
        }.take(5)
    }
    val matchingSnippets = remember(q, snippets) {
        if (q.isEmpty()) emptyList()
        else snippets.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.language.contains(q, ignoreCase = true) ||
                it.code.contains(q, ignoreCase = true)
        }.take(4)
    }
    val matchingMeetings = remember(q, meetings) {
        if (q.isEmpty()) emptyList()
        else meetings.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.notes.contains(q, ignoreCase = true)
        }.take(4)
    }
    val matchingMessages = remember(q, messages) {
        if (q.isEmpty()) emptyList()
        else messages.filter {
            it.content.contains(q, ignoreCase = true) ||
                it.senderAgentName.contains(q, ignoreCase = true)
        }.takeLast(4).reversed()
    }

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
                text = strings.globalSearchTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )

            OutlinedTextField(
                value = query,
                onValueChange = { query = it.take(120) },
                placeholder = { Text(strings.globalSearchHint) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = AuroraTeal) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("global_search_input"),
            )

            if (q.isEmpty()) {
                Text(
                    text = strings.globalSearchCommands,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SpotlightResultRow(
                        icon = Icons.Rounded.RocketLaunch,
                        title = strings.activityNewMission,
                        subtitle = strings.navActivity,
                        accent = AuroraAmber,
                        onClick = { onNavigate(AppTab.ACTIVITY, null) },
                        modifier = Modifier.weight(1f),
                    )
                    SpotlightResultRow(
                        icon = Icons.Rounded.Groups,
                        title = strings.chatGroupCtaTitle,
                        subtitle = strings.chatGroupChannel,
                        accent = AuroraMagenta,
                        onClick = { onNavigate(AppTab.DUET, CHAT_CHANNEL_GROUP) },
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SpotlightResultRow(
                        icon = Icons.Rounded.Add,
                        title = strings.agentsAddManual,
                        subtitle = strings.navAgents,
                        accent = AuroraViolet,
                        onClick = onOpenNewAgent,
                        modifier = Modifier.weight(1f),
                    )
                    SpotlightResultRow(
                        icon = Icons.Rounded.Hub,
                        title = strings.navApps,
                        subtitle = "GitHub · Gmail · Webhook",
                        accent = AuroraTeal,
                        onClick = { onNavigate(AppTab.APPS, null) },
                        modifier = Modifier.weight(1f),
                    )
                }
                SpotlightResultRow(
                    icon = Icons.Rounded.AutoFixHigh,
                    title = strings.navMedia,
                    subtitle = "${strings.mediaTypeImage} · ${strings.mediaTypeVideo}",
                    accent = AuroraMagenta,
                    onClick = { onNavigate(AppTab.MEDIA, null) },
                )
            }

            val noMatches = matchingAgents.isEmpty() &&
                matchingMissions.isEmpty() &&
                matchingTasks.isEmpty() &&
                matchingSnippets.isEmpty() &&
                matchingMeetings.isEmpty() &&
                matchingMessages.isEmpty()

            if (q.isNotEmpty() && noMatches) {
                Text(
                    text = strings.globalSearchEmpty,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp),
                )
            } else {
                matchingAgents.forEach { agent ->
                    SpotlightResultRow(
                        icon = agentRoleIcon(agent.role),
                        title = agent.name,
                        subtitle = "${strings.navAgents} · ${agent.roleTitle}",
                        accent = agentAccentColor(agent.accentKey),
                        onClick = { onNavigate(AppTab.DUET, agentChannelId(agent.id)) },
                    )
                }
                matchingMissions.forEach { mission ->
                    val accent = missionStatusColor(MissionStatus.fromRaw(mission.status))
                    SpotlightResultRow(
                        icon = Icons.Rounded.RocketLaunch,
                        title = mission.title,
                        subtitle = "${strings.navActivity} · ${mission.agentName} (${mission.progress}%)",
                        accent = accent,
                        onClick = { onNavigate(AppTab.ACTIVITY, null) },
                    )
                }
                matchingTasks.forEach { task ->
                    SpotlightResultRow(
                        icon = Icons.Rounded.CheckCircle,
                        title = task.title,
                        subtitle = "${strings.navTasks} · ${task.priority}",
                        accent = AuroraAmber,
                        onClick = { onNavigate(AppTab.TASKS, null) },
                    )
                }
                matchingSnippets.forEach { snippet ->
                    SpotlightResultRow(
                        icon = Icons.Rounded.Code,
                        title = snippet.title,
                        subtitle = "${strings.navCode} · ${snippet.language}",
                        accent = AuroraViolet,
                        onClick = { onNavigate(AppTab.CODE, null) },
                    )
                }
                matchingMeetings.forEach { meeting ->
                    SpotlightResultRow(
                        icon = Icons.Rounded.Videocam,
                        title = meeting.title,
                        subtitle = "${strings.navVisio} · ${meeting.roomCode}",
                        accent = AuroraTeal,
                        onClick = { onNavigate(AppTab.VISIO, null) },
                    )
                }
                matchingMessages.forEach { msg ->
                    val ch = msg.channelId.ifBlank { CHAT_CHANNEL_MAIN }
                    val chLabel = when {
                        ch == CHAT_CHANNEL_GROUP -> strings.chatGroupChannel
                        msg.senderAgentName.isNotBlank() -> msg.senderAgentName
                        else -> "Nexora Nexi"
                    }
                    SpotlightResultRow(
                        icon = Icons.Rounded.ChatBubble,
                        title = msg.content.take(72),
                        subtitle = "${strings.navDuet} · $chLabel",
                        accent = AuroraMagenta,
                        onClick = { onNavigate(AppTab.DUET, ch) },
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SpotlightResultRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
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
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
